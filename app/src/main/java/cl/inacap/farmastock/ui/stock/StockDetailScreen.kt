package cl.inacap.farmastock.ui.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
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
import cl.inacap.farmastock.domain.model.ExpiryStatus
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.formatClp
import cl.inacap.farmastock.ui.components.formatDate

@Composable
fun StockDetailRoute(onBack: () -> Unit, onOpenLot: (Long) -> Unit, viewModel: StockDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StockDetailScreen(state = state, onBack = onBack, onLotClick = onOpenLot)
}

@Composable
fun StockDetailScreen(
    state: StockDetailUiState,
    onBack: () -> Unit,
    onLotClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = state.product?.name ?: stringResource(R.string.stock_detail_title), onBack = onBack) }
    ) { padding ->
        val product = state.product
        if (product == null) {
            if (!state.isLoading) Text(stringResource(R.string.product_not_found), modifier = Modifier.padding(padding).padding(16.dp))
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.stock_total, state.totalStock),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (product.minStock > 0 && state.totalStock <= product.minStock) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(stringResource(R.string.stock_minimum, product.minStock), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.product_codes, product.sku, product.barcode ?: product.internalCode.orEmpty()),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item { Text(stringResource(R.string.stock_lots_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
            if (state.lots.isEmpty()) {
                item { Text(stringResource(R.string.stock_no_lots), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(state.lots, key = { it.lot.id }) { row ->
                ElevatedCard(onClick = { onLotClick(row.lot.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.lot_line, row.lot.lotNumber, row.lot.stock), style = MaterialTheme.typography.titleMedium)
                        val date = row.lot.expiryDate.formatDate()
                        when (row.status) {
                            ExpiryStatus.EXPIRED -> Text(stringResource(R.string.lot_expired, date), color = MaterialTheme.colorScheme.error)
                            ExpiryStatus.SOON -> Text(stringResource(R.string.lot_expiring_soon, date), color = MaterialTheme.colorScheme.tertiary)
                            ExpiryStatus.OK -> Text(stringResource(R.string.lot_expires, date), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            stringResource(R.string.lot_price, row.lot.unitPrice.formatClp()),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
