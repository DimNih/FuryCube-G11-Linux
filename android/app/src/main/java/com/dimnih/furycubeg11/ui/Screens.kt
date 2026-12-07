package com.dimnih.furycubeg11.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dimnih.furycubeg11.protocol.ActionCategory
import com.dimnih.furycubeg11.protocol.G11Encoding
import com.dimnih.furycubeg11.protocol.G11Packets
import com.dimnih.furycubeg11.protocol.G11Tables
import com.dimnih.furycubeg11.protocol.RgbColor
import com.dimnih.furycubeg11.transport.TransportKind
import com.dimnih.furycubeg11.viewmodel.HubUiState
import com.dimnih.furycubeg11.viewmodel.HubViewModel
import kotlin.math.roundToInt

// -----------------------------------------------------------------------------
// 1. Connect & Diagnostics Screen
// -----------------------------------------------------------------------------
@Composable
fun ConnectScreen(state: HubUiState, vm: HubViewModel, onOpenInspector: () -> Unit) {
    var hostInput by remember(state.bridgeHost) { mutableStateOf(state.bridgeHost) }
    var portInput by remember(state.bridgePort) { mutableStateOf(state.bridgePort.toString()) }
    var pinInput by remember(state.bridgePin) { mutableStateOf(state.bridgePin) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Connection", color = HubColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Configure your FuryCube G11 directly over USB-OTG, wirelessly through the Linux LAN Bridge, or offline with the Hardware Simulator.",
            color = HubColors.Muted, fontSize = 13.sp,
        )

        HubCard(title = "Connection Mode") {
            TransportKind.entries.forEach { kind ->
                val selected = state.transportKind == kind
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.selectTransport(kind) },
                    color = if (selected) HubColors.AccentSoft else HubColors.Background,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (selected) HubColors.Accent else HubColors.Border),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RadioButton(selected = selected, onClick = { vm.selectTransport(kind) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.label, color = HubColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(kind.subtitle, color = HubColors.Muted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (state.transportKind == TransportKind.LAN_BRIDGE) {
            HubCard(
                title = "Linux LAN / Emulator Bridge",
                subtitle = "Run `furycube-g11 serve` on Linux. On Android Emulator use 10.0.2.2:8765.",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hostInput,
                        onValueChange = { hostInput = it },
                        label = { Text("Host / IP") },
                        singleLine = true,
                        colors = textFieldColors(),
                        modifier = Modifier.weight(2f),
                    )
                    OutlinedTextField(
                        value = portInput,
                        onValueChange = { portInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = textFieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("Optional PIN (if --pin is set)") },
                    singleLine = true,
                    colors = textFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            vm.updateBridgeConfig(hostInput, portInput.toIntOrNull() ?: 8765, pinInput)
                            vm.detect()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = HubColors.Accent),
                        modifier = Modifier.weight(1f),
                    ) { Text("Connect") }
                    OutlinedButton(
                        onClick = { vm.discoverBridges() },
                        modifier = Modifier.weight(1f),
                    ) { Text("Auto Discover", color = HubColors.Text) }
                }

                if (state.discoveredBridges.isNotEmpty()) {
                    Text("Discovered bridges:", color = HubColors.Muted, fontSize = 12.sp)
                    state.discoveredBridges.forEach { br ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                hostInput = br.host
                                portInput = br.port.toString()
                                vm.updateBridgeConfig(br.host, br.port, pinInput)
                                vm.syncFromMouse()
                            },
                            color = HubColors.Background,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, HubColors.Border),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("${br.hostname} (${br.host}:${br.port})", color = HubColors.Text, fontWeight = FontWeight.Medium)
                                Text(br.deviceName ?: "No G11 dongle attached", color = HubColors.Muted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        HubCard(title = "Device Telemetry & Live Registers") {
            val activeDpi = state.settings.dpiStages.getOrElse(state.settings.activeDpiStage - 1) { 1600 }
            val lightName = G11Tables.LIGHT_MODES.getOrNull(state.settings.lightMode)?.label ?: "Unknown"
            InfoRow("Status", if (state.status.connected) "Online (${state.status.deviceLabel})" else "Offline")
            InfoRow("Detail", state.status.detail.ifBlank { "No transport details" })
            InfoRow("Battery", state.status.batteryPercent?.let { "$it%${if (state.status.charging) " (Charging)" else ""}" } ?: "Waiting telemetry...")
            InfoRow("Active DPI", "Stage ${state.settings.activeDpiStage} ($activeDpi DPI)")
            InfoRow("Polling / LOD", "${state.settings.pollingRateHz} Hz • ${state.settings.lodMm} mm • ${state.settings.debounceMs} ms")
            InfoRow("Lighting", "$lightName (Speed ${state.settings.lightSpeed}, Bright ${state.settings.lightBrightness})")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.syncFromMouse() }, modifier = Modifier.weight(1f)) {
                    Text("Read from Mouse", color = HubColors.Text)
                }
                OutlinedButton(onClick = onOpenInspector, modifier = Modifier.weight(1f)) {
                    Text("HID Packet Log (${state.packetLogs.size})", color = HubColors.Text)
                }
            }
        }
        Spacer(Modifier.height(70.dp))
    }
}

