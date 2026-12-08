package com.callflow.app.data

import kotlinx.serialization.Serializable

enum class ForwardingStatus { ACTIVE, INACTIVE, UNKNOWN }
enum class VerificationStatus { VERIFIED, SUBMITTED, UNKNOWN, PENDING_VERIFICATION, FAILED }

/**
 * Per-SIM record, keyed by the dynamic subscriptionId.
 * [iccIdHash] detects SIM replacement: a new SIM in the same slot
 * must start with a fresh record, never the old SIM's history.
 */
@Serializable
data class SimForwardingRecord(
    val subscriptionId: Int,
    val slotIndex: Int,
    val carrierName: String? = null,
    val iccIdHash: String? = null,
    val destinationNumber: String? = null,
    val lastOperation: String? = null,
    val lastMmiCode: String? = null,
    val lastOperationTimestamp: Long? = null,
    val lastKnownStatus: ForwardingStatus = ForwardingStatus.UNKNOWN,
    val verificationStatus: VerificationStatus = VerificationStatus.UNKNOWN,
)
