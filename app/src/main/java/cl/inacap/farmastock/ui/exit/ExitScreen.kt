package cl.inacap.farmastock.ui.exit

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import cl.inacap.farmastock.domain.model.EXIT_REASONS
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.ScannerDialog
import cl.inacap.farmastock.ui.components.exitErrorText
import cl.inacap.farmastock.ui.components.formatDate
import cl.inacap.farmastock.ui.components.labelRes

@Composable
fun ExitRoute(
    onBack: () -> Unit,
    onCreateProduct: (String) -> Unit,
    viewModel: ExitViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ExitScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onProductSelected = viewModel::onProductSelected,
        onBarcodeScanned = viewModel::onBarcodeScanned,
        onLotSelected = viewModel::onLotSelected,
        onReasonSelected = viewModel::onReasonSelected,
        onQuantityChange = viewModel::onQuantityChange,
        onNotesChange = viewModel::onNotesChange,
        onWithdrawerSelected = viewModel::onWithdrawerSelected,
        onRegister = viewModel::onRegister,
        onDismissSuccess = viewModel::onDismissSuccess,
        onCreateProduct = onCreateProduct,
        onDismissNotFound = viewModel::onDismissNotFound
    )
}

/** Stateless: salida de producto con vista previa del reparto por vencimiento (FEFO). */
@Composable
fun ExitScreen(
    state: ExitUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onProductSelected: (Product) -> Unit,
    onBarcodeScanned: (String) -> Unit,
    onLotSelected: (Long?) -> Unit,
    onReasonSelected: (MovementReason) -> Unit,
    onQuantityChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onWithdrawerSelected: (Long) -> Unit,
    onRegister: () -> Unit,
    onDismissSuccess: () -> Unit,
    onCreateProduct: (String) -> Unit,
    onDismissNotFound: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showScanner by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.exit_title), onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Producto ----
            item { Section(stringResource(R.string.exit_section_product)) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.query, onValueChange = onQueryChange, singleLine = true,
                        label = { Text(stringResource(R.string.entry_search_product)) },
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(onClick = { showScanner = true }) { Text(stringResource(R.string.scan_button)) }
                }
            }
            state.notFoundCode?.let { code ->
                item {
                    Column {
                        Text(stringResource(R.string.scan_not_found, code), color = MaterialTheme.colorScheme.error)
                        Row {
                            TextButton(onClick = { onCreateProduct(code) }) { Text(stringResource(R.string.scan_create_product)) }
                            TextButton(onClick = onDismissNotFound) { Text(stringResource(R.string.ok)) }
                        }
                    }
                }
            }
            if (state.selectedProduct == null) {
                items(state.results.size, key = { "result-${state.results[it].id}" }) { index ->
                    val product = state.results[index]
                    ListItem(
                        modifier = Modifier.clickable { onProductSelected(product) },
                        headlineContent = { Text(product.name) },
                        supportingContent = { Text(stringResource(R.string.product_codes, product.sku, product.barcode ?: product.internalCode.orEmpty())) }
                    )
                }
            }

            if (state.selectedProduct != null) {
                // ---- Motivo ----
                item { HorizontalDivider() }
                item { Section(stringResource(R.string.exit_section_reason)) }
                item {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EXIT_REASONS.forEach { reason ->
                            FilterChip(
                                selected = reason == state.reason,
                                onClick = { onReasonSelected(reason) },
                                label = { Text(stringResource(reason.labelRes())) }
                            )
                        }
                    }
                }

                // ---- Lote ----
                item { Section(stringResource(R.string.exit_section_lot)) }
                if (state.isDispensing) {
                    item { LotOption(selected = state.selectedLotId == null, onClick = { onLotSelected(null) }, title = stringResource(R.string.exit_lot_auto), subtitle = stringResource(R.string.exit_available, state.dispensableStock)) }
                }
                items(state.lots.size, key = { "lot-${state.lots[it].id}" }) { index ->
                    val lot = state.lots[index]
                    LotOption(
                        selected = state.selectedLotId == lot.id,
                        onClick = { onLotSelected(lot.id) },
                        title = stringResource(R.string.lot_line, lot.lotNumber, lot.stock),
                        subtitle = stringResource(R.string.lot_expires, lot.expiryDate.formatDate())
                    )
                }

                // ---- Cantidad + vista previa ----
                item {
                    OutlinedTextField(
                        value = state.quantity, onValueChange = onQuantityChange, singleLine = true,
                        label = { Text(stringResource(R.string.exit_quantity)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                state.plan?.let { plan ->
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.exit_plan_title), style = MaterialTheme.typography.labelLarge)
                            plan.forEach { Text(stringResource(R.string.exit_plan_line, it.lotNumber, it.quantity)) }
                        }
                    }
                }

                // ---- Quién retira ----
                item { Section(stringResource(R.string.exit_section_withdrawer)) }
                if (state.users.isEmpty()) {
                    item { Text(stringResource(R.string.exit_no_users), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.users.forEach { user ->
                                FilterChip(
                                    selected = user.id == state.withdrawerId,
                                    onClick = { onWithdrawerSelected(user.id) },
                                    label = { Text(user.name) }
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = state.notes, onValueChange = onNotesChange,
                        label = { Text(stringResource(R.string.exit_notes)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                state.error?.let { error ->
                    item { Text(exitErrorText(error, state.errorAvailable), color = MaterialTheme.colorScheme.error) }
                }
                item {
                    Button(onClick = onRegister, enabled = !state.isSubmitting, modifier = Modifier.fillMaxWidth()) {
                        if (state.isSubmitting) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text(stringResource(R.string.exit_register))
                    }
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

    state.success?.let { success ->
        AlertDialog(
            onDismissRequest = onDismissSuccess,
            confirmButton = { TextButton(onClick = onDismissSuccess) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.exit_success_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.exit_success_message, success.movementCount, success.remainingStock))
                    if (success.belowMinimum) Text(stringResource(R.string.exit_success_low), color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun LotOption(selected: Boolean, onClick: () -> Unit, title: String, subtitle: String) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
