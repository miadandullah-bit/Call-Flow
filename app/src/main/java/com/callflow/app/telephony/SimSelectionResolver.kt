package com.callflow.app.telephony

sealed interface SimSelection {
    data class Auto(val sim: SimInfo) : SimSelection
    data class NeedsUserChoice(val options: List<SimInfo>) : SimSelection
    data class None(val reason: String) : SimSelection
}

/**
 * Pure decision logic (unit-tested):
 * - no SIM            -> None
 * - single SIM        -> Auto
 * - requested slot    -> Auto if present, else NeedsUserChoice
 * - default SIM known -> Auto (CASE A: SIM 1 default, CASE B: SIM 2 default)
 * - Ask Every Time / default unknown -> NeedsUserChoice (CASE C / D). Never guess.
 */
object SimSelectionResolver {
    fun decide(
        active: List<SimInfo>,
        requestedSlot: Int? = null,
        defaultSlot: Int? = null,
    ): SimSelection {
        if (active.isEmpty()) return SimSelection.None("No SIM available")
        if (active.size == 1) return SimSelection.Auto(active.first())
        if (requestedSlot != null) {
            return active.firstOrNull { it.slotIndex == requestedSlot }
                ?.let { SimSelection.Auto(it) }
                ?: SimSelection.NeedsUserChoice(active)
        }
        if (defaultSlot != null) {
            active.firstOrNull { it.slotIndex == defaultSlot }
                ?.let { return SimSelection.Auto(it) }
        }
        return SimSelection.NeedsUserChoice(active)
    }
}
