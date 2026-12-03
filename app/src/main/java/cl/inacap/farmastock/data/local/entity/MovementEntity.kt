package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.SyncStatus
import java.time.Instant

/**
 * MOVIMIENTO: registro inmutable de una entrada o salida. Es además la cola de sincronización offline (RNF-08):
 * nace con [clientUuid] único y estado PENDING; al sincronizar pasa a SYNCED. Un error se corrige con un
 * movimiento inverso, nunca editando este registro.
 */
@Entity(
    tableName = "movimiento",
    foreignKeys = [
        ForeignKey(LotEntity::class, ["id_lote"], ["id_lote"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(UserEntity::class, parentColumns = ["id_usuario"], childColumns = ["id_usuario_registra"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(UserEntity::class, parentColumns = ["id_usuario"], childColumns = ["id_usuario_retira"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(ReceptionEntity::class, ["id_recepcion"], ["id_recepcion"], onDelete = ForeignKey.RESTRICT)
    ],
    indices = [
        Index(value = ["uuid_cliente"], unique = true),
        Index("id_lote"),
        Index("id_usuario_registra"),
        Index("id_usuario_retira"),
        Index("id_recepcion"),
        Index("estado_sync"),
        Index("fecha_hora")
    ]
)
data class MovementEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_movimiento") val id: Long = 0,
    @ColumnInfo(name = "uuid_cliente") val clientUuid: String,
    @ColumnInfo(name = "id_lote") val lotId: Long,
    @ColumnInfo(name = "tipo") val type: MovementType,
    @ColumnInfo(name = "motivo") val reason: MovementReason,
    @ColumnInfo(name = "cantidad") val quantity: Int,
    @ColumnInfo(name = "fecha_hora") val timestamp: Instant,
    @ColumnInfo(name = "id_usuario_registra") val registeredById: Long,
    @ColumnInfo(name = "id_usuario_retira") val withdrawnById: Long? = null,
    @ColumnInfo(name = "id_recepcion") val receptionId: Long? = null,
    @ColumnInfo(name = "observacion") val notes: String? = null,
    @ColumnInfo(name = "estado_sync") val syncStatus: SyncStatus = SyncStatus.PENDING,
    @ColumnInfo(name = "fecha_hora_sync") val syncedAt: Instant? = null,
    @ColumnInfo(name = "error_sync") val syncError: String? = null,
    /** uuid del movimiento rechazado por el servidor que esta corrección anula (versión 2 de la base). */
    @ColumnInfo(name = "corrige_uuid") val correctsUuid: String? = null
)
