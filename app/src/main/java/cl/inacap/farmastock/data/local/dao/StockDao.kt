package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import cl.inacap.farmastock.data.local.entity.MovementEntity
import cl.inacap.farmastock.domain.error.InsufficientStockException
import cl.inacap.farmastock.domain.error.LotNotFoundException
import cl.inacap.farmastock.domain.model.MovementType

enum class ApplyResult { APPLIED, DUPLICATE }

/**
 * Único punto que modifica stock. Registrar el movimiento y ajustar el lote ocurren en UNA transacción:
 *  - uuid repetido  -> DUPLICATE, no cambia nada (idempotencia, RNF-08)
 *  - salida > stock -> lanza [InsufficientStockException] y la transacción se revierte (stock >= 0)
 */
@Dao
abstract class StockDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertMovement(movement: MovementEntity): Long

    @Query("UPDATE lote SET stock_actual = stock_actual + :qty WHERE id_lote = :lotId")
    abstract suspend fun increaseStock(lotId: Long, qty: Int): Int

    @Query("UPDATE lote SET stock_actual = stock_actual - :qty WHERE id_lote = :lotId AND stock_actual >= :qty")
    abstract suspend fun decreaseStock(lotId: Long, qty: Int): Int

    @Query("SELECT stock_actual FROM lote WHERE id_lote = :lotId")
    abstract suspend fun currentStock(lotId: Long): Int?

    @Transaction
    open suspend fun applyMovement(movement: MovementEntity): ApplyResult {
        require(movement.quantity > 0) { "La cantidad debe ser mayor que cero" }

        // IGNORE devuelve -1 cuando el uuid_cliente ya existe.
        if (insertMovement(movement) == -1L) return ApplyResult.DUPLICATE

        val updatedRows = when (movement.type) {
            MovementType.ENTRADA -> increaseStock(movement.lotId, movement.quantity)
            MovementType.SALIDA -> decreaseStock(movement.lotId, movement.quantity)
        }
        if (updatedRows == 0) {
            val available = currentStock(movement.lotId) ?: throw LotNotFoundException(movement.lotId)
            throw InsufficientStockException(movement.lotId, available, movement.quantity)
        }
        return ApplyResult.APPLIED
    }
}
