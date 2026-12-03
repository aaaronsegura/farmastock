package cl.inacap.farmastock.ui.reports

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.ReportFile
import cl.inacap.farmastock.domain.model.ReportFormat
import cl.inacap.farmastock.domain.model.ReportType
import cl.inacap.farmastock.ui.components.FarmaTopBar
import java.io.File

@Composable
fun ReportsRoute(onBack: () -> Unit, viewModel: ReportsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.reports_share)
    LaunchedEffect(Unit) {
        viewModel.generated.collect { file -> share(context, file, chooserTitle) }
    }
    ReportsScreen(state = state, onBack = onBack, onGenerate = viewModel::onGenerate)
}

@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onBack: () -> Unit,
    onGenerate: (ReportType, ReportFormat) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { FarmaTopBar(title = stringResource(R.string.reports_title), onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isGenerating) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(stringResource(R.string.reports_generating), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (state.error) {
                item { Text(stringResource(R.string.reports_error), color = MaterialTheme.colorScheme.error) }
            }
            item { ReportCard(R.string.reports_inventory, R.string.reports_inventory_desc, !state.isGenerating) { onGenerate(ReportType.INVENTORY, it) } }
            item { ReportCard(R.string.reports_expiry, R.string.reports_expiry_desc, !state.isGenerating) { onGenerate(ReportType.EXPIRY, it) } }
            item { ReportCard(R.string.reports_movements, R.string.reports_movements_desc, !state.isGenerating) { onGenerate(ReportType.MOVEMENTS, it) } }
        }
    }
}

@Composable
private fun ReportCard(@StringRes title: Int, @StringRes description: Int, enabled: Boolean, onFormat: (ReportFormat) -> Unit) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(description), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onFormat(ReportFormat.PDF) }, enabled = enabled) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                    Text(stringResource(R.string.reports_pdf), modifier = Modifier.padding(start = 6.dp))
                }
                FilledTonalButton(onClick = { onFormat(ReportFormat.EXCEL) }, enabled = enabled) {
                    Icon(Icons.Filled.TableChart, contentDescription = null)
                    Text(stringResource(R.string.reports_excel), modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}

/** Abre el menú de compartir (WhatsApp, correo, Drive...). El archivo se entrega por FileProvider. */
private fun share(context: Context, file: ReportFile, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(file.path))
    val send = Intent(Intent.ACTION_SEND).apply {
        type = file.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, title))
}
