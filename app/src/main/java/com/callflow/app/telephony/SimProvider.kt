package com.callflow.app.telephony

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import java.security.MessageDigest

/** Reads live subscription state. All access is permission-guarded. */
class SimProvider(context: Context) {
    private val appContext = context.applicationContext
    private val subscriptionManager =
        appContext.getSystemService(SubscriptionManager::class.java)
    private val telecomManager = appContext.getSystemService(TelecomManager::class.java)

    fun hasPhoneStatePermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED

    fun activeSims(): List<SimInfo> {
        if (!hasPhoneStatePermission()) return emptyList()
        return runCatching {
            subscriptionManager.activeSubscriptionInfoList.orEmpty().map { info ->
                SimInfo(
                    subscriptionId = info.subscriptionId,
                    slotIndex = info.simSlotIndex,
                    carrierName = info.carrierName?.toString(),
                    iccIdHash = info.iccId?.let { hash(it) },
                )
            }.sortedBy { it.slotIndex }
        }.getOrDefault(emptyList())
    }

    /**
     * Slot of the system default outgoing voice SIM, or null for
     * "Ask every time" / unknown. Mapped via the subscription id
     * encoded in the default PhoneAccountHandle id ("tel" accounts
     * carry the subscription id on most stock builds).
     */
    fun defaultOutgoingSlot(sims: List<SimInfo>): Int? {
        if (!hasPhoneStatePermission()) return null
        val handle: PhoneAccountHandle = runCatching {
            telecomManager.getDefaultOutgoingPhoneAccount(PhoneAccount.SCHEME_TEL)
        }.getOrNull() ?: return null
        val subId = handle.id.toIntOrNull() ?: return null
        return sims.firstOrNull { it.subscriptionId == subId }?.slotIndex
    }

    fun phoneAccountHandleFor(subscriptionId: Int): PhoneAccountHandle? {
        if (Build.VERSION.SDK_INT < 33) return null
        if (!hasPhoneStatePermission()) return null
        return runCatching {
            telecomManager.callCapablePhoneAccounts.firstOrNull { it.id.toIntOrNull() == subscriptionId }
        }.getOrNull()
    }

    private fun hash(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
            .joinToString("") { "%02x".format(it) }.take(16)
}
