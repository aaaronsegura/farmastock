package cl.inacap.farmastock.ui.navigation

import kotlinx.serialization.Serializable

/** Rutas tipadas (Navigation 2.8+). Cada sprint agrega las suyas. */
sealed interface Route {
    @Serializable data object Home : Route

    // Sprint 2
    @Serializable data object ProductList : Route
    /** productId null = producto nuevo; scannedCode = código escaneado que no existía. */
    @Serializable data class ProductForm(val productId: Long? = null, val scannedCode: String? = null) : Route
    @Serializable data object Entry : Route

    // Sprint 3
    @Serializable data object StockQuery : Route
    @Serializable data class StockDetail(val productId: Long) : Route
    @Serializable data object Exit : Route
    @Serializable data object LotTrace : Route
    @Serializable data class LotDetail(val lotId: Long) : Route

    // Sprint 4
    @Serializable data object Alerts : Route
    @Serializable data object Sync : Route
    /** productId null = el usuario elige el producto sin stock dentro de la pantalla. */
    @Serializable data class Alternatives(val productId: Long? = null) : Route
    @Serializable data object Reports : Route
    @Serializable data object Users : Route
}