// -----------------------------------------------------------------------------
// 2. Buttons & Fire / Scroll Screen
// -----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonsScreen(state: HubUiState, vm: HubViewModel) {
    val slot = state.selectedButtonSlot
    val currentBid = state.settings.buttons.getOrElse(slot) { 0 }
    val currentAction = G11Tables.BUTTON_ACTIONS[currentBid]
    var categoryFilter by remember { mutableStateOf<ActionCategory?>(null) }
    var actionMenuOpen by remember { mutableStateOf(false) }
    var shortcutDialogOpen by remember { mutableStateOf(false) }
    var macroMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Buttons", color = HubColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("Tap a hotspot on the G11 or pick a slot below. At least one button must remain Left Click.", color = HubColors.Muted, fontSize = 13.sp)

        HubCard(title = "Interactive Mouse Map") {
            InteractiveMouseDiagram(
                selectedSlot = slot,
                buttonIds = state.settings.buttons,
                onSelectSlot = vm::selectButtonSlot,
            )
            // Quick chip strip for all 9 controls
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                G11Tables.PHYSICAL_CONTROLS.forEach { ctrl ->
                    FilterChip(
                        selected = ctrl.slot == slot,
                        onClick = { vm.selectButtonSlot(ctrl.slot) },
                        label = { Text("${ctrl.number}. ${ctrl.label}", fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HubColors.AccentSoft,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }
            }
        }

        val ctrl = G11Tables.PHYSICAL_CONTROLS.firstOrNull { it.slot == slot }
        HubCard(
            title = "${ctrl?.number ?: ""}. ${ctrl?.label ?: "Slot $slot"}",
            subtitle = "Hardware slot $slot • Encoded bytes: ${currentAction?.let { "%02X %02X %02X".format(it.b0, it.b1, it.b2) } ?: "--"}",
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All", fontSize = 11.sp) },
                )
                ActionCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat.label, fontSize = 11.sp) },
                    )
                }
            }

            Box {
                OutlinedButton(onClick = { actionMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(currentAction?.label ?: "Select Action", color = HubColors.Text)
                }
                val filtered = G11Tables.BUTTON_ACTIONS_LIST.filter { categoryFilter == null || it.category == categoryFilter }
                DropdownMenu(
                    expanded = actionMenuOpen,
                    onDismissRequest = { actionMenuOpen = false },
                    modifier = Modifier.background(HubColors.SurfaceRaised).height(340.dp),
                ) {
                    filtered.forEach { act ->
                        DropdownMenuItem(
                            text = { Text("${act.label} (${act.category.label})", color = HubColors.Text) },
                            onClick = {
                                actionMenuOpen = false
                                vm.assignButtonAction(slot, act.id)
                            },
                        )
                    }
                }
            }

            if (currentBid == 16) {
                val (modMask, hidKey) = state.settings.shortcuts[slot] ?: (0x01 to 0x06)
                Button(
                    onClick = { shortcutDialogOpen = true },
                    colors = ButtonDefaults.buttonColors(containerColor = HubColors.AccentSoft),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Edit Shortcut: ${G11Tables.formatShortcut(modMask, hidKey)}")
                }
            }

            if (currentBid == 17) {
                val mSlot = state.settings.buttonMacros[slot] ?: 0
                Box {
                    OutlinedButton(onClick = { macroMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        val mName = state.macros.getOrNull(mSlot)?.name ?: "Macro ${mSlot + 1}"
                        Text("Trigger Macro Slot ${mSlot + 1}: $mName", color = HubColors.Text)
                    }
                    DropdownMenu(
                        expanded = macroMenuOpen,
                        onDismissRequest = { macroMenuOpen = false },
                        modifier = Modifier.background(HubColors.SurfaceRaised),
                    ) {
                        state.macros.forEachIndexed { idx, macro ->
                            DropdownMenuItem(
                                text = { Text("Slot ${idx + 1}: ${macro.name}", color = HubColors.Text) },
                                onClick = {
                                    macroMenuOpen = false
                                    vm.setSlotMacro(slot, idx)
                                },
                            )
                        }
                    }
                }
            }
        }

        HubCard(
            title = "Fire Button (Auto-Click)",
            subtitle = "Hold the Fire button to click repeatedly (uses Linux helper or firmware delay).",
        ) {
            val ms = state.settings.fireDelayMs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Click interval: $ms ms", color = HubColors.Text, fontWeight = FontWeight.Medium)
                Text("~ ${1000 / ms} clicks/sec", color = HubColors.Accent, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = (ms / 10).toFloat(),
                onValueChange = { v ->
                    val snapped = (v.roundToInt().coerceIn(1, 25)) * 10
                    vm.updateSettings { it.copy(fireDelayMs = snapped) }
                },
                valueRange = 1f..25f,
                steps = 23,
                colors = SliderDefaults.colors(thumbColor = HubColors.Text, activeTrackColor = HubColors.Accent),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10 to "MAX 10ms", 20 to "Fast 20ms", 50 to "Med 50ms", 100 to "Slow 100ms").forEach { (v, lbl) ->
                    OutlinedButton(onClick = { vm.updateSettings { it.copy(fireDelayMs = v) } }) {
                        Text(lbl, color = HubColors.Text, fontSize = 12.sp)
                    }
                }
            }
        }

        HubCard(
            title = "Scroll Wheel Speed",
            subtitle = "Multiplies wheel steps when connected via Linux Bridge (1x - 10x).",
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Multiplier", color = HubColors.Muted)
                Text("${state.settings.scrollMultiplier}x", color = HubColors.Accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Slider(
                value = state.settings.scrollMultiplier.toFloat(),
                onValueChange = { v -> vm.updateSettings { it.copy(scrollMultiplier = v.roundToInt().coerceIn(1, 10)) } },
                valueRange = 1f..10f,
                steps = 8,
                colors = SliderDefaults.colors(thumbColor = HubColors.Text, activeTrackColor = HubColors.Accent),
            )
        }

        OutlinedButton(onClick = { vm.restoreDefaultButtons() }, modifier = Modifier.fillMaxWidth()) {
            Text("Reset All 9 Buttons to Factory Map", color = HubColors.Text)
        }
        Spacer(Modifier.height(70.dp))
    }

    if (shortcutDialogOpen) {
        val (curMod, curKey) = state.settings.shortcuts[slot] ?: (0x01 to 0x06)
        ShortcutComposerDialog(
            initialModMask = curMod,
            initialHidKey = curKey,
            onDismiss = { shortcutDialogOpen = false },
            onConfirm = { m, k ->
                vm.setSlotShortcut(slot, m, k)
                shortcutDialogOpen = false
            },
        )
    }
}

