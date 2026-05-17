package com.weathersnap.data.repository

import com.weathersnap.data.remote.GeocodingApiService
import com.weathersnap.data.remote.WeatherApiService
import com.weathersnap.domain.model.CityInfo
import com.weathersnap.domain.model.WeatherInfo
import com.weathersnap.domain.repository.WeatherRepository
import com.weathersnap.util.WeatherCodeMapper
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val geocodingApi: GeocodingApiService,
    private val weatherApi: WeatherApiService
) : WeatherRepository {

    // In-memory cache for city suggestions to avoid repeated API calls
    private val cityCache = mutableMapOf<String, List<CityInfo>>()

    override suspend fun searchCities(query: String): Result<List<CityInfo>> {
        return try {
            val normalizedQuery = query.trim().lowercase()

            // Return cached result if available
            cityCache[normalizedQuery]?.let {
                return Result.success(it)
            }

            val response = geocodingApi.searchCities(name = query)
            val cities = response.results?.map { result ->
                CityInfo(
                    id = result.id,
                    name = result.name,
                    country = result.country ?: "",
                    admin1 = result.admin1 ?: "",
                    latitude = result.latitude,
                    longitude = result.longitude
                )
            } ?: emptyList()

            // Cache the result
            cityCache[normalizedQuery] = cities
            Result.success(cities)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getWeather(city: CityInfo): Result<WeatherInfo> {
        return try {
            val response = weatherApi.getCurrentWeather(
                latitude = city.latitude,
                longitude = city.longitude
            )
            val current = response.current
                ?: return Result.failure(Exception("No weather data available"))

            val weatherInfo = WeatherInfo(
                cityName = city.displayName,
                temperature = current.temperature,
                condition = WeatherCodeMapper.getCondition(current.weatherCode),
                humidity = current.humidity,
                windSpeed = current.windSpeed,
                pressure = current.pressure,
                weatherCode = current.weatherCode
            )
            Result.success(weatherInfo)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
