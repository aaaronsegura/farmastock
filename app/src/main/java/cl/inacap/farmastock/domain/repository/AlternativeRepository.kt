package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.ProductWithStock
import kotlinx.coroutines.flow.Flow

enum class AddAlternativeResult { ADDED, SAME_PRODUCT, ALREADY_EXISTS }

interface AlternativeRepository {
    fun observeAlternatives(productId: Long): Flow<List<ProductWithStock>>
    suspend fun add(productId: Long, alternativeId: Long): AddAlternativeResult
    suspend fun remove(productId: Long, alternativeId: Long)
}
