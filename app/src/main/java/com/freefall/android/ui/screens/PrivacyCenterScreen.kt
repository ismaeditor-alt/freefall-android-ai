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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.freefall.android.ui.MainViewModel
import com.freefall.android.ui.theme.JarvisCrimson
import com.freefall.android.ui.theme.JarvisEmerald

@Composable
fun PrivacyCenterScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Jaminan Keselamatan Freefall Android AI", fontWeight = FontWeight.Bold)
                    Text("• Tanpa root & tanpa memintas sekatan Android.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Semua API key disulitkan dengan Android Keystore (AES-256-GCM).", style = MaterialTheme.typography.bodyMedium)
                    Text("• Tiada rakaman skrin atau mikrofon tersembunyi.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Status AI sentiasa dipaparkan secara telus berserta butang Emergency STOP.", style = MaterialTheme.typography.bodyMedium)
                    Text("Android Keystore: AKTIF & TERKAWAL", color = JarvisEmerald, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            PrivacyToggleCard(
                title = "Sekat Aplikasi Perbankan & Dompet Digital",
                subtitle = "Menghalang AI daripada membaca atau mengawal Maybank MAE, CIMB, TnG eWallet, pengurus kata laluan dan aplikasi kewangan.",
                checked = settings.blockBankingApps,
                onCheckedChange = { viewModel.setBlockBankingApps(it) }
            )
        }

        item {
            PrivacyToggleCard(
                title = "Tapis Kata Laluan, PIN & OTP",
                subtitle = "Semua medan isPassword, PIN, OTP dan TAC ditapis sepenuhnya menjadi [REDACTED_SENSITIVE_FIELD].",
                checked = settings.maskPasswordsAndOtp,
                onCheckedChange = { viewModel.setMaskPasswordsAndOtp(it) }
            )
        }

        item {
            PrivacyToggleCard(
                title = "Pengesahan Wajib untuk Tindakan Sensitif",
                subtitle = "Minta pengesahan anda sebelum menghantar mesej, membuat pembayaran, memadam fail atau mengubah tetapan sensitif.",
                checked = settings.confirmSensitiveActions,
                onCheckedChange = { viewModel.setConfirmSensitiveActions(it) }
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Kawalan Data Peribadi", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { viewModel.clearAllHistory() }) {
                            Text("Padam Sejarah")
                        }
                        Button(
                            onClick = { viewModel.clearAllApiKeys() },
                            colors = ButtonDefaults.buttonColors(containerColor = JarvisCrimson)
                        ) {
                            Text("Padam Semua API Key")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PrivacyToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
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
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
