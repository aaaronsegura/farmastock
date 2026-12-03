package cl.inacap.farmastock.data.repository

import android.database.sqlite.SQLiteConstraintException
import cl.inacap.farmastock.data.local.dao.ProductDao
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.data.local.mapper.toNewEntity
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.model.SaveProductResult
import cl.inacap.farmastock.domain.model.UpsertOutcome
import cl.inacap.farmastock.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val dao: ProductDao
) : ProductRepository {

    override fun observeProducts(query: String): Flow<List<ProductWithStock>> =
        dao.observeWithStock(query).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getProduct(id: Long): Product? = dao.getById(id)?.toDomain()
    override suspend fun getBySku(sku: String): Product? = dao.findBySku(sku)?.toDomain()
    override suspend fun findByCode(code: String): Product? = dao.findByCode(code)?.toDomain()

    override suspend fun save(draft: ProductDraft, id: Long?): SaveProductResult {
        dao.findBySku(draft.sku)?.let { if (it.id != id) return SaveProductResult.DuplicateSku }
        if (codeBelongsToOther(draft, id)) return SaveProductResult.DuplicateCode

        return try {
            if (id == null) {
                SaveProductResult.Success(dao.insert(draft.toNewEntity()))
            } else {
                val existing = dao.getById(id) ?: return SaveProductResult.Invalid(emptySet())
                dao.update(
                    existing.copy(
                        sku = draft.sku, barcode = draft.barcode, internalCode = draft.internalCode,
                        name = draft.name, description = draft.description,
                        type = draft.type, minStock = draft.minStock
                    )
                )
                SaveProductResult.Success(id)
            }
        } catch (e: SQLiteConstraintException) {
            SaveProductResult.DuplicateSku // carrera improbable: otro registro se coló entre la revisión y el guardado
        }
    }

    override suspend fun upsertBySku(draft: ProductDraft): UpsertOutcome {
        val existing = dao.findBySku(draft.sku)
        if (codeBelongsToOther(draft, existing?.id)) return UpsertOutcome.CODE_CONFLICT
        return try {
            if (existing == null) {
                dao.insert(draft.toNewEntity())
                UpsertOutcome.CREATED
            } else {
                dao.update(
                    existing.copy(
                        barcode = draft.barcode ?: existing.barcode,
                        internalCode = draft.internalCode ?: existing.internalCode,
                        name = draft.name,
                        description = draft.description ?: existing.description,
                        type = draft.type,
                        minStock = draft.minStock
                    )
                )
                UpsertOutcome.UPDATED
            }
        } catch (e: SQLiteConstraintException) {
            UpsertOutcome.CODE_CONFLICT
        }
    }

    private suspend fun codeBelongsToOther(draft: ProductDraft, ownId: Long?): Boolean {
        val barcodeOwner = draft.barcode?.let { dao.findByCode(it) }
        val internalOwner = draft.internalCode?.let { dao.findByCode(it) }
        return (barcodeOwner != null && barcodeOwner.id != ownId) ||
            (internalOwner != null && internalOwner.id != ownId)
    }
}
