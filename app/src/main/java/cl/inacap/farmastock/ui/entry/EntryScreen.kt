package cl.inacap.farmastock.ui.entry

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.ScannerDialog
import cl.inacap.farmastock.ui.components.formatClp
import cl.inacap.farmastock.ui.components.formatDate
import cl.inacap.farmastock.ui.components.receptionErrorText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun EntryRoute(onBack: () -> Unit, onCreateProduct: (String) -> Unit, viewModel: EntryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    EntryScreen(
        state = state,
        onBack = onBack,
        onProviderSelected = viewModel::onProviderSelected,
        onDocumentChange = viewModel::onDocumentChange,
        onProductQueryChange = viewModel::onProductQueryChange,
        onProductSelected = viewModel::onProductSelected,
        onBarcodeScanned = viewModel::onBarcodeScanned,
        onDismissScanNotFound = viewModel::onDismissScanNotFound,
        onCreateProduct = onCreateProduct,
        onLotChange = viewModel::onLotChange,
        onExpiryChange = viewModel::onExpiryChange,
        onQuantityChange = viewModel::onQuantityChange,
        onPriceChange = viewModel::onPriceChange,
        onAddLine = viewModel::onAddLine,
        onRemoveLine = viewModel::onRemoveLine,
        onRegister = viewModel::onRegister,
        onDismissSuccess = viewModel::onDismissSuccess
    )
}

/** Stateless: todo el estado llega por parámetro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    state: EntryUiState,
    onBack: () -> Unit,
    onProviderSelected: (Long) -> Unit,
    onDocumentChange: (String) -> Unit,
    onProductQueryChange: (String) -> Unit,
    onProductSelected: (Product) -> Unit,
    onBarcodeScanned: (String) -> Unit,
    onDismissScanNotFound: () -> Unit,
    onCreateProduct: (String) -> Unit,
    onLotChange: (String) -> Unit,
    onExpiryChange: (LocalDate) -> Unit,
    onQuantityChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAddLine: () -> Unit,
    onRemoveLine: (Int) -> Unit,
    onRegister: () -> Unit,
    onDismissSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showScanner by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.entry_title), onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Cabecera de la recepción ----
            item { SectionTitle(stringResource(R.string.entry_section_reception)) }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.providers.forEach { provider ->
                        FilterChip(
                            selected = provider.id == state.selectedProviderId,
                            onClick = { onProviderSelected(provider.id) },
                            label = { Text(provider.name) }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = state.documentNumber, onValueChange = onDocumentChange, singleLine = true,
                    label = { Text(stringResource(R.string.entry_document)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ---- Línea: producto, lote, vencimiento, cantidad, precio ----
            item { HorizontalDivider() }
            item { SectionTitle(stringResource(R.string.entry_section_line)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.productQuery, onValueChange = onProductQueryChange, singleLine = true,
                        label = { Text(stringResource(R.string.entry_search_product)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(onClick = { showScanner = true }) { Text(stringResource(R.string.scan_button)) }
                }
            }
            state.scanNotFoundCode?.let { code ->
                item {
                    Column {
                        ErrorText(stringResource(R.string.scan_not_found, code))
                        Row {
                            TextButton(onClick = { onCreateProduct(code) }) { Text(stringResource(R.string.scan_create_product)) }
                            TextButton(onClick = onDismissScanNotFound) { Text(stringResource(R.string.ok)) }
                        }
                    }
                }
            }
            if (state.selectedProduct == null) {
                itemsIndexed(state.productResults, key = { _, p -> "result-${p.id}" }) { _, product ->
                    ListItem(
                        modifier = Modifier.clickable { onProductSelected(product) },
                        headlineContent = { Text(product.name) },
                        supportingContent = { Text(stringResource(R.string.product_codes, product.sku, product.barcode ?: product.internalCode.orEmpty())) }
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = state.lotNumber, onValueChange = onLotChange, singleLine = true,
                    label = { Text(stringResource(R.string.entry_lot)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        state.expiry?.let { stringResource(R.string.entry_expiry, it.formatDate()) }
                            ?: stringResource(R.string.entry_expiry_pick)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.quantity, onValueChange = onQuantityChange, singleLine = true,
                        label = { Text(stringResource(R.string.entry_quantity)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.unitPrice, onValueChange = onPriceChange, singleLine = true,
                        label = { Text(stringResource(R.string.entry_price)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            state.lineError?.let { error ->
                item { ErrorText(receptionErrorText(error)) }
            }
            item {
                Button(onClick = onAddLine, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.entry_add_line))
                }
            }

            // ---- Pedido ----
            item { HorizontalDivider() }
            item { SectionTitle(stringResource(R.string.entry_lines_title, state.lines.size)) }
            if (state.lines.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.entry_lines_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            itemsIndexed(state.lines, key = { index, line -> "line-$index-${line.lotNumber}" }) { index, line ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(line.product.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(
                                    R.string.entry_line_summary,
                                    line.lotNumber, line.expiry.formatDate(), line.quantity, line.unitPrice.formatClp()
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onRemoveLine(index) }) { Text(stringResource(R.string.entry_remove)) }
                    }
                }
            }

            state.submitError?.let { error ->
                item { ErrorText(receptionErrorText(error, state.submitErrorDetail)) }
            }
            item {
                Button(
                    onClick = onRegister,
                    enabled = !state.isSubmitting,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (state.isSubmitting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text(stringResource(R.string.entry_register))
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

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        // El selector entrega medianoche UTC: se convierte en UTC para no correr el día.
                        onExpiryChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) {
            DatePicker(state = pickerState)
        }
    }

    state.successLineCount?.let { count ->
        AlertDialog(
            onDismissRequest = onDismissSuccess,
            confirmButton = { TextButton(onClick = onDismissSuccess) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.entry_success_title)) },
            text = { Text(stringResource(R.string.entry_success_message, count)) }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ErrorText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
}
