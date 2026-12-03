package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import cl.inacap.farmastock.data.local.entity.LotEntity
import cl.inacap.farmastock.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

data class LotWithProduct(
    @Embedded val lot: LotEntity,
    @Relation(parentColumn = "id_producto", entityColumn = "id_producto")
    val product: ProductEntity
)

/** El stock de un lote NO se modifica aquí: solo [StockDao] lo cambia, junto con el movimiento. */
@Dao
interface LotDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(lot: LotEntity): Long

    @Query("SELECT * FROM lote WHERE id_producto = :productId AND numero_lote = :lotNumber")
    suspend fun findByProductAndNumber(productId: Long, lotNumber: String): LotEntity?

    /** Lotes con existencias ordenados por vencimiento más próximo (FEFO, sugerencia en salidas). */
    @Query(
        "SELECT * FROM lote WHERE id_producto = :productId AND stock_actual > 0 ORDER BY fecha_vencimiento ASC"
    )
    fun observeAvailableByProduct(productId: Long): Flow<List<LotEntity>>

    @Query("SELECT COALESCE(SUM(stock_actual), 0) FROM lote WHERE id_producto = :productId")
    fun observeTotalStock(productId: Long): Flow<Int>

    @Query("SELECT * FROM lote WHERE id_producto = :productId ORDER BY fecha_vencimiento ASC")
    fun observeByProduct(productId: Long): Flow<List<LotEntity>>

    @Query("SELECT * FROM lote WHERE id_producto = :productId ORDER BY fecha_vencimiento ASC")
    suspend fun getByProduct(productId: Long): List<LotEntity>

    @Query("SELECT COALESCE(SUM(stock_actual), 0) FROM lote WHERE id_producto = :productId")
    suspend fun getTotalStock(productId: Long): Int

    @androidx.room.Transaction
    @Query("SELECT * FROM lote WHERE id_lote = :lotId")
    fun observeWithProduct(lotId: Long): Flow<LotWithProduct?>

    /** Lotes con existencias que vencen hasta [limitEpochDay] (incluye los ya vencidos): base de las alertas. */
    @androidx.room.Transaction
    @Query("SELECT * FROM lote WHERE stock_actual > 0 AND fecha_vencimiento <= :limitEpochDay ORDER BY fecha_vencimiento ASC")
    fun observeExpiring(limitEpochDay: Long): Flow<List<LotWithProduct>>

    @androidx.room.Transaction
    @Query("SELECT * FROM lote ORDER BY id_producto, fecha_vencimiento ASC")
    suspend fun getAllWithProduct(): List<LotWithProduct>

    /** Trazabilidad: busca por número de lote (RF-08, HU-12). */
    @androidx.room.Transaction
    @Query("SELECT * FROM lote WHERE numero_lote LIKE '%' || :query || '%' ORDER BY fecha_vencimiento ASC")
    fun searchByLotNumber(query: String): Flow<List<LotWithProduct>>
}
