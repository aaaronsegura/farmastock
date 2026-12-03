package cl.inacap.farmastock.domain.importer

import cl.inacap.farmastock.domain.model.ImportError
import cl.inacap.farmastock.domain.model.ImportErrorType
import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.isValidBarcode

data class ParsedRow(
    val line: Int,
    val draft: ProductDraft,
    /** false si la celda venía vacía: al actualizar un producto existente se conserva su valor. */
    val hasType: Boolean,
    val hasMinStock: Boolean
)

data class ParsedCsv(val rows: List<ParsedRow>, val errors: List<ImportError>)

/**
 * Lee el catálogo desde CSV (coma o punto y coma, como exporta Excel en Chile).
 * Columnas: sku, nombre (obligatorias); codigo_barras, tipo (BE|MARCA, vacío = BE), stock_minimo, descripcion.
 */
object ProductCsvParser {

    fun parse(raw: String): ParsedCsv {
        val lines = raw.removePrefix("\uFEFF").lines()
        val headerIdx = lines.indexOfFirst { it.isNotBlank() }
        if (headerIdx == -1) return ParsedCsv(emptyList(), listOf(ImportError(1, ImportErrorType.MISSING_COLUMNS)))

        val headerLine = lines[headerIdx]
        val delimiter = if (headerLine.count { it == ';' } > headerLine.count { it == ',' }) ';' else ','
        val columns = splitLine(headerLine, delimiter).mapIndexed { i, name -> normalize(name) to i }.toMap()
        if ("sku" !in columns || "nombre" !in columns) {
            return ParsedCsv(emptyList(), listOf(ImportError(headerIdx + 1, ImportErrorType.MISSING_COLUMNS)))
        }

        val rows = mutableListOf<ParsedRow>()
        val errors = mutableListOf<ImportError>()

        for (i in headerIdx + 1 until lines.size) {
            if (lines[i].isBlank()) continue
            val lineNumber = i + 1
            val cells = splitLine(lines[i], delimiter)
            fun cell(name: String) = columns[name]?.let { cells.getOrNull(it) }?.trim().orEmpty()

            val sku = cell("sku")
            val name = cell("nombre")
            val barcode = cell("codigo_barras")
            val typeText = cell("tipo").uppercase()
            val minText = cell("stock_minimo")

            val error = when {
                sku.isEmpty() -> ImportErrorType.SKU_EMPTY
                name.isEmpty() -> ImportErrorType.NAME_EMPTY
                typeText.isNotEmpty() && typeText != "BE" && typeText != "MARCA" -> ImportErrorType.TYPE_INVALID
                minText.isNotEmpty() && (minText.toIntOrNull()?.let { it < 0 } ?: true) -> ImportErrorType.MIN_STOCK_INVALID
                barcode.isNotEmpty() && !isValidBarcode(barcode) -> ImportErrorType.BARCODE_INVALID
                else -> null
            }
            if (error != null) {
                errors += ImportError(lineNumber, error)
                continue
            }

            rows += ParsedRow(
                line = lineNumber,
                draft = ProductDraft(
                    sku = sku,
                    barcode = barcode.ifEmpty { null },
                    internalCode = null,
                    name = name,
                    description = cell("descripcion").ifEmpty { null },
                    type = if (typeText == "MARCA") ProductType.MARCA else ProductType.BE,
                    minStock = minText.toIntOrNull() ?: 0
                ),
                hasType = typeText.isNotEmpty(),
                hasMinStock = minText.isNotEmpty()
            )
        }
        return ParsedCsv(rows, errors)
    }

    private fun normalize(header: String) = header.trim().lowercase().replace(' ', '_')

    /** Separa una línea respetando comillas ("a;b" y comillas dobles escapadas). */
    private fun splitLine(line: String, delimiter: Char): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> { sb.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                c == delimiter && !inQuotes -> { out.add(sb.toString()); sb.clear() }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }
}
