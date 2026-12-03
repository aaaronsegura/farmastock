package cl.inacap.farmastock.ui.trace

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.model.MovementDetail
import cl.inacap.farmastock.domain.usecase.ObserveLotHistoryUseCase
import cl.inacap.farmastock.domain.usecase.ObserveLotUseCase
import cl.inacap.farmastock.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class LotDetailUiState(
    val info: LotInfo? = null,
    val history: List<MovementDetail> = emptyList()
)

@HiltViewModel
class LotDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeLot: ObserveLotUseCase,
    observeHistory: ObserveLotHistoryUseCase
) : ViewModel() {

    private val lotId = savedStateHandle.toRoute<Route.LotDetail>().lotId

    val state: StateFlow<LotDetailUiState> = combine(observeLot(lotId), observeHistory(lotId)) { info, history ->
        LotDetailUiState(info, history)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LotDetailUiState())
}
