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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freefall.android.ui.MainViewModel
import com.freefall.android.ui.theme.JarvisAmber
import com.freefall.android.ui.theme.JarvisEmerald
import com.freefall.android.util.PermissionHelper

@Composable
fun PermissionCenterScreen(
    viewModel: MainViewModel,
    onRequestRuntimePermissions: () -> Unit
) {
    val context = LocalContext.current
    val perms by viewModel.permissionSnapshot.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (perms.isSamsungDevice) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Tip Samsung One UI", fontWeight = FontWeight.Bold)
                        Text(
                            "Pada Android 13–15 (One UI), jika 'Freefall AI Screen & Control' dikelabukan di Accessibility, buka App Info > menu 3 titik di penjuru atas kanan > 'Allow restricted settings'.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        item {
            PermissionRowCard(
                title = "Accessibility Service (Kawalan & Pemahaman Skrin)",
                description = "Diperlukan untuk memahami butang pada skrin dan menjalankan Drive Mode tanpa root.",
                granted = perms.accessibilityEnabled,
                actionLabel = "Buka Accessibility",
                onAction = { PermissionHelper.openAccessibilitySettings(context) }
            )
        }

        item {
            PermissionRowCard(
                title = "Display Over Other Apps (Floating Jarvis & Status AI)",
                description = "Memaparkan butang mikrofon terapung, status 'AI Sedang Melihat Skrin', dan butang Emergency STOP.",
                granted = perms.overlayGranted,
                actionLabel = "Buka Overlay",
                onAction = { PermissionHelper.openOverlaySettings(context) }
            )
        }

        item {
            PermissionRowCard(
                title = "Mikrofon & Notifikasi",
                description = "Diperlukan untuk arahan suara Bahasa Melayu/Inggeris serta notifikasi kawalan latar hadapan.",
                granted = perms.microphoneGranted && perms.notificationsGranted,
                actionLabel = "Minta Kebenaran",
                onAction = onRequestRuntimePermissions
            )
        }

        item {
            PermissionRowCard(
                title = "Pengecualian Pengoptimuman Bateri",
                description = "Elakkan Samsung One UI menidurkan perkhidmatan Jarvis semasa menjalankan tugasan.",
                granted = perms.ignoringBatteryOptimizations,
                actionLabel = "Tetapan Bateri",
                onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { viewModel.refreshPermissions() }) {
                    Text("Semak Semula Status")
                }
                OutlinedButton(onClick = { PermissionHelper.openAppDetailsSettings(context) }) {
                    Text("Buka App Info")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionRowCard(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    text = if (granted) "AKTIF" else "PERLU TETAPAN",
                    color = if (granted) JarvisEmerald else JarvisAmber,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
