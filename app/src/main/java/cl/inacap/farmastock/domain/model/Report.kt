package cl.inacap.farmastock.domain.model

enum class ReportType { INVENTORY, EXPIRY, MOVEMENTS }
enum class ReportFormat { PDF, EXCEL }

/** Tabla lista para volcar a PDF o Excel. Las columnas numéricas se alinean a la derecha y son números en Excel. */
data class ReportTable(
    val title: String,
    val subtitle: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val numericColumns: Set<Int> = emptySet()
)

data class ReportFile(val path: String, val mimeType: String, val fileName: String)
