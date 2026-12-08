package com.callflow.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callflow.app.data.SimForwardingRecord
import com.callflow.app.telephony.MmiCodes
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(vm: CallFlowViewModel) {
    val records by vm.records.collectAsState()

    Scaffold(topBar = { TopAppBar(title = { Text("Call Flow") }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Kept OUTSIDE the LazyColumn on purpose: a text field inside a
            // lazy item can lose focus/state when the keyboard resizes the
            // window, which made typing impossible.
            OutlinedTextField(
                value = vm.destinationNumber,
                onValueChange = vm::onDestinationChanged,
                label = { Text("Forward calls to this number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            if (records.isEmpty()) {
                item { Text("No SIM detected. Grant phone permission, or insert a SIM.", style = MaterialTheme.typography.bodyMedium) }
            }
            items(records, key = { it.subscriptionId }) { record ->
                SimCard(record,
                    onEnable = { vm.sims.value.firstOrNull { it.subscriptionId == record.subscriptionId }?.let { vm.onEnableClicked(it.slotIndex) } },
                    onDisable = { vm.sims.value.firstOrNull { it.subscriptionId == record.subscriptionId }?.let { vm.onDisableClicked(it.slotIndex) } },
                )
            }
            item {
                Button(onClick = { vm.onDisableClicked() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Disable All Forwarding")
                }
            }
            }
        }
    }
    OperationDialogs(vm)
}

@Composable
private fun SimCard(record: SimForwardingRecord, onEnable: () -> Unit, onDisable: () -> Unit) {
    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("SIM ${record.slotIndex + 1}", style = MaterialTheme.typography.titleMedium)
            Text("Carrier: ${record.carrierName ?: "Unknown"}")
            Text("Forwarding: ${record.lastKnownStatus.name.lowercase().replaceFirstChar { it.uppercase() }}")
            record.destinationNumber?.let { Text("Forwarding to: $it") }
            record.lastOperation?.let { op ->
                val whenText = record.lastOperationTimestamp?.let {
                    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
                } ?: ""
                Text("Last Operation: $op\nMMI: ${record.lastMmiCode}\nResult: ${record.verificationStatus.name.lowercase().replace('_', ' ').replaceFirstChar { c -> c.uppercase() }}\n$whenText")
            }
            Button(onClick = onEnable, modifier = Modifier.fillMaxWidth()) { Text("Enable Forwarding") }
            OutlinedButton(onClick = onDisable, modifier = Modifier.fillMaxWidth()) { Text("Disable Forwarding") }
        }
    }
}

@Composable
private fun OperationDialogs(vm: CallFlowViewModel) {
    when (vm.state) {
        OperationState.AWAITING_SIM_SELECTION -> AlertDialog(
            onDismissRequest = vm::onCancel,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Select SIM") },
            text = {
                Column {
                    vm.simChoices.forEach { sim ->
                        TextButton(onClick = { vm.onSimChosen(sim) }) {
                            Text("${sim.label} — ${sim.carrierName ?: "Unknown carrier"}")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = vm::onCancel) { Text("Cancel") } },
        )
        OperationState.AWAITING_CONFIRMATION -> {
            val isDisable = vm.pendingAction == PendingAction.DISABLE_ALL
            AlertDialog(
                onDismissRequest = vm::onCancel,
                shape = RoundedCornerShape(24.dp),
                title = { Text(if (isDisable) "Disable All Call Forwarding?" else "Enable Call Forwarding?") },
                text = {
                    Text(
                        if (isDisable)
                            "This operation will request your mobile network to disable all call forwarding services for the selected SIM.\n\n" +
                            "Selected SIM: ${vm.selectedSim?.label}\nMMI Code: ${MmiCodes.DISABLE_ALL_FORWARDING}"
                        else
                            "Selected SIM: ${vm.selectedSim?.label}\nForward to: ${vm.destinationNumber}\nMMI Code: ${MmiCodes.enableUnconditional(vm.destinationNumber)}"
                    )
                },
                confirmButton = { Button(onClick = vm::onConfirm) { Text(if (isDisable) "Confirm & Disable" else "Confirm & Enable") } },
                dismissButton = { TextButton(onClick = vm::onCancel) { Text("Cancel") } },
            )
        }
        OperationState.PROCESSING -> AlertDialog(
            onDismissRequest = {}, title = { Text("Processing") },
            text = { CircularProgressIndicator() }, confirmButton = {},
        )
        OperationState.UNKNOWN, OperationState.SUBMITTED -> AlertDialog(
            onDismissRequest = vm::onCancel,
            title = { Text("Request submitted") },
            text = { Text("Deactivation request submitted. Network status could not be verified.") },
            confirmButton = { TextButton(onClick = vm::onCancel) { Text("OK") } },
        )
        OperationState.FAILED -> AlertDialog(
            onDismissRequest = vm::onCancel,
            title = { Text("Failed") },
            text = { Text(vm.errorMessage ?: "Operation failed") },
            confirmButton = { TextButton(onClick = vm::onCancel) { Text("OK") } },
        )
        else -> Unit
    }
}
