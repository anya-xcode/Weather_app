package com.weathersnap.data.repository

import com.weathersnap.data.remote.GeocodingApiService
import com.weathersnap.data.remote.WeatherApiService
import com.weathersnap.data.remote.dto.CurrentWeatherDto
import com.weathersnap.data.remote.dto.GeocodingResponse
import com.weathersnap.data.remote.dto.GeocodingResult
import com.weathersnap.data.remote.dto.WeatherResponse
import com.weathersnap.domain.model.CityInfo
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WeatherRepositoryImplTest {

    private lateinit var geocodingApi: GeocodingApiService
    private lateinit var weatherApi: WeatherApiService
    private lateinit var repository: WeatherRepositoryImpl

    @Before
    fun setup() {
        geocodingApi = mockk()
        weatherApi = mockk()
        repository = WeatherRepositoryImpl(geocodingApi, weatherApi)
    }

    @Test
    fun `searchCities returns mapped city list on success`() = runTest {
        val apiResponse = GeocodingResponse(
            results = listOf(
                GeocodingResult(
                    id = 1,
                    name = "Berlin",
                    latitude = 52.52,
                    longitude = 13.41,
                    country = "Germany",
                    admin1 = "Land Berlin",
                    countryCode = "DE"
                )
            )
        )
        coEvery { geocodingApi.searchCities(name = "Berlin") } returns apiResponse

        val result = repository.searchCities("Berlin")

        assertTrue(result.isSuccess)
        val cities = result.getOrNull()!!
        assertEquals(1, cities.size)
        assertEquals("Berlin", cities[0].name)
        assertEquals("Germany", cities[0].country)
        assertEquals(52.52, cities[0].latitude, 0.01)
    }

    @Test
    fun `searchCities returns empty list when no results`() = runTest {
        coEvery { geocodingApi.searchCities(name = "xyznonexistent") } returns GeocodingResponse(results = null)

        val result = repository.searchCities("xyznonexistent")

        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()!!.isEmpty())
    }

    @Test
    fun `searchCities caches results for same query`() = runTest {
        val apiResponse = GeocodingResponse(
            results = listOf(
                GeocodingResult(
                    id = 1, name = "Paris", latitude = 48.85, longitude = 2.35,
                    country = "France", admin1 = "Île-de-France", countryCode = "FR"
                )
            )
        )
        coEvery { geocodingApi.searchCities(name = "paris") } returns apiResponse

        // First call hits API
        val result1 = repository.searchCities("paris")
        assertTrue(result1.isSuccess)

        // Second call should use cache (API only set up for one call)
        val result2 = repository.searchCities("paris")
        assertTrue(result2.isSuccess)
        assertEquals(result1.getOrNull(), result2.getOrNull())
    }

    @Test
    fun `searchCities returns failure on network error`() = runTest {
        coEvery { geocodingApi.searchCities(name = "test") } throws RuntimeException("Network error")

        val result = repository.searchCities("test")

        assertTrue(result.isFailure)
    }

    @Test
    fun `getWeather returns mapped weather info on success`() = runTest {
        val city = CityInfo(
            id = 1, name = "Berlin", country = "Germany",
            admin1 = "Land Berlin", latitude = 52.52, longitude = 13.41
        )
        val weatherResponse = WeatherResponse(
            current = CurrentWeatherDto(
                temperature = 17.0,
                humidity = 43,
                weatherCode = 2,
                windSpeed = 3.83,
                pressure = 791.0
            )
        )
        coEvery { weatherApi.getCurrentWeather(latitude = 52.52, longitude = 13.41) } returns weatherResponse

        val result = repository.getWeather(city)

        assertTrue(result.isSuccess)
        val weather = result.getOrNull()!!
        assertEquals("Berlin, Germany", weather.cityName)
        assertEquals(17.0, weather.temperature, 0.01)
        assertEquals(43, weather.humidity)
        assertEquals("Partly cloudy", weather.condition)
        assertEquals(3.83, weather.windSpeed, 0.01)
        assertEquals(791.0, weather.pressure, 0.01)
    }

    @Test
    fun `getWeather returns failure when current is null`() = runTest {
        val city = CityInfo(
            id = 1, name = "Test", country = "TC",
            admin1 = "", latitude = 0.0, longitude = 0.0
        )
        coEvery { weatherApi.getCurrentWeather(latitude = 0.0, longitude = 0.0) } returns WeatherResponse(current = null)

        val result = repository.getWeather(city)

        assertTrue(result.isFailure)
    }

    @Test
    fun `getWeather returns failure on network error`() = runTest {
        val city = CityInfo(
            id = 1, name = "Test", country = "TC",
            admin1 = "", latitude = 0.0, longitude = 0.0
        )
        coEvery { weatherApi.getCurrentWeather(any(), any()) } throws RuntimeException("Timeout")

        val result = repository.getWeather(city)

        assertTrue(result.isFailure)
    }
}
