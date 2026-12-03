package cl.inacap.farmastock.domain

import cl.inacap.farmastock.domain.importer.ProductCsvParser
import cl.inacap.farmastock.domain.model.ImportErrorType
import cl.inacap.farmastock.domain.model.ProductType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductCsvParserTest {

    @Test
    fun leeCsvConPuntoYComaDeExcelChile() {
        val csv = "sku;nombre;tipo;stock_minimo;codigo_barras\n577202;Acetazolamida 250 mg;BE;20;7800000000011\n"
        val result = ProductCsvParser.parse(csv)

        assertTrue(result.errors.isEmpty())
        val draft = result.rows.single().draft
        assertEquals("577202", draft.sku)
        assertEquals(ProductType.BE, draft.type)
        assertEquals(20, draft.minStock)
        assertEquals("7800000000011", draft.barcode)
    }

    @Test
    fun leeCsvConComasYComillas() {
        val csv = "\uFEFFsku,nombre\n431274,\"Aciclovir, 200 mg\"\n"
        val result = ProductCsvParser.parse(csv)
        assertEquals("Aciclovir, 200 mg", result.rows.single().draft.name)
    }

    @Test
    fun celdasVaciasSeMarcanParaNoPisarProductosExistentes() {
        val row = ProductCsvParser.parse("sku;nombre\n1;Algo\n").rows.single()
        assertFalse(row.hasType)
        assertFalse(row.hasMinStock)
        assertNull(row.draft.barcode)
        assertEquals(ProductType.BE, row.draft.type) // por defecto BE (90% del catálogo)
    }

    @Test
    fun reportaErroresPorLineaSinDetenerLaImportacion() {
        val csv = """
            sku;nombre;tipo;stock_minimo;codigo_barras
            ;Sin sku;BE;1;
            2;;BE;1;
            3;Tipo malo;GENERICO;1;
            4;Minimo malo;BE;-5;
            5;Barras malo;BE;1;ABC
            6;Correcto;MARCA;3;
        """.trimIndent()
        val result = ProductCsvParser.parse(csv)

        assertEquals(1, result.rows.size)
        assertEquals("6", result.rows.single().draft.sku)
        assertEquals(
            listOf(
                2 to ImportErrorType.SKU_EMPTY,
                3 to ImportErrorType.NAME_EMPTY,
                4 to ImportErrorType.TYPE_INVALID,
                5 to ImportErrorType.MIN_STOCK_INVALID,
                6 to ImportErrorType.BARCODE_INVALID
            ),
            result.errors.map { it.line to it.type }
        )
    }

    @Test
    fun sinColumnasObligatoriasEsError() {
        val result = ProductCsvParser.parse("codigo;descripcion\n1;x\n")
        assertTrue(result.rows.isEmpty())
        assertEquals(ImportErrorType.MISSING_COLUMNS, result.errors.single().type)
    }
}
