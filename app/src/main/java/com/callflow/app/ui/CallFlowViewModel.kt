package com.callflow.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.callflow.app.data.ForwardingRepository
import com.callflow.app.data.ForwardingStatus
import com.callflow.app.data.SimForwardingRecord
import com.callflow.app.data.VerificationStatus
import com.callflow.app.telephony.MmiCodes
import com.callflow.app.telephony.MmiExecutor
import com.callflow.app.telephony.MmiResult
import com.callflow.app.telephony.SimInfo
import com.callflow.app.telephony.SimProvider
import com.callflow.app.telephony.SimSelection
import com.callflow.app.telephony.SimSelectionResolver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CallFlowViewModel(app: Application) : AndroidViewModel(app) {
    private val simProvider = SimProvider(app)
    private val executor = MmiExecutor(simProvider)
    private val repository = ForwardingRepository(app)

    private val _records = MutableStateFlow<List<SimForwardingRecord>>(emptyList())
    val records: StateFlow<List<SimForwardingRecord>> = _records.asStateFlow()

    private val _sims = MutableStateFlow<List<SimInfo>>(emptyList())
    val sims: StateFlow<List<SimInfo>> = _sims.asStateFlow()

    // All UI-facing state is Compose snapshot state, so every change
    // recomposes immediately — no manual tick/invalidation needed.
    var state by mutableStateOf(OperationState.IDLE)
        private set
    var pendingAction by mutableStateOf(PendingAction.DISABLE_ALL)
        private set
    var selectedSim by mutableStateOf<SimInfo?>(null)
        private set
    var simChoices by mutableStateOf<List<SimInfo>>(emptyList())
        private set
    var destinationNumber by mutableStateOf("")
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    private fun transition(to: OperationState) { state = to }

    fun refreshSims() {
        viewModelScope.launch {
            val active = simProvider.activeSims()
            _sims.value = active
            _records.value = repository.syncWithSims(active)
        }
    }

    fun onDestinationChanged(value: String) { destinationNumber = value }

    fun onEnableClicked(requestedSlot: Int? = null) = begin(PendingAction.ENABLE, requestedSlot)

    fun onDisableClicked(requestedSlot: Int? = null) = begin(PendingAction.DISABLE_ALL, requestedSlot)

    private fun begin(action: PendingAction, requestedSlot: Int?) {
        if (state == OperationState.PROCESSING) return
        if (action == PendingAction.ENABLE && destinationNumber.isBlank()) {
            errorMessage = "Enter the number to forward calls to first."
            transition(OperationState.FAILED); return
        }
        pendingAction = action
        val active = _sims.value
        when (val r = SimSelectionResolver.decide(active, requestedSlot, simProvider.defaultOutgoingSlot(active))) {
            is SimSelection.None -> { errorMessage = r.reason; transition(OperationState.FAILED) }
            is SimSelection.Auto -> { selectedSim = r.sim; transition(OperationState.AWAITING_CONFIRMATION) }
            is SimSelection.NeedsUserChoice -> { simChoices = r.options; transition(OperationState.AWAITING_SIM_SELECTION) }
        }
    }

    fun onSimChosen(sim: SimInfo) { selectedSim = sim; transition(OperationState.AWAITING_CONFIRMATION) }

    fun onCancel() { selectedSim = null; errorMessage = null; transition(OperationState.IDLE) }

    fun onConfirm() {
        val sim = selectedSim ?: return
        if (state == OperationState.PROCESSING) return
        // SIM may have been removed/replaced while the dialog was open.
        if (simProvider.activeSims().none { it.subscriptionId == sim.subscriptionId && it.iccIdHash == sim.iccIdHash }) {
            errorMessage = "SIM changed during execution"; transition(OperationState.FAILED); return
        }
        transition(OperationState.PROCESSING)
        val code = when (pendingAction) {
            PendingAction.ENABLE -> try { MmiCodes.enableUnconditional(destinationNumber) }
                catch (e: IllegalArgumentException) {
                    errorMessage = e.message; transition(OperationState.FAILED); return
                }
            PendingAction.DISABLE_ALL -> MmiCodes.DISABLE_ALL_FORWARDING
        }
        when (val result = executor.execute(getApplication(), code, sim)) {
            is MmiResult.Submitted -> {
                viewModelScope.launch {
                    repository.recordOperation(
                        sim = sim,
                        operation = if (pendingAction == PendingAction.ENABLE) "Enable Forwarding" else "Disable All Forwarding",
                        mmiCode = code,
                        destinationNumber = if (pendingAction == PendingAction.ENABLE) destinationNumber else null,
                        // Submitted is NOT verified: status stays UNKNOWN.
                        status = ForwardingStatus.UNKNOWN,
                        verification = VerificationStatus.PENDING_VERIFICATION,
                    )
                    _records.value = repository.records.first()
                }
                transition(OperationState.UNKNOWN)
            }
            is MmiResult.Failed -> { errorMessage = result.message; transition(OperationState.FAILED) }
        }
    }
}
