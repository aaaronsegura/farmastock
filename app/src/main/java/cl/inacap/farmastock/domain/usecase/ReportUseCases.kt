package cl.inacap.farmastock.domain.usecase

import cl.inacap.farmastock.domain.model.ReportFile
import cl.inacap.farmastock.domain.model.ReportFormat
import cl.inacap.farmastock.domain.model.ReportType
import cl.inacap.farmastock.domain.repository.ReportExporter
import cl.inacap.farmastock.domain.repository.ReportRepository
import javax.inject.Inject

/** CU-11: genera un informe en PDF o Excel a partir de los datos locales (funciona sin conexión). */
class GenerateReportUseCase @Inject constructor(
    private val reports: ReportRepository,
    private val exporter: ReportExporter
) {
    suspend operator fun invoke(type: ReportType, format: ReportFormat): ReportFile =
        exporter.export(reports.build(type), format)
}
