package com.callflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.callflow.app.data.SimForwardingRecord
import com.callflow.app.telephony.MmiCodes
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallFlowApp(vm: CallFlowViewModel) {
    var tab by remember { mutableStateOf(0) }
    Scaffold(
        topBar = {
            TopAppBar(title = {
                Text(listOf("Call Flow", "SIM Status", "Settings")[tab])
            })
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.List, contentDescription = "SIM Status") },
                    label = { Text("SIM Status") },
                )
                NavigationBarItem(
                    selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> HomeScreen(vm)
                1 -> DashboardScreen(vm)
                else -> SettingsScreen(vm)
            }
        }
    }
    OperationDialogs(vm)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: CallFlowViewModel) {
    val records by vm.records.collectAsState()
    val saved by vm.savedNumbers.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Forward your calls", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Enter a number, pick a SIM, and Call Flow runs the forwarding code for you.",
            style = MaterialTheme.typography.bodyMedium,
        )
        // Kept OUTSIDE any lazy list on purpose: a text field inside a lazy
        // item can lose focus/state when the keyboard resizes the window.
        OutlinedTextField(
            value = vm.destinationNumber,
            onValueChange = vm::onDestinationChanged,
            label = { Text("Forward calls to this number") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        if (saved.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                saved.forEach { number ->
                    AssistChip(
                        onClick = { vm.onDestinationChanged(number) },
                        label = { Text(number) },
                        leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { vm.onSaveCurrentNumber() }) { Text("Save number") }
        }
        if (records.isEmpty()) {
            Text("No SIM detected. Grant phone permission, or insert a SIM.", style = MaterialTheme.typography.bodyMedium)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(records, key = { it.subscriptionId }) { record ->
                Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SIM ${record.slotIndex + 1} · ${record.carrierName ?: "Unknown carrier"}", style = MaterialTheme.typography.titleMedium)
                        Text("Forwarding: ${record.lastKnownStatus.name.lowercase().replaceFirstChar { it.uppercase() }}")
                        record.destinationNumber?.let { Text("Forwarding to: $it") }
                        Button(
                            onClick = { vm.sims.value.firstOrNull { it.subscriptionId == record.subscriptionId }?.let { vm.onEnableClicked(it.slotIndex) } },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Enable forwarding on this SIM") }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(vm: CallFlowViewModel) {
    val records by vm.records.collectAsState()
    val history by vm.history.collectAsState()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (records.isEmpty()) {
            item { Text("No SIM detected. Grant phone permission, or insert a SIM.", style = MaterialTheme.typography.bodyMedium) }
        }
        items(records, key = { it.subscriptionId }) { record ->
            SimCard(
                record,
                onDisable = { vm.sims.value.firstOrNull { it.subscriptionId == record.subscriptionId }?.let { vm.onDisableClicked(it.slotIndex) } },
                onCheck = { vm.sims.value.firstOrNull { it.subscriptionId == record.subscriptionId }?.let { vm.onCheckStatusClicked(it.slotIndex) } },
            )
        }
        item {
            Button(onClick = { vm.onDisableClicked() }, modifier = Modifier.fillMaxWidth()) {
                Text("Disable All Forwarding")
            }
        }
        if (history.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("History", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { vm.onClearHistory() }) { Text("Clear") }
                }
            }
            items(history) { entry ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("SIM ${entry.slotIndex + 1} · ${entry.operation}", style = MaterialTheme.typography.titleSmall)
                        Text("Code: ${entry.mmiCode} · Result: ${entry.result.lowercase().replace('_', ' ')}", style = MaterialTheme.typography.bodySmall)
                        Text(DateFormat.getDateTimeInstance().format(Date(entry.timestampEpochMillis)), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SimCard(record: SimForwardingRecord, onDisable: () -> Unit, onCheck: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("SIM ${record.slotIndex + 1}", style = MaterialTheme.typography.titleMedium)
            Text("Carrier: ${record.carrierName ?: "Unknown"}")
            Text("Forwarding: ${record.lastKnownStatus.name.lowercase().replaceFirstChar { it.uppercase() }}")
            record.destinationNumber?.let { Text("Forwarding to: $it") }
            record.lastOperation?.let { Text("Last operation: $it") }
            record.lastMmiCode?.let { Text("MMI Code: $it") }
            Text("Verification: ${record.verificationStatus.name.lowercase().replace('_', ' ')}")
            record.lastOperationTimestamp?.let {
                Text("Last updated: ${DateFormat.getDateTimeInstance().format(Date(it))}")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onDisable, modifier = Modifier.weight(1f)) { Text("Disable All") }
                OutlinedButton(onClick = onCheck, modifier = Modifier.weight(1f)) { Text("Check Status") }
            }
        }
    }
}

@Composable
fun OperationDialogs(vm: CallFlowViewModel) {
    when (vm.state) {
        OperationState.AWAITING_SIM_SELECTION -> {
            AlertDialog(
                onDismissRequest = { vm.onCancel() },
                title = { Text("Select SIM") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Which SIM should run this code?")
                        vm.simChoices.forEach { sim ->
                            Button(onClick = { vm.onSimChosen(sim) }, modifier = Modifier.fillMaxWidth()) {
                                Text(sim.label)
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { vm.onCancel() }) { Text("Cancel") } },
            )
        }
        OperationState.AWAITING_CONFIRMATION -> {
            val codeText = when (vm.pendingAction) {
                PendingAction.ENABLE -> try { MmiCodes.enableUnconditional(vm.destinationNumber) } catch (e: Exception) { "" }
                PendingAction.DISABLE_ALL -> MmiCodes.DISABLE_ALL_FORWARDING
                PendingAction.CHECK_STATUS -> MmiCodes.STATUS_QUERY
            }
            val body = when (vm.pendingAction) {
                PendingAction.ENABLE -> "Selected SIM: ${vm.selectedSim?.label}\nForward to: ${vm.destinationNumber}\nMMI Code: $codeText"
                PendingAction.DISABLE_ALL -> "Selected SIM: ${vm.selectedSim?.label}\nMMI Code: $codeText\n\nThis disables ALL forwarding services on this SIM only."
                PendingAction.CHECK_STATUS -> "Selected SIM: ${vm.selectedSim?.label}\nMMI Code: $codeText\n\nThe network reply appears in the dialer."
            }
            AlertDialog(
                onDismissRequest = { vm.onCancel() },
                title = {
                    Text(
                        when (vm.pendingAction) {
                            PendingAction.ENABLE -> "Enable forwarding?"
                            PendingAction.DISABLE_ALL -> "Disable all forwarding?"
                            PendingAction.CHECK_STATUS -> "Check forwarding status?"
                        }
                    )
                },
                text = { Text(body) },
                confirmButton = { Button(onClick = { vm.onConfirm() }) { Text("Confirm") } },
                dismissButton = { TextButton(onClick = { vm.onCancel() }) { Text("Cancel") } },
            )
        }
        OperationState.PROCESSING -> {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Processing") },
                text = {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text("Submitting request…")
                    }
                },
                confirmButton = {},
            )
        }
        OperationState.UNKNOWN -> {
            AlertDialog(
                onDismissRequest = { vm.onCancel() },
                title = { Text("Submitted") },
                text = {
                    Text(
                        when (vm.pendingAction) {
                            PendingAction.DISABLE_ALL -> "Deactivation request submitted. Network status could not be verified."
                            PendingAction.CHECK_STATUS -> "Status query submitted. Watch the dialer for the network response — the stored status is not changed by a query."
                            PendingAction.ENABLE -> "Forwarding request submitted. Network status could not be verified."
                        }
                    )
                },
                confirmButton = { Button(onClick = { vm.onCancel() }) { Text("OK") } },
            )
        }
        OperationState.FAILED -> {
            AlertDialog(
                onDismissRequest = { vm.onCancel() },
                title = { Text("Something went wrong") },
                text = { Text(vm.errorMessage ?: "Unknown error") },
                confirmButton = { Button(onClick = { vm.onCancel() }) { Text("OK") } },
            )
        }
        else -> Unit
    }
}
