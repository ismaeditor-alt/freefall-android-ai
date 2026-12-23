package com.freefall.android.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.freefall.android.data.model.OperationMode
import com.freefall.android.ui.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutomationCenterScreen(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()
    val routines by viewModel.routines.collectAsState()
    val lastPlan by viewModel.lastPlan.collectAsState()
    val lastResult by viewModel.lastRunResult.collectAsState()

    var commandInput by remember { mutableStateOf("") }
    var routineTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Jalankan Tugasan Berbilang Langkah", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OperationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.operationMode == mode,
                                onClick = { viewModel.setOperationMode(mode) },
                                label = { Text(mode.titleMs) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = commandInput,
                        onValueChange = { commandInput = it },
                        label = { Text("Arahan (cth: Buka Chrome kemudian tatal ke bawah)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                if (commandInput.isNotBlank()) {
                                    viewModel.runAutomationCommand(commandInput)
                                }
                            }
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Jalankan (${settings.operationMode.titleMs})")
                        }
                        OutlinedButton(
                            onClick = {
                                if (commandInput.isNotBlank()) {
                                    viewModel.addRoutine(
                                        title = routineTitle.ifBlank { commandInput.take(28) },
                                        prompt = commandInput,
                                        mode = settings.operationMode
                                    )
                                    routineTitle = ""
                                }
                            }
                        ) {
                            Text("Simpan Rutin")
                        }
                    }
                }
            }
        }

        // Last Plan & Step Verification Log
        lastPlan?.let { plan ->
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Pelan Tindakan Terkini", style = MaterialTheme.typography.titleMedium)
                        Text(plan.intentSummary, fontWeight = FontWeight.SemiBold)
                        plan.steps.forEach { step ->
                            Text(
                                text = "${step.stepIndex}. [${step.type.name}] ${step.description}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        lastResult?.let { res ->
                            Spacer(Modifier.height(4.dp))
                            Text("Status: ${res.status} — ${res.summary}", fontWeight = FontWeight.Bold)
                            res.stepLogs.forEach { log ->
                                Text("• $log", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("Rutin Automasi Tersimpan", style = MaterialTheme.typography.titleMedium)
        }

        items(routines, key = { it.id }) { routine ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(routine.title, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "${routine.commandPrompt} (${routine.preferredMode})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.runAutomationCommand(routine.commandPrompt) }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Jalankan")
                    }
                    IconButton(onClick = { viewModel.deleteRoutine(routine.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Padam")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
