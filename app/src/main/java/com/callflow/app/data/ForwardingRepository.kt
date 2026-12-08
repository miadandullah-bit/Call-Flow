package com.callflow.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.callflow.app.telephony.SimInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "callflow_records")

@Serializable
data class HistoryEntry(
    val slotIndex: Int,
    val carrierName: String? = null,
    val operation: String,
    val mmiCode: String,
    val result: String,
    val timestampEpochMillis: Long,
)

/** Persists per-SIM records, history, saved numbers and settings in DataStore. */
class ForwardingRepository(private val context: Context) {
    private val key = stringPreferencesKey("records_json")
    private val historyKey = stringPreferencesKey("history_json")
    private val savedNumbersKey = stringPreferencesKey("saved_numbers_json")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val darkModeKey = stringPreferencesKey("dark_mode")
    private val json = Json { ignoreUnknownKeys = true }

    val records: Flow<List<SimForwardingRecord>> = context.dataStore.data.map { prefs ->
        prefs[key]?.let { runCatching { json.decodeFromString<List<SimForwardingRecord>>(it) }.getOrNull() }
            .orEmpty()
    }

    val history: Flow<List<HistoryEntry>> = context.dataStore.data.map { prefs ->
        prefs[historyKey]?.let { runCatching { json.decodeFromString<List<HistoryEntry>>(it) }.getOrNull() }
            .orEmpty()
    }

    val savedNumbers: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[savedNumbersKey]?.let { runCatching { json.decodeFromString<List<String>>(it) }.getOrNull() }
            .orEmpty()
    }

    val dynamicColor: Flow<Boolean> = context.dataStore.data.map { it[dynamicColorKey] ?: true }
    val darkMode: Flow<String> = context.dataStore.data.map { it[darkModeKey] ?: "SYSTEM" }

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
        appendHistory(
            HistoryEntry(
                slotIndex = sim.slotIndex, carrierName = sim.carrierName,
                operation = operation, mmiCode = mmiCode,
                result = verification.name, timestampEpochMillis = System.currentTimeMillis(),
            )
        )
    }

    private suspend fun appendHistory(entry: HistoryEntry) {
        val updated = (listOf(entry) + history.first()).take(30)
        context.dataStore.edit { it[historyKey] = json.encodeToString(updated) }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { it.remove(historyKey) }
    }

    suspend fun addSavedNumber(number: String) {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return
        val updated = (listOf(cleaned) + savedNumbers.first().filter { it != cleaned }).take(8)
        context.dataStore.edit { it[savedNumbersKey] = json.encodeToString(updated) }
    }

    suspend fun removeSavedNumber(number: String) {
        val updated = savedNumbers.first().filter { it != number }
        context.dataStore.edit { it[savedNumbersKey] = json.encodeToString(updated) }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setDarkMode(mode: String) {
        context.dataStore.edit { it[darkModeKey] = mode }
    }

    private suspend fun save(list: List<SimForwardingRecord>) {
        context.dataStore.edit { it[key] = json.encodeToString(list) }
    }
}
