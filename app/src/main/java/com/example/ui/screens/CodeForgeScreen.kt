package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.engine.EcosystemCatalog
import com.example.ui.components.CodeBlockCard
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.OmniViewModel

private data class StackPreset(val id: String, val label: String, val defaultExt: String)

private val stackPresets = listOf(
    StackPreset("ANDROID_COMPOSE", "Android Kotlin Compose", ".kt"),
    StackPreset("FLUTTER", "Flutter (Dart)", ".dart"),
    StackPreset("WEB_APP", "React / TypeScript Web", ".tsx"),
    StackPreset("GAME_2D", "2D Game (HTML5/JS)", ".js"),
    StackPreset("BACKEND_API", "Backend / Python / Rust / Go", ".py"),
    StackPreset("WEB3_SYSTEM", "Smart Contract / Systems", ".sol")
)

@Composable
fun CodeForgeScreen(
    viewModel: OmniViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val forgeState by viewModel.codeForgeState.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val selectedProjectId by viewModel.selectedProjectId.collectAsStateWithLifecycle()
    val selectedFiles by viewModel.selectedProjectFiles.collectAsStateWithLifecycle()
    val isOffline by viewModel.isEffectiveOffline.collectAsStateWithLifecycle()

    var projectName by remember { mutableStateOf("OmniStarter") }
    var selectedStack by remember { mutableStateOf(stackPresets.first()) }
    var selectedExt by remember { mutableStateOf(".kt") }
    var promptText by remember { mutableStateOf("") }
    var selectedFileIndex by remember { mutableIntStateOf(0) }

    val zipExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportSelectedProjectZip(context, uri)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Art Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(20.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_code_forge_1797036084712),
                contentDescription = "Code Forge workspace artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Code & App Forge",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isOffline) "Offline Multi-File Scaffolder • 40+ Extensions & .zip"
                    else "Gemini 4 Structured Multi-File Generator • .zip Export",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Stack Preset Selector
        Text("1. Target App / Game / Code Stack", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            stackPresets.forEach { preset ->
                FilterChip(
                    selected = selectedStack.id == preset.id,
                    onClick = {
                        selectedStack = preset
                        selectedExt = preset.defaultExt
                    },
                    label = { Text(preset.label) }
                )
            }
        }

        // 40+ File Extensions Strip
        Text("2. Language / File Format Focus", style = MaterialTheme.typography.titleMedium)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            EcosystemCatalog.supportedExtensions.forEach { ext ->
                FilterChip(
                    selected = selectedExt == ext,
                    onClick = { selectedExt = ext },
                    label = { Text(ext) }
                )
            }
        }

        OutlinedTextField(
            value = projectName,
            onValueChange = { projectName = it },
            label = { Text("Project Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("forge_project_name_input")
        )

        OutlinedTextField(
            value = promptText,
            onValueChange = { promptText = it },
            label = { Text("Describe the App, Game, or Files to build") },
            placeholder = { Text("e.g. Build a complete Neon Runner 2D game or Kotlin Todo app with Firebase") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("forge_prompt_input")
        )

        Button(
            onClick = {
                selectedFileIndex = 0
                viewModel.generateProject(
                    projectName = projectName,
                    targetType = selectedStack.id,
                    extensionHint = selectedExt,
                    prompt = promptText.ifBlank { "Create a clean starter project for ${selectedStack.label}" }
                )
            },
            enabled = forgeState !is AiTaskState.Loading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("generate_project_button")
        ) {
            if (forgeState is AiTaskState.Loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Generating Multi-File Project...")
            } else {
                Icon(Icons.Filled.Build, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate Complete Project Files")
            }
        }

        if (forgeState is AiTaskState.Error) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = (forgeState as AiTaskState.Error).message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Saved Projects Switcher
        if (savedProjects.isNotEmpty()) {
            Text("Saved Projects (${savedProjects.size})", style = MaterialTheme.typography.titleMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                savedProjects.forEach { proj ->
                    FilterChip(
                        selected = proj.id == selectedProjectId,
                        onClick = {
                            selectedFileIndex = 0
                            viewModel.selectProject(proj.id)
                        },
                        label = { Text("${proj.name} (${proj.targetType})") }
                    )
                }
            }
        }

        // Generated Files Explorer & ZIP Export
        if (selectedFiles.isNotEmpty()) {
            val activeProject = savedProjects.firstOrNull { it.id == selectedProjectId }
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeProject?.name ?: "Generated Bundle",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = activeProject?.summary.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val zipName = "${(activeProject?.name ?: "OmniProject")}.zip"
                                zipExportLauncher.launch(zipName)
                            },
                            modifier = Modifier.testTag("export_zip_button")
                        ) {
                            Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export .zip")
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        selectedFiles.forEachIndexed { idx, file ->
                            FilterChip(
                                selected = idx == selectedFileIndex,
                                onClick = { selectedFileIndex = idx },
                                label = { Text(file.filePath) }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    val currentFile = selectedFiles.getOrNull(selectedFileIndex) ?: selectedFiles.first()
                    CodeBlockCard(
                        code = currentFile.content,
                        language = currentFile.language
                    )
                }
            }
        }
    }
}
