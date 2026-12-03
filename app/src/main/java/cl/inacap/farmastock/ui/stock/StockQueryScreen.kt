package cl.inacap.farmastock.ui.stock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.ScannerDialog

@Composable
fun StockQueryRoute(
    onBack: () -> Unit,
    onOpenProduct: (Long) -> Unit,
    onCreateProduct: (String) -> Unit,
    viewModel: StockQueryViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        viewModel.eventFlow.collect { event ->
            when (event) {
                is StockQueryEvent.OpenProduct -> onOpenProduct(event.productId)
            }
        }
    }
    StockQueryScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onBarcodeScanned = viewModel::onBarcodeScanned,
        onProductClick = onOpenProduct,
        onCreateProduct = onCreateProduct,
        onDismissNotFound = viewModel::onDismissNotFound
    )
}

@Composable
fun StockQueryScreen(
    state: StockQueryUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onBarcodeScanned: (String) -> Unit,
    onProductClick: (Long) -> Unit,
    onCreateProduct: (String) -> Unit,
    onDismissNotFound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showScanner by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.stock_title), onBack = onBack) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.query, onValueChange = onQueryChange, singleLine = true,
                    label = { Text(stringResource(R.string.products_search)) },
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(onClick = { showScanner = true }) { Text(stringResource(R.string.scan_button)) }
            }

            state.notFoundCode?.let { code ->
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.scan_not_found, code), color = MaterialTheme.colorScheme.error)
                    Row {
                        TextButton(onClick = { onCreateProduct(code) }) { Text(stringResource(R.string.scan_create_product)) }
                        TextButton(onClick = onDismissNotFound) { Text(stringResource(R.string.ok)) }
                    }
                }
            }

            if (state.products.isEmpty()) {
                Text(
                    stringResource(R.string.products_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.products, key = { it.product.id }) { row -> StockRow(row) { onProductClick(row.product.id) } }
                }
            }
        }
    }

    if (showScanner) {
        ScannerDialog(
            onCode = { code ->
                showScanner = false
                onBarcodeScanned(code)
            },
            onDismiss = { showScanner = false }
        )
    }
}

@Composable
private fun StockRow(item: ProductWithStock, onClick: () -> Unit) {
    val product = item.product
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = { Text(product.name) },
        supportingContent = { Text(stringResource(R.string.product_codes, product.sku, product.barcode ?: product.internalCode.orEmpty())) },
        trailingContent = {
            Text(
                item.totalStock.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = if (item.isBelowMinimum) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
        }
    )
}
