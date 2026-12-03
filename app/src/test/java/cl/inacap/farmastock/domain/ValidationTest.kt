package cl.inacap.farmastock.domain

import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductFormError
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.ReceptionError
import cl.inacap.farmastock.domain.model.validateProductDraft
import cl.inacap.farmastock.domain.model.validateReceptionLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ValidationTest {
    private val today = LocalDate.of(2026, 10, 15)

    private fun draft(barcode: String? = "7800000000011", internal: String? = null) =
        ProductDraft("S1", barcode, internal, "Producto", null, ProductType.BE, 5)

    @Test fun productoNecesitaAlMenosUnCodigo() {
        assertEquals(setOf(ProductFormError.CODE_REQUIRED), validateProductDraft(draft(barcode = null, internal = null)))
    }

    @Test fun productoConCodigoInternoEsValido() {
        assertEquals(emptySet<ProductFormError>(), validateProductDraft(draft(barcode = null, internal = "INT-AB12CD34")))
    }

    @Test fun codigoDeBarrasDebeTenerEntre8y14Digitos() {
        assertEquals(setOf(ProductFormError.BARCODE_INVALID), validateProductDraft(draft(barcode = "123")))
        assertEquals(setOf(ProductFormError.BARCODE_INVALID), validateProductDraft(draft(barcode = "78000ABC00011")))
    }

    @Test fun lineaValidaNoTieneError() {
        assertNull(validateReceptionLine(1, "L1", today.plusDays(30), 10, 1500, today))
    }

    @Test fun vencimientoPasadoSeRechaza_peroHoySePermite() {
        assertEquals(ReceptionError.EXPIRY_PAST, validateReceptionLine(1, "L1", today.minusDays(1), 10, 1, today))
        assertNull(validateReceptionLine(1, "L1", today, 10, 1, today))
    }

    @Test fun cantidadCeroYPrecioNegativoSeRechazan() {
        assertEquals(ReceptionError.QUANTITY_INVALID, validateReceptionLine(1, "L1", today, 0, 1, today))
        assertEquals(ReceptionError.PRICE_INVALID, validateReceptionLine(1, "L1", today, 1, -1, today))
    }

    @Test fun loteYProductoSonObligatorios() {
        assertEquals(ReceptionError.LOT_REQUIRED, validateReceptionLine(1, "  ", today, 1, 1, today))
        assertEquals(ReceptionError.PRODUCT_REQUIRED, validateReceptionLine(null, "L1", today, 1, 1, today))
    }
}
