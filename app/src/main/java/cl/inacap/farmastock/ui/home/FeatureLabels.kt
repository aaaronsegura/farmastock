package cl.inacap.farmastock.ui.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector
import cl.inacap.farmastock.R
import cl.inacap.farmastock.domain.model.Feature
import cl.inacap.farmastock.domain.model.Role

@StringRes
fun Feature.labelRes(): Int = when (this) {
    Feature.PRODUCTS -> R.string.feature_products
    Feature.ENTRY -> R.string.feature_entry
    Feature.EXIT -> R.string.feature_exit
    Feature.STOCK_QUERY -> R.string.feature_stock_query
    Feature.LOT_TRACE -> R.string.feature_lot_trace
    Feature.ALERTS -> R.string.feature_alerts
    Feature.ALTERNATIVES -> R.string.feature_alternatives
    Feature.USERS -> R.string.feature_users
    Feature.REPORTS -> R.string.feature_reports
}

fun Feature.icon(): ImageVector = when (this) {
    Feature.PRODUCTS -> Icons.Filled.Inventory2
    Feature.ENTRY -> Icons.Filled.Download
    Feature.EXIT -> Icons.Filled.Upload
    Feature.STOCK_QUERY -> Icons.Filled.Search
    Feature.LOT_TRACE -> Icons.Filled.History
    Feature.ALERTS -> Icons.Filled.Warning
    Feature.ALTERNATIVES -> Icons.Filled.SwapHoriz
    Feature.USERS -> Icons.Filled.Group
    Feature.REPORTS -> Icons.Filled.Assessment
}

@StringRes
fun Role.labelRes(): Int = when (this) {
    Role.ADMINISTRADOR -> R.string.role_admin
    Role.QUIMICO_FARMACEUTICO -> R.string.role_qf
    Role.BODEGUERO -> R.string.role_warehouse
}