// -----------------------------------------------------------------------------
// 3. DPI & Sensitivity Screen
// -----------------------------------------------------------------------------
@Composable
fun DpiScreen(state: HubUiState, vm: HubViewModel) {
    var colorDialogStage by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("DPI & Stages", color = HubColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("Configure up to 8 PAW3311 sensitivity stages (50 - 22,000 DPI) and stage LED colours.", color = HubColors.Muted, fontSize = 13.sp)

        HubCard(title = "Active Stage") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until 4) {
                    StageChip(i + 1, state.settings.dpiStages[i], state.settings.activeDpiStage == i + 1, Modifier.weight(1f)) {
                        vm.setActiveDpiStage(i + 1)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 4 until 8) {
                    StageChip(i + 1, state.settings.dpiStages[i], state.settings.activeDpiStage == i + 1, Modifier.weight(1f)) {
                        vm.setActiveDpiStage(i + 1)
                    }
                }
            }
        }

        HubCard(title = "8-Stage Editor") {
            for (i in 0 until 8) {
                val dpi = state.settings.dpiStages[i]
                val enabled = state.settings.dpiEnabled[i]
                val col = state.settings.dpiColors[i]
                Surface(
                    color = HubColors.Background,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (state.settings.activeDpiStage == i + 1) HubColors.Accent else HubColors.Border),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Checkbox(checked = enabled, onCheckedChange = { vm.toggleDpiStage(i, it) })
                            Text("Stage ${i + 1}", color = HubColors.Text, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("$dpi DPI", color = HubColors.Accent, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(col.r, col.g, col.b))
                                    .border(1.dp, HubColors.BorderStrong, CircleShape)
                                    .clickable { colorDialogStage = i },
                            )
                        }
                        Slider(
                            value = dpi.toFloat(),
                            onValueChange = { vm.setDpiValue(i, it.roundToInt()) },
                            valueRange = 50f..22000f,
                            enabled = enabled,
                            colors = SliderDefaults.colors(thumbColor = HubColors.Text, activeTrackColor = HubColors.Accent),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val step = if (dpi <= 10000) 50 else 100
                            OutlinedButton(onClick = { vm.setDpiValue(i, dpi - step) }, enabled = enabled) { Text("- $step", color = HubColors.Text, fontSize = 12.sp) }
                            OutlinedButton(onClick = { vm.setDpiValue(i, dpi + step) }, enabled = enabled) { Text("+ $step", color = HubColors.Text, fontSize = 12.sp) }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { vm.setActiveDpiStage(i + 1) }) { Text("Activate", color = HubColors.Accent, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(70.dp))
    }

    colorDialogStage?.let { idx ->
        ColorPickerDialog(
            title = "Stage ${idx + 1} LED Color",
            initial = state.settings.dpiColors[idx],
            onDismiss = { colorDialogStage = null },
            onConfirm = { rgb ->
                vm.setDpiColor(idx, rgb)
                colorDialogStage = null
            },
        )
    }
}

