package cl.inacap.farmastock.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.inacap.farmastock.domain.model.Feature
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.ui.entry.EntryRoute
import cl.inacap.farmastock.ui.exit.ExitRoute
import cl.inacap.farmastock.ui.alerts.AlertsRoute
import cl.inacap.farmastock.ui.alternatives.AlternativesRoute
import cl.inacap.farmastock.ui.home.HomeRoute
import cl.inacap.farmastock.ui.reports.ReportsRoute
import cl.inacap.farmastock.ui.sync.SyncRoute
import cl.inacap.farmastock.ui.users.UsersRoute
import cl.inacap.farmastock.ui.products.ProductFormRoute
import cl.inacap.farmastock.ui.products.ProductListRoute
import cl.inacap.farmastock.ui.stock.StockDetailRoute
import cl.inacap.farmastock.ui.stock.StockQueryRoute
import cl.inacap.farmastock.ui.trace.LotDetailRoute
import cl.inacap.farmastock.ui.trace.LotTraceRoute

/** Grafo de la app autenticada. El login queda fuera: la sesión decide qué se muestra. */
@Composable
fun MainNavHost(
    session: Session,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val createProductFromScan: (String) -> Unit = { code -> navController.navigate(Route.ProductForm(scannedCode = code)) }

    NavHost(navController = navController, startDestination = Route.Home, modifier = modifier) {
        composable<Route.Home> {
            HomeRoute(
                session = session,
                onFeatureClick = { feature -> navController.openFeature(feature) },
                onOpenSync = { navController.navigate(Route.Sync) },
                onLogout = onLogout
            )
        }

        // ---- Sprint 2 ----
        composable<Route.ProductList> {
            ProductListRoute(
                onBack = { navController.popBackStack() },
                onAddProduct = { navController.navigate(Route.ProductForm()) },
                onEditProduct = { id -> navController.navigate(Route.ProductForm(productId = id)) }
            )
        }
        composable<Route.ProductForm> { ProductFormRoute(onBack = { navController.popBackStack() }) }
        composable<Route.Entry> {
            EntryRoute(onBack = { navController.popBackStack() }, onCreateProduct = createProductFromScan)
        }

        // ---- Sprint 3 ----
        composable<Route.StockQuery> {
            StockQueryRoute(
                onBack = { navController.popBackStack() },
                onOpenProduct = { id -> navController.navigate(Route.StockDetail(id)) },
                onCreateProduct = createProductFromScan
            )
        }
        composable<Route.StockDetail> {
            StockDetailRoute(
                onBack = { navController.popBackStack() },
                onOpenLot = { id -> navController.navigate(Route.LotDetail(id)) }
            )
        }
        composable<Route.Exit> {
            ExitRoute(onBack = { navController.popBackStack() }, onCreateProduct = createProductFromScan)
        }
        composable<Route.LotTrace> {
            LotTraceRoute(
                onBack = { navController.popBackStack() },
                onOpenLot = { id -> navController.navigate(Route.LotDetail(id)) }
            )
        }
        composable<Route.LotDetail> { LotDetailRoute(onBack = { navController.popBackStack() }) }

        // ---- Sprint 4 ----
        composable<Route.Alerts> {
            AlertsRoute(
                onBack = { navController.popBackStack() },
                onOpenLot = { id -> navController.navigate(Route.LotDetail(id)) },
                onOpenAlternatives = { id -> navController.navigate(Route.Alternatives(id)) }
            )
        }
        composable<Route.Sync> { SyncRoute(onBack = { navController.popBackStack() }) }
        composable<Route.Alternatives> { AlternativesRoute(onBack = { navController.popBackStack() }) }
        composable<Route.Reports> { ReportsRoute(onBack = { navController.popBackStack() }) }
        composable<Route.Users> { UsersRoute(onBack = { navController.popBackStack() }) }
    }
}

private fun NavController.openFeature(feature: Feature) {
    when (feature) {
        Feature.PRODUCTS -> navigate(Route.ProductList)
        Feature.ENTRY -> navigate(Route.Entry)
        Feature.EXIT -> navigate(Route.Exit)
        Feature.STOCK_QUERY -> navigate(Route.StockQuery)
        Feature.LOT_TRACE -> navigate(Route.LotTrace)
        Feature.ALERTS -> navigate(Route.Alerts)
        Feature.ALTERNATIVES -> navigate(Route.Alternatives())
        Feature.REPORTS -> navigate(Route.Reports)
        Feature.USERS -> navigate(Route.Users)
    }
}
