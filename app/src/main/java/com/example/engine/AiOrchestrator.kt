package com.example.engine

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiOrchestrator"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ChatTurnInput(
    val isUser: Boolean,
    val text: String
)

class AiOrchestrator {

    private val systemPrompt = content {
        text(
            "You are OmniAI, an advanced all-in-one software architect, full-stack & mobile developer, " +
                "game creator, creative media director, and search-grounded research assistant. " +
                "Support Bengali and English seamlessly. Produce clean, complete, production-ready code, " +
                "accurate architectures (Firebase, Supabase, Appwrite, PocketBase, MongoDB, Convex, etc.), " +
                "and clear actionable answers. If web search context is provided, synthesize it with source links."
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryHydrogenModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val argonReasoningModel by lazy {
        createTextModel("gemini-4-argon", ThinkingLevel.LOW)
    }

    private val fallbackLiteModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val projectSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "projectName" to Schema.string(description = "Clean project name"),
                "summary" to Schema.string(description = "Concise architecture summary"),
                "files" to Schema.array(
                    description = "Complete list of project files",
                    items = Schema.obj(
                        properties = mapOf(
                            "path" to Schema.string(description = "Relative file path e.g. app/src/main/MainActivity.kt"),
                            "language" to Schema.string(description = "Language name e.g. kotlin, dart, tsx, python"),
                            "content" to Schema.string(description = "Complete runnable file source code")
                        )
                    )
                )
            )
        )
    }

    private fun createProjectModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = projectSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryProjectModel by lazy {
        createProjectModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackProjectModel by lazy {
        createProjectModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamChat(
        history: List<ChatTurnInput>,
        prompt: String,
        attachedImage: Bitmap?,
        useDeepReasoning: Boolean,
        onPartialText: (String) -> Unit
    ): String {
        val chosenPrimary = if (useDeepReasoning) argonReasoningModel else primaryHydrogenModel
        val historyContent = history.takeLast(12).map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val userContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(prompt)
        }

        return runWithFallback(chosenPrimary, fallbackLiteModel) { model ->
            val chat = model.startChat(history = historyContent)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateProjectBundle(
        projectName: String,
        targetType: String,
        extensionHint: String,
        prompt: String
    ): GeneratedProjectBundle {
        val fullPrompt = """
            Build a complete, clean, runnable multi-file project.
            Project Name: $projectName
            Target Stack: $targetType
            Primary File/Extension Focus: $extensionHint
            User Request: $prompt

            Return 3 to 6 essential, complete files (including config files like build.gradle.kts, package.json, pubspec.yaml, or AndroidManifest.xml where appropriate). Do not truncate code with TODOs.
        """.trimIndent()

        val rawJson = runWithFallback(primaryProjectModel, fallbackProjectModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Model returned empty JSON for project.")
        }

        val json = JSONObject(rawJson)
        val outName = json.optString("projectName", projectName).ifBlank { projectName }
        val summary = json.optString("summary", "Generated by Gemini 4")
        val filesArr = json.getJSONArray("files")
        val files = buildList {
            for (i in 0 until filesArr.length()) {
                val obj = filesArr.getJSONObject(i)
                add(
                    GeneratedFileSpec(
                        path = obj.getString("path"),
                        language = obj.optString("language", "text"),
                        content = obj.getString("content")
                    )
                )
            }
        }
        return GeneratedProjectBundle(
            name = outName,
            targetType = targetType,
            summary = summary,
            files = files,
            offlineGenerated = false
        )
    }

    suspend fun generateImage(
        prompt: String,
        aspectRatio: AspectRatio,
        sourceImage: Bitmap?
    ): Bitmap {
        val config = generationConfig {
            responseModalities = listOf(ResponseModality.IMAGE)
            imageConfig = ImageConfig.builder()
                .setAspectRatio(aspectRatio)
                .setImageSize(ImageSize.SIZE_1K)
                .build()
        }
        val imageModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = config
        )

        val response = withTimeout(IMAGE_TIMEOUT_MS) {
            if (sourceImage != null) {
                imageModel.generateContent(
                    content {
                        image(sourceImage)
                        text(prompt)
                    }
                )
            } else {
                imageModel.generateContent(prompt)
            }
        }

        val imagePart = response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()

        return imagePart?.image
            ?: throw IllegalStateException("No image was returned by the model.")
    }
}
