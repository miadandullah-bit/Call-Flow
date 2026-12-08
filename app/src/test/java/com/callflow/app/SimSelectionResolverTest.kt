package com.callflow.app

import com.callflow.app.telephony.SimInfo
import com.callflow.app.telephony.SimSelection
import com.callflow.app.telephony.SimSelectionResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimSelectionResolverTest {
    private val sim1 = SimInfo(1, 0, "A", "h1")
    private val sim2 = SimInfo(2, 1, "B", "h2")

    @Test fun noSim() = assertTrue(SimSelectionResolver.decide(emptyList()) is SimSelection.None)
    @Test fun singleSimAuto() = assertEquals(SimSelection.Auto(sim1), SimSelectionResolver.decide(listOf(sim1)))
    @Test fun defaultSim1() = assertEquals(SimSelection.Auto(sim1), SimSelectionResolver.decide(listOf(sim1, sim2), defaultSlot = 0))
    @Test fun defaultSim2() = assertEquals(SimSelection.Auto(sim2), SimSelectionResolver.decide(listOf(sim1, sim2), defaultSlot = 1))
    @Test fun askEveryTimeNeedsChoice() =
        assertTrue(SimSelectionResolver.decide(listOf(sim1, sim2), defaultSlot = null) is SimSelection.NeedsUserChoice)
    @Test fun requestedSlotWins() =
        assertEquals(SimSelection.Auto(sim2), SimSelectionResolver.decide(listOf(sim1, sim2), requestedSlot = 1, defaultSlot = 0))
}
