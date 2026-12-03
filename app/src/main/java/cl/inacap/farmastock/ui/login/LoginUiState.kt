package cl.inacap.farmastock.ui.login

enum class LoginFormError { INVALID_CREDENTIALS, NO_CONNECTION, UNKNOWN }

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: Boolean = false,
    val passwordError: Boolean = false,
    val formError: LoginFormError? = null,
    val isLoading: Boolean = false
)
