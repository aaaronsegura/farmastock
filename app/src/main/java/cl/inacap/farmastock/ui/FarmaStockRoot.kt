package cl.inacap.farmastock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cl.inacap.farmastock.ui.login.LoginRoute
import cl.inacap.farmastock.ui.navigation.MainNavHost

@Composable
fun FarmaStockRoot(viewModel: RootViewModel = hiltViewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val current = session
    if (current == null) {
        LoginRoute()
    } else {
        MainNavHost(session = current, onLogout = viewModel::logout)
    }
}
