package cl.inacap.farmastock.data.repository

import cl.inacap.farmastock.data.local.dao.AlternativeDao
import cl.inacap.farmastock.data.local.entity.TherapeuticAlternativeEntity
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.repository.AddAlternativeResult
import cl.inacap.farmastock.domain.repository.AlternativeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlternativeRepositoryImpl @Inject constructor(private val dao: AlternativeDao) : AlternativeRepository {

    override fun observeAlternatives(productId: Long): Flow<List<ProductWithStock>> =
        dao.observe(productId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(productId: Long, alternativeId: Long): AddAlternativeResult {
        // IGNORE devuelve -1 si el par ya existía.
        val id = dao.insert(TherapeuticAlternativeEntity(productId, alternativeId))
        return if (id == -1L) AddAlternativeResult.ALREADY_EXISTS else AddAlternativeResult.ADDED
    }

    override suspend fun remove(productId: Long, alternativeId: Long) = dao.delete(productId, alternativeId)
}
