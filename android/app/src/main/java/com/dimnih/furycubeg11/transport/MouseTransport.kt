package com.dimnih.furycubeg11.transport

import com.dimnih.furycubeg11.protocol.G11Settings
import com.dimnih.furycubeg11.protocol.MacroDef
import com.dimnih.furycubeg11.protocol.TelemetryEvent

enum class TransportKind(val label: String, val subtitle: String) {
    LAN_BRIDGE("Linux LAN / Emulator Bridge", "Control the G11 plugged into your Linux PC over Wi-Fi or Emulator (10.0.2.2)"),
    USB_OTG("USB-OTG Direct HID", "Plug the 2.4 GHz dongle or cable directly into this phone via USB-OTG"),
    SIMULATOR("Hardware Register Simulator", "Full offline G11 packet & register emulator for testing without hardware"),
}

data class ConnectionStatus(
    val connected: Boolean = false,
    val kind: TransportKind = TransportKind.LAN_BRIDGE,
    val deviceLabel: String = "Not connected",
    val detail: String = "",
    val batteryPercent: Int? = null,
    val charging: Boolean = false,
)

data class PacketLogEntry(
    val timestampMs: Long,
    val direction: String, // "TX" or "RX"
    val reportId: String,
    val hex: String,
    val note: String,
)

interface MouseTransport {
    val kind: TransportKind
    suspend fun detect(): ConnectionStatus
    suspend fun readSettings(base: G11Settings): G11Settings
    suspend fun writeSettings(cfg: G11Settings, includeButtons: Boolean = true)
    suspend fun factoryReset(): G11Settings
    suspend fun uploadMacro(slot: Int, macro: MacroDef)
    suspend fun pollTelemetry(): List<TelemetryEvent>
}