@Composable
private fun StageChip(stage: Int, dpi: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = if (selected) HubColors.AccentSoft else HubColors.Background,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) HubColors.Accent else HubColors.BorderStrong),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("S$stage", color = if (selected) Color.White else HubColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Text(dpi.toString(), color = HubColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// -----------------------------------------------------------------------------
// 4. Performance & Sensor Screen
// -----------------------------------------------------------------------------
@Composable
fun PerformanceScreen(state: HubUiState, vm: HubViewModel) {
    val cfg = state.settings
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Performance", color = HubColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("Tracking responsiveness, Lift-Off Distance, and switch debounce.", color = HubColors.Muted, fontSize = 13.sp)

        HubCard(title = "Report Rate (Polling)", subtitle = "Higher = smoother tracking, slightly more battery usage.") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(125 to "Saver", 250 to "Office", 500 to "Gaming", 1000 to "Esports").forEach { (hz, tag) ->
                    val sel = cfg.pollingRateHz == hz
                    Surface(
                        modifier = Modifier.weight(1f).clickable { vm.updateSettings { it.copy(pollingRateHz = hz) } },
                        color = if (sel) HubColors.AccentSoft else HubColors.Background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (sel) HubColors.Accent else HubColors.BorderStrong),
                    ) {
                        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$hz Hz", color = HubColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(tag, color = if (sel) Color.White else HubColors.Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        HubCard(title = "Lift-Off Distance (LOD)", subtitle = "Height above the pad before tracking stops.") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2).forEach { mm ->
                    val sel = cfg.lodMm == mm
                    Surface(
                        modifier = Modifier.weight(1f).clickable { vm.updateSettings { it.copy(lodMm = mm) } },
                        color = if (sel) HubColors.AccentSoft else HubColors.Background,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (sel) HubColors.Accent else HubColors.BorderStrong),
                    ) {
                        Text(
                            "$mm mm",
                            color = HubColors.Text,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
        }

        HubCard(title = "Click Response Time (Debounce)", subtitle = "Lower = faster clicks; raise if worn switches double-click.") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Debounce", color = HubColors.Muted)
                Text("${cfg.debounceMs} ms", color = HubColors.Accent, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = (cfg.debounceMs / 2).toFloat(),
                onValueChange = { v -> vm.updateSettings { it.copy(debounceMs = (v.roundToInt().coerceIn(2, 25)) * 2) } },
                valueRange = 2f..25f,
                steps = 22,
                colors = SliderDefaults.colors(thumbColor = HubColors.Text, activeTrackColor = HubColors.Accent),
            )
        }

        HubCard(title = "PAW3311 Sensor Options") {
            ToggleRow("Motion Sync", "Aligns sensor frames to USB polling intervals", cfg.motionSync) { v ->
                vm.updateSettings { it.copy(motionSync = v) }
            }
            ToggleRow("Angle Snap", "Straightens near-horizontal/vertical strokes", cfg.angleSnap) { v ->
                vm.updateSettings { it.copy(angleSnap = v) }
            }
            ToggleRow("Ripple Control", "Smooths sensor jitter at high DPI", cfg.rippleControl) { v ->
                vm.updateSettings { it.copy(rippleControl = v) }
            }
            ToggleRow("Switch Lighting Hotkey (Keys 2 + 4)", "Cycle RGB modes directly on the mouse", cfg.moveWake) { v ->
                vm.updateSettings { it.copy(moveWake = v) }
            }
        }
        Spacer(Modifier.height(70.dp))
    }
}

// -----------------------------------------------------------------------------
// 5. Lighting & Power Screen
// -----------------------------------------------------------------------------
@Composable
fun LightingScreen(state: HubUiState, vm: HubViewModel) {
    val cfg = state.settings
    val modeInfo = G11Tables.LIGHT_MODES.getOrElse(cfg.lightMode) { G11Tables.LIGHT_MODES[7] }
    var modeMenuOpen by remember { mutableStateOf(false) }
    var colorDialogOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Lighting & Power", color = HubColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("All 12 hardware RGB lighting modes plus idle dim and deep-sleep timers.", color = HubColors.Muted, fontSize = 13.sp)

        HubCard(title = "RGB Effect (${modeInfo.id}. ${modeInfo.label})") {
            LiveRgbPreviewBar(cfg.lightMode, cfg.lightColor, cfg.lightSpeed, cfg.lightBrightness)
            Box {
                OutlinedButton(onClick = { modeMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("${modeInfo.id}. ${modeInfo.label}", color = HubColors.Text)
                }
                DropdownMenu(
                    expanded = modeMenuOpen,
                    onDismissRequest = { modeMenuOpen = false },
                    modifier = Modifier.background(HubColors.SurfaceRaised).height(340.dp),
                ) {
                    G11Tables.LIGHT_MODES.forEach { m ->
                        DropdownMenuItem(
                            text = { Text("${m.id}. ${m.label}", color = HubColors.Text) },
                            onClick = {
                                modeMenuOpen = false
                                vm.updateSettings { it.copy(lightMode = m.id) }
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Effect Color", color = if (modeInfo.supportsColor) HubColors.Text else HubColors.Muted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RgbColor(0, 210, 255), RgbColor(255, 60, 60), RgbColor(40, 230, 120), RgbColor(94, 106, 210)).forEach { sw ->
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(sw.r, sw.g, sw.b))
                                .border(1.dp, HubColors.BorderStrong, CircleShape)
                                .clickable(enabled = modeInfo.supportsColor) { vm.updateSettings { it.copy(lightColor = sw) } },
                        )
                    }
                    OutlinedButton(onClick = { colorDialogOpen = true }, enabled = modeInfo.supportsColor) {
                        Text("Custom", color = HubColors.Text, fontSize = 12.sp)
                    }
                }
            }

            Text("Brightness (Static modes): ${cfg.lightBrightness}/8", color = if (modeInfo.supportsBrightness) HubColors.Text else HubColors.Muted)
            Slider(
                value = cfg.lightBrightness.toFloat(),
                onValueChange = { v -> vm.updateSettings { it.copy(lightBrightness = v.roundToInt().coerceIn(1, 8)) } },
                valueRange = 1f..8f,
                steps = 6,
                enabled = modeInfo.supportsBrightness,
            )

            Text("Animation Speed: ${cfg.lightSpeed}/8", color = if (modeInfo.supportsSpeed) HubColors.Text else HubColors.Muted)
            Slider(
                value = cfg.lightSpeed.toFloat(),
                onValueChange = { v -> vm.updateSettings { it.copy(lightSpeed = v.roundToInt().coerceIn(4, 8)) } },
                valueRange = 4f..8f,
                steps = 3,
                enabled = modeInfo.supportsSpeed,
            )
        }

        HubCard(title = "Wireless Power Saving") {
            val dimMinutes = cfg.sleepTimeHalfMin * 0.5
            Text("Dim lights after idle: ${"%.1f".format(dimMinutes)} min", color = HubColors.Text)
            Slider(
                value = cfg.sleepTimeHalfMin.toFloat(),
                onValueChange = { v -> vm.updateSettings { it.copy(sleepTimeHalfMin = v.roundToInt().coerceIn(1, 60)) } },
                valueRange = 1f..60f,
            )

            Text("Deep sleep after idle: ${cfg.sleepTimerMin} min", color = HubColors.Text)
            Slider(
                value = cfg.sleepTimerMin.toFloat(),
                onValueChange = { v -> vm.updateSettings { it.copy(sleepTimerMin = v.roundToInt().coerceIn(1, 60)) } },
                valueRange = 1f..60f,
            )
        }
        Spacer(Modifier.height(70.dp))
    }

    if (colorDialogOpen) {
        ColorPickerDialog(
            title = "Effect RGB Color",
            initial = cfg.lightColor,
            onDismiss = { colorDialogOpen = false },
            onConfirm = { rgb ->
                vm.updateSettings { it.copy(lightColor = rgb) }
                colorDialogOpen = false
            },
        )
    }
}

// -----------------------------------------------------------------------------
// 6. Macros, Profiles & Factory Reset Screen
// -----------------------------------------------------------------------------
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MacrosProfilesScreen(state: HubUiState, vm: HubViewModel) {
    val slot = state.selectedMacroSlot
    val macro = state.macros.getOrNull(slot) ?: return
    val clipboard = LocalClipboardManager.current

    var selectedKeyCode by remember { mutableIntStateOf(0x04) }
    var stepDelayText by remember { mutableStateOf("25") }
    var keyMenuOpen by remember { mutableStateOf(false) }
    var newProfileDialog by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var resetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Macros & Profiles", color = HubColors.Text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Text("Build onboard hardware macros (Report 0x09) and manage profiles.", color = HubColors.Muted, fontSize = 13.sp)

        HubCard(title = "Profiles") {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.profiles.forEach { p ->
                    FilterChip(
                        selected = p == state.activeProfile,
                        onClick = { vm.selectProfile(p) },
                        label = { Text(p) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = HubColors.AccentSoft, selectedLabelColor = Color.White),
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(onClick = { newProfileDialog = true }) { Text("+ New", color = HubColors.Text, maxLines = 1) }
                OutlinedButton(onClick = { vm.deleteActiveProfile() }) { Text("Delete", color = HubColors.Danger, maxLines = 1) }
                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(vm.exportProfileJson())) }) {
                    Text("Copy JSON", color = HubColors.Text, maxLines = 1)
                }
                OutlinedButton(onClick = { importDialog = true }) { Text("Import JSON", color = HubColors.Text, maxLines = 1) }
            }
        }

        HubCard(
            title = "Onboard Macro Slot ${slot + 1} (${macro.steps.size}/49 steps)",
            subtitle = "Encoded to 3 x 64-byte feature reports (Report 0x09)",
        ) {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (i in 0 until 8) {
                    FilterChip(
                        selected = i == slot,
                        onClick = { vm.selectMacroSlot(i) },
                        label = { Text("M${i + 1}") },
                    )
                }
            }

            OutlinedTextField(
                value = macro.name,
                onValueChange = { n -> vm.updateCurrentMacro { it.copy(name = n) } },
                label = { Text("Macro Name") },
                singleLine = true,
                colors = textFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(1 to "N Times", 2 to "Hold", 3 to "Toggle").forEach { (m, lbl) ->
                    FilterChip(
                        selected = macro.repeatMode == m,
                        onClick = { vm.updateCurrentMacro { it.copy(repeatMode = m) } },
                        label = { Text(lbl, fontSize = 12.sp) },
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("x${macro.repeatCount}", color = HubColors.Accent, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { vm.updateCurrentMacro { it.copy(repeatCount = (it.repeatCount % 10) + 1) } }) {
                    Text("+1", color = HubColors.Text)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(onClick = { keyMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Key: ${G11Tables.HID_KEYNAMES[selectedKeyCode] ?: "A"}", color = HubColors.Text)
                    }
                    DropdownMenu(
                        expanded = keyMenuOpen,
                        onDismissRequest = { keyMenuOpen = false },
                        modifier = Modifier.background(HubColors.SurfaceRaised).height(300.dp),
                    ) {
                        G11Tables.HID_KEYCODES.forEach { (name, code) ->
                            DropdownMenuItem(
                                text = { Text(name, color = HubColors.Text) },
                                onClick = { selectedKeyCode = code; keyMenuOpen = false },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = stepDelayText,
                    onValueChange = { stepDelayText = it.filter { c -> c.isDigit() } },
                    label = { Text("ms") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = textFieldColors(),
                    modifier = Modifier.width(85.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val delayMs = (stepDelayText.toIntOrNull() ?: 25).coerceIn(1, 6000)
                Button(
                    onClick = { vm.addMacroTap(selectedKeyCode, delayMs) },
                    colors = ButtonDefaults.buttonColors(containerColor = HubColors.Accent),
                    modifier = Modifier.weight(1f),
                ) { Text("+ Key Tap") }
                OutlinedButton(onClick = { vm.addMacroSingleStep(selectedKeyCode, true, delayMs) }) { Text("+ Down", color = HubColors.Text) }
                OutlinedButton(onClick = { vm.addMacroSingleStep(selectedKeyCode, false, delayMs) }) { Text("+ Up", color = HubColors.Text) }
            }

            macro.steps.forEachIndexed { idx, step ->
                Surface(color = HubColors.Background, shape = RoundedCornerShape(6.dp), border = BorderStroke(1.dp, HubColors.Border)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${idx + 1}. ${if (step.pressed) "DOWN" else "UP  "}  ${G11Tables.HID_KEYNAMES[step.keycode] ?: step.keycode}  (${step.delayMs} ms)",
                            color = HubColors.Text,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.removeMacroStep(idx) }) { Text("Remove", color = HubColors.Danger, fontSize = 12.sp) }
                    }
                }
            }

            val previewHex = G11Encoding.toHex(G11Packets.buildMacroPackets(slot, macro).first().copyOfRange(0, 16))
            Text("Header preview: $previewHex ...", color = HubColors.Muted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { vm.uploadCurrentMacro() },
                    colors = ButtonDefaults.buttonColors(containerColor = HubColors.Accent),
                    modifier = Modifier.weight(1f),
                ) { Text("Upload Slot ${slot + 1} to Mouse") }
                OutlinedButton(onClick = { vm.updateCurrentMacro { it.copy(steps = emptyList()) } }) {
                    Text("Clear", color = HubColors.Muted)
                }
            }
        }

        Button(
            onClick = { resetConfirm = true },
            colors = ButtonDefaults.buttonColors(containerColor = HubColors.DangerSoft),
            border = BorderStroke(1.dp, HubColors.Danger),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Factory Reset Mouse", color = HubColors.Danger, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(70.dp))
    }

    if (newProfileDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newProfileDialog = false },
            containerColor = HubColors.Surface,
            title = { Text("New Profile", color = HubColors.Text) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true, colors = textFieldColors())
            },
            confirmButton = {
                Button(onClick = { vm.createProfile(name); newProfileDialog = false }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { newProfileDialog = false }) { Text("Cancel", color = HubColors.Muted) } },
        )
    }

    if (importDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { importDialog = false },
            containerColor = HubColors.Surface,
            title = { Text("Import Profile JSON", color = HubColors.Text) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Paste schema_version 2 JSON") },
                    maxLines = 8,
                    colors = textFieldColors(),
                )
            },
            confirmButton = {
                Button(onClick = { vm.importProfileJson(text); importDialog = false }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { importDialog = false }) { Text("Cancel", color = HubColors.Muted) } },
        )
    }

    if (resetConfirm) {
        AlertDialog(
            onDismissRequest = { resetConfirm = false },
            containerColor = HubColors.Surface,
            title = { Text("Factory Reset FuryCube G11?", color = HubColors.Text) },
            text = { Text("This restores all 9 buttons, DPI stages, sensor options, and lighting to factory defaults.", color = HubColors.Muted) },
            confirmButton = {
                Button(
                    onClick = { resetConfirm = false; vm.factoryReset() },
                    colors = ButtonDefaults.buttonColors(containerColor = HubColors.Danger),
                ) { Text("Reset Mouse") }
            },
            dismissButton = { TextButton(onClick = { resetConfirm = false }) { Text("Cancel", color = HubColors.Muted) } },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = HubColors.Muted, fontSize = 12.sp)
        Text(value, color = HubColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ToggleRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = HubColors.Text, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            Text(desc, color = HubColors.Muted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = HubColors.Accent),
        )
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = HubColors.Text,
    unfocusedTextColor = HubColors.Text,
    focusedBorderColor = HubColors.Accent,
    unfocusedBorderColor = HubColors.BorderStrong,
    focusedLabelColor = HubColors.Accent,
    unfocusedLabelColor = HubColors.Muted,
)

