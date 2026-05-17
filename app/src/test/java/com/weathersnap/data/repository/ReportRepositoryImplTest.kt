package com.weathersnap.data.repository

import com.weathersnap.data.local.dao.ReportDao
import com.weathersnap.data.local.entity.ReportEntity
import com.weathersnap.domain.model.Report
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ReportRepositoryImplTest {

    private lateinit var reportDao: ReportDao
    private lateinit var repository: ReportRepositoryImpl

    @Before
    fun setup() {
        reportDao = mockk()
        repository = ReportRepositoryImpl(reportDao)
    }

    @Test
    fun `getAllReports maps entities to domain models`() = runTest {
        val entities = listOf(
            ReportEntity(
                id = 1,
                cityName = "Berlin, Germany",
                temperature = 17.0,
                condition = "Partly cloudy",
                humidity = 43,
                windSpeed = 3.83,
                pressure = 791.0,
                imagePath = "/path/to/image.jpg",
                originalImageSize = 500_000,
                compressedImageSize = 80_000,
                notes = "Test note",
                timestamp = 1700000000000
            )
        )
        every { reportDao.getAllReports() } returns flowOf(entities)

        val reports = repository.getAllReports().first()

        assertEquals(1, reports.size)
        assertEquals("Berlin, Germany", reports[0].cityName)
        assertEquals(17.0, reports[0].temperature, 0.01)
        assertEquals("Test note", reports[0].notes)
        assertEquals(500_000, reports[0].originalImageSize)
        assertEquals(80_000, reports[0].compressedImageSize)
    }

    @Test
    fun `getAllReports returns empty list when no reports exist`() = runTest {
        every { reportDao.getAllReports() } returns flowOf(emptyList())

        val reports = repository.getAllReports().first()

        assertEquals(0, reports.size)
    }

    @Test
    fun `saveReport calls dao with correct entity`() = runTest {
        val report = Report(
            id = 0,
            cityName = "Paris, France",
            temperature = 22.0,
            condition = "Clear sky",
            humidity = 35,
            windSpeed = 2.5,
            pressure = 1013.0,
            imagePath = "/path/compressed.jpg",
            originalImageSize = 600_000,
            compressedImageSize = 90_000,
            notes = "Sunny day",
            timestamp = 1700000000000
        )
        coEvery { reportDao.insertReport(any()) } returns 1L

        val id = repository.saveReport(report)

        assertEquals(1L, id)
        coVerify {
            reportDao.insertReport(match {
                it.cityName == "Paris, France" &&
                it.temperature == 22.0 &&
                it.notes == "Sunny day"
            })
        }
    }

    @Test
    fun `deleteReport calls dao with correct id`() = runTest {
        coEvery { reportDao.deleteReport(42) } returns Unit

        repository.deleteReport(42)

        coVerify { reportDao.deleteReport(42) }
    }
}
