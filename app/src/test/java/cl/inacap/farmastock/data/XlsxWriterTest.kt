package cl.inacap.farmastock.data

import cl.inacap.farmastock.data.report.XlsxWriter
import cl.inacap.farmastock.domain.model.ReportTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

class XlsxWriterTest {
    @Test fun `columnas tipo excel`() {
        assertEquals("A", XlsxWriter.column(0))
        assertEquals("Z", XlsxWriter.column(25))
        assertEquals("AA", XlsxWriter.column(26))
    }

    @Test fun `el archivo es un zip con las partes requeridas`() {
        val out = ByteArrayOutputStream()
        XlsxWriter.write(ReportTable("T", "S", listOf("A", "B"), listOf(listOf("x & y", "5")), setOf(1)), out)
        val names = mutableListOf<String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { z ->
            generateSequence { z.nextEntry }.forEach { names += it.name }
        }
        assertTrue(names.containsAll(listOf("[Content_Types].xml", "xl/workbook.xml", "xl/worksheets/sheet1.xml")))
    }

    @Test fun `escapa caracteres especiales`() {
        val xml = XlsxWriter.sheet(ReportTable("T", "S", listOf("A"), listOf(listOf("<b>&"))))
        assertTrue(xml.contains("&lt;b&gt;&amp;"))
    }
}
