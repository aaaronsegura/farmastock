package cl.inacap.farmastock.domain

import cl.inacap.farmastock.domain.model.ExpiryStatus
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.expiryStatus
import cl.inacap.farmastock.domain.model.planAllocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ExitPlanningTest {
    private val today = LocalDate.of(2026, 10, 15)

    private fun lot(id: Long, number: String, expiry: LocalDate, stock: Int) =
        Lot(id, 1, number, expiry, 1000, stock)

    @Test fun saleElLoteQueVenceAntes() {
        val lots = listOf(
            lot(1, "TARDE", today.plusMonths(12), 50),
            lot(2, "PRONTO", today.plusMonths(2), 50)
        )
        val plan = planAllocation(lots, 10, today)!!
        assertEquals(listOf("PRONTO"), plan.map { it.lotNumber })
        assertEquals(10, plan.single().quantity)
    }

    @Test fun repartePedidoEnVariosLotes() {
        val lots = listOf(
            lot(1, "A", today.plusMonths(1), 6),
            lot(2, "B", today.plusMonths(3), 20)
        )
        val plan = planAllocation(lots, 10, today)!!
        assertEquals(listOf("A" to 6, "B" to 4), plan.map { it.lotNumber to it.quantity })
    }

    @Test fun nuncaDispensaLotesVencidosNiSinStock() {
        val lots = listOf(
            lot(1, "VENCIDO", today.minusDays(1), 100),
            lot(2, "VACIO", today.plusMonths(1), 0),
            lot(3, "BUENO", today.plusMonths(5), 3)
        )
        assertEquals(listOf("BUENO"), planAllocation(lots, 3, today)!!.map { it.lotNumber })
        assertNull(planAllocation(lots, 4, today)) // el vencido no cuenta como stock
    }

    @Test fun cantidadNoPositivaNoTienePlan() {
        assertNull(planAllocation(listOf(lot(1, "A", today.plusDays(10), 5)), 0, today))
    }

    @Test fun estadoDeVencimiento() {
        assertEquals(ExpiryStatus.EXPIRED, expiryStatus(today.minusDays(1), today))
        assertEquals(ExpiryStatus.SOON, expiryStatus(today.plusDays(90), today))
        assertEquals(ExpiryStatus.OK, expiryStatus(today.plusDays(91), today))
        assertEquals(ExpiryStatus.SOON, expiryStatus(today, today)) // vence hoy: aún es dispensable
    }
}
