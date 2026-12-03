package cl.inacap.farmastock.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val DEFAULT_EXPIRY_ALERT_DAYS = 90

/** Una condición de alerta vigente. [stock] es el del producto (quiebre/mínimo) o el del lote (vencimiento). */
data class AlertItem(
    val type: AlertType,
    val product: Product,
    val lot: Lot?,
    val stock: Int,
    /** Días hasta vencer; negativo = ya vencido. Solo en VENCIMIENTO. */
    val daysToExpiry: Long?
) {
    val key: String get() = alertKey(type, product.id, lot?.id)
    val isExpired: Boolean get() = type == AlertType.VENCIMIENTO && (daysToExpiry ?: 0) < 0
}

fun alertKey(type: AlertType, productId: Long, lotId: Long?) = "${type.name}:$productId:${lotId ?: 0}"

/**
 * RF-07: calcula las alertas a partir del estado actual. Regla: un stock mínimo en 0 significa "sin alerta de stock".
 * Quiebre = sin existencias; mínimo = existencias <= stock mínimo; vencimiento = lote con stock que vence dentro de
 * [warnDays] días (o ya vencido).
 */
fun computeAlerts(
    products: List<ProductWithStock>,
    expiringLots: List<LotInfo>,
    today: LocalDate,
    warnDays: Int
): List<AlertItem> {
    val limit = today.plusDays(warnDays.toLong())

    val stockAlerts = products
        .filter { it.product.active && it.product.minStock > 0 }
        .mapNotNull { row ->
            when {
                row.totalStock <= 0 -> AlertItem(AlertType.QUIEBRE, row.product, null, row.totalStock, null)
                row.totalStock <= row.product.minStock -> AlertItem(AlertType.STOCK_MINIMO, row.product, null, row.totalStock, null)
                else -> null
            }
        }

    val expiryAlerts = expiringLots
        .filter { it.product.active && it.lot.stock > 0 && !it.lot.expiryDate.isAfter(limit) }
        .map { info ->
            AlertItem(
                type = AlertType.VENCIMIENTO,
                product = info.product,
                lot = info.lot,
                stock = info.lot.stock,
                daysToExpiry = ChronoUnit.DAYS.between(today, info.lot.expiryDate)
            )
        }

    return (stockAlerts + expiryAlerts).sortedWith(
        compareBy<AlertItem> { it.priority() }
            .thenBy { it.daysToExpiry ?: Long.MAX_VALUE }
            .thenBy { it.product.name }
    )
}

/** Más urgente primero: vencido, quiebre, por vencer, bajo el mínimo. */
private fun AlertItem.priority(): Int = when {
    isExpired -> 0
    type == AlertType.QUIEBRE -> 1
    type == AlertType.VENCIMIENTO -> 2
    else -> 3
}
