package cl.inacap.farmastock.ui.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.Role
import cl.inacap.farmastock.domain.model.User
import cl.inacap.farmastock.domain.model.UserActionResult
import cl.inacap.farmastock.domain.usecase.CreateUserUseCase
import cl.inacap.farmastock.domain.usecase.ObserveAllUsersUseCase
import cl.inacap.farmastock.domain.usecase.ObserveSessionUseCase
import cl.inacap.farmastock.domain.usecase.SetUserActiveUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewUserForm(
    val name: String = "",
    val email: String = "",
    val password: String = "",
    val role: Role = Role.BODEGUERO,
    val error: UserActionResult? = null,
    val isSaving: Boolean = false
)

data class UsersUiState(
    val users: List<User> = emptyList(),
    val currentUserId: Long? = null,
    val form: NewUserForm? = null,
    /** Resultado de la última acción de la lista (activar/desactivar) cuando falló. */
    val actionError: UserActionResult? = null,
    val justCreated: Boolean = false
)

@HiltViewModel
class UsersViewModel @Inject constructor(
    observeUsers: ObserveAllUsersUseCase,
    observeSession: ObserveSessionUseCase,
    private val createUser: CreateUserUseCase,
    private val setActive: SetUserActiveUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(UsersUiState(currentUserId = observeSession().value?.user?.id))
    val state: StateFlow<UsersUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch { observeUsers().collect { users -> _state.update { it.copy(users = users) } } }
    }

    fun onNewUser() = _state.update { it.copy(form = NewUserForm(), justCreated = false, actionError = null) }
    fun onCancelForm() = _state.update { it.copy(form = null) }

    private fun editForm(change: (NewUserForm) -> NewUserForm) =
        _state.update { s -> s.form?.let { s.copy(form = change(it).copy(error = null)) } ?: s }

    fun onNameChange(v: String) = editForm { it.copy(name = v) }
    fun onEmailChange(v: String) = editForm { it.copy(email = v) }
    fun onPasswordChange(v: String) = editForm { it.copy(password = v) }
    fun onRoleChange(v: Role) = editForm { it.copy(role = v) }

    fun onCreate() {
        val form = _state.value.form ?: return
        if (form.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(form = form.copy(isSaving = true, error = null)) }
            val result = createUser(form.name, form.email, form.password, form.role)
            _state.update {
                if (result == UserActionResult.SUCCESS) it.copy(form = null, justCreated = true)
                else it.copy(form = form.copy(isSaving = false, error = result))
            }
        }
    }

    fun onToggleActive(user: User) {
        viewModelScope.launch {
            val result = setActive(user.id, !user.active)
            _state.update { it.copy(actionError = if (result == UserActionResult.SUCCESS) null else result, justCreated = false) }
        }
    }
}
