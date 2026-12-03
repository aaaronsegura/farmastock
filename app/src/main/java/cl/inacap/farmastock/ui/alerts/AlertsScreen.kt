package cl.inacap.farmastock.ui.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.AlertItem
import cl.inacap.farmastock.domain.model.AlertType
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.formatDate
import cl.inacap.farmastock.ui.theme.FarmaStockTheme
import java.time.LocalDate

@Composable
fun AlertsRoute(
    onBack: () -> Unit,
    onOpenLot: (Long) -> Unit,
    onOpenAlternatives: (Long) -> Unit,
    viewModel: AlertsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlertsScreen(
        state = state,
        onBack = onBack,
        onHandled = viewModel::onHandled,
        onWarnDaysChange = viewModel::onWarnDaysChange,
        onOpenLot = onOpenLot,
        onOpenAlternatives = onOpenAlternatives
    )
}

@Composable
fun AlertsScreen(
    state: AlertsUiState,
    onBack: () -> Unit,
    onHandled: (AlertItem) -> Unit,
    onWarnDaysChange: (Int) -> Unit,
    onOpenLot: (Long) -> Unit,
    onOpenAlternatives: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.alerts_title), onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.alerts_warn_days, state.warnDays),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onWarnDaysChange(-15) }) { Text("−15") }
                    TextButton(onClick = { onWarnDaysChange(15) }) { Text("+15") }
                }
            }
            if (state.alerts.isEmpty()) {
                item {
                    Column(
                        Modifier.fillMaxWidth().padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                        Text(stringResource(R.string.alerts_empty), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            items(state.alerts, key = { it.key }) { item ->
                AlertCard(item, onHandled = { onHandled(item) }, onOpenLot = onOpenLot, onOpenAlternatives = onOpenAlternatives)
            }
        }
    }
}

@Composable
private fun AlertCard(
    item: AlertItem,
    onHandled: () -> Unit,
    onOpenLot: (Long) -> Unit,
    onOpenAlternatives: (Long) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val (container, accent) = when {
        item.isExpired || item.type == AlertType.QUIEBRE -> scheme.errorContainer to scheme.error
        item.type == AlertType.VENCIMIENTO -> scheme.tertiaryContainer to scheme.tertiary
        else -> scheme.primaryContainer to scheme.primary
    }

    Card(colors = CardDefaults.cardColors(containerColor = container), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = when {
                    item.type == AlertType.QUIEBRE -> stringResource(R.string.alert_out)
                    item.type == AlertType.STOCK_MINIMO -> stringResource(R.string.alert_low, item.stock, item.product.minStock)
                    item.isExpired -> stringResource(R.string.alert_expired_days, -(item.daysToExpiry ?: 0).toInt())
                    (item.daysToExpiry ?: 0) == 0L -> stringResource(R.string.alert_expires_today)
                    else -> stringResource(R.string.alert_expires_in, (item.daysToExpiry ?: 0).toInt())
                },
                style = MaterialTheme.typography.labelLarge,
                color = accent
            )
            Text(item.product.name, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            item.lot?.let { lot ->
                Text(
                    stringResource(R.string.alert_lot_detail, lot.lotNumber, lot.stock, lot.expiryDate.formatDate()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onHandled) { Text(stringResource(R.string.alert_handle)) }
                if (item.lot != null) {
                    OutlinedButton(onClick = { onOpenLot(item.lot.id) }) { Text(stringResource(R.string.alert_view_lot)) }
                } else {
                    OutlinedButton(onClick = { onOpenAlternatives(item.product.id) }) { Text(stringResource(R.string.alert_alternatives)) }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AlertsPreview() {
    val product = Product(1, "S1", "7800000000011", null, "Aciclovir 200 mg", null, ProductType.BE, 10, true)
    FarmaStockTheme {
        AlertsScreen(
            state = AlertsUiState(
                alerts = listOf(
                    AlertItem(AlertType.VENCIMIENTO, product, Lot(1, 1, "L-001", LocalDate.now().minusDays(3), 100, 12), 12, -3),
                    AlertItem(AlertType.QUIEBRE, product, null, 0, null),
                    AlertItem(AlertType.STOCK_MINIMO, product, null, 6, null)
                )
            ),
            onBack = {}, onHandled = {}, onWarnDaysChange = {}, onOpenLot = {}, onOpenAlternatives = {}
        )
    }
}
