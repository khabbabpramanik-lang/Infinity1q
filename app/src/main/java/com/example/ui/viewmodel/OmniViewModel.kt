package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.CloudConversation
import com.example.data.firebase.FirestoreSyncRepository
import com.example.data.local.LocalChatMessageEntity
import com.example.data.local.LocalConversationEntity
import com.example.data.local.LocalCustomProviderEntity
import com.example.data.local.LocalProjectEntity
import com.example.data.local.LocalProjectFileEntity
import com.example.data.local.OmniDao
import com.example.data.local.OmniDatabase
import com.example.data.local.OmniPreferences
import com.example.data.local.PreferencesManager
import com.example.engine.AiOrchestrator
import com.example.engine.AudioSynthEngine
import com.example.engine.ChatTurnInput
import com.example.engine.CustomProviderClient
import com.example.engine.GeneratedProjectBundle
import com.example.engine.NetworkMonitor
import com.example.engine.OfflineAiEngine
import com.example.engine.SearchEngineOption
import com.example.engine.SearchResultItem
import com.example.engine.WebSearchEngine
import com.example.engine.ZipExporter
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val partialText: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

sealed interface CloudSyncState {
    data object Loading : CloudSyncState
    data class Synced(val count: Int) : CloudSyncState
    data class Error(val message: String) : CloudSyncState
}

enum class ActiveEngineSelection(val id: String, val displayName: String) {
    GEMINI_HYDROGEN("GEMINI_4_HYDROGEN", "Gemini 4 Hydrogen"),
    GEMINI_ARGON("GEMINI_4_ARGON", "Gemini 4 Argon (Deep)"),
    OFFLINE_LOCAL("OFFLINE_LOCAL", "Offline Local Engine")
}

