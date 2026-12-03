package cl.inacap.farmastock.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.inacap.farmastock.domain.model.ReportFile
import cl.inacap.farmastock.domain.model.ReportFormat
import cl.inacap.farmastock.domain.model.ReportType
import cl.inacap.farmastock.domain.usecase.GenerateReportUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReportsUiState(val isGenerating: Boolean = false, val error: Boolean = false)

@HiltViewModel
class ReportsViewModel @Inject constructor(private val generateReport: GenerateReportUseCase) : ViewModel() {

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private val files = Channel<ReportFile>(Channel.BUFFERED)
    /** Cada informe listo se entrega una sola vez a la pantalla, que lo comparte. */
    val generated: Flow<ReportFile> = files.receiveAsFlow()

    fun onGenerate(type: ReportType, format: ReportFormat) {
        if (_state.value.isGenerating) return
        viewModelScope.launch {
            _state.update { it.copy(isGenerating = true, error = false) }
            try {
                files.send(generateReport(type, format))
                _state.update { it.copy(isGenerating = false) }
            } catch (e: Exception) {
                _state.update { it.copy(isGenerating = false, error = true) }
            }
        }
    }
}
