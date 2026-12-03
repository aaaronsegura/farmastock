package cl.inacap.farmastock.domain.error

/** Una salida dejaría el stock del lote bajo cero (regla: stock_actual >= 0). */
class InsufficientStockException(
    val lotId: Long,
    val available: Int,
    val requested: Int
) : Exception("Stock insuficiente en lote $lotId: disponible=$available, solicitado=$requested")

class LotNotFoundException(val lotId: Long) : Exception("Lote $lotId no existe")

class InvalidCredentialsException : Exception("Credenciales inválidas")
