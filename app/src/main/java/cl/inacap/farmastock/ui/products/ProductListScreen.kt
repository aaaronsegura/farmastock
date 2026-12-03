package cl.inacap.farmastock.ui.products

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.ImportError
import cl.inacap.farmastock.domain.model.ImportErrorType
import cl.inacap.farmastock.domain.model.ImportSummary
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.messageRes
import cl.inacap.farmastock.ui.theme.FarmaStockTheme

@Composable
fun ProductListRoute(
    onBack: () -> Unit,
    onAddProduct: () -> Unit,
    onEditProduct: (Long) -> Unit,
    viewModel: ProductListViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onImportFile(it.toString()) }
    }
    ProductListScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onBack = onBack,
        onAddClick = onAddProduct,
        onProductClick = onEditProduct,
        onImportClick = { filePicker.launch(arrayOf("*/*")) },
        onDismissImport = viewModel::onDismissImport
    )
}

@Composable
fun ProductListScreen(
    state: ProductListUiState,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onAddClick: () -> Unit,
    onProductClick: (Long) -> Unit,
    onImportClick: () -> Unit,
    onDismissImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            FarmaTopBar(
                title = stringResource(R.string.products_title),
                onBack = onBack,
                actions = { TextButton(onClick = onImportClick) { Text(stringResource(R.string.products_import)) } }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.products_add)) }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (state.import == ImportUiState.Running) LinearProgressIndicator(Modifier.fillMaxWidth())

            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                label = { Text(stringResource(R.string.products_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )

            if (state.products.isEmpty()) {
                Text(
                    stringResource(R.string.products_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(state.products, key = { it.product.id }) { row ->
                        ProductRow(row, onClick = { onProductClick(row.product.id) })
                    }
                }
            }
        }
    }

    ImportDialog(state.import, onDismissImport)
}

@Composable
private fun ProductRow(item: ProductWithStock, onClick: () -> Unit) {
    val product = item.product
    val code = product.barcode ?: product.internalCode.orEmpty()
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(product.name) },
        supportingContent = {
            Column {
                Text(stringResource(R.string.product_codes, product.sku, code))
                Text(
                    text = if (item.isBelowMinimum) stringResource(R.string.product_stock_low, item.totalStock)
                    else stringResource(R.string.product_stock, item.totalStock),
                    color = if (item.isBelowMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        trailingContent = {
            Text(
                stringResource(if (product.type == ProductType.BE) R.string.type_be else R.string.type_brand),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    )
}

@Composable
private fun ImportDialog(state: ImportUiState, onDismiss: () -> Unit) {
    when (state) {
        is ImportUiState.Done -> AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.import_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val s = state.summary
                    Text(stringResource(R.string.import_summary, s.created, s.updated, s.errors.size))
                    s.errors.take(10).forEach { error ->
                        Text(
                            stringResource(R.string.import_error_line, error.line, stringResource(error.type.messageRes())),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )
        ImportUiState.Failed -> AlertDialog(
            onDismissRequest = onDismiss,
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.import_title)) },
            text = { Text(stringResource(R.string.import_failed)) }
        )
        else -> Unit
    }
}

@Preview(showBackground = true)
@Composable
private fun ProductListPreview() {
    FarmaStockTheme {
        ProductListScreen(
            state = ProductListUiState(
                products = listOf(
                    ProductWithStock(Product(1, "577202", "7800000000011", null, "Acetazolamida 250 mg", null, ProductType.BE, 20, true), 8),
                    ProductWithStock(Product(2, "431274", null, "INT-A1B2C3D4", "Aciclovir 200 mg", null, ProductType.MARCA, 10, true), 54)
                ),
                import = ImportUiState.Done(ImportSummary(2, 0, listOf(ImportError(4, ImportErrorType.SKU_EMPTY))))
            ),
            onQueryChange = {}, onBack = {}, onAddClick = {}, onProductClick = {}, onImportClick = {}, onDismissImport = {}
        )
    }
}
