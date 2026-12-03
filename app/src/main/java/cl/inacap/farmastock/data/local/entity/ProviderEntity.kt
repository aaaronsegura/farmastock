package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** PROVEEDOR: MEDIVEN, PROVEFARMA, ÑUÑOA, CENABAST. */
@Entity(tableName = "proveedor", indices = [Index(value = ["nombre"], unique = true)])
data class ProviderEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_proveedor") val id: Long = 0,
    @ColumnInfo(name = "nombre") val name: String,
    @ColumnInfo(name = "activo") val active: Boolean = true
)
