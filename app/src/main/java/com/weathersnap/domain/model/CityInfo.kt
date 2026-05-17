package com.weathersnap.domain.model

data class CityInfo(
    val id: Long,
    val name: String,
    val country: String,
    val admin1: String,
    val latitude: Double,
    val longitude: Double
) {
    val displayName: String
        get() = if (country.isNotBlank()) "$name, $country" else name
}
