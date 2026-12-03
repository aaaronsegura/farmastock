package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.inacap.farmastock.domain.model.Role

/**
 * USUARIO (Figura 7). El id lo asigna el servidor. La clave nunca se guarda en el dispositivo:
 * el hash vive solo en el servidor.
 */
@Entity(tableName = "usuario", indices = [Index(value = ["correo"], unique = true)])
data class UserEntity(
    @PrimaryKey @ColumnInfo(name = "id_usuario") val id: Long,
    @ColumnInfo(name = "nombre") val name: String,
    @ColumnInfo(name = "correo") val email: String,
    @ColumnInfo(name = "rol") val role: Role,
    @ColumnInfo(name = "activo") val active: Boolean = true
)
