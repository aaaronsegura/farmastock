package cl.inacap.farmastock.domain

import cl.inacap.farmastock.domain.model.AlertType
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.model.computeAlerts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AlertComputationTest {
    private val today = LocalDate.of(2026, 11, 13)

    private fun product(id: Long, min: Int, active: Boolean = true) = Product(
        id = id, sku = "SKU$id", barcode = null, internalCode = null, name = "P$id",
        description = null, type = ProductType.values().first(), minStock = min, active = active
    )

    private fun lot(id: Long, productId: Long, days: Long, stock: Int) =
        Lot(id, productId, "L$id", today.plusDays(days), 100, stock)

    @Test fun `sin existencias genera quiebre`() {
        val alerts = computeAlerts(listOf(ProductWithStock(product(1, 5), 0)), emptyList(), today, 90)
        assertEquals(listOf(AlertType.QUIEBRE), alerts.map { it.type })
    }

    @Test fun `en el minimo genera stock minimo`() {
        val alerts = computeAlerts(listOf(ProductWithStock(product(1, 5), 5)), emptyList(), today, 90)
        assertEquals(listOf(AlertType.STOCK_MINIMO), alerts.map { it.type })
    }

    @Test fun `minimo cero significa sin alerta`() {
        assertTrue(computeAlerts(listOf(ProductWithStock(product(1, 0), 0)), emptyList(), today, 90).isEmpty())
    }

    @Test fun `producto inactivo no alerta`() {
        assertTrue(computeAlerts(listOf(ProductWithStock(product(1, 5, active = false), 0)), emptyList(), today, 90).isEmpty())
    }

    @Test fun `lote por vencer y vencido alertan, lote lejano o sin stock no`() {
        val p = product(1, 0)
        val lots = listOf(
            LotInfo(lot(1, 1, 30, 10), p),
            LotInfo(lot(2, 1, -3, 4), p),
            LotInfo(lot(3, 1, 400, 10), p),
            LotInfo(lot(4, 1, 10, 0), p)
        )
        val alerts = computeAlerts(emptyList(), lots, today, 90)
        assertEquals(setOf(1L, 2L), alerts.mapNotNull { it.lot?.id }.toSet())
        assertTrue(alerts.first { it.lot?.id == 2L }.isExpired)
    }
}