private const val TAG = "OmniViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class OmniViewModel(
    private val currentUserId: String,
    private val dao: OmniDao,
    private val firestoreSync: FirestoreSyncRepository,
    private val prefsManager: PreferencesManager,
    networkMonitor: NetworkMonitor,
    private val aiOrchestrator: AiOrchestrator,
    private val offlineEngine: OfflineAiEngine,
    private val webSearchEngine: WebSearchEngine,
    private val customClient: CustomProviderClient,
    private val audioSynthEngine: AudioSynthEngine
) : ViewModel() {

    val preferences: StateFlow<OmniPreferences> = prefsManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OmniPreferences())

    val isNetworkConnected: StateFlow<Boolean> = networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), networkMonitor.isCurrentlyOnline())

    val isEffectiveOffline: StateFlow<Boolean> = combine(
        isNetworkConnected,
        preferences
    ) { connected, prefs -> !connected || prefs.forceOfflineMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    // Cloud sync observer with two-tier Flow error unwrapping
    val cloudSyncState: StateFlow<CloudSyncState> = firestoreSync.observeConversations(currentUserId)
        .map<List<CloudConversation>, CloudSyncState> { CloudSyncState.Synced(it.size) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Cloud sync observation error", rootError)
            emit(CloudSyncState.Error(rootError.message ?: "Cloud sync unavailable"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CloudSyncState.Loading)

    private val _activeConversationId = MutableStateFlow("conv_default_${currentUserId.take(8)}")
    val activeConversationId: StateFlow<String> = _activeConversationId.asStateFlow()

    val conversations: StateFlow<List<LocalConversationEntity>> = dao.observeConversations(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeMessages: StateFlow<List<LocalChatMessageEntity>> = _activeConversationId
        .flatMapLatest { convId -> dao.observeMessages(convId, currentUserId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedProjects: StateFlow<List<LocalProjectEntity>> = dao.observeProjects(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    val selectedProjectFiles: StateFlow<List<LocalProjectFileEntity>> = _selectedProjectId
        .flatMapLatest { pid ->
            if (pid == null) kotlinx.coroutines.flow.flowOf(emptyList())
            else dao.observeProjectFiles(pid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customProviders: StateFlow<List<LocalCustomProviderEntity>> = dao.observeCustomProviders(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedCustomProviderId = MutableStateFlow<String?>(null)
    val selectedCustomProviderId: StateFlow<String?> = _selectedCustomProviderId.asStateFlow()

    private val _chatState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val chatState: StateFlow<AiTaskState<String>> = _chatState.asStateFlow()

    private val _lastSearchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val lastSearchResults: StateFlow<List<SearchResultItem>> = _lastSearchResults.asStateFlow()

    private val _codeForgeState = MutableStateFlow<AiTaskState<GeneratedProjectBundle>>(AiTaskState.Idle)
    val codeForgeState: StateFlow<AiTaskState<GeneratedProjectBundle>> = _codeForgeState.asStateFlow()

    private val _imageGenState = MutableStateFlow<AiTaskState<Bitmap>>(AiTaskState.Idle)
    val imageGenState: StateFlow<AiTaskState<Bitmap>> = _imageGenState.asStateFlow()

    private val _mediaDirectorState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val mediaDirectorState: StateFlow<AiTaskState<String>> = _mediaDirectorState.asStateFlow()

    private val _isPlayingSynth = MutableStateFlow(false)
    val isPlayingSynth: StateFlow<Boolean> = _isPlayingSynth.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        ensureDefaultConversation()
    }

    private fun ensureDefaultConversation() {
        viewModelScope.launch {
            val convId = _activeConversationId.value
            dao.upsertConversation(
                LocalConversationEntity(
                    id = convId,
                    userId = currentUserId,
                    title = "OmniAI Workspace",
                    modelLabel = "Gemini 4 Hydrogen",
                    mode = "ONLINE_GEMINI",
                    lastPreview = "Ready for chat, coding, search & media",
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun selectConversation(conversationId: String) {
        _activeConversationId.value = conversationId
        _chatState.value = AiTaskState.Idle
    }

    fun createNewConversation() {
        val newId = "conv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        viewModelScope.launch {
            dao.upsertConversation(
                LocalConversationEntity(
                    id = newId,
                    userId = currentUserId,
                    title = "New Session",
                    modelLabel = "Gemini 4 Hydrogen",
                    mode = if (isEffectiveOffline.value) "OFFLINE_LOCAL" else "ONLINE_GEMINI",
                    lastPreview = "Ask anything...",
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            _activeConversationId.value = newId
            _chatState.value = AiTaskState.Idle
        }
    }

    fun setForceOffline(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setForceOffline(enabled) }
    }

    fun setWebSearchEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setWebSearchEnabled(enabled) }
    }

    fun setSearchEngine(engine: SearchEngineOption) {
        viewModelScope.launch { prefsManager.setSearchEngine(engine.id) }
    }

    fun selectBuiltInModelTier(tier: ActiveEngineSelection) {
        _selectedCustomProviderId.value = null
        viewModelScope.launch {
            prefsManager.setModelTier(tier.id)
            if (tier == ActiveEngineSelection.OFFLINE_LOCAL) {
                prefsManager.setForceOffline(true)
            } else {
                prefsManager.setForceOffline(false)
            }
        }
    }

    fun selectCustomProvider(providerId: String?) {
        _selectedCustomProviderId.value = providerId
    }

    fun sendChatMessage(prompt: String, attachedImage: Bitmap? = null) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        val convId = _activeConversationId.value
        val existingHistory = activeMessages.value
        val isNewConv = existingHistory.isEmpty()

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val userMsgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            dao.upsertMessage(
                LocalChatMessageEntity(
                    id = userMsgId,
                    conversationId = convId,
                    userId = currentUserId,
                    role = "USER",
                    content = trimmed,
                    providerBadge = "You",
                    offlineGenerated = false,
                    citationsDelimited = "",
                    createdAtMillis = now
                )
            )

            val prefs = preferences.value
            val offline = !isNetworkConnected.value || prefs.forceOfflineMode ||
                prefs.preferredModelTier == ActiveEngineSelection.OFFLINE_LOCAL.id
            val activeCustom = _selectedCustomProviderId.value?.let { selId ->
                customProviders.value.firstOrNull { it.id == selId && it.enabled }
            }

            _chatState.value = AiTaskState.Loading
            try {
                var citations: List<String> = emptyList()
                var badge = "Gemini 4 Hydrogen"
                var mode = "ONLINE_GEMINI"

                val replyText: String = if (offline) {
                    mode = "OFFLINE_LOCAL"
                    badge = "Offline Local Engine"
                    val localHits = dao.searchOfflineMessages(currentUserId, trimmed.take(40))
                    offlineEngine.generateOfflineChatReply(trimmed, localHits)
                } else if (activeCustom != null) {
                    mode = "CUSTOM_ENDPOINT"
                    badge = activeCustom.name
                    val result = customClient.sendPrompt(
                        provider = activeCustom,
                        systemPrompt = "You are OmniAI running via ${activeCustom.name}. Answer clearly and write complete code.",
                        userPrompt = trimmed
                    )
                    result.getOrElse { throw it }
                } else {
                    val searchSnippets = if (prefs.webSearchEnabled) {
                        val engineOpt = SearchEngineOption.entries.firstOrNull {
                            it.id == prefs.preferredSearchEngine
                        } ?: SearchEngineOption.ALL
                        val hits = webSearchEngine.search(trimmed, engineOpt)
                        _lastSearchResults.value = hits
                        citations = hits.map { it.url }.take(6)
                        if (hits.isNotEmpty()) {
                            mode = "WEB_SEARCH"
                            badge = "Gemini 4 + Live Web Search"
                            buildString {
                                appendLine("Live Web Search Context (${engineOpt.label}):")
                                hits.forEachIndexed { idx, item ->
                                    appendLine("${idx + 1}. [${item.engine}] ${item.title}: ${item.snippet} (${item.url})")
                                }
                                appendLine("\nUser Question: $trimmed")
                            }
                        } else {
                            trimmed
                        }
                    } else {
                        trimmed
                    }

                    val useArgon = prefs.preferredModelTier == ActiveEngineSelection.GEMINI_ARGON.id
                    if (useArgon && mode != "WEB_SEARCH") {
                        badge = "Gemini 4 Argon"
                    }

                    val turns = existingHistory.map {
                        ChatTurnInput(isUser = it.role == "USER", text = it.content)
                    }

                    aiOrchestrator.streamChat(
                        history = turns,
                        prompt = searchSnippets,
                        attachedImage = attachedImage,
                        useDeepReasoning = useArgon,
                        onPartialText = { partial ->
                            _chatState.value = AiTaskState.Streaming(partial)
                        }
                    )
                }

                if (replyText.isBlank()) {
                    _chatState.value = AiTaskState.Error("Model returned an empty response.")
                    return@launch
                }

                val assistantMsgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                dao.upsertMessage(
                    LocalChatMessageEntity(
                        id = assistantMsgId,
                        conversationId = convId,
                        userId = currentUserId,
                        role = "ASSISTANT",
                        content = replyText,
                        providerBadge = badge,
                        offlineGenerated = offline,
                        citationsDelimited = citations.joinToString("\n"),
                        createdAtMillis = System.currentTimeMillis()
                    )
                )

                val convTitle = if (isNewConv) trimmed.take(48) else (conversations.value.firstOrNull { it.id == convId }?.title ?: trimmed.take(48))
                dao.upsertConversation(
                    LocalConversationEntity(
                        id = convId,
                        userId = currentUserId,
                        title = convTitle,
                        modelLabel = badge,
                        mode = mode,
                        lastPreview = replyText.take(120),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )

                // Sync metadata & messages to Firestore when online
                if (isNetworkConnected.value) {
                    firestoreSync.upsertConversation(convId, convTitle, badge, mode, replyText.take(200), isNewConv)
                    firestoreSync.addMessage(convId, userMsgId, "USER", trimmed, "You", false, emptyList())
                    firestoreSync.addMessage(convId, assistantMsgId, "ASSISTANT", replyText, badge, offline, citations)
                }

                _chatState.value = AiTaskState.Success(replyText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                _chatState.value = AiTaskState.Error("AI response timed out. Switch to Offline Local Engine or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatState.value = AiTaskState.Error(e.localizedMessage ?: "AI generation failed.")
            }
        }
    }

    fun generateProject(
        projectName: String,
        targetType: String,
        extensionHint: String,
        prompt: String
    ) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _codeForgeState.value = AiTaskState.Loading
            try {
                val offline = isEffectiveOffline.value
                val bundle = if (offline) {
                    offlineEngine.generateOfflineProject(projectName, targetType, extensionHint, trimmed)
                } else {
                    aiOrchestrator.generateProjectBundle(projectName, targetType, extensionHint, trimmed)
                }

                val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(12)}"
                val now = System.currentTimeMillis()
                val projectEntity = LocalProjectEntity(
                    id = projectId,
                    userId = currentUserId,
                    name = bundle.name,
                    targetType = bundle.targetType,
                    prompt = trimmed,
                    summary = bundle.summary,
                    offlineGenerated = bundle.offlineGenerated,
                    createdAtMillis = now
                )
                val fileEntities = bundle.files.mapIndexed { index, spec ->
                    LocalProjectFileEntity(
                        id = "${projectId}_f$index",
                        projectId = projectId,
                        filePath = spec.path,
                        language = spec.language,
                        content = spec.content
                    )
                }
                dao.saveProjectWithFiles(projectEntity, fileEntities)
                _selectedProjectId.value = projectId

                if (isNetworkConnected.value) {
                    firestoreSync.saveProjectMetadata(
                        projectId = projectId,
                        name = bundle.name,
                        targetType = bundle.targetType,
                        prompt = trimmed,
                        summary = bundle.summary,
                        fileCount = bundle.files.size,
                        offlineGenerated = bundle.offlineGenerated
                    )
                }

                _codeForgeState.value = AiTaskState.Success(bundle)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Project generation timed out", e)
                _codeForgeState.value = AiTaskState.Error("Project generation timed out. Try again or toggle Offline Local Mode.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Project generation failed", e)
                _codeForgeState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate project.")
            }
        }
    }

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
    }

    fun exportSelectedProjectZip(context: Context, destinationUri: Uri) {
        val pid = _selectedProjectId.value ?: return
        viewModelScope.launch {
            val files = dao.getProjectFilesOnce(pid).map {
                com.example.engine.GeneratedFileSpec(it.filePath, it.language, it.content)
            }
            val result = ZipExporter.exportFilesToZip(context, destinationUri, files)
            _statusBanner.value = result.fold(
                onSuccess = { count -> "Exported $count files to .zip successfully!" },
                onFailure = { err -> "ZIP export failed: ${err.localizedMessage}" }
            )
        }
    }

    fun generateStudioImage(prompt: String, aspectRatio: AspectRatio, sourceImage: Bitmap?) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        if (isEffectiveOffline.value) {
            _imageGenState.value = AiTaskState.Error("Image generation with Nano Banana 2.1 requires Online Mode.")
            return
        }
        viewModelScope.launch {
            _imageGenState.value = AiTaskState.Loading
            try {
                val bitmap = aiOrchestrator.generateImage(trimmed, aspectRatio, sourceImage)
                _imageGenState.value = AiTaskState.Success(bitmap)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Image generation timed out", e)
                _imageGenState.value = AiTaskState.Error("Image generation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Image generation failed", e)
                _imageGenState.value = AiTaskState.Error(e.localizedMessage ?: "Image generation failed.")
            }
        }
    }

    fun generateMediaDirectorScript(mode: String, prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _mediaDirectorState.value = AiTaskState.Loading
            try {
                val structuredPrompt = when (mode) {
                    "VIDEO" -> "Create a complete multi-scene Video & Cartoon Production Script (with shot-by-shot camera angles, character consistency prompts for Veo/Runway/Kling/PixVerse/CapCut, and timing) for: $trimmed"
                    else -> "Create a complete Song & Music Production Pack (Title, BPM, Key, Chord Progression, Verse/Chorus/Bridge lyrics, and Suno/Udio/ElevenMusic style prompt tags) for: $trimmed"
                }
                val output = if (isEffectiveOffline.value) {
                    offlineEngine.generateOfflineChatReply(structuredPrompt, emptyList())
                } else {
                    aiOrchestrator.streamChat(
                        history = emptyList(),
                        prompt = structuredPrompt,
                        attachedImage = null,
                        useDeepReasoning = false,
                        onPartialText = { partial ->
                            _mediaDirectorState.value = AiTaskState.Streaming(partial)
                        }
                    )
                }
                if (output.isBlank()) {
                    _mediaDirectorState.value = AiTaskState.Error("Model returned empty creative output.")
                } else {
                    _mediaDirectorState.value = AiTaskState.Success(output)
                }
            } catch (e: TimeoutCancellationException) {
                _mediaDirectorState.value = AiTaskState.Error("Creative generation timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _mediaDirectorState.value = AiTaskState.Error(e.localizedMessage ?: "Creative generation failed.")
            }
        }
    }

    fun togglePlaySynth(bpm: Int, scaleName: String) {
        if (_isPlayingSynth.value) return
        viewModelScope.launch {
            _isPlayingSynth.value = true
            try {
                audioSynthEngine.playMelody(bpm, scaleName)
            } finally {
                _isPlayingSynth.value = false
            }
        }
    }

    fun addCustomProvider(
        name: String,
        category: String,
        baseUrl: String,
        modelId: String,
        protocol: String,
        apiKeyLocalOnly: String
    ) {
        viewModelScope.launch {
            val id = "prov_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val entity = LocalCustomProviderEntity(
                id = id,
                userId = currentUserId,
                name = name.trim().ifBlank { "Custom AI" },
                category = category,
                baseUrl = baseUrl.trim(),
                modelId = modelId.trim().ifBlank { "default" },
                protocol = protocol,
                apiKeyLocalOnly = apiKeyLocalOnly.trim(),
                enabled = true,
                updatedAtMillis = System.currentTimeMillis()
            )
            dao.upsertCustomProvider(entity)
            if (isNetworkConnected.value) {
                firestoreSync.saveCustomProvider(
                    providerId = id,
                    name = entity.name,
                    category = entity.category,
                    baseUrl = entity.baseUrl,
                    modelId = entity.modelId,
                    protocol = entity.protocol,
                    enabled = entity.enabled,
                    isNew = true
                )
            }
            _selectedCustomProviderId.value = id
            _statusBanner.value = "${entity.name} added & ready to use in Chat!"
        }
    }

    fun toggleCustomProvider(provider: LocalCustomProviderEntity) {
        viewModelScope.launch {
            val updated = provider.copy(enabled = !provider.enabled, updatedAtMillis = System.currentTimeMillis())
            dao.upsertCustomProvider(updated)
            if (isNetworkConnected.value) {
                firestoreSync.saveCustomProvider(
                    providerId = updated.id,
                    name = updated.name,
                    category = updated.category,
                    baseUrl = updated.baseUrl,
                    modelId = updated.modelId,
                    protocol = updated.protocol,
                    enabled = updated.enabled,
                    isNew = false
                )
            }
        }
    }

    fun deleteCustomProvider(providerId: String) {
        viewModelScope.launch {
            if (_selectedCustomProviderId.value == providerId) {
                _selectedCustomProviderId.value = null
            }
            dao.deleteCustomProvider(providerId, currentUserId)
            if (isNetworkConnected.value) {
                firestoreSync.deleteCustomProvider(providerId)
            }
        }
    }

    companion object {
        fun provideFactory(context: Context, currentUserId: String): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val appContext = context.applicationContext
                    val db = OmniDatabase.getInstance(appContext)
                    OmniViewModel(
                        currentUserId = currentUserId,
                        dao = db.omniDao(),
                        firestoreSync = FirestoreSyncRepository(appContext),
                        prefsManager = PreferencesManager(appContext),
                        networkMonitor = NetworkMonitor(appContext),
                        aiOrchestrator = AiOrchestrator(),
                        offlineEngine = OfflineAiEngine(),
                        webSearchEngine = WebSearchEngine(),
                        customClient = CustomProviderClient(),
                        audioSynthEngine = AudioSynthEngine()
                    )
                }
            }
    }
}
