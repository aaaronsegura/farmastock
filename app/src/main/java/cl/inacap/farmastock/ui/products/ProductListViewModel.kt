package cl.inacap.farmastock.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.ImportSummary
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.usecase.ImportProductsUseCase
import cl.inacap.farmastock.domain.usecase.ObserveProductsUseCase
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
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data object Running : ImportUiState
    data class Done(val summary: ImportSummary) : ImportUiState
    data object Failed : ImportUiState
}

data class ProductListUiState(
    val query: String = "",
    val products: List<ProductWithStock> = emptyList(),
    val import: ImportUiState = ImportUiState.Idle
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProductListViewModel @Inject constructor(
    observeProducts: ObserveProductsUseCase,
    private val importProducts: ImportProductsUseCase
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)

    val state: StateFlow<ProductListUiState> = combine(
        query,
        query.debounce(200).flatMapLatest { observeProducts(it.trim()) },
        importState
    ) { q, products, imp -> ProductListUiState(q, products, imp) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProductListUiState())

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onImportFile(source: String) {
        if (importState.value == ImportUiState.Running) return
        viewModelScope.launch {
            importState.value = ImportUiState.Running
            val summary = importProducts(source)
            importState.value = if (summary == null) ImportUiState.Failed else ImportUiState.Done(summary)
        }
    }

    fun onDismissImport() {
        importState.value = ImportUiState.Idle
    }
}
