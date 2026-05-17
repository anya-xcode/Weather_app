package com.weathersnap.domain.repository

import com.weathersnap.domain.model.Report
import kotlinx.coroutines.flow.Flow

interface ReportRepository {
    fun getAllReports(): Flow<List<Report>>
    suspend fun saveReport(report: Report): Long
    suspend fun deleteReport(id: Long)
}
