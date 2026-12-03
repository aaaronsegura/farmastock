package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.ExitError
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.model.MovementDetail
import cl.inacap.farmastock.domain.model.NewExit
import cl.inacap.farmastock.domain.model.Product
import cl.inacap.farmastock.domain.model.RegisterExitResult
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.Allocation
import cl.inacap.farmastock.domain.model.DISPENSING_REASONS
import cl.inacap.farmastock.domain.model.EXIT_REASONS
import cl.inacap.farmastock.domain.model.dispensableLots
import cl.inacap.farmastock.domain.model.planAllocation
import cl.inacap.farmastock.domain.repository.ProductRepository
import cl.inacap.farmastock.domain.repository.StockRepository
import cl.inacap.farmastock.domain.repository.SyncScheduler
import cl.inacap.farmastock.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Resuelve un escaneo: código de barras estándar o código interno (RF-05). */
class FindProductByCodeUseCase @Inject constructor(private val products: ProductRepository) {
    suspend operator fun invoke(code: String): Product? = products.findByCode(code.trim())
}

class ObserveLotsUseCase @Inject constructor(private val stock: StockRepository) {
    operator fun invoke(productId: Long): Flow<List<Lot>> = stock.observeLots(productId)
}

class SearchLotsUseCase @Inject constructor(private val stock: StockRepository) {
    operator fun invoke(query: String): Flow<List<LotInfo>> = stock.searchLots(query)
}

class ObserveLotUseCase @Inject constructor(private val stock: StockRepository) {
    operator fun invoke(lotId: Long): Flow<LotInfo?> = stock.observeLot(lotId)
}

class ObserveLotHistoryUseCase @Inject constructor(private val stock: StockRepository) {
    operator fun invoke(lotId: Long): Flow<List<MovementDetail>> = stock.observeLotHistory(lotId)
}

/** Usuarios que pueden figurar como "quien retira" (HU-03). */
class ObserveActiveUsersUseCase @Inject constructor(private val users: UserRepository) {
    operator fun invoke(): Flow<List<User>> = flow {
        users.refresh()
        emitAll(users.observeActiveUsers())
    }
}

/**
 * RF-04: registra una salida. Dispensar (venta/receta) sale automático por FEFO y puede repartirse en varios lotes;
 * retiro ISP, merma y devolución exigen elegir el lote.
 */
class RegisterExitUseCase @Inject constructor(
    private val stock: StockRepository,
    private val observeSession: ObserveSessionUseCase,
    private val syncScheduler: SyncScheduler,
    private val clock: Clock
) {
    suspend operator fun invoke(exit: NewExit): RegisterExitResult {
        val user = observeSession().value?.user ?: return fail(ExitError.NOT_AUTHENTICATED)
        val productId = exit.productId ?: return fail(ExitError.PRODUCT_REQUIRED)
        val quantity = exit.quantity?.takeIf { it > 0 } ?: return fail(ExitError.QUANTITY_INVALID)
        val withdrawnBy = exit.withdrawnById ?: return fail(ExitError.WITHDRAWER_REQUIRED)
        if (exit.reason !in EXIT_REASONS) return fail(ExitError.REASON_INVALID)

        val today = LocalDate.now(clock)
        val lots = stock.getLots(productId)
        val dispensing = exit.reason in DISPENSING_REASONS

        val allocations: List<Allocation> = if (exit.lotId != null) {
            val lot = lots.firstOrNull { it.id == exit.lotId } ?: return fail(ExitError.LOT_NOT_FOUND)
            if (dispensing && lot.expiryDate.isBefore(today)) return fail(ExitError.EXPIRED_LOT)
            if (lot.stock < quantity) return fail(ExitError.INSUFFICIENT_STOCK, lot.stock)
            listOf(Allocation(lot.id, lot.lotNumber, quantity))
        } else {
            if (!dispensing) return fail(ExitError.LOT_REQUIRED)
            planAllocation(lots, quantity, today)
                ?: return fail(ExitError.INSUFFICIENT_STOCK, dispensableLots(lots, today).sumOf { it.stock })
        }

        return stock.registerExit(
            productId, allocations, exit.reason,
            registeredById = user.id, withdrawnById = withdrawnBy, notes = exit.notes?.trim()?.ifEmpty { null }
        ).also {
            if (it is RegisterExitResult.Success) syncScheduler.requestSync()
        }
    }

    private fun fail(error: ExitError, available: Int? = null) = RegisterExitResult.Failure(error, available)
}
