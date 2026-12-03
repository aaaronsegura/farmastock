package cl.inacap.farmastock.ui.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.AlertItem
import cl.inacap.farmastock.domain.model.DEFAULT_EXPIRY_ALERT_DAYS
import cl.inacap.farmastock.domain.usecase.MarkAlertHandledUseCase
import cl.inacap.farmastock.domain.usecase.ObserveAlertsUseCase
import cl.inacap.farmastock.domain.usecase.ObserveWarnDaysUseCase
import cl.inacap.farmastock.domain.usecase.SetWarnDaysUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlertsUiState(
    val alerts: List<AlertItem> = emptyList(),
    val warnDays: Int = DEFAULT_EXPIRY_ALERT_DAYS
)

@HiltViewModel
class AlertsViewModel @Inject constructor(
    observeAlerts: ObserveAlertsUseCase,
    observeWarnDays: ObserveWarnDaysUseCase,
    private val markHandled: MarkAlertHandledUseCase,
    private val setWarnDays: SetWarnDaysUseCase
) : ViewModel() {

    val state: StateFlow<AlertsUiState> = combine(observeAlerts(), observeWarnDays()) { alerts, days ->
        AlertsUiState(alerts, days)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlertsUiState())

    fun onHandled(item: AlertItem) {
        viewModelScope.launch { markHandled(item) }
    }

    fun onWarnDaysChange(delta: Int) {
        viewModelScope.launch { setWarnDays(state.value.warnDays + delta) }
    }
}
