package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import cl.inacap.farmastock.data.local.entity.ParameterEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParameterDao {
    @Query("SELECT valor FROM parametro WHERE clave = :key")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun upsert(parameter: ParameterEntity)
}
