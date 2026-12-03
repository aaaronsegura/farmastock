package cl.inacap.farmastock.data.repository

import cl.inacap.farmastock.data.local.dao.LotDao
import cl.inacap.farmastock.data.local.dao.MovementDao
import cl.inacap.farmastock.data.local.dao.ParameterDao
import cl.inacap.farmastock.data.local.dao.ProductDao
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.domain.model.DEFAULT_EXPIRY_ALERT_DAYS
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.ReportTable
import cl.inacap.farmastock.domain.model.ReportType
import cl.inacap.farmastock.domain.model.SyncStatus
import cl.inacap.farmastock.domain.repository.ReportRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class ReportRepositoryImpl @Inject constructor(
    private val productDao: ProductDao,
    private val lotDao: LotDao,
    private val movementDao: MovementDao,
    private val parameterDao: ParameterDao,
    private val clock: Clock
) : ReportRepository {

    private val dateFmt = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

    override suspend fun build(type: ReportType): ReportTable = when (type) {
        ReportType.INVENTORY -> inventory()
        ReportType.EXPIRY -> expiry()
        ReportType.MOVEMENTS -> movements()
    }

    private fun subtitle(extra: String) = "Farmacia X · generado el ${LocalDateTime.now(clock).format(dateTimeFmt)} · $extra"

    private suspend fun inventory(): ReportTable {
        val products = productDao.observeWithStock("").first().map { it.toDomain() }
        val lotsByProduct = lotDao.getAllWithProduct().map { it.toDomain() }.groupBy { it.product.id }

        val rows = mutableListOf<List<String>>()
        var totalUnits = 0L
        var totalValue = 0L
        products.forEach { item ->
            val p = item.product
            val lots = lotsByProduct[p.id].orEmpty()
            if (lots.isEmpty()) {
                rows += listOf(p.name, p.sku, typeLabel(p.type), "-", "-", "0", "0", "0", p.minStock.toString())
            }
            lots.forEach { info ->
                val value = info.lot.stock.toLong() * info.lot.unitPrice
                totalUnits += info.lot.stock
                totalValue += value
                rows += listOf(
                    p.name, p.sku, typeLabel(p.type), info.lot.lotNumber, info.lot.expiryDate.format(dateFmt),
                    info.lot.stock.toString(), info.lot.unitPrice.toString(), value.toString(), p.minStock.toString()
                )
            }
        }
        rows += listOf("TOTAL", "", "", "", "", totalUnits.toString(), "", totalValue.toString(), "")

        return ReportTable(
            title = "Inventario actual",
            subtitle = subtitle("${products.size} productos · valor en CLP"),
            headers = listOf("Producto", "SKU", "Tipo", "Lote", "Vencimiento", "Stock", "Precio unit.", "Valor", "Stock mín."),
            rows = rows,
            numericColumns = setOf(5, 6, 7, 8)
        )
    }

    private suspend fun expiry(): ReportTable {
        val days = parameterDao.observe("dias_alerta_vencimiento").first()?.toIntOrNull() ?: DEFAULT_EXPIRY_ALERT_DAYS
        val today = LocalDate.now(clock)
        val lots = lotDao.observeExpiring(today.plusDays(days.toLong()).toEpochDay()).first().map { it.toDomain() }
        val rows = lots.map { info ->
            val left = ChronoUnit.DAYS.between(today, info.lot.expiryDate)
            listOf(
                info.product.name, info.product.sku, info.lot.lotNumber, info.lot.expiryDate.format(dateFmt),
                left.toString(), info.lot.stock.toString(), if (left < 0) "VENCIDO" else "Por vencer"
            )
        }
        return ReportTable(
            title = "Productos por vencer",
            subtitle = subtitle("lotes con stock que vencen en $days días o menos"),
            headers = listOf("Producto", "SKU", "Lote", "Vencimiento", "Días", "Stock", "Estado"),
            rows = rows,
            numericColumns = setOf(4, 5)
        )
    }

    private suspend fun movements(): ReportTable {
        val since = LocalDate.now(clock).minusDays(30).atStartOfDay(ZoneId.systemDefault()).toInstant()
        val rows = movementDao.getForReport(since).map { r ->
            val m = r.movement
            listOf(
                m.timestamp.atZone(ZoneId.systemDefault()).format(dateTimeFmt),
                if (m.type == MovementType.ENTRADA) "Entrada" else "Salida",
                reasonLabel(m.reason),
                m.quantity.toString(),
                r.productName,
                r.lotNumber,
                r.registeredByName.orEmpty(),
                r.withdrawnByName.orEmpty(),
                when (m.syncStatus) {
                    SyncStatus.SYNCED -> "Sincronizado"
                    SyncStatus.PENDING -> "Pendiente"
                    SyncStatus.FAILED -> "Rechazado"
                }
            )
        }
        return ReportTable(
            title = "Movimientos últimos 30 días",
            subtitle = subtitle("${rows.size} movimientos"),
            headers = listOf("Fecha", "Tipo", "Motivo", "Cantidad", "Producto", "Lote", "Registró", "Retiró", "Estado"),
            rows = rows,
            numericColumns = setOf(3)
        )
    }

    private fun typeLabel(type: ProductType) = if (type == ProductType.BE) "BE" else "Marca"

    private fun reasonLabel(reason: MovementReason) = when (reason) {
        MovementReason.RECEPCION_PROVEEDOR -> "Recepción de proveedor"
        MovementReason.VENTA_LIBRE -> "Venta libre"
        MovementReason.RECETA_SIMPLE -> "Receta simple"
        MovementReason.RECETA_RETENIDA -> "Receta retenida"
        MovementReason.RECETA_CHEQUE -> "Receta cheque"
        MovementReason.RETIRO_ALERTA_ISP -> "Retiro alerta ISP"
        MovementReason.MERMA_VENCIMIENTO -> "Merma por vencimiento"
        MovementReason.DEVOLUCION_PROVEEDOR -> "Devolución a proveedor"
        MovementReason.CORRECCION -> "Corrección"
    }
}
