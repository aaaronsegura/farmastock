package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** ALTERNATIVA_TERAPEUTICA: relación producto → alternativa (ej. ranitidina → famotidina). */
@Entity(
    tableName = "alternativa_terapeutica",
    primaryKeys = ["id_producto", "id_producto_alt"],
    foreignKeys = [
        ForeignKey(ProductEntity::class, ["id_producto"], ["id_producto"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ProductEntity::class, parentColumns = ["id_producto"], childColumns = ["id_producto_alt"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("id_producto_alt")]
)
data class TherapeuticAlternativeEntity(
    @ColumnInfo(name = "id_producto") val productId: Long,
    @ColumnInfo(name = "id_producto_alt") val alternativeProductId: Long,
    @ColumnInfo(name = "observacion") val notes: String? = null
)
