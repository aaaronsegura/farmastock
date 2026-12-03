package cl.inacap.farmastock.ui.trace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.formatDate

@Composable
fun LotTraceRoute(onBack: () -> Unit, onOpenLot: (Long) -> Unit, viewModel: LotTraceViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LotTraceScreen(state = state, onBack = onBack, onQueryChange = viewModel::onQueryChange, onLotClick = onOpenLot)
}

/** RF-08 / HU-12: ante una alerta sanitaria del ISP, ¿está este lote en bodega y qué pasó con él? */
@Composable
fun LotTraceScreen(
    state: LotTraceUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onLotClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.trace_title), onBack = onBack) }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = state.query, onValueChange = onQueryChange, singleLine = true,
                label = { Text(stringResource(R.string.trace_search)) },
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            when {
                state.query.isBlank() -> Hint(stringResource(R.string.trace_hint))
                state.results.isEmpty() -> Hint(stringResource(R.string.trace_no_results))
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(state.results, key = { it.lot.id }) { info ->
                        ListItem(
                            modifier = Modifier.clickable { onLotClick(info.lot.id) },
                            overlineContent = { Text(stringResource(R.string.lot_line, info.lot.lotNumber, info.lot.stock)) },
                            headlineContent = { Text(info.product.name) },
                            supportingContent = {
                                Column {
                                    Text(stringResource(R.string.lot_expires, info.lot.expiryDate.formatDate()))
                                    if (info.lot.stock > 0) Text(stringResource(R.string.trace_in_warehouse, info.lot.stock), color = MaterialTheme.colorScheme.error)
                                    else Text(stringResource(R.string.trace_not_in_warehouse), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}
