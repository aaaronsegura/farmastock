package cl.inacap.farmastock.domain

import cl.inacap.farmastock.domain.model.CorrectionResult
import cl.inacap.farmastock.domain.model.FailedMovement
import cl.inacap.farmastock.domain.model.LoginResult
import cl.inacap.farmastock.domain.model.MovementReason
import cl.inacap.farmastock.domain.model.MovementType
import cl.inacap.farmastock.domain.model.PendingMovement
import cl.inacap.farmastock.domain.model.ProductType
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.domain.model.SyncOutcome
import cl.inacap.farmastock.domain.model.SyncRemoteException
import cl.inacap.farmastock.domain.model.SyncVerdict
import cl.inacap.farmastock.domain.model.SyncVerdictStatus
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.repository.AuthRepository
import cl.inacap.farmastock.domain.repository.MovementSyncRemote
import cl.inacap.farmastock.domain.repository.PendingMovementsStore
import cl.inacap.farmastock.domain.usecase.ObserveSessionUseCase
import cl.inacap.farmastock.domain.usecase.SyncMovementsUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class SyncMovementsUseCaseTest {

    private fun movement(uuid: String) = PendingMovement(
        uuid, MovementType.ENTRADA, MovementReason.RECEPCION_PROVEEDOR, 5, Instant.EPOCH, 1, null, null, null,
        "SKU", "Prod", ProductType.BE, null, null, 0, "L1", LocalDate.of(2027, 1, 1), 100, null, null
    )

    private class FakeStore(items: List<PendingMovement>) : PendingMovementsStore {
        val queue = items.toMutableList()
        val synced = mutableListOf<String>()
        val rejected = mutableMapOf<String, String>()
        override suspend fun pending(limit: Int) = queue.take(limit)
        override suspend fun markSynced(uuids: List<String>) { synced += uuids; queue.removeAll { it.uuid in uuids } }
        override suspend fun markRejected(uuid: String, error: String) { rejected[uuid] = error; queue.removeAll { it.uuid == uuid } }
        override fun observePendingCount(): Flow<Int> = flowOf(queue.size)
        override fun observeFailed(): Flow<List<FailedMovement>> = flowOf(emptyList())
        override suspend fun correct(uuid: String, userId: Long): CorrectionResult = error("no usado")
    }

    private class FakeAuth(session: Session?) : AuthRepository {
        override val session: StateFlow<Session?> = MutableStateFlow(session)
        override suspend fun login(email: String, password: String): LoginResult = error("no usado")
        override suspend fun logout() = Unit
    }

    private val session = Session("t", User(1, "QF", "qf@x.cl", Role.values().first()))

    private fun useCase(store: FakeStore, remote: MovementSyncRemote, s: Session? = session) =
        SyncMovementsUseCase(store, remote, ObserveSessionUseCase(FakeAuth(s)))

    @Test fun `sin sesion no envia nada`() = runBlocking {
        val store = FakeStore(listOf(movement("a")))
        val out = useCase(store, MovementSyncRemote { error("no debe llamarse") }, s = null)()
        assertEquals(SyncOutcome.NoSession, out)
    }

    @Test fun `OK y DUPLICADO se marcan sincronizados, RECHAZADO falla`() = runBlocking {
        val store = FakeStore(listOf(movement("a"), movement("b"), movement("c")))
        val remote = MovementSyncRemote { batch ->
            batch.map {
                when (it.uuid) {
                    "a" -> SyncVerdict("a", SyncVerdictStatus.OK, null)
                    "b" -> SyncVerdict("b", SyncVerdictStatus.DUPLICATE, null)
                    else -> SyncVerdict("c", SyncVerdictStatus.REJECTED, "sin stock")
                }
            }
        }
        val out = useCase(store, remote)()
        assertEquals(SyncOutcome.Done(2, 1), out)
        assertEquals(listOf("a", "b"), store.synced)
        assertEquals("sin stock", store.rejected["c"])
    }

    @Test fun `sin red devuelve Retry y conserva la cola`() = runBlocking {
        val store = FakeStore(listOf(movement("a")))
        val remote = MovementSyncRemote { throw SyncRemoteException(SyncRemoteException.Kind.NETWORK) }
        assertEquals(SyncOutcome.Retry, useCase(store, remote)())
        assertEquals(1, store.queue.size)
    }

    @Test fun `token vencido devuelve AuthError`() = runBlocking {
        val store = FakeStore(listOf(movement("a")))
        val remote = MovementSyncRemote { throw SyncRemoteException(SyncRemoteException.Kind.AUTH) }
        assertEquals(SyncOutcome.AuthError, useCase(store, remote)())
    }

    @Test fun `respuesta vacia no genera ciclo infinito`() = runBlocking {
        val store = FakeStore(listOf(movement("a")))
        val out = useCase(store, MovementSyncRemote { emptyList() })()
        assertEquals(SyncOutcome.Done(0, 0), out)
    }
}
