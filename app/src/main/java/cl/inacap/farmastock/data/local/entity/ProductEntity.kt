package cl.inacap.farmastock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.inacap.farmastock.domain.model.ProductType

/**
 * PRODUCTO (catálogo, ~250 SKU). SKU, código de barras y código interno son únicos.
 * SQLite permite varios NULL en un índice único, así que un producto puede tener solo uno de los dos códigos.
 * La regla "al menos un código es obligatorio" se valida en el caso de uso.
 */
@Entity(
    tableName = "producto",
    indices = [
        Index(value = ["sku"], unique = true),
        Index(value = ["codigo_barras"], unique = true),
        Index(value = ["codigo_interno"], unique = true),
        Index(value = ["nombre"])
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id_producto") val id: Long = 0,
    @ColumnInfo(name = "sku") val sku: String,
    @ColumnInfo(name = "codigo_barras") val barcode: String?,
    @ColumnInfo(name = "codigo_interno") val internalCode: String?,
    @ColumnInfo(name = "nombre") val name: String,
    @ColumnInfo(name = "descripcion") val description: String?,
    @ColumnInfo(name = "tipo") val type: ProductType,
    @ColumnInfo(name = "stock_minimo") val minStock: Int,
    @ColumnInfo(name = "activo") val active: Boolean = true
)
