package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.inacap.farmastock.domain.model.AlertStatus
import cl.inacap.farmastock.domain.model.AlertType
import java.time.Instant

/** ALERTA: stock mínimo, quiebre o vencimiento; estado PENDIENTE o ATENDIDA (Fase 4). */
@Entity(
    tableName = "alerta",
    foreignKeys = [
        ForeignKey(ProductEntity::class, ["id_producto"], ["id_producto"], onDelete = ForeignKey.CASCADE),
        ForeignKey(LotEntity::class, ["id_lote"], ["id_lote"], onDelete = ForeignKey.CASCADE),
        ForeignKey(UserEntity::class, parentColumns = ["id_usuario"], childColumns = ["id_usuario_atiende"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("id_producto"), Index("id_lote"), Index("id_usuario_atiende"), Index("estado")]
)
data class AlertEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_alerta") val id: Long = 0,
    @ColumnInfo(name = "id_producto") val productId: Long,
    @ColumnInfo(name = "id_lote") val lotId: Long?,
    @ColumnInfo(name = "tipo") val type: AlertType,
    @ColumnInfo(name = "estado") val status: AlertStatus = AlertStatus.PENDIENTE,
    @ColumnInfo(name = "fecha_generada") val generatedAt: Instant,
    @ColumnInfo(name = "id_usuario_atiende") val handledById: Long? = null
)
