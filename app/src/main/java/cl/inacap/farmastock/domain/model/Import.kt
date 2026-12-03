package cl.inacap.farmastock.domain.model

enum class ImportErrorType {
    MISSING_COLUMNS, SKU_EMPTY, NAME_EMPTY, TYPE_INVALID, MIN_STOCK_INVALID, BARCODE_INVALID, CODE_CONFLICT
}

data class ImportError(val line: Int, val type: ImportErrorType)

data class ImportSummary(val created: Int, val updated: Int, val errors: List<ImportError>)
