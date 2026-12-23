package com.freefall.android.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.freefall.android.data.model.AssistantLanguage
import com.freefall.android.ui.MainViewModel
import com.freefall.android.ui.theme.JarvisCyan
import com.freefall.android.ui.theme.JarvisViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceAssistantScreen(viewModel: MainViewModel) {
    val voiceState by viewModel.voiceState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val lastResult by viewModel.lastRunResult.collectAsState()

    val pulseScale by animateFloatAsState(
        targetValue = if (voiceState.isListening) 1.0f + (voiceState.amplitudeDb / 24f).coerceIn(0.05f, 0.45f) else 1.0f,
        animationSpec = tween(durationMillis = 120),
        label = "jarvisOrbPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Language selector
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AssistantLanguage.entries.forEach { lang ->
                FilterChip(
                    selected = settings.language == lang,
                    onClick = { viewModel.setLanguage(lang) },
                    label = { Text(lang.label) }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Futuristic Pulsing Jarvis Voice Orb
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(210.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(190.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                JarvisCyan.copy(alpha = if (voiceState.isListening) 0.45f else 0.18f),
                                JarvisViolet.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(126.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(JarvisCyan, JarvisViolet)
                        )
                    )
                    .clickable {
                        if (voiceState.isListening) viewModel.stopVoiceListening()
                        else viewModel.startVoiceListening()
                    }
            ) {
                Icon(
                    imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Jarvis Microphone",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        Text(
            text = when {
                voiceState.isListening && voiceState.partialTranscript.isNotBlank() -> "\"${voiceState.partialTranscript}\""
                voiceState.isListening -> "Mendengar arahan suara (${settings.language.label})..."
                voiceState.lastTranscript.isNotBlank() -> "Arahan terakhir: \"${voiceState.lastTranscript}\""
                else -> "Ketik orb untuk Push-to-Talk atau aktifkan \"Hey Jarvis\""
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )

        voiceState.errorMessage?.let { err ->
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        // Wake word & Continuous conversation controls
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wake Word \"Hey Jarvis\"", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Jika Android mengehadkan latar belakang, guna Push-to-Talk di atas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.wakeWordEnabled,
                        onCheckedChange = { viewModel.setWakeWordEnabled(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Mod Perbualan Berterusan", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Sambung mendengar selepas AI selesai menjawab.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.continuousConversation,
                        onCheckedChange = { viewModel.setContinuousConversation(it) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jawapan Suara (TTS)", fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = settings.speakResponses,
                        onCheckedChange = { viewModel.setSpeakResponses(it) }
                    )
                }
            }
        }

        // Quick sample Malay & English commands
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Contoh Arahan Pantas", style = MaterialTheme.typography.titleMedium)
            val samples = listOf(
                "Buka Chrome kemudian tatal ke bawah",
                "Baca skrin",
                "Cari fail dokumen",
                "Open Settings",
                "Layari google.com"
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                samples.forEach { sample ->
                    AssistChip(
                        onClick = { viewModel.runAutomationCommand(sample) },
                        label = { Text(sample) }
                    )
                }
            }
        }

        lastResult?.let { result ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Keputusan Terkini (${result.status})", fontWeight = FontWeight.Bold)
                    Text(result.summary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
