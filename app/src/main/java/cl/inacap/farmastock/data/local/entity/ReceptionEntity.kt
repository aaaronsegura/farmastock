package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant

/** RECEPCION: agrupa las entradas de un pedido (proveedor, quién recibe, guía de despacho). */
@Entity(
    tableName = "recepcion",
    foreignKeys = [
        ForeignKey(ProviderEntity::class, ["id_proveedor"], ["id_proveedor"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(UserEntity::class, ["id_usuario"], ["id_usuario"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [Index("id_proveedor"), Index("id_usuario")]
)
data class ReceptionEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_recepcion") val id: Long = 0,
    @ColumnInfo(name = "id_proveedor") val providerId: Long,
    @ColumnInfo(name = "id_usuario") val userId: Long,
    @ColumnInfo(name = "fecha_hora") val timestamp: Instant,
    @ColumnInfo(name = "n_documento") val documentNumber: String?
)
