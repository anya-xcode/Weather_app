package com.weathersnap.domain.repository

import com.weathersnap.domain.model.CityInfo
import com.weathersnap.domain.model.WeatherInfo

interface WeatherRepository {
    suspend fun searchCities(query: String): Result<List<CityInfo>>
    suspend fun getWeather(city: CityInfo): Result<WeatherInfo>
}
