package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.inacap.farmastock.data.local.entity.TherapeuticAlternativeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlternativeDao {
    @Query(
        """
        SELECT p.*, COALESCE(SUM(l.stock_actual), 0) AS stock_total
        FROM alternativa_terapeutica a
        JOIN producto p ON p.id_producto = a.id_producto_alt
        LEFT JOIN lote l ON l.id_producto = p.id_producto
        WHERE a.id_producto = :productId AND p.activo = 1
        GROUP BY p.id_producto
        ORDER BY p.nombre
        """
    )
    fun observe(productId: Long): Flow<List<ProductStockRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(alternative: TherapeuticAlternativeEntity): Long

    @Query("DELETE FROM alternativa_terapeutica WHERE id_producto = :productId AND id_producto_alt = :alternativeId")
    suspend fun delete(productId: Long, alternativeId: Long)
}
