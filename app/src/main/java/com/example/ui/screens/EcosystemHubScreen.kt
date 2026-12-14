package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.EcosystemCatalog
import com.example.engine.EcosystemItem
import com.example.ui.components.openExternalUrl
import com.example.ui.viewmodel.OmniViewModel

@Composable
fun EcosystemHubScreen(
    viewModel: OmniViewModel,
    onNavigateToChatWithPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customProviders by viewModel.customProviders.collectAsStateWithLifecycle()
    val selectedCustomId by viewModel.selectedCustomProviderId.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }
    var draftCategory by remember { mutableStateOf("LLM") }
    var draftBaseUrl by remember { mutableStateOf("https://api.openai.com/v1/chat/completions") }
    var draftModelId by remember { mutableStateOf("gpt-4o") }
    var draftProtocol by remember { mutableStateOf("OPENAI_COMPATIBLE") }
    var draftApiKey by remember { mutableStateOf("") }

    val filteredCatalog = remember(selectedCategory) {
        if (selectedCategory == "All") EcosystemCatalog.items
        else EcosystemCatalog.items.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Extensible AI & Cloud Hub",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Plug in any new AI model, local Ollama server, or cloud backend anytime.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = {
                        draftName = ""
                        draftCategory = "LLM"
                        draftBaseUrl = "https://api.groq.com/openai/v1/chat/completions"
                        draftModelId = "llama-3.3-70b-versatile"
                        draftProtocol = "OPENAI_COMPATIBLE"
                        draftApiKey = ""
                        showAddDialog = true
                    },
                    modifier = Modifier.testTag("add_custom_ai_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add AI")
                }
            }
        }

        // User's Installed Custom AI Connectors
        if (customProviders.isNotEmpty()) {
            item {
                Text(
                    text = "Your Connected AI Plugins (${customProviders.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(customProviders, key = { it.id }) { prov ->
                val isActive = selectedCustomId == prov.id
                Surface(
                    color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prov.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${prov.protocol} • ${prov.modelId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = prov.baseUrl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prov.enabled,
                            onCheckedChange = { viewModel.toggleCustomProvider(prov) }
                        )
                        IconButton(onClick = { viewModel.selectCustomProvider(prov.id) }) {
                            Icon(
                                Icons.Filled.PowerSettingsNew,
                                contentDescription = "Use in Chat",
                                tint = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteCustomProvider(prov.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete plugin")
                        }
                    }
                }
            }
        }

        // Category Filter
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                EcosystemCatalog.categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
        }

        items(filteredCatalog, key = { it.id }) { item ->
            EcosystemCard(
                item = item,
                onConnectClick = {
                    draftName = item.name.substringBefore(" (")
                    draftCategory = item.category
                    draftBaseUrl = item.defaultEndpoint
                    draftModelId = item.defaultModel
                    draftProtocol = if (item.protocol == "BUILTIN") "OPENAI_COMPATIBLE" else item.protocol
                    draftApiKey = ""
                    showAddDialog = true
                },
                onGenerateSdkClick = {
                    onNavigateToChatWithPrompt(
                        "Write a complete production-ready Kotlin / Android integration for ${item.name} with clean error handling and architecture."
                    )
                },
                onOpenWebClick = { openExternalUrl(context, item.webUrl) }
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Connect Custom AI / Endpoint") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Provider Name (e.g. Groq Llama / DeepSeek / Ollama)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = draftBaseUrl,
                        onValueChange = { draftBaseUrl = it },
                        label = { Text("Endpoint URL") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = draftModelId,
                        onValueChange = { draftModelId = it },
                        label = { Text("Model ID") },
                        singleLine = true
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        listOf("OPENAI_COMPATIBLE", "OLLAMA_LOCAL", "CUSTOM_REST").forEach { proto ->
                            FilterChip(
                                selected = draftProtocol == proto,
                                onClick = { draftProtocol = proto },
                                label = { Text(proto) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = draftApiKey,
                        onValueChange = { draftApiKey = it },
                        label = { Text("Optional API Key (kept strictly on-device)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addCustomProvider(
                            name = draftName.ifBlank { "Custom AI" },
                            category = draftCategory,
                            baseUrl = draftBaseUrl,
                            modelId = draftModelId,
                            protocol = draftProtocol,
                            apiKeyLocalOnly = draftApiKey
                        )
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("save_custom_ai_button")
                ) {
                    Text("Save & Connect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EcosystemCard(
    item: EcosystemItem,
    onConnectClick: () -> Unit,
    onGenerateSdkClick: () -> Unit,
    onOpenWebClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (item.builtInActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (item.builtInActive) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                if (!item.builtInActive) {
                    OutlinedButton(onClick = onConnectClick) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Plug Endpoint")
                    }
                }
                OutlinedButton(onClick = onGenerateSdkClick) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Generate SDK Code")
                }
                OutlinedButton(onClick = onOpenWebClick) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open Web")
                }
            }
        }
    }
}
