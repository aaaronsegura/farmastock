package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.NewReception
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.ProductDraft
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.model.Provider
import cl.inacap.farmastock.domain.model.RegisterReceptionResult
import cl.inacap.farmastock.domain.model.SaveProductResult
import cl.inacap.farmastock.domain.model.UpsertOutcome
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun observeProducts(query: String): Flow<List<ProductWithStock>>
    suspend fun getProduct(id: Long): Product?
    suspend fun getBySku(sku: String): Product?
    suspend fun findByCode(code: String): Product?
    suspend fun save(draft: ProductDraft, id: Long?): SaveProductResult
    suspend fun upsertBySku(draft: ProductDraft): UpsertOutcome
}

interface ReceptionRepository {
    fun observeProviders(): Flow<List<Provider>>
    suspend fun ensureDefaultProviders()
    suspend fun register(reception: NewReception, userId: Long): RegisterReceptionResult
}

/** Lee un archivo de texto desde una referencia (en Android, un content:// uri). null si no se pudo leer. */
interface TextFileReader {
    suspend fun read(source: String): String?
}
