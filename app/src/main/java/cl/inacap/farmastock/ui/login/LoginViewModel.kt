package cl.inacap.farmastock.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.LoginResult
import cl.inacap.farmastock.domain.usecase.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val login: LoginUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun onEmailChange(value: String) =
        _state.update { it.copy(email = value, emailError = false, formError = null) }

    fun onPasswordChange(value: String) =
        _state.update { it.copy(password = value, passwordError = false, formError = null) }

    fun onSubmit() {
        val current = _state.value
        if (current.isLoading) return

        val emailInvalid = !current.email.trim().contains('@')
        val passwordInvalid = current.password.isBlank()
        if (emailInvalid || passwordInvalid) {
            _state.update { it.copy(emailError = emailInvalid, passwordError = passwordInvalid) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, formError = null) }
            val result = login(current.email, current.password)
            _state.update {
                // En éxito la sesión cambia y la raíz navega sola: aquí solo se apaga el loading.
                it.copy(
                    isLoading = false,
                    formError = when (result) {
                        is LoginResult.Success -> null
                        LoginResult.InvalidCredentials -> LoginFormError.INVALID_CREDENTIALS
                        LoginResult.NoConnection -> LoginFormError.NO_CONNECTION
                        LoginResult.InvalidInput, LoginResult.Unknown -> LoginFormError.UNKNOWN
                    }
                )
            }
        }
    }
}
