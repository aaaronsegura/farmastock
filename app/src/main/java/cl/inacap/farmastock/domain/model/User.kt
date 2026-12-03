package cl.inacap.farmastock.domain.model

data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: Role,
    val active: Boolean = true
)

data class Session(
    val token: String,
    val user: User
)

sealed interface LoginResult {
    data class Success(val session: Session) : LoginResult
    data object InvalidInput : LoginResult
    data object InvalidCredentials : LoginResult
    data object NoConnection : LoginResult
    data object Unknown : LoginResult
}

enum class UserActionResult {
    SUCCESS, INVALID_INPUT, EMAIL_TAKEN, CANNOT_DISABLE_SELF, NO_CONNECTION, FORBIDDEN, UNKNOWN
}

/** Clave mínima aceptada al crear un usuario (la validación definitiva la hace el servidor). */
const val MIN_PASSWORD_LENGTH = 8
