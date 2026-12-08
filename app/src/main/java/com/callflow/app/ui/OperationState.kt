package com.callflow.app.ui

enum class OperationState {
    IDLE, AWAITING_SIM_SELECTION, AWAITING_CONFIRMATION, PROCESSING, SUBMITTED, VERIFIED, UNKNOWN, FAILED
}

enum class PendingAction { ENABLE, DISABLE_ALL }
