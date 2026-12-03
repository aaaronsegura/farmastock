package cl.inacap.farmastock.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.Feature
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.features
import cl.inacap.farmastock.ui.theme.FarmaStockTheme

@Composable
fun HomeRoute(
    session: Session,
    onFeatureClick: (Feature) -> Unit,
    onOpenSync: () -> Unit,
    onLogout: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AskNotificationPermission()
    HomeScreen(
        session = session,
        state = state,
        onFeatureClick = onFeatureClick,
        onOpenSync = onOpenSync,
        onLogout = onLogout
    )
}

/** Android 13+ exige pedir el permiso de notificaciones; se pide al entrar si aún no está concedido. */
@Composable
private fun AskNotificationPermission() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!granted) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/** Stateless: cabecera celeste con el estado del día y una cuadrícula de accesos según el rol. */
@Composable
fun HomeScreen(
    session: Session,
    state: HomeUiState,
    onFeatureClick: (Feature) -> Unit,
    onOpenSync: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val features = session.user.role.features()
    val showAlerts = Feature.ALERTS in features

    Scaffold(modifier = modifier) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onLogout) { Text(stringResource(R.string.logout)) }
                    }
                    Text(
                        stringResource(R.string.home_greeting, session.user.name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        stringResource(session.user.role.labelRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (showAlerts) {
                            if (state.alertCount > 0) {
                                StatusChip(
                                    text = stringResource(R.string.home_status_alerts, state.alertCount),
                                    icon = Icons.Filled.Warning,
                                    warning = true,
                                    onClick = { onFeatureClick(Feature.ALERTS) }
                                )
                            } else {
                                StatusChip(stringResource(R.string.home_status_no_alerts), Icons.Filled.CheckCircle, onClick = { onFeatureClick(Feature.ALERTS) })
                            }
                        }
                        when {
                            state.failedSync > 0 -> StatusChip(stringResource(R.string.home_status_failed, state.failedSync), Icons.Filled.Warning, warning = true, onClick = onOpenSync)
                            state.pendingSync > 0 -> StatusChip(stringResource(R.string.home_status_pending, state.pendingSync), Icons.Filled.Sync, onClick = onOpenSync)
                            else -> StatusChip(stringResource(R.string.home_status_synced), Icons.Filled.CheckCircle, onClick = onOpenSync)
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(features, key = { it.name }) { feature ->
                    FeatureCard(
                        feature = feature,
                        badge = if (feature == Feature.ALERTS) state.alertCount else 0,
                        onClick = { onFeatureClick(feature) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    warning: Boolean = false
) {
    AssistChip(
        onClick = onClick,
        label = { Text(text) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (warning) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
            labelColor = if (warning) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
            leadingIconContentColor = if (warning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        )
    )
}

@Composable
private fun FeatureCard(feature: Feature, badge: Int, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().aspectRatio(1.1f)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                BadgedBox(badge = { if (badge > 0) Badge { Text(if (badge > 99) "99+" else badge.toString()) } }) {
                    Icon(feature.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Text(stringResource(feature.labelRes()), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    FarmaStockTheme {
        HomeScreen(
            session = Session("t", User(2, "Químico Demo", "qf@farmaciax.cl", Role.QUIMICO_FARMACEUTICO)),
            state = HomeUiState(alertCount = 4, pendingSync = 2),
            onFeatureClick = {}, onOpenSync = {}, onLogout = {}
        )
    }
}
