package com.callflow.app.telephony

/** Minimal, UI-safe snapshot of one active subscription. */
data class SimInfo(
    val subscriptionId: Int,
    val slotIndex: Int,
    val carrierName: String?,
    val iccIdHash: String?,
) {
    val label: String get() = "SIM ${slotIndex + 1}"
}
