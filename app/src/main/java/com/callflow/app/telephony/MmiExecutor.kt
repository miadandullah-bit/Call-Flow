package com.callflow.app.telephony

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telecom.TelecomManager

sealed interface MmiResult {
    /** Intent launched. This is NOT network confirmation. */
    data object Submitted : MmiResult
    data class Failed(val message: String) : MmiResult
}

/**
 * Executes an MMI code through the system telephony stack.
 *
 * Android does not guarantee invisible background MMI execution for
 * third-party apps, and gives no reliable result callback for ##002#.
 * Primary path: ACTION_CALL with the selected SIM's PhoneAccountHandle.
 * Fallback: ACTION_DIAL handoff (code pre-filled, user taps Call) —
 * still no manual typing, and never a silent switch to another SIM.
 */
class MmiExecutor(private val simProvider: SimProvider) {

    fun execute(context: Context, code: String, sim: SimInfo): MmiResult {
        val handle = simProvider.phoneAccountHandleFor(sim.subscriptionId)
        val uri = Uri.parse("tel:" + Uri.encode(code))
        val callIntent = Intent(Intent.ACTION_CALL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (handle != null) putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
        }
        return try {
            context.startActivity(callIntent)
            MmiResult.Submitted
        } catch (e: SecurityException) {
            dialerHandoff(context, uri, handle, "Calling permission denied — code opened in the dialer instead.")
        } catch (e: ActivityNotFoundException) {
            MmiResult.Failed("Dialer unavailable")
        }
    }

    private fun dialerHandoff(
        context: Context, uri: Uri, handle: android.telecom.PhoneAccountHandle?, @Suppress("UNUSED_PARAMETER") note: String,
    ): MmiResult = try {
        val intent = Intent(Intent.ACTION_DIAL, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (handle != null) putExtra(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, handle)
        }
        context.startActivity(intent)
        MmiResult.Submitted
    } catch (e: ActivityNotFoundException) {
        MmiResult.Failed("Dialer unavailable")
    } catch (e: SecurityException) {
        MmiResult.Failed("Permission denied")
    }
}
