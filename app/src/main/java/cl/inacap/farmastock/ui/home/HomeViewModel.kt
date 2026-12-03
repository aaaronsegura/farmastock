package cl.inacap.farmastock.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.repository.SyncScheduler
import cl.inacap.farmastock.domain.usecase.ObserveAlertCountUseCase
import cl.inacap.farmastock.domain.usecase.ObserveSyncOverviewUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HomeUiState(val alertCount: Int = 0, val pendingSync: Int = 0, val failedSync: Int = 0)

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeAlertCount: ObserveAlertCountUseCase,
    observeSync: ObserveSyncOverviewUseCase,
    syncScheduler: SyncScheduler
) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(observeAlertCount(), observeSync()) { alerts, sync ->
        HomeUiState(alertCount = alerts, pendingSync = sync.pending, failedSync = sync.failed.size)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        // Al abrir la app se intenta enviar lo que haya quedado pendiente.
        syncScheduler.requestSync()
    }
}
