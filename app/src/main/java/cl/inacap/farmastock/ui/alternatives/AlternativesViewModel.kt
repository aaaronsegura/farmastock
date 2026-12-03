package cl.inacap.farmastock.ui.alternatives

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.repository.AddAlternativeResult
import cl.inacap.farmastock.domain.usecase.AddAlternativeUseCase
import cl.inacap.farmastock.domain.usecase.GetProductUseCase
import cl.inacap.farmastock.domain.usecase.ObserveAlternativesUseCase
import cl.inacap.farmastock.domain.usecase.ObserveProductsUseCase
import cl.inacap.farmastock.domain.usecase.RemoveAlternativeUseCase
import cl.inacap.farmastock.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlternativesUiState(
    val product: Product? = null,
    val productStock: Int = 0,
    val query: String = "",
    val results: List<Product> = emptyList(),
    val alternatives: List<ProductWithStock> = emptyList(),
    val addQuery: String = "",
    val addResults: List<Product> = emptyList(),
    val lastResult: AddAlternativeResult? = null
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class AlternativesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProduct: GetProductUseCase,
    private val observeProducts: ObserveProductsUseCase,
    observeAlternatives: ObserveAlternativesUseCase,
    private val addAlternative: AddAlternativeUseCase,
    private val removeAlternative: RemoveAlternativeUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(AlternativesUiState())
    val state = _state

    private val selectedId = MutableStateFlow<Long?>(savedStateHandle.toRoute<Route.Alternatives>().productId)
    private val pickQuery = MutableStateFlow("")
    private val addQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            selectedId.collect { id ->
                _state.update { it.copy(product = id?.let { pid -> getProduct(pid) }) }
            }
        }
        viewModelScope.launch {
            selectedId.flatMapLatest { id -> if (id == null) flowOf(emptyList()) else observeAlternatives(id) }
                .collect { list -> _state.update { it.copy(alternatives = list) } }
        }
        viewModelScope.launch {
            selectedId.flatMapLatest { id -> if (id == null) flowOf(0) else observeProducts("").map { rows -> rows.firstOrNull { it.product.id == id }?.totalStock ?: 0 } }
                .collect { stock -> _state.update { it.copy(productStock = stock) } }
        }
        viewModelScope.launch {
            pickQuery.debounce(200)
                .flatMapLatest { q -> if (q.isBlank()) flowOf(emptyList()) else observeProducts(q.trim()).map { rows -> rows.map { it.product }.take(6) } }
                .collect { list -> _state.update { it.copy(results = list) } }
        }
        viewModelScope.launch {
            addQuery.debounce(200)
                .flatMapLatest { q -> if (q.isBlank()) flowOf(emptyList()) else observeProducts(q.trim()).map { rows -> rows.map { it.product }.take(6) } }
                .collect { list ->
                    // No se ofrece el mismo producto ni los que ya son alternativas.
                    _state.update { s ->
                        val excluded = s.alternatives.map { it.product.id }.toSet() + setOfNotNull(s.product?.id)
                        s.copy(addResults = list.filter { it.id !in excluded })
                    }
                }
        }
    }

    fun onQueryChange(v: String) {
        pickQuery.value = v
        _state.update { it.copy(query = v) }
    }

    fun onProductSelected(product: Product) {
        pickQuery.value = ""
        addQuery.value = ""
        _state.update { it.copy(query = "", results = emptyList(), addQuery = "", addResults = emptyList(), lastResult = null) }
        selectedId.value = product.id
    }

    fun onChangeProduct() {
        selectedId.value = null
        _state.update { it.copy(product = null, alternatives = emptyList(), lastResult = null) }
    }

    fun onAddQueryChange(v: String) {
        addQuery.value = v
        _state.update { it.copy(addQuery = v) }
    }

    fun onAdd(alternative: Product) {
        val id = selectedId.value ?: return
        viewModelScope.launch {
            val result = addAlternative(id, alternative.id)
            addQuery.value = ""
            _state.update { it.copy(addQuery = "", addResults = emptyList(), lastResult = result) }
        }
    }

    fun onRemove(alternative: Product) {
        val id = selectedId.value ?: return
        viewModelScope.launch { removeAlternative(id, alternative.id) }
    }

    fun onResultShown() = _state.update { it.copy(lastResult = null) }
}
