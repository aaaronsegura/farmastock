package cl.inacap.farmastock.data.report

import android.content.Context
import cl.inacap.farmastock.domain.model.ReportFile
import cl.inacap.farmastock.domain.model.ReportFormat
import cl.inacap.farmastock.domain.model.ReportTable
import cl.inacap.farmastock.domain.repository.ReportExporter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.Normalizer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** Escribe el informe en la caché de la app y lo comparte vía FileProvider (no necesita permisos de almacenamiento). */
class ReportExporterImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ReportExporter {

    override suspend fun export(table: ReportTable, format: ReportFormat): ReportFile = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > ONE_DAY_MS }?.forEach { it.delete() }

        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
        val extension = if (format == ReportFormat.PDF) "pdf" else "xlsx"
        val fileName = "farmastock_${slug(table.title)}_$stamp.$extension"
        val file = File(dir, fileName)
        file.outputStream().use { out ->
            if (format == ReportFormat.PDF) PdfReportWriter.write(table, out) else XlsxWriter.write(table, out)
        }
        ReportFile(
            path = file.absolutePath,
            fileName = fileName,
            mimeType = if (format == ReportFormat.PDF) "application/pdf"
            else "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    }

    private fun slug(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')

    private companion object {
        const val ONE_DAY_MS = 24L * 60 * 60 * 1000
    }
}
