package com.weathersnap.util

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodeMapperTest {

    @Test
    fun `code 0 maps to Clear sky`() {
        assertEquals("Clear sky", WeatherCodeMapper.getCondition(0))
    }

    @Test
    fun `code 2 maps to Partly cloudy`() {
        assertEquals("Partly cloudy", WeatherCodeMapper.getCondition(2))
    }

    @Test
    fun `code 3 maps to Overcast`() {
        assertEquals("Overcast", WeatherCodeMapper.getCondition(3))
    }

    @Test
    fun `code 61 maps to Slight rain`() {
        assertEquals("Slight rain", WeatherCodeMapper.getCondition(61))
    }

    @Test
    fun `code 95 maps to Thunderstorm`() {
        assertEquals("Thunderstorm", WeatherCodeMapper.getCondition(95))
    }

    @Test
    fun `unknown code maps to Unknown`() {
        assertEquals("Unknown", WeatherCodeMapper.getCondition(999))
    }

    @Test
    fun `all fog codes are correct`() {
        assertEquals("Foggy", WeatherCodeMapper.getCondition(45))
        assertEquals("Depositing rime fog", WeatherCodeMapper.getCondition(48))
    }

    @Test
    fun `all snow codes are correct`() {
        assertEquals("Slight snowfall", WeatherCodeMapper.getCondition(71))
        assertEquals("Moderate snowfall", WeatherCodeMapper.getCondition(73))
        assertEquals("Heavy snowfall", WeatherCodeMapper.getCondition(75))
        assertEquals("Snow grains", WeatherCodeMapper.getCondition(77))
    }
}
