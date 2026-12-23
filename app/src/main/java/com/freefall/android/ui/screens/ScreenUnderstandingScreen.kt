package com.freefall.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freefall.android.ui.MainViewModel
import com.freefall.android.ui.theme.JarvisAmber
import com.freefall.android.ui.theme.JarvisEmerald

@Composable
fun ScreenUnderstandingScreen(
    viewModel: MainViewModel,
    onRequestScreenshotConsent: () -> Unit
) {
    val snapshot by viewModel.latestScreenSnapshot.collectAsState()
    val connected by viewModel.accessibilityConnected.collectAsState()
    val captureStatus by viewModel.lastCaptureStatus.collectAsState()
    val screenshotPath by viewModel.lastScreenshotPath.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pemerhatian Skrin (Freefall Element Table)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (connected) "Status Accessibility: Disambungkan & Sedia" else "Status Accessibility: Tidak Aktif (Aktifkan di Permission Center)",
                        color = if (connected) JarvisEmerald else MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { viewModel.refreshScreenSnapshot() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Imbas Skrin")
                        }
                        Button(onClick = onRequestScreenshotConsent) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Tangkapan Skrin")
                        }
                    }
                    Text(
                        text = "MediaProjection: $captureStatus",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    screenshotPath?.let { path ->
                        Text(
                            text = "Lokasi fail: $path",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (snapshot == null) {
            item {
                Text(
                    "Belum ada data skrin. Aktifkan Accessibility Service dan ketik 'Imbas Skrin'.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val snap = snapshot!!
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Aplikasi: ${snap.packageName}", fontWeight = FontWeight.Bold)
                        Text("Tajuk Tetingkap: ${snap.windowTitle}")
                        if (snap.isProtectedApp) {
                            Text(
                                "SKRIN DILINDUNGI: ${snap.protectionReason}",
                                color = JarvisAmber,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text("Jumlah Elemen Interaktif: ${snap.nodes.size}")
                        }
                    }
                }
            }

            items(snap.nodes.take(50), key = { it.id }) { node ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "[#${node.id}] ${node.label}",
                            fontWeight = FontWeight.SemiBold,
                            color = if (node.isPasswordMasked) JarvisAmber else MaterialTheme.colorScheme.onSurface
                        )
                        val attrs = buildList {
                            if (node.clickable) add("Boleh Ditekan")
                            if (node.scrollable) add("Boleh Tatal")
                            if (node.editable) add("Medan Input")
                            if (node.isPasswordMasked) add("DITAPIS KESELAMATAN")
                        }.joinToString(" • ")
                        Text(
                            text = "${node.className.substringAfterLast('.')} • (${node.centerX}, ${node.centerY}) ${if (attrs.isNotBlank()) "• $attrs" else ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}
