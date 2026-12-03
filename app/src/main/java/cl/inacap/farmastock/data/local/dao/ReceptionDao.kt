package cl.inacap.farmastock.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import cl.inacap.farmastock.data.local.entity.ReceptionEntity

@Dao
interface ReceptionDao {
    @Insert
    suspend fun insert(reception: ReceptionEntity): Long
}
