package com.weathersnap.data.repository

import com.weathersnap.data.local.dao.ReportDao
import com.weathersnap.data.local.entity.ReportEntity
import com.weathersnap.domain.model.Report
import com.weathersnap.domain.repository.ReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : ReportRepository {

    override fun getAllReports(): Flow<List<Report>> {
        return reportDao.getAllReports().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun saveReport(report: Report): Long {
        return reportDao.insertReport(report.toEntity())
    }

    override suspend fun deleteReport(id: Long) {
        reportDao.deleteReport(id)
    }

    private fun ReportEntity.toDomain(): Report {
        return Report(
            id = id,
            cityName = cityName,
            temperature = temperature,
            condition = condition,
            humidity = humidity,
            windSpeed = windSpeed,
            pressure = pressure,
            imagePath = imagePath,
            originalImageSize = originalImageSize,
            compressedImageSize = compressedImageSize,
            notes = notes,
            timestamp = timestamp
        )
    }

    private fun Report.toEntity(): ReportEntity {
        return ReportEntity(
            id = id,
            cityName = cityName,
            temperature = temperature,
            condition = condition,
            humidity = humidity,
            windSpeed = windSpeed,
            pressure = pressure,
            imagePath = imagePath,
            originalImageSize = originalImageSize,
            compressedImageSize = compressedImageSize,
            notes = notes,
            timestamp = timestamp
        )
    }
}
