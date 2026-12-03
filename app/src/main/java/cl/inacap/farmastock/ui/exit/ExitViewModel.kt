package cl.inacap.farmastock.ui.exit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.Allocation
import cl.inacap.farmastock.domain.model.DISPENSING_REASONS
import cl.inacap.farmastock.domain.model.ExitError
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.NewExit
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.RegisterExitResult
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.dispensableLots
import cl.inacap.farmastock.domain.model.planAllocation
import cl.inacap.farmastock.domain.usecase.FindProductByCodeUseCase
import cl.inacap.farmastock.domain.usecase.ObserveActiveUsersUseCase
import cl.inacap.farmastock.domain.usecase.ObserveLotsUseCase
import cl.inacap.farmastock.domain.usecase.ObserveProductsUseCase
import cl.inacap.farmastock.domain.usecase.RegisterExitUseCase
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

data class ExitSuccess(val movementCount: Int, val remainingStock: Int, val belowMinimum: Boolean)

data class ExitUiState(
    val query: String = "",
    val results: List<Product> = emptyList(),
    val selectedProduct: Product? = null,
    val lots: List<Lot> = emptyList(),
    /** null = automático (FEFO). */
    val selectedLotId: Long? = null,
    val reason: MovementReason = MovementReason.VENTA_LIBRE,
    val quantity: String = "",
    val notes: String = "",
    val users: List<User> = emptyList(),
    val withdrawerId: Long? = null,
    /** Vista previa del reparto FEFO; null si no aplica o no alcanza el stock. */
    val plan: List<Allocation>? = null,
    val dispensableStock: Int = 0,
    val error: ExitError? = null,
    val errorAvailable: Int? = null,
    val notFoundCode: String? = null,
    val isSubmitting: Boolean = false,
    val success: ExitSuccess? = null
) {
    val isDispensing: Boolean get() = reason in DISPENSING_REASONS
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExitViewModel @Inject constructor(
    observeProducts: ObserveProductsUseCase,
    observeLots: ObserveLotsUseCase,
    observeUsers: ObserveActiveUsersUseCase,
    private val findByCode: FindProductByCodeUseCase,
    private val registerExit: RegisterExitUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _state = MutableStateFlow(ExitUiState())
    val state: StateFlow<ExitUiState> = _state.asStateFlow()

    private val searchQuery = MutableStateFlow("")
    private val selectedProductId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch { observeUsers().collect { users -> _state.update { it.copy(users = users) } } }
        viewModelScope.launch {
            searchQuery.debounce(200)
                .flatMapLatest { q ->
                    if (q.isBlank()) flowOf(emptyList()) else observeProducts(q.trim()).map { rows -> rows.map { it.product }.take(5) }
                }
                .collect { results -> _state.update { it.copy(results = results) } }
        }
        viewModelScope.launch {
            selectedProductId
                .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else observeLots(id) }
                .collect { lots -> _state.update { it.copy(lots = lots).refreshed() } }
        }
    }

    /** Recalcula la vista previa FEFO y el stock dispensable según lo que haya en pantalla. */
    private fun ExitUiState.refreshed(): ExitUiState {
        val today = LocalDate.now(clock)
        val qty = quantity.toIntOrNull()
        val plan = if (selectedProduct != null && qty != null && qty > 0 && selectedLotId == null && isDispensing) {
            planAllocation(lots, qty, today)
        } else null
        return copy(plan = plan, dispensableStock = dispensableLots(lots, today).sumOf { it.stock }, error = null, errorAvailable = null)
    }

    fun onQueryChange(v: String) {
        searchQuery.value = v
        _state.update { it.copy(query = v, selectedProduct = null, notFoundCode = null).refreshed() }
        selectedProductId.value = null
    }

    fun onProductSelected(product: Product) {
        searchQuery.value = ""
        selectedProductId.value = product.id
        _state.update {
            it.copy(selectedProduct = product, query = product.name, results = emptyList(), selectedLotId = null, notFoundCode = null).refreshed()
        }
    }

    fun onBarcodeScanned(code: String) {
        viewModelScope.launch {
            val product = findByCode(code)
            if (product != null) onProductSelected(product) else _state.update { it.copy(notFoundCode = code) }
        }
    }

    fun onLotSelected(lotId: Long?) = _state.update { it.copy(selectedLotId = lotId).refreshed() }
    fun onReasonSelected(r: MovementReason) = _state.update { it.copy(reason = r).refreshed() }
    fun onQuantityChange(v: String) = _state.update { it.copy(quantity = v.filter(Char::isDigit)).refreshed() }
    fun onNotesChange(v: String) = _state.update { it.copy(notes = v) }
    fun onWithdrawerSelected(id: Long) = _state.update { it.copy(withdrawerId = id, error = null) }

    fun onRegister() {
        val s = _state.value
        if (s.isSubmitting) return
        val exit = NewExit(
            productId = s.selectedProduct?.id,
            quantity = s.quantity.toIntOrNull(),
            reason = s.reason,
            withdrawnById = s.withdrawerId,
            lotId = s.selectedLotId,
            notes = s.notes
        )
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, error = null) }
            when (val result = registerExit(exit)) {
                is RegisterExitResult.Success -> {
                    selectedProductId.value = null
                    _state.update {
                        it.copy(
                            isSubmitting = false, query = "", selectedProduct = null, lots = emptyList(),
                            selectedLotId = null, quantity = "", notes = "", plan = null, dispensableStock = 0,
                            success = ExitSuccess(result.movementCount, result.remainingStock, result.belowMinimum)
                        )
                    }
                }
                is RegisterExitResult.Failure -> _state.update {
                    it.copy(isSubmitting = false, error = result.error, errorAvailable = result.available)
                }
            }
        }
    }

    fun onDismissSuccess() = _state.update { it.copy(success = null) }
    fun onDismissNotFound() = _state.update { it.copy(notFoundCode = null) }
}
