package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.importer.ProductCsvParser
import cl.inacap.farmastock.domain.model.ImportError
import cl.inacap.farmastock.domain.model.ImportErrorType
import cl.inacap.farmastock.domain.model.ImportSummary
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.model.SaveProductResult
import cl.inacap.farmastock.domain.model.UpsertOutcome
import cl.inacap.farmastock.domain.model.validateProductDraft
import cl.inacap.farmastock.domain.repository.ProductRepository
import cl.inacap.farmastock.domain.repository.TextFileReader
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

class ObserveProductsUseCase @Inject constructor(private val repository: ProductRepository) {
    operator fun invoke(query: String): Flow<List<ProductWithStock>> = repository.observeProducts(query)
}

class GetProductUseCase @Inject constructor(private val repository: ProductRepository) {
    suspend operator fun invoke(id: Long): Product? = repository.getProduct(id)
}

class SaveProductUseCase @Inject constructor(private val repository: ProductRepository) {
    suspend operator fun invoke(draft: ProductDraft, id: Long?): SaveProductResult {
        val normalized = draft.copy(
            sku = draft.sku.trim(),
            name = draft.name.trim(),
            barcode = draft.barcode?.trim()?.ifEmpty { null },
            internalCode = draft.internalCode?.trim()?.ifEmpty { null },
            description = draft.description?.trim()?.ifEmpty { null }
        )
        val errors = validateProductDraft(normalized)
        if (errors.isNotEmpty()) return SaveProductResult.Invalid(errors)
        return repository.save(normalized, id)
    }
}

/**
 * RF-09: código interno para productos sin código estándar (CENABAST).
 * Formato "INT-XXXXXXXX" (8 hex de un UUID): no depende de un contador, así dos dispositivos
 * sin conexión no generan el mismo código.
 */
class GenerateInternalCodeUseCase @Inject constructor(private val repository: ProductRepository) {
    suspend operator fun invoke(): String {
        repeat(10) {
            val code = "INT-" + UUID.randomUUID().toString().replace("-", "").take(8).uppercase()
            if (repository.findByCode(code) == null) return code
        }
        throw IllegalStateException("No se pudo generar un código interno único")
    }
}

/** Carga inicial del catálogo desde el dossier (CSV). Crea productos nuevos y actualiza los existentes por SKU. */
class ImportProductsUseCase @Inject constructor(
    private val reader: TextFileReader,
    private val repository: ProductRepository,
    private val generateInternalCode: GenerateInternalCodeUseCase
) {
    /** null si el archivo no se pudo leer. */
    suspend operator fun invoke(source: String): ImportSummary? {
        val text = reader.read(source) ?: return null
        val parsed = ProductCsvParser.parse(text)
        var created = 0
        var updated = 0
        val errors = parsed.errors.toMutableList()

        for (row in parsed.rows) {
            val existing = repository.getBySku(row.draft.sku)
            var draft = row.draft
            if (existing != null) {
                // Celdas vacías en el CSV no deben pisar lo que ya está cargado.
                if (!row.hasType) draft = draft.copy(type = existing.type)
                if (!row.hasMinStock) draft = draft.copy(minStock = existing.minStock)
            }
            val hasAnyCode = draft.barcode != null || existing?.barcode != null || existing?.internalCode != null
            if (!hasAnyCode) draft = draft.copy(internalCode = generateInternalCode())

            when (repository.upsertBySku(draft)) {
                UpsertOutcome.CREATED -> created++
                UpsertOutcome.UPDATED -> updated++
                UpsertOutcome.CODE_CONFLICT -> errors += ImportError(row.line, ImportErrorType.CODE_CONFLICT)
            }
        }
        return ImportSummary(created, updated, errors)
    }
}
