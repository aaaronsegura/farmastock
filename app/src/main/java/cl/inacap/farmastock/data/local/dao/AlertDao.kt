package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cl.inacap.farmastock.data.local.entity.AlertEntity
import kotlinx.coroutines.flow.Flow

/** Solo guarda las alertas ATENDIDAS: las vigentes se calculan en vivo desde el stock y los lotes. */
@Dao
interface AlertDao {
    @Query("SELECT * FROM alerta WHERE estado = 'ATENDIDA'")
    fun observeHandled(): Flow<List<AlertEntity>>

    @Query("SELECT * FROM alerta WHERE estado = 'ATENDIDA'")
    suspend fun getHandled(): List<AlertEntity>

    @Insert
    suspend fun insert(alert: AlertEntity): Long

    @Query("DELETE FROM alerta WHERE id_alerta IN (:ids)")
    suspend fun delete(ids: List<Long>)
}
