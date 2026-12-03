package cl.inacap.farmastock.ui.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.CorrectionResult
import cl.inacap.farmastock.domain.model.FailedMovement
import cl.inacap.farmastock.ui.components.FarmaTopBar

@Composable
fun SyncRoute(onBack: () -> Unit, viewModel: SyncViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SyncScreen(
        state = state,
        onBack = onBack,
        onSyncNow = viewModel::onSyncNow,
        onCorrect = viewModel::onCorrect,
        onCorrectionShown = viewModel::onCorrectionShown
    )
}

@Composable
fun SyncScreen(
    state: SyncUiState,
    onBack: () -> Unit,
    onSyncNow: () -> Unit,
    onCorrect: (FailedMovement) -> Unit,
    onCorrectionShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.sync_title), onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (state.pending > 0) stringResource(R.string.sync_pending, state.pending) else stringResource(R.string.sync_all_done),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(stringResource(R.string.sync_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Button(onClick = onSyncNow) { Text(stringResource(R.string.sync_now)) }
                        if (state.syncRequested) {
                            Text(stringResource(R.string.sync_requested), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            if (state.failed.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.sync_failed_title, state.failed.size), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        Text(stringResource(R.string.sync_failed_help), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(state.failed, key = { it.uuid }) { movement ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.sync_failed_line, movement.productName, movement.quantity, movement.lotNumber),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        movement.error?.let {
                            Text(stringResource(R.string.sync_error_detail, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        OutlinedButton(onClick = { onCorrect(movement) }) { Text(stringResource(R.string.sync_correct)) }
                    }
                }
            }
        }
    }

    state.correction?.let { result ->
        AlertDialog(
            onDismissRequest = onCorrectionShown,
            confirmButton = { TextButton(onClick = onCorrectionShown) { Text(stringResource(R.string.ok)) } },
            text = {
                Text(
                    stringResource(
                        when (result) {
                            CorrectionResult.SUCCESS -> R.string.sync_correct_ok
                            CorrectionResult.INSUFFICIENT_STOCK -> R.string.sync_correct_insufficient
                            CorrectionResult.NOT_FOUND, CorrectionResult.NOT_AUTHENTICATED -> R.string.sync_correct_failed
                        }
                    )
                )
            }
        )
    }
}
