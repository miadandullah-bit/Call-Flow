package com.callflow.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.callflow.app.telephony.SimInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "callflow_records")

/** Persists per-SIM records as JSON in DataStore, keyed by subscriptionId. */
class ForwardingRepository(private val context: Context) {
    private val key = stringPreferencesKey("records_json")
    private val json = Json { ignoreUnknownKeys = true }

    val records: Flow<List<SimForwardingRecord>> = context.dataStore.data.map { prefs ->
        prefs[key]?.let { runCatching { json.decodeFromString<List<SimForwardingRecord>>(it) }.getOrNull() }
            .orEmpty()
    }

    /**
     * Reconcile stored records with the SIMs actually present.
     * A slot whose iccIdHash changed = SIM replaced -> fresh record.
     */
    suspend fun syncWithSims(sims: List<SimInfo>): List<SimForwardingRecord> {
        val current = records.first()
        val reconciled = sims.map { sim ->
            val existing = current.firstOrNull { it.subscriptionId == sim.subscriptionId }
            when {
                existing != null && existing.iccIdHash == sim.iccIdHash ->
                    existing.copy(carrierName = sim.carrierName)
                else -> SimForwardingRecord(
                    subscriptionId = sim.subscriptionId,
                    slotIndex = sim.slotIndex,
                    carrierName = sim.carrierName,
                    iccIdHash = sim.iccIdHash,
                )
            }
        }
        save(reconciled)
        return reconciled
    }

    suspend fun recordOperation(
        sim: SimInfo,
        operation: String,
        mmiCode: String,
        destinationNumber: String?,
        status: ForwardingStatus,
        verification: VerificationStatus,
    ) {
        val current = records.first().toMutableList()
        val idx = current.indexOfFirst { it.subscriptionId == sim.subscriptionId }
        val updated = (if (idx >= 0) current[idx] else SimForwardingRecord(
            subscriptionId = sim.subscriptionId, slotIndex = sim.slotIndex,
            carrierName = sim.carrierName, iccIdHash = sim.iccIdHash,
        )).copy(
            destinationNumber = destinationNumber ?: (if (idx >= 0) current[idx].destinationNumber else null),
            lastOperation = operation,
            lastMmiCode = mmiCode,
            lastOperationTimestamp = System.currentTimeMillis(),
            lastKnownStatus = status,
            verificationStatus = verification,
        )
        if (idx >= 0) current[idx] = updated else current.add(updated)
        save(current.sortedBy { it.slotIndex })
    }

    private suspend fun save(list: List<SimForwardingRecord>) {
        context.dataStore.edit { it[key] = json.encodeToString(list) }
    }
}
