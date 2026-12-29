package com.avgamepad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Simple screen for a dual USB adapter (Twin USB). Each player becomes its own PS2 gamepad
 * with its own name and ID, so an emulator (AetherSX2) can bind Port 1 and Port 2 apart.
 *
 * Steps: 1. Auto setup. 2. Start. 3. In AetherSX2, bind Port 1 to "PS2 Pad 1" and Port 2 to "PS2 Pad 2".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TwinSection(ui: UiState, vm: AppViewModel, connected: Boolean) {
    val anyRunning = ui.runningSlots.isNotEmpty()
    val cands = twinCandidates(ui)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Twin USB: Player 1 and Player 2",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Each player becomes its own PS2 gamepad with its own name. " +
                    "AetherSX2 then keeps a separate binding for Port 1 and Port 2.",
                style = MaterialTheme.typography.bodySmall,
            )

            Text("Step 1", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::twinAutoSetup, enabled = connected && !anyRunning) { Text("Auto setup Twin USB") }
                OutlinedButton(onClick = vm::refreshDevices, enabled = connected) { Text("Refresh") }
            }
            if (cands.size < 2) {
                Text(
                    "Gamepad devices found: ${cands.size}. Connect the adapter (both ports) and press Refresh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            for (slot in 0..1) {
                if (slot < ui.configs.size) PlayerCard(slot, ui, vm, cands)
            }

            Text("Step 2", fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = vm::startBoth, enabled = connected && !(0..1).all { it in ui.runningSlots }) {
                    Text("Start Player 1 + 2")
                }
                OutlinedButton(onClick = vm::stopAll, enabled = anyRunning) { Text("Stop all") }
            }
            Button(onClick = vm::startPad2Only, enabled = connected && 1 !in ui.runningSlots) {
                Text("Start Player 2 only (Player 1 stays original)")
            }
            for (slot in 0..1) {
                ui.statuses[slot]?.let {
                    Text("Player ${slot + 1}: $it", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (ui.log.isNotBlank()) Text(ui.log, style = MaterialTheme.typography.bodySmall)

            Text("Step 3", fontWeight = FontWeight.Bold)
            Text(
                "In AetherSX2 open Controller settings. Bind Port 1 to the gamepad named for Player 1, " +
                    "and Port 2 to the gamepad named for Player 2. Delete the old bindings first. " +
                    "With Player 2 only, keep the Port 1 bindings and set only Port 2 to \"PS2 Pad 2\".",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerCard(slot: Int, ui: UiState, vm: AppViewModel, cands: List<com.avgamepad.model.DeviceInfo>) {
    val c = ui.configs[slot]
    val running = slot in ui.runningSlots
    val other = ui.configs.getOrNull(1 - slot)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Player ${slot + 1}" + if (running) " (on)" else "", fontWeight = FontWeight.Bold)

            // The name that AetherSX2 shows. Remember the typed text, and follow changes from outside.
            var name by remember(slot) { mutableStateOf(c.nameOverride) }
            LaunchedEffect(c.nameOverride) { if (name != c.nameOverride) name = c.nameOverride }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; vm.twinSetName(slot, it) },
                label = { Text("Gamepad name (shown in AetherSX2)") },
                singleLine = true,
                enabled = !running,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Name: ${c.virtualName}   ID %04x:%04x".format(c.virtualVendor, c.virtualProduct),
                style = MaterialTheme.typography.bodySmall,
            )

            Text(
                "Source: " + if (c.sourcePath.isBlank()) "not selected" else "${c.sourceName}  ${c.sourcePath}",
                style = MaterialTheme.typography.bodySmall,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cands.forEach { d ->
                    val usedByOther = other != null && other.sourcePath == d.path
                    FilterChip(
                        selected = c.sourcePath == d.path,
                        onClick = { vm.twinSetSource(slot, d) },
                        enabled = !running,
                        label = { Text(d.path.substringAfterLast('/') + if (usedByOther) " (other player)" else "") },
                    )
                }
            }

            OutlinedButton(onClick = { vm.twinAssign(slot) }, enabled = !running && c.sourcePath.isNotBlank()) {
                Text("Assign buttons of Player ${slot + 1}")
            }
        }
    }
}
