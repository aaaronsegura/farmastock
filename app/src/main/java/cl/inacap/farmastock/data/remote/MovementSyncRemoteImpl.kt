package cl.inacap.farmastock.data.remote

import cl.inacap.farmastock.BuildConfig
import cl.inacap.farmastock.data.remote.dto.SyncRequestDto
import cl.inacap.farmastock.data.remote.dto.toDomain
import cl.inacap.farmastock.data.remote.dto.toDto
import cl.inacap.farmastock.domain.model.PendingMovement
import cl.inacap.farmastock.domain.model.SyncRemoteException
import cl.inacap.farmastock.domain.model.SyncVerdict
import cl.inacap.farmastock.domain.model.SyncVerdictStatus
import cl.inacap.farmastock.domain.repository.MovementSyncRemote
import kotlinx.coroutines.delay
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

class RetrofitMovementSyncRemote(private val api: FarmaStockApi) : MovementSyncRemote {
    override suspend fun send(batch: List<PendingMovement>): List<SyncVerdict> =
        try {
            api.syncMovements(SyncRequestDto(batch.map { it.toDto() })).results.map { it.toDomain() }
        } catch (e: IOException) {
            throw SyncRemoteException(SyncRemoteException.Kind.NETWORK, e.message)
        } catch (e: HttpException) {
            val kind = if (e.code() == 401 || e.code() == 403) SyncRemoteException.Kind.AUTH else SyncRemoteException.Kind.SERVER
            throw SyncRemoteException(kind, "HTTP ${e.code()}")
        } catch (e: SerializationException) {
            throw SyncRemoteException(SyncRemoteException.Kind.SERVER, e.message)
        }
}

/**
 * Servidor simulado (solo debug): se comporta como el contrato real. Recuerda los uuid recibidos mientras la app esté
 * abierta, así que reenviar uno devuelve DUPLICADO. Rechaza un movimiento sin SKU como ejemplo de error de negocio.
 */
class FakeMovementSyncRemote : MovementSyncRemote {
    private val seen = mutableSetOf<String>()

    override suspend fun send(batch: List<PendingMovement>): List<SyncVerdict> {
        check(BuildConfig.USE_FAKE_BACKEND) { "El backend simulado no debe usarse en release" }
        delay(500)
        return batch.map { movement ->
            when {
                movement.sku.isBlank() -> SyncVerdict(movement.uuid, SyncVerdictStatus.REJECTED, "SKU desconocido")
                !seen.add(movement.uuid) -> SyncVerdict(movement.uuid, SyncVerdictStatus.DUPLICATE, null)
                else -> SyncVerdict(movement.uuid, SyncVerdictStatus.OK, null)
            }
        }
    }
}
