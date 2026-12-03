package cl.inacap.farmastock.ui.stock

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cl.inacap.farmastock.domain.model.ExpiryStatus
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.expiryStatus
import cl.inacap.farmastock.domain.usecase.GetProductUseCase
import cl.inacap.farmastock.domain.usecase.ObserveLotsUseCase
import cl.inacap.farmastock.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class LotRowUi(val lot: Lot, val status: ExpiryStatus)

data class StockDetailUiState(
    val isLoading: Boolean = true,
    val product: Product? = null,
    val lots: List<LotRowUi> = emptyList()
) {
    val totalStock: Int get() = lots.sumOf { it.lot.stock }
}

@HiltViewModel
class StockDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProduct: GetProductUseCase,
    observeLots: ObserveLotsUseCase,
    private val clock: Clock
) : ViewModel() {

    private val productId = savedStateHandle.toRoute<Route.StockDetail>().productId
    private val _state = MutableStateFlow(StockDetailUiState())
    val state: StateFlow<StockDetailUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val product = getProduct(productId)
            _state.update { it.copy(isLoading = false, product = product) }
        }
        viewModelScope.launch {
            observeLots(productId).collect { lots ->
                val today = LocalDate.now(clock)
                _state.update { s ->
                    s.copy(lots = lots.map { LotRowUi(it, expiryStatus(it.expiryDate, today)) })
                }
            }
        }
    }
}
