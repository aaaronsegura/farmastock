package cl.inacap.farmastock.data.repository

import cl.inacap.farmastock.data.local.dao.UserDao
import cl.inacap.farmastock.data.local.mapper.toEntity
import cl.inacap.farmastock.data.remote.AuthRemoteDataSource
import cl.inacap.farmastock.data.remote.dto.toDomain
import cl.inacap.farmastock.data.session.SessionStore
import cl.inacap.farmastock.domain.error.InvalidCredentialsException
import cl.inacap.farmastock.domain.model.LoginResult
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.domain.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val remote: AuthRemoteDataSource,
    private val sessionStore: SessionStore,
    private val userDao: UserDao
) : AuthRepository {

    override val session: StateFlow<Session?> = sessionStore.session

    override suspend fun login(email: String, password: String): LoginResult =
        try {
            val response = remote.login(email, password)
            val user = response.user.toDomain()
            userDao.upsert(user.toEntity()) // el usuario queda en Room: movimientos offline lo referencian
            val newSession = Session(response.token, user)
            sessionStore.save(newSession)
            LoginResult.Success(newSession)
        } catch (e: InvalidCredentialsException) {
            LoginResult.InvalidCredentials
        } catch (e: IOException) {
            LoginResult.NoConnection
        } catch (e: HttpException) {
            LoginResult.Unknown
        } catch (e: SerializationException) {
            LoginResult.Unknown
        }

    override suspend fun logout() {
        sessionStore.clear()
        // Los movimientos pendientes en Room se conservan: se sincronizan en el próximo login.
    }
}
