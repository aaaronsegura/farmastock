package cl.inacap.farmastock.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import cl.inacap.farmastock.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

data class ProductStockRow(
    @Embedded val product: ProductEntity,
    @ColumnInfo(name = "stock_total") val totalStock: Int
)

@Dao
interface ProductDao {
    /** Falla si SKU o códigos ya existen (índices únicos). */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Update
    suspend fun update(product: ProductEntity)

    @Query("SELECT * FROM producto WHERE id_producto = :id")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM producto WHERE sku = :sku LIMIT 1")
    suspend fun findBySku(sku: String): ProductEntity?

    /** Resuelve un escaneo: código de barras estándar o código interno (RF-05, RF-09). */
    @Query("SELECT * FROM producto WHERE codigo_barras = :code OR codigo_interno = :code LIMIT 1")
    suspend fun findByCode(code: String): ProductEntity?

    /** Lista con stock total (suma de lotes). Consulta vacía = todos. Búsqueda por nombre, SKU o código. */
    @Query(
        """
        SELECT p.*, COALESCE(SUM(l.stock_actual), 0) AS stock_total
        FROM producto p
        LEFT JOIN lote l ON l.id_producto = p.id_producto
        WHERE p.activo = 1 AND (
            :query = '' OR p.nombre LIKE '%' || :query || '%' OR p.sku LIKE '%' || :query || '%'
            OR p.codigo_barras = :query OR p.codigo_interno = :query
        )
        GROUP BY p.id_producto
        ORDER BY p.nombre
        """
    )
    fun observeWithStock(query: String): Flow<List<ProductStockRow>>
}
