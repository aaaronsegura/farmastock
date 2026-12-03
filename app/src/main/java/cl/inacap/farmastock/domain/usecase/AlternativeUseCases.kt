package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.ProductWithStock
import cl.inacap.farmastock.domain.repository.AddAlternativeResult
import cl.inacap.farmastock.domain.repository.AlternativeRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** CU-09: alternativas terapéuticas de un producto (ej. ante un quiebre), con su stock actual. */
class ObserveAlternativesUseCase @Inject constructor(private val repository: AlternativeRepository) {
    operator fun invoke(productId: Long): Flow<List<ProductWithStock>> = repository.observeAlternatives(productId)
}

class AddAlternativeUseCase @Inject constructor(private val repository: AlternativeRepository) {
    suspend operator fun invoke(productId: Long, alternativeId: Long): AddAlternativeResult =
        if (productId == alternativeId) AddAlternativeResult.SAME_PRODUCT else repository.add(productId, alternativeId)
}

class RemoveAlternativeUseCase @Inject constructor(private val repository: AlternativeRepository) {
    suspend operator fun invoke(productId: Long, alternativeId: Long) = repository.remove(productId, alternativeId)
}
