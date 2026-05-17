package com.weathersnap.domain.model

data class WeatherInfo(
    val cityName: String,
    val temperature: Double,
    val condition: String,
    val humidity: Int,
    val windSpeed: Double,
    val pressure: Double,
    val weatherCode: Int
)
