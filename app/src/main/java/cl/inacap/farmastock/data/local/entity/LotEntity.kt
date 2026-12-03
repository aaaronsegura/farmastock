package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * LOTE: existencia concreta de un producto. El par (producto, número de lote) es único.
 * stock_actual nunca debe ser negativo: se garantiza en [StockDao] con un UPDATE condicional.
 */
@Entity(
    tableName = "lote",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id_producto"],
            childColumns = ["id_producto"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["id_producto", "numero_lote"], unique = true),
        Index(value = ["numero_lote"]),
        Index(value = ["fecha_vencimiento"])
    ]
)
data class LotEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_lote") val id: Long = 0,
    @ColumnInfo(name = "id_producto") val productId: Long,
    @ColumnInfo(name = "numero_lote") val lotNumber: String,
    @ColumnInfo(name = "fecha_vencimiento") val expiryDate: LocalDate,
    @ColumnInfo(name = "precio_unitario") val unitPrice: Long,
    @ColumnInfo(name = "stock_actual") val stock: Int = 0
)
