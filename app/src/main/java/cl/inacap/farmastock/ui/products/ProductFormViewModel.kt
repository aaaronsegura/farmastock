package cl.inacap.farmastock.ui.products

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductFormError
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.SaveProductResult
import cl.inacap.farmastock.domain.model.isValidBarcode
import cl.inacap.farmastock.domain.model.validateProductDraft
import cl.inacap.farmastock.domain.usecase.GenerateInternalCodeUseCase
import cl.inacap.farmastock.domain.usecase.GetProductUseCase
import cl.inacap.farmastock.domain.usecase.SaveProductUseCase
import cl.inacap.farmastock.ui.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductFormUiState(
    val isEdit: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val sku: String = "",
    val barcode: String = "",
    val internalCode: String = "",
    val name: String = "",
    val description: String = "",
    val type: ProductType = ProductType.BE,
    val minStock: String = "0",
    val errors: Set<ProductFormError> = emptySet(),
    val duplicateSku: Boolean = false,
    val duplicateCode: Boolean = false,
    val saved: Boolean = false
)

@HiltViewModel
class ProductFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getProduct: GetProductUseCase,
    private val saveProduct: SaveProductUseCase,
    private val generateInternalCode: GenerateInternalCodeUseCase
) : ViewModel() {

    private val route = savedStateHandle.toRoute<Route.ProductForm>()
    private val productId: Long? = route.productId

    private val _state = MutableStateFlow(
        ProductFormUiState(isEdit = productId != null, isLoading = productId != null).withScannedCode(route.scannedCode)
    )
    val state: StateFlow<ProductFormUiState> = _state.asStateFlow()

    init {
        if (productId != null) {
            viewModelScope.launch {
                val p = getProduct(productId)
                _state.update {
                    if (p == null) it.copy(isLoading = false)
                    else it.copy(
                        isLoading = false, sku = p.sku, barcode = p.barcode.orEmpty(),
                        internalCode = p.internalCode.orEmpty(), name = p.name,
                        description = p.description.orEmpty(), type = p.type, minStock = p.minStock.toString()
                    )
                }
            }
        }
    }

    private fun edit(transform: (ProductFormUiState) -> ProductFormUiState) =
        _state.update { transform(it).copy(errors = emptySet(), duplicateSku = false, duplicateCode = false) }

    fun onSkuChange(v: String) = edit { it.copy(sku = v) }
    fun onBarcodeChange(v: String) = edit { it.copy(barcode = v) }
    fun onInternalCodeChange(v: String) = edit { it.copy(internalCode = v) }
    fun onNameChange(v: String) = edit { it.copy(name = v) }
    fun onDescriptionChange(v: String) = edit { it.copy(description = v) }
    fun onTypeChange(v: ProductType) = edit { it.copy(type = v) }
    fun onMinStockChange(v: String) = edit { it.copy(minStock = v.filter(Char::isDigit)) }

    /** Un código escaneado va a "código de barras" si es numérico estándar; si no, es un código interno. */
    fun onCodeScanned(code: String) = edit { it.withScannedCode(code) }

    private fun ProductFormUiState.withScannedCode(code: String?): ProductFormUiState = when {
        code.isNullOrBlank() -> this
        isValidBarcode(code.trim()) -> copy(barcode = code.trim())
        else -> copy(internalCode = code.trim())
    }

    fun onGenerateInternalCode() {
        viewModelScope.launch {
            val code = generateInternalCode()
            edit { it.copy(internalCode = code) }
        }
    }

    fun onSave() {
        val s = _state.value
        if (s.isSaving) return

        val minStock = s.minStock.toIntOrNull()
        val draft = ProductDraft(
            sku = s.sku.trim(),
            barcode = s.barcode.trim().ifEmpty { null },
            internalCode = s.internalCode.trim().ifEmpty { null },
            name = s.name.trim(),
            description = s.description.trim().ifEmpty { null },
            type = s.type,
            minStock = minStock ?: 0
        )
        val errors = validateProductDraft(draft) + if (minStock == null) setOf(ProductFormError.MIN_STOCK_INVALID) else emptySet()
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            val result = saveProduct(draft, productId)
            _state.update {
                when (result) {
                    is SaveProductResult.Success -> it.copy(isSaving = false, saved = true)
                    is SaveProductResult.Invalid -> it.copy(isSaving = false, errors = result.errors)
                    SaveProductResult.DuplicateSku -> it.copy(isSaving = false, duplicateSku = true)
                    SaveProductResult.DuplicateCode -> it.copy(isSaving = false, duplicateCode = true)
                }
            }
        }
    }
}
