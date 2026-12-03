package cl.inacap.farmastock.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.Session
import cl.inacap.farmastock.domain.usecase.LogoutUseCase
import cl.inacap.farmastock.domain.usecase.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RootViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    /** null = sin sesión (mostrar login). Ya viene con valor inicial correcto: no hay parpadeo. */
    val session: StateFlow<Session?> = observeSession()

    fun logout() {
        viewModelScope.launch { logoutUseCase() }
    }
}
