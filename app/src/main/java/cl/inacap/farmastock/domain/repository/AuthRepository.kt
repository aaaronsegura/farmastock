package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.LoginResult
import cl.inacap.farmastock.domain.model.Session
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    /** Sesión actual; permanece disponible sin conexión una vez iniciada. */
    val session: StateFlow<Session?>

    suspend fun login(email: String, password: String): LoginResult

    suspend fun logout()
}
