package cl.inacap.farmastock.ui.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.ProductFormError
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.ScannerDialog
import cl.inacap.farmastock.ui.components.messageRes
import cl.inacap.farmastock.ui.theme.FarmaStockTheme

@Composable
fun ProductFormRoute(
    onBack: () -> Unit,
    viewModel: ProductFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onBack() }

    ProductFormScreen(
        state = state,
        onBack = onBack,
        onSkuChange = viewModel::onSkuChange,
        onBarcodeChange = viewModel::onBarcodeChange,
        onInternalCodeChange = viewModel::onInternalCodeChange,
        onCodeScanned = viewModel::onCodeScanned,
        onGenerateInternalCode = viewModel::onGenerateInternalCode,
        onNameChange = viewModel::onNameChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onTypeChange = viewModel::onTypeChange,
        onMinStockChange = viewModel::onMinStockChange,
        onSave = viewModel::onSave
    )
}

@Composable
fun ProductFormScreen(
    state: ProductFormUiState,
    onBack: () -> Unit,
    onSkuChange: (String) -> Unit,
    onBarcodeChange: (String) -> Unit,
    onInternalCodeChange: (String) -> Unit,
    onCodeScanned: (String) -> Unit,
    onGenerateInternalCode: () -> Unit,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onTypeChange: (ProductType) -> Unit,
    onMinStockChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showScanner by rememberSaveable { mutableStateOf(false) }

    fun errorText(vararg match: ProductFormError): (@Composable () -> Unit)? {
        val error = match.firstOrNull { it in state.errors } ?: return null
        return { Text(stringResource(error.messageRes())) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            FarmaTopBar(
                title = stringResource(if (state.isEdit) R.string.product_edit_title else R.string.product_new_title),
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = state.sku, onValueChange = onSkuChange, singleLine = true,
                label = { Text(stringResource(R.string.product_sku)) },
                isError = ProductFormError.SKU_REQUIRED in state.errors || state.duplicateSku,
                supportingText = if (state.duplicateSku) {
                    { Text(stringResource(R.string.err_dup_sku)) }
                } else errorText(ProductFormError.SKU_REQUIRED),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.name, onValueChange = onNameChange, singleLine = true,
                label = { Text(stringResource(R.string.product_name)) },
                isError = ProductFormError.NAME_REQUIRED in state.errors,
                supportingText = errorText(ProductFormError.NAME_REQUIRED),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.description, onValueChange = onDescriptionChange,
                label = { Text(stringResource(R.string.product_description)) },
                modifier = Modifier.fillMaxWidth()
            )

            Text(stringResource(R.string.product_type), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.type == ProductType.BE, onClick = { onTypeChange(ProductType.BE) },
                    label = { Text(stringResource(R.string.type_be)) }
                )
                FilterChip(
                    selected = state.type == ProductType.MARCA, onClick = { onTypeChange(ProductType.MARCA) },
                    label = { Text(stringResource(R.string.type_brand)) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                OutlinedTextField(
                    value = state.barcode, onValueChange = onBarcodeChange, singleLine = true,
                    label = { Text(stringResource(R.string.product_barcode)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = ProductFormError.BARCODE_INVALID in state.errors || ProductFormError.CODE_REQUIRED in state.errors || state.duplicateCode,
                    supportingText = if (state.duplicateCode) {
                        { Text(stringResource(R.string.err_dup_code)) }
                    } else errorText(ProductFormError.BARCODE_INVALID, ProductFormError.CODE_REQUIRED),
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = { showScanner = true }, modifier = Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.scan_button))
                }
            }
            OutlinedTextField(
                value = state.internalCode, onValueChange = onInternalCodeChange, singleLine = true,
                label = { Text(stringResource(R.string.product_internal_code)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(onClick = onGenerateInternalCode, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.product_generate_code))
            }

            OutlinedTextField(
                value = state.minStock, onValueChange = onMinStockChange, singleLine = true,
                label = { Text(stringResource(R.string.product_min_stock)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = ProductFormError.MIN_STOCK_INVALID in state.errors,
                supportingText = errorText(ProductFormError.MIN_STOCK_INVALID),
                modifier = Modifier.fillMaxWidth()
            )

            Button(onClick = onSave, enabled = !state.isSaving && !state.isLoading, modifier = Modifier.fillMaxWidth()) {
                if (state.isSaving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(R.string.product_save))
            }
        }
    }

    if (showScanner) {
        ScannerDialog(
            onCode = { code ->
                showScanner = false
                onCodeScanned(code)
            },
            onDismiss = { showScanner = false }
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProductFormPreview() {
    FarmaStockTheme {
        ProductFormScreen(
            state = ProductFormUiState(sku = "577202", name = "Acetazolamida 250 mg", errors = setOf(ProductFormError.CODE_REQUIRED)),
            onBack = {}, onSkuChange = {}, onBarcodeChange = {}, onInternalCodeChange = {}, onCodeScanned = {}, onGenerateInternalCode = {},
            onNameChange = {}, onDescriptionChange = {}, onTypeChange = {}, onMinStockChange = {}, onSave = {}
        )
    }
}
