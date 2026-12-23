package com.freefall.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.freefall.android.data.model.AiProviderType
import com.freefall.android.ui.MainViewModel
import com.freefall.android.ui.theme.JarvisAmber
import com.freefall.android.ui.theme.JarvisCrimson
import com.freefall.android.ui.theme.JarvisEmerald

@Composable
fun AiModelSettingsScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()
    val testResults by viewModel.providerTestResults.collectAsState()
    val testingProvider by viewModel.testingProvider.collectAsState()

    var ollamaUrlInput by remember(settings.ollamaBaseUrl) { mutableStateOf(settings.ollamaBaseUrl) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Benarkan API Berbayar (OpenAI / Claude)", fontWeight = FontWeight.Bold)
                        Text(
                            "Secara lalai, hanya pilihan percuma/tempatan dibenarkan. Aktifkan hanya jika anda meluluskan kos API.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.allowPaidApis,
                        onCheckedChange = { viewModel.setAllowPaidApis(it) }
                    )
                }
            }
        }

        items(AiProviderType.entries) { provider ->
            val selected = settings.activeProvider == provider
            val currentModel = settings.selectedModels[provider] ?: provider.defaultModel
            var modelInput by remember(provider, currentModel) { mutableStateOf(currentModel) }
            var apiKeyInput by remember(provider) { mutableStateOf("") }
            val masked = viewModel.getMaskedApiKey(provider)
            val testResult = testResults[provider]

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick = { viewModel.setActiveProvider(provider) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(provider.displayName, fontWeight = FontWeight.Bold)
                            Text(
                                text = provider.costTier,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (provider.isPaidApi) JarvisAmber else JarvisEmerald
                            )
                        }
                    }

                    OutlinedTextField(
                        value = modelInput,
                        onValueChange = { modelInput = it },
                        label = { Text("Nama Model") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (provider == AiProviderType.OLLAMA) {
                        OutlinedTextField(
                            value = ollamaUrlInput,
                            onValueChange = { ollamaUrlInput = it },
                            label = { Text("URL Pelayan Ollama (cth: http://192.168.1.10:11434)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (provider.requiresApiKey) {
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("API Key (Tersimpan: $masked)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.setModelForProvider(provider, modelInput)
                                if (provider == AiProviderType.OLLAMA) {
                                    viewModel.setOllamaBaseUrl(ollamaUrlInput)
                                }
                                if (provider.requiresApiKey && apiKeyInput.isNotBlank()) {
                                    viewModel.saveApiKey(provider, apiKeyInput)
                                    apiKeyInput = ""
                                }
                                viewModel.setActiveProvider(provider)
                            }
                        ) {
                            Text("Simpan & Pilih")
                        }
                        OutlinedButton(
                            enabled = testingProvider == null,
                            onClick = { viewModel.testProviderConnection(provider) }
                        ) {
                            Text(if (testingProvider == provider) "Menguji..." else "Uji Sambungan")
                        }
                    }

                    testResult?.let { res ->
                        Text(
                            text = "${if (res.success) "✓" else "✗"} ${res.message} (${res.latencyMs}ms)",
                            color = if (res.success) JarvisEmerald else JarvisCrimson,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
