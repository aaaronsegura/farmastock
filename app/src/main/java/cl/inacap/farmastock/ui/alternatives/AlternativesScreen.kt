package cl.inacap.farmastock.ui.alternatives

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.repository.AddAlternativeResult
import cl.inacap.farmastock.ui.components.FarmaTopBar

@Composable
fun AlternativesRoute(onBack: () -> Unit, viewModel: AlternativesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlternativesScreen(
        state = state,
        onBack = onBack,
        onQueryChange = viewModel::onQueryChange,
        onProductSelected = viewModel::onProductSelected,
        onChangeProduct = viewModel::onChangeProduct,
        onAddQueryChange = viewModel::onAddQueryChange,
        onAdd = viewModel::onAdd,
        onRemove = viewModel::onRemove
    )
}

/** CU-09: ante un quiebre, la QF consulta (y mantiene) las alternativas terapéuticas con su stock. */
@Composable
fun AlternativesScreen(
    state: AlternativesUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onProductSelected: (Product) -> Unit,
    onChangeProduct: () -> Unit,
    onAddQueryChange: (String) -> Unit,
    onAdd: (Product) -> Unit,
    onRemove: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.alt_title), onBack = onBack) }
    ) { padding ->
        val product = state.product
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (product == null) {
                item {
                    OutlinedTextField(
                        value = state.query, onValueChange = onQueryChange, singleLine = true,
                        label = { Text(stringResource(R.string.alt_pick_product)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(state.results, key = { "pick-${it.id}" }) { result ->
                    ListItem(
                        modifier = Modifier.clickable { onProductSelected(result) },
                        headlineContent = { Text(result.name) },
                        supportingContent = { Text(stringResource(R.string.product_codes, result.sku, result.barcode ?: result.internalCode.orEmpty())) }
                    )
                }
            } else {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.alt_for, product.name), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(stringResource(R.string.alt_current_stock, state.productStock), color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            TextButton(onClick = onChangeProduct) { Text(stringResource(R.string.alt_change_product)) }
                        }
                    }
                }

                if (state.alternatives.isEmpty()) {
                    item { Text(stringResource(R.string.alt_none), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                items(state.alternatives, key = { "alt-${it.product.id}" }) { alt ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(alt.product.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    stringResource(R.string.product_stock, alt.totalStock),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (alt.totalStock <= 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { onRemove(alt.product) }) { Text(stringResource(R.string.alt_remove)) }
                        }
                    }
                }

                item { HorizontalDivider() }
                item { Text(stringResource(R.string.alt_add_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                item {
                    OutlinedTextField(
                        value = state.addQuery, onValueChange = onAddQueryChange, singleLine = true,
                        label = { Text(stringResource(R.string.alt_add_search)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                state.lastResult?.let { result ->
                    item {
                        Text(
                            stringResource(if (result == AddAlternativeResult.ADDED) R.string.alt_added else R.string.alt_already),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                items(state.addResults, key = { "add-${it.id}" }) { result ->
                    ListItem(
                        modifier = Modifier.clickable { onAdd(result) },
                        headlineContent = { Text(result.name) },
                        supportingContent = { Text(stringResource(R.string.product_codes, result.sku, result.barcode ?: result.internalCode.orEmpty())) }
                    )
                }
            }
        }
    }
}
