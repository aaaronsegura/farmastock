package cl.inacap.farmastock.domain.repository

import cl.inacap.farmastock.domain.model.ReportFile
import cl.inacap.farmastock.domain.model.ReportFormat
import cl.inacap.farmastock.domain.model.ReportTable
import cl.inacap.farmastock.domain.model.ReportType

interface ReportRepository {
    suspend fun build(type: ReportType): ReportTable
}

interface ReportExporter {
    suspend fun export(table: ReportTable, format: ReportFormat): ReportFile
}
