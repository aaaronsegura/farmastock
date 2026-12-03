package cl.inacap.farmastock.domain.model

data class Provider(val id: Long, val name: String)

data class ProductWithStock(val product: Product, val totalStock: Int) {
    /** Bajo o en el mínimo configurado (un mínimo 0 significa "sin alerta"). */
    val isBelowMinimum: Boolean get() = product.minStock > 0 && totalStock <= product.minStock
}

/** Datos editables de un producto. */
data class ProductDraft(
    val sku: String,
    val barcode: String?,
    val internalCode: String?,
    val name: String,
    val description: String?,
    val type: ProductType,
    val minStock: Int
)

enum class ProductFormError {
    SKU_REQUIRED, NAME_REQUIRED, CODE_REQUIRED, BARCODE_INVALID, MIN_STOCK_INVALID
}

sealed interface SaveProductResult {
    data class Success(val productId: Long) : SaveProductResult
    data class Invalid(val errors: Set<ProductFormError>) : SaveProductResult
    data object DuplicateSku : SaveProductResult
    data object DuplicateCode : SaveProductResult
}

enum class UpsertOutcome { CREATED, UPDATED, CODE_CONFLICT }

private val BARCODE_REGEX = Regex("^\\d{8,14}$")

/** Reglas de RF-02: SKU y nombre obligatorios; al menos un código; código de barras = 8 a 14 dígitos. */
fun validateProductDraft(draft: ProductDraft): Set<ProductFormError> = buildSet {
    if (draft.sku.isBlank()) add(ProductFormError.SKU_REQUIRED)
    if (draft.name.isBlank()) add(ProductFormError.NAME_REQUIRED)
    if (draft.barcode == null && draft.internalCode == null) add(ProductFormError.CODE_REQUIRED)
    if (draft.barcode != null && !BARCODE_REGEX.matches(draft.barcode)) add(ProductFormError.BARCODE_INVALID)
    if (draft.minStock < 0) add(ProductFormError.MIN_STOCK_INVALID)
}

fun isValidBarcode(value: String): Boolean = BARCODE_REGEX.matches(value)
