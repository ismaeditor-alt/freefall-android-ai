package com.freefall.android.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freefall.android.data.model.OperationMode
import com.freefall.android.ui.AppScreen
import com.freefall.android.ui.MainViewModel
import com.freefall.android.ui.theme.JarvisCyan
import com.freefall.android.ui.theme.JarvisEmerald
import com.freefall.android.ui.theme.JarvisViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onNavigate: (String) -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val perms by viewModel.permissionSnapshot.collectAsState()
    val floatingRunning by viewModel.floatingServiceRunning.collectAsState()
    val recentTasks by viewModel.recentTasks.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        // Hero Futuristic Jarvis Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "FREEFALL ANDROID AI",
                        style = MaterialTheme.typography.labelMedium,
                        color = JarvisCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pembantu AI Peribadi Jarvis",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Enjin Aktif: ${settings.activeProvider.displayName} (${settings.activeModelName()})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (perms.accessibilityEnabled) "Accessibility: AKTIF" else "Accessibility: Belum Aktif",
                            color = if (perms.accessibilityEnabled) JarvisEmerald else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Floating Jarvis", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = floatingRunning,
                                onCheckedChange = { viewModel.toggleFloatingAssistant(it) }
                            )
                        }
                    }
                }
            }
        }

        // 4 Operation Modes Selector
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mod Operasi AI", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OperationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.operationMode == mode,
                                onClick = { viewModel.setOperationMode(mode) },
                                label = { Text(mode.titleMs) }
                            )
                        }
                    }
                    Text(
                        text = settings.operationMode.descriptionMs,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Quick Hub Grid to all modules
        item {
            Text("Pusat Kawalan", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickHubTile(
                        title = "Voice Jarvis",
                        subtitle = "Suara BM & EN",
                        icon = Icons.Default.Mic,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppScreen.VOICE.route) }
                    QuickHubTile(
                        title = "AI Models",
                        subtitle = "6 Enjin Modular",
                        icon = Icons.Default.Memory,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppScreen.MODELS.route) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickHubTile(
                        title = "Permissions",
                        subtitle = "Accessibility & Overlay",
                        icon = Icons.Default.Security,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppScreen.PERMISSIONS.route) }
                    QuickHubTile(
                        title = "Privacy",
                        subtitle = "Keystore & Sekatan Bank",
                        icon = Icons.Default.PrivacyTip,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppScreen.PRIVACY.route) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickHubTile(
                        title = "Task History",
                        subtitle = "${recentTasks.size} rekod tugasan",
                        icon = Icons.Default.History,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppScreen.HISTORY.route) }
                    QuickHubTile(
                        title = "Settings",
                        subtitle = "Tema & Kemas Kini",
                        icon = Icons.Default.Settings,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppScreen.SETTINGS.route) }
                }
            }
        }

        // Recent tasks preview
        if (recentTasks.isNotEmpty()) {
            item {
                Text("Tugasan Terkini", style = MaterialTheme.typography.titleMedium)
            }
            items(recentTasks.take(3)) { task ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.command, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(
                                "${task.mode} • ${task.summary}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = JarvisViolet,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickHubTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
