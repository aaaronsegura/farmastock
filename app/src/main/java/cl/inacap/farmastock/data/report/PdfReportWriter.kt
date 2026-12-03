package cl.inacap.farmastock.data.report

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import cl.inacap.farmastock.domain.model.ReportTable
import java.io.OutputStream

/** PDF A4 horizontal con encabezado celeste repetido en cada página, columnas proporcionales y número de página. */
object PdfReportWriter {

    private const val PAGE_W = 842 // A4 horizontal en puntos
    private const val PAGE_H = 595
    private const val MARGIN = 32f
    private const val ROW_H = 17f
    private const val CELL_PAD = 4f

    private val celeste = Color.parseColor("#0277BD")
    private val celesteClaro = Color.parseColor("#EAF5FB")

    fun write(table: ReportTable, out: OutputStream) {
        val doc = PdfDocument()
        val widths = columnWidths(table)

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = celeste; textSize = 17f; typeface = Typeface.DEFAULT_BOLD }
        val subtitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; textSize = 9.5f }
        val head = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 9f; typeface = Typeface.DEFAULT_BOLD }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 8.5f }
        val fill = Paint().apply { style = Paint.Style.FILL }
        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.GRAY; textSize = 8f }

        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun startPage() {
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            val canvas = page!!.canvas
            y = MARGIN
            if (pageNumber == 1) {
                canvas.drawText(table.title, MARGIN, y + 14f, title)
                y += 22f
                canvas.drawText(table.subtitle, MARGIN, y + 8f, subtitle)
                y += 22f
            }
            // Encabezado de la tabla
            fill.color = celeste
            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + ROW_H, fill)
            var x = MARGIN
            table.headers.forEachIndexed { c, h ->
                drawCell(canvas, h, x, y, widths[c], head, rightAlign = c in table.numericColumns)
                x += widths[c]
            }
            y += ROW_H
        }

        fun finishPage() {
            val p = page ?: return
            p.canvas.drawText("Página $pageNumber", PAGE_W - MARGIN - 50f, PAGE_H - 16f, footer)
            p.canvas.drawText("FarmaStock · Farmacia X", MARGIN, PAGE_H - 16f, footer)
            doc.finishPage(p)
            page = null
        }

        startPage()
        table.rows.forEachIndexed { index, row ->
            if (y + ROW_H > PAGE_H - MARGIN) {
                finishPage()
                startPage()
            }
            val canvas = page!!.canvas
            if (index % 2 == 1) {
                fill.color = celesteClaro
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + ROW_H, fill)
            }
            var x = MARGIN
            table.headers.indices.forEach { c ->
                drawCell(canvas, row.getOrElse(c) { "" }, x, y, widths[c], body, rightAlign = c in table.numericColumns)
                x += widths[c]
            }
            y += ROW_H
        }
        if (table.rows.isEmpty()) {
            page!!.canvas.drawText("Sin datos para mostrar.", MARGIN, y + 14f, body)
        }
        finishPage()

        doc.writeTo(out)
        doc.close()
    }

    /** Ancho proporcional al contenido más largo de cada columna (acotado), repartido en el ancho útil. */
    private fun columnWidths(table: ReportTable): List<Float> {
        val usable = PAGE_W - 2 * MARGIN
        val weights = table.headers.indices.map { c ->
            val longest = (listOf(table.headers[c]) + table.rows.map { it.getOrElse(c) { "" } }).maxOf { it.length }
            longest.coerceIn(6, 32).toFloat()
        }
        val total = weights.sum()
        return weights.map { it / total * usable }
    }

    /** Recorta con "…" lo que no cabe en la celda. */
    private fun drawCell(
        canvas: android.graphics.Canvas, text: String, x: Float, y: Float, width: Float, paint: Paint, rightAlign: Boolean
    ) {
        val available = width - 2 * CELL_PAD
        var shown = text
        if (paint.measureText(shown) > available) {
            val count = paint.breakText(shown, true, available - paint.measureText("…"), null)
            shown = shown.take(count.coerceAtLeast(0)) + "…"
        }
        val tx = if (rightAlign) x + width - CELL_PAD - paint.measureText(shown) else x + CELL_PAD
        canvas.drawText(shown, tx, y + ROW_H - 5f, paint)
    }
}
