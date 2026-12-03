package cl.inacap.farmastock.ui.trace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.usecase.SearchLotsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class LotTraceUiState(val query: String = "", val results: List<LotInfo> = emptyList())

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class LotTraceViewModel @Inject constructor(searchLots: SearchLotsUseCase) : ViewModel() {

    private val query = MutableStateFlow("")

    val state: StateFlow<LotTraceUiState> = combine(
        query,
        query.debounce(200).flatMapLatest { searchLots(it.trim()) }
    ) { q, results -> LotTraceUiState(q, results) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LotTraceUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }
}
