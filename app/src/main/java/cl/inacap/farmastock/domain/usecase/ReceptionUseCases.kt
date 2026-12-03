package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.NewReception
import cl.inacap.farmastock.domain.model.Provider
import cl.inacap.farmastock.domain.model.ReceptionError
import cl.inacap.farmastock.domain.model.RegisterReceptionResult
import cl.inacap.farmastock.domain.model.validateReceptionLine
import cl.inacap.farmastock.domain.repository.ReceptionRepository
import cl.inacap.farmastock.domain.repository.SyncScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class ObserveProvidersUseCase @Inject constructor(private val repository: ReceptionRepository) {
    /** Asegura que existan los 4 proveedores de la farmacia antes de emitir. */
    operator fun invoke(): Flow<List<Provider>> = flow {
        repository.ensureDefaultProviders()
        emitAll(repository.observeProviders())
    }
}

/** RF-03: registra una recepción completa (proveedor + líneas con lote y vencimiento) de forma atómica. */
class RegisterReceptionUseCase @Inject constructor(
    private val repository: ReceptionRepository,
    private val observeSession: ObserveSessionUseCase,
    private val syncScheduler: SyncScheduler,
    private val clock: Clock
) {
    suspend operator fun invoke(reception: NewReception): RegisterReceptionResult {
        val user = observeSession().value?.user
            ?: return RegisterReceptionResult.Failure(ReceptionError.NOT_AUTHENTICATED)
        if (reception.providerId == null) return RegisterReceptionResult.Failure(ReceptionError.NO_PROVIDER)
        if (reception.lines.isEmpty()) return RegisterReceptionResult.Failure(ReceptionError.NO_LINES)

        val today = LocalDate.now(clock)
        reception.lines.forEach { line ->
            val error = validateReceptionLine(
                line.productId, line.lotNumber.trim(), line.expiryDate, line.quantity, line.unitPrice, today
            )
            if (error != null) return RegisterReceptionResult.Failure(error, line.lotNumber)
        }

        val cleaned = reception.copy(
            documentNumber = reception.documentNumber?.trim()?.ifEmpty { null },
            lines = reception.lines.map { it.copy(lotNumber = it.lotNumber.trim()) }
        )
        return repository.register(cleaned, user.id).also {
            if (it is RegisterReceptionResult.Success) syncScheduler.requestSync()
        }
    }
}
