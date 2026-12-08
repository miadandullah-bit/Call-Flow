package com.callflow.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.callflow.app.telephony.MmiCodes

@Composable
fun SettingsScreen(vm: CallFlowViewModel) {
    val context = LocalContext.current
    val saved by vm.savedNumbers.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Appearance", style = MaterialTheme.typography.titleLarge)
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Dynamic color", style = MaterialTheme.typography.titleSmall)
                        Text("Use your wallpaper colors", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = vm.dynamicColor, onCheckedChange = { vm.onDynamicColorChanged(it) })
                }
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                listOf("SYSTEM" to "System default", "LIGHT" to "Light", "DARK" to "Dark").forEach { (mode, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = vm.darkMode == mode, onClick = { vm.onDarkModeChanged(mode) })
                        Text(label)
                    }
                }
            }
        }

        Text("Saved numbers", style = MaterialTheme.typography.titleLarge)
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (saved.isEmpty()) {
                    Text("No saved numbers yet. Type a number on Home and tap “Save number”.", style = MaterialTheme.typography.bodyMedium)
                }
                saved.forEach { number ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(number)
                        IconButton(onClick = { vm.onRemoveSavedNumber(number) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove $number")
                        }
                    }
                }
            }
        }

        Text("Permissions", style = MaterialTheme.typography.titleLarge)
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Call Flow needs phone permission to read your SIMs and place the forwarding code call.", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }) { Text("Open app settings") }
            }
        }

        Text("About", style = MaterialTheme.typography.titleLarge)
        Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Call Flow v1.1.0", style = MaterialTheme.typography.titleSmall)
                Text("Codes used: enable **21*<number>#, disable all ${MmiCodes.DISABLE_ALL_FORWARDING}, status ${MmiCodes.STATUS_QUERY}.", style = MaterialTheme.typography.bodyMedium)
                Text("Call Flow only submits the code — your carrier confirms the result in the dialer, so a submitted request is shown as “Pending Verification”, never as fake success.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
