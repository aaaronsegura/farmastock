package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.Allocation
import cl.inacap.farmastock.domain.model.Lot
import cl.inacap.farmastock.domain.model.LotInfo
import cl.inacap.farmastock.domain.model.MovementDetail
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.RegisterExitResult
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.UserActionResult
import kotlinx.coroutines.flow.Flow

interface StockRepository {
    fun observeLots(productId: Long): Flow<List<Lot>>
    suspend fun getLots(productId: Long): List<Lot>
    fun searchLots(query: String): Flow<List<LotInfo>>
    fun observeLot(lotId: Long): Flow<LotInfo?>
    fun observeLotHistory(lotId: Long): Flow<List<MovementDetail>>

    /** Registra todas las salidas del plan en una sola transacción (todo o nada). */
    suspend fun registerExit(
        productId: Long,
        allocations: List<Allocation>,
        reason: MovementReason,
        registeredById: Long,
        withdrawnById: Long,
        notes: String?
    ): RegisterExitResult
}

interface UserRepository {
    fun observeActiveUsers(): Flow<List<User>>
    fun observeAllUsers(): Flow<List<User>>

    suspend fun createUser(name: String, email: String, password: String, role: Role): UserActionResult
    suspend fun setActive(userId: Long, active: Boolean): UserActionResult

    /** Intenta actualizar el directorio desde el servidor; sin conexión se usa lo guardado. */
    suspend fun refresh()
}
