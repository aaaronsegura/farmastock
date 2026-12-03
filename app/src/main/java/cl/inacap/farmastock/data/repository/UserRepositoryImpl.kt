package cl.inacap.farmastock.data.repository

import cl.inacap.farmastock.data.local.dao.UserDao
import cl.inacap.farmastock.data.local.mapper.toDomain
import cl.inacap.farmastock.data.local.mapper.toEntity
import cl.inacap.farmastock.data.remote.AuthRemoteDataSource
import cl.inacap.farmastock.data.remote.EmailTakenException
import cl.inacap.farmastock.data.remote.dto.CreateUserRequestDto
import cl.inacap.farmastock.data.remote.dto.toDomain
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.UserActionResult
import cl.inacap.farmastock.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val remote: AuthRemoteDataSource,
    private val userDao: UserDao
) : UserRepository {

    override fun observeActiveUsers(): Flow<List<User>> =
        userDao.observeActive().map { list -> list.map { it.toDomain() } }

    override fun observeAllUsers(): Flow<List<User>> =
        userDao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Sin conexión no pasa nada: se sigue con el directorio guardado en Room. */
    override suspend fun refresh() {
        try {
            userDao.upsertAll(remote.users().map { it.toDomain().toEntity() })
        } catch (e: IOException) {
        } catch (e: HttpException) {
        } catch (e: SerializationException) {
        }
    }

    override suspend fun createUser(name: String, email: String, password: String, role: Role): UserActionResult =
        remoteAction {
            val created = remote.createUser(CreateUserRequestDto(name, email, password, role))
            userDao.upsert(created.toDomain().toEntity())
        }

    override suspend fun setActive(userId: Long, active: Boolean): UserActionResult =
        remoteAction {
            val updated = remote.setUserActive(userId, active)
            userDao.upsert(updated.toDomain().toEntity())
        }

    private suspend fun remoteAction(block: suspend () -> Unit): UserActionResult =
        try {
            block()
            UserActionResult.SUCCESS
        } catch (e: EmailTakenException) {
            UserActionResult.EMAIL_TAKEN
        } catch (e: IOException) {
            UserActionResult.NO_CONNECTION
        } catch (e: HttpException) {
            when (e.code()) {
                400, 422 -> UserActionResult.INVALID_INPUT
                401, 403 -> UserActionResult.FORBIDDEN
                409 -> UserActionResult.EMAIL_TAKEN
                else -> UserActionResult.UNKNOWN
            }
        } catch (e: SerializationException) {
            UserActionResult.UNKNOWN
        }
}
