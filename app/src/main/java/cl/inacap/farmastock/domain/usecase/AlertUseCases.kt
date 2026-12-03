package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.AlertItem
import cl.inacap.farmastock.domain.repository.AlertRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class ObserveAlertsUseCase @Inject constructor(private val repository: AlertRepository) {
    operator fun invoke(): Flow<List<AlertItem>> = repository.observeActive()
}

class ObserveAlertCountUseCase @Inject constructor(private val repository: AlertRepository) {
    operator fun invoke(): Flow<Int> = repository.observeActive().map { it.size }
}

class MarkAlertHandledUseCase @Inject constructor(
    private val repository: AlertRepository,
    private val observeSession: ObserveSessionUseCase
) {
    suspend operator fun invoke(item: AlertItem) {
        val user = observeSession().value?.user ?: return
        repository.markHandled(item, user.id)
    }
}

class ObserveWarnDaysUseCase @Inject constructor(private val repository: AlertRepository) {
    operator fun invoke(): Flow<Int> = repository.observeWarnDays()
}

/** Anticipación de la alerta de vencimiento: entre 15 y 365 días. */
class SetWarnDaysUseCase @Inject constructor(private val repository: AlertRepository) {
    suspend operator fun invoke(days: Int) = repository.setWarnDays(days.coerceIn(15, 365))
}
