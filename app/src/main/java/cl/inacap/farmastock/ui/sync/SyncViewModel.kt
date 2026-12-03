package cl.inacap.farmastock.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.CorrectionResult
import cl.inacap.farmastock.domain.model.FailedMovement
import cl.inacap.farmastock.domain.repository.SyncScheduler
import cl.inacap.farmastock.domain.usecase.CorrectFailedMovementUseCase
import cl.inacap.farmastock.domain.usecase.ObserveSyncOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SyncUiState(
    val pending: Int = 0,
    val failed: List<FailedMovement> = emptyList(),
    val syncRequested: Boolean = false,
    val correction: CorrectionResult? = null
)

@HiltViewModel
class SyncViewModel @Inject constructor(
    observeOverview: ObserveSyncOverviewUseCase,
    private val scheduler: SyncScheduler,
    private val correctMovement: CorrectFailedMovementUseCase
) : ViewModel() {

    private val requested = MutableStateFlow(false)
    private val correction = MutableStateFlow<CorrectionResult?>(null)

    val state: StateFlow<SyncUiState> = combine(observeOverview(), requested, correction) { overview, req, corr ->
        SyncUiState(overview.pending, overview.failed, req, corr)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SyncUiState())

    fun onSyncNow() {
        scheduler.requestSync()
        requested.value = true
    }

    fun onCorrect(movement: FailedMovement) {
        viewModelScope.launch { correction.value = correctMovement(movement.uuid) }
    }

    fun onCorrectionShown() {
        correction.value = null
    }
}
