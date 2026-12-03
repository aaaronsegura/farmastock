package cl.inacap.farmastock.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.NewReception
import cl.inacap.farmastock.domain.model.NewReceptionLine
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.Provider
import cl.inacap.farmastock.domain.model.ReceptionError
import cl.inacap.farmastock.domain.model.RegisterReceptionResult
import cl.inacap.farmastock.domain.model.validateReceptionLine
import cl.inacap.farmastock.domain.usecase.FindProductByCodeUseCase
import cl.inacap.farmastock.domain.usecase.ObserveProductsUseCase
import cl.inacap.farmastock.domain.usecase.ObserveProvidersUseCase
import cl.inacap.farmastock.domain.usecase.RegisterReceptionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

data class EntryLineUi(
    val product: Product,
    val lotNumber: String,
    val expiry: LocalDate,
    val quantity: Int,
    val unitPrice: Long
)

data class EntryUiState(
    val providers: List<Provider> = emptyList(),
    val selectedProviderId: Long? = null,
    val documentNumber: String = "",
    val productQuery: String = "",
    val productResults: List<Product> = emptyList(),
    val selectedProduct: Product? = null,
    val lotNumber: String = "",
    val expiry: LocalDate? = null,
    val quantity: String = "",
    val unitPrice: String = "",
    val lines: List<EntryLineUi> = emptyList(),
    val lineError: ReceptionError? = null,
    val submitError: ReceptionError? = null,
    val submitErrorDetail: String? = null,
    val isSubmitting: Boolean = false,
    val successLineCount: Int? = null,
    /** Código escaneado que no corresponde a ningún producto. */
    val scanNotFoundCode: String? = null
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class EntryViewModel @Inject constructor(
    observeProviders: ObserveProvidersUseCase,
    observeProducts: ObserveProductsUseCase,
    private val registerReception: RegisterReceptionUseCase,
    private val findByCode: FindProductByCodeUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _state = MutableStateFlow(EntryUiState())
    val state: StateFlow<EntryUiState> = _state.asStateFlow()

    private val searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            observeProviders().collect { list -> _state.update { it.copy(providers = list) } }
        }
        viewModelScope.launch {
            searchQuery
                .debounce(200)
                .flatMapLatest { q ->
                    if (q.isBlank()) flowOf(emptyList())
                    else observeProducts(q.trim()).map { rows -> rows.map { it.product }.take(5) }
                }
                .collect { results -> _state.update { it.copy(productResults = results) } }
        }
    }

    fun onProviderSelected(id: Long) = _state.update { it.copy(selectedProviderId = id, submitError = null) }
    fun onDocumentChange(v: String) = _state.update { it.copy(documentNumber = v) }

    fun onProductQueryChange(v: String) {
        searchQuery.value = v
        _state.update { it.copy(productQuery = v, selectedProduct = null, lineError = null) }
    }

    /** HU-01: el escaneo selecciona el producto directamente. */
    fun onBarcodeScanned(code: String) {
        viewModelScope.launch {
            val product = findByCode(code)
            if (product != null) onProductSelected(product) else _state.update { it.copy(scanNotFoundCode = code) }
        }
    }

    fun onDismissScanNotFound() = _state.update { it.copy(scanNotFoundCode = null) }

    fun onProductSelected(product: Product) {
        searchQuery.value = ""
        _state.update { it.copy(selectedProduct = product, productQuery = product.name, productResults = emptyList(), lineError = null, scanNotFoundCode = null) }
    }

    fun onLotChange(v: String) = _state.update { it.copy(lotNumber = v, lineError = null) }
    fun onExpiryChange(v: LocalDate) = _state.update { it.copy(expiry = v, lineError = null) }
    fun onQuantityChange(v: String) = _state.update { it.copy(quantity = v.filter(Char::isDigit), lineError = null) }
    fun onPriceChange(v: String) = _state.update { it.copy(unitPrice = v.filter(Char::isDigit), lineError = null) }

    fun onAddLine() {
        val s = _state.value
        val qty = s.quantity.toIntOrNull()
        val price = s.unitPrice.toLongOrNull()
        val error = validateReceptionLine(
            s.selectedProduct?.id, s.lotNumber.trim(), s.expiry, qty, price, LocalDate.now(clock)
        )
        if (error != null) {
            _state.update { it.copy(lineError = error) }
            return
        }
        val line = EntryLineUi(s.selectedProduct!!, s.lotNumber.trim(), s.expiry!!, qty!!, price!!)
        _state.update {
            it.copy(
                lines = it.lines + line,
                productQuery = "", selectedProduct = null, lotNumber = "", expiry = null,
                quantity = "", unitPrice = "", lineError = null, submitError = null
            )
        }
    }

    fun onRemoveLine(index: Int) = _state.update { it.copy(lines = it.lines.filterIndexed { i, _ -> i != index }) }

    fun onRegister() {
        val s = _state.value
        if (s.isSubmitting) return
        val reception = NewReception(
            providerId = s.selectedProviderId,
            documentNumber = s.documentNumber,
            lines = s.lines.map { NewReceptionLine(it.product.id, it.lotNumber, it.expiry, it.quantity, it.unitPrice) }
        )
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, submitError = null, submitErrorDetail = null) }
            when (val result = registerReception(reception)) {
                is RegisterReceptionResult.Success -> _state.update {
                    it.copy(
                        isSubmitting = false, lines = emptyList(), documentNumber = "",
                        successLineCount = result.lineCount
                    )
                }
                is RegisterReceptionResult.Failure -> _state.update {
                    it.copy(isSubmitting = false, submitError = result.error, submitErrorDetail = result.detail)
                }
            }
        }
    }

    fun onDismissSuccess() = _state.update { it.copy(successLineCount = null) }
}
