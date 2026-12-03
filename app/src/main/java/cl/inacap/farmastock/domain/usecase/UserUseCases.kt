package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.MIN_PASSWORD_LENGTH
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.UserActionResult
import cl.inacap.farmastock.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** CU-10: administración de usuarios y roles (solo el Administrador la ve; el servidor lo vuelve a validar). */
class ObserveAllUsersUseCase @Inject constructor(private val users: UserRepository) {
    operator fun invoke(): Flow<List<User>> = flow {
        users.refresh()
        emitAll(users.observeAllUsers())
    }
}

class CreateUserUseCase @Inject constructor(private val users: UserRepository) {
    suspend operator fun invoke(name: String, email: String, password: String, role: Role): UserActionResult {
        val cleanEmail = email.trim()
        val valid = name.isNotBlank() &&
            cleanEmail.contains('@') && cleanEmail.substringAfter('@').contains('.') &&
            password.length >= MIN_PASSWORD_LENGTH
        if (!valid) return UserActionResult.INVALID_INPUT
        return users.createUser(name.trim(), cleanEmail, password, role)
    }
}

class SetUserActiveUseCase @Inject constructor(
    private val users: UserRepository,
    private val observeSession: ObserveSessionUseCase
) {
    suspend operator fun invoke(userId: Long, active: Boolean): UserActionResult {
        // Un administrador no puede desactivarse a sí mismo: quedaría sin acceso.
        if (!active && observeSession().value?.user?.id == userId) return UserActionResult.CANNOT_DISABLE_SELF
        return users.setActive(userId, active)
    }
}
