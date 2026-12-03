package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import cl.inacap.farmastock.data.local.entity.ProviderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderDao {
    /** IGNORE: el nombre es único, así que repetir la siembra no duplica. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(providers: List<ProviderEntity>)

    @Query("SELECT * FROM proveedor WHERE activo = 1 ORDER BY nombre")
    fun observeActive(): Flow<List<ProviderEntity>>
}
