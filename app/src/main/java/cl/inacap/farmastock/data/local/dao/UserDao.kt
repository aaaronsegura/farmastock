package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import cl.inacap.farmastock.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Upsert
    suspend fun upsert(user: UserEntity)

    @Upsert
    suspend fun upsertAll(users: List<UserEntity>)

    @Query("SELECT * FROM usuario ORDER BY activo DESC, nombre")
    fun observeAll(): Flow<List<UserEntity>>

    /** Para elegir "quién retira" en una salida (HU-03). */
    @Query("SELECT * FROM usuario WHERE activo = 1 ORDER BY nombre")
    fun observeActive(): Flow<List<UserEntity>>
}
