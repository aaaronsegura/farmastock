package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** PARAMETRO: valores configurables (ej. dias_alerta_vencimiento). */
@Entity(tableName = "parametro")
data class ParameterEntity(
    @PrimaryKey @ColumnInfo(name = "clave") val key: String,
    @ColumnInfo(name = "valor") val value: String
)
