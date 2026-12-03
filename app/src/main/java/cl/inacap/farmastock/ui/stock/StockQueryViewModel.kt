package cl.inacap.farmastock.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.usecase.FindProductByCodeUseCase
import cl.inacap.farmastock.domain.usecase.ObserveProductsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StockQueryUiState(
    val query: String = "",
    val products: List<ProductWithStock> = emptyList(),
    /** Código escaneado que no corresponde a ningún producto. */
    val notFoundCode: String? = null
)

sealed interface StockQueryEvent {
    data class OpenProduct(val productId: Long) : StockQueryEvent
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class StockQueryViewModel @Inject constructor(
    observeProducts: ObserveProductsUseCase,
    private val findByCode: FindProductByCodeUseCase
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val notFound = MutableStateFlow<String?>(null)
    private val events = Channel<StockQueryEvent>(Channel.BUFFERED)
    val eventFlow: Flow<StockQueryEvent> = events.receiveAsFlow()

    val state: StateFlow<StockQueryUiState> = combine(
        query,
        query.debounce(200).flatMapLatest { observeProducts(it.trim()) },
        notFound
    ) { q, products, nf -> StockQueryUiState(q, products, nf) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StockQueryUiState())

    fun onQueryChange(value: String) {
        query.value = value
        notFound.value = null
    }

    fun onBarcodeScanned(code: String) {
        viewModelScope.launch {
            val product = findByCode(code)
            if (product != null) {
                notFound.value = null
                events.send(StockQueryEvent.OpenProduct(product.id))
            } else {
                notFound.value = code
            }
        }
    }

    fun onDismissNotFound() {
        notFound.value = null
    }
}
