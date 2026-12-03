package cl.inacap.farmastock.ui.trace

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
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.SyncStatus
import cl.inacap.farmastock.ui.components.FarmaTopBar
import cl.inacap.farmastock.ui.components.formatDate
import cl.inacap.farmastock.ui.components.labelRes
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.systemDefault())

@Composable
fun LotDetailRoute(onBack: () -> Unit, viewModel: LotDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LotDetailScreen(state = state, onBack = onBack)
}

@Composable
fun LotDetailScreen(state: LotDetailUiState, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val info = state.info
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = info?.let { stringResource(R.string.trace_detail_title, it.lot.lotNumber) } ?: "", onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (info != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(info.product.name, style = MaterialTheme.typography.titleLarge)
                        Text(stringResource(R.string.lot_expires, info.lot.expiryDate.formatDate()))
                        if (info.lot.stock > 0) Text(stringResource(R.string.trace_in_warehouse, info.lot.stock), color = MaterialTheme.colorScheme.error)
                        else Text(stringResource(R.string.trace_not_in_warehouse), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Text(stringResource(R.string.trace_history_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
            if (state.history.isEmpty()) {
                item { Text(stringResource(R.string.trace_history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(state.history, key = { it.movement.id }) { detail ->
                val m = detail.movement
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(
                                R.string.movement_line,
                                stringResource(if (m.type == MovementType.ENTRADA) R.string.movement_entry else R.string.movement_exit),
                                m.quantity,
                                stringResource(m.reason.labelRes())
                            ),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(timeFormatter.format(m.timestamp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        detail.registeredByName?.let { Text(stringResource(R.string.movement_by, it), style = MaterialTheme.typography.bodySmall) }
                        detail.withdrawnByName?.let { Text(stringResource(R.string.movement_withdrawn_by, it), style = MaterialTheme.typography.bodySmall) }
                        m.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(
                            stringResource(
                                when (m.syncStatus) {
                                    SyncStatus.PENDING -> R.string.movement_pending_sync
                                    SyncStatus.SYNCED -> R.string.movement_synced
                                    SyncStatus.FAILED -> R.string.movement_failed
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (m.syncStatus == SyncStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
