package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.LoginResult
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.domain.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class LoginUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String): LoginResult {
        if (email.isBlank() || password.isBlank()) return LoginResult.InvalidInput
        return repository.login(email.trim(), password)
    }
}

class LogoutUseCase @Inject constructor(private val repository: AuthRepository) {
    suspend operator fun invoke() = repository.logout()
}

class ObserveSessionUseCase @Inject constructor(private val repository: AuthRepository) {
    operator fun invoke(): StateFlow<Session?> = repository.session
}
