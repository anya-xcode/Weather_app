package com.weathersnap.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.weathersnap.domain.model.CityInfo
import com.weathersnap.domain.model.WeatherInfo
import com.weathersnap.domain.repository.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject

data class WeatherUiState(
    val query: String = "",
    val suggestions: List<CityInfo> = emptyList(),
    val showSuggestions: Boolean = false,
    val isLoadingSuggestions: Boolean = false,
    val selectedCity: CityInfo? = null,
    val weatherInfo: WeatherInfo? = null,
    val isLoadingWeather: Boolean = false,
    val errorMessage: String? = null,
    val weatherLoaded: Boolean = false
)

@OptIn(FlowPreview::class)
@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _queryFlow = MutableStateFlow("")
    private val gson = Gson()

    init {
        // Debounced city suggestions
        viewModelScope.launch {
            _queryFlow
                .debounce(350)
                .distinctUntilChanged()
                .filter { it.length > 2 }
                .collect { query ->
                    searchCities(query)
                }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(
                query = query,
                showSuggestions = query.length > 2,
                errorMessage = null
            )
        }
        _queryFlow.value = query

        if (query.length <= 2) {
            _uiState.update {
                it.copy(
                    suggestions = emptyList(),
                    showSuggestions = false,
                    isLoadingSuggestions = false
                )
            }
        }
    }

    private fun searchCities(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSuggestions = true) }

            weatherRepository.searchCities(query)
                .onSuccess { cities ->
                    _uiState.update {
                        it.copy(
                            suggestions = cities,
                            isLoadingSuggestions = false,
                            showSuggestions = cities.isNotEmpty()
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            suggestions = emptyList(),
                            isLoadingSuggestions = false,
                            errorMessage = "Failed to search cities: ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun onCitySelected(city: CityInfo) {
        _uiState.update {
            it.copy(
                selectedCity = city,
                query = city.displayName,
                showSuggestions = false,
                suggestions = emptyList()
            )
        }
        fetchWeather(city)
    }

    fun onSearchClick() {
        val state = _uiState.value
        if (state.query.length > 2) {
            _uiState.update { it.copy(showSuggestions = false) }
            // If a city is already selected with matching name, fetch weather
            state.selectedCity?.let {
                fetchWeather(it)
                return
            }
            // Otherwise search for cities first
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingWeather = true) }
                weatherRepository.searchCities(state.query)
                    .onSuccess { cities ->
                        if (cities.isNotEmpty()) {
                            val city = cities.first()
                            _uiState.update {
                                it.copy(
                                    selectedCity = city,
                                    query = city.displayName
                                )
                            }
                            fetchWeather(city)
                        } else {
                            _uiState.update {
                                it.copy(
                                    isLoadingWeather = false,
                                    errorMessage = "No cities found for \"${state.query}\""
                                )
                            }
                        }
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(
                                isLoadingWeather = false,
                                errorMessage = error.localizedMessage ?: "Search failed"
                            )
                        }
                    }
            }
        }
    }

    private fun fetchWeather(city: CityInfo) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingWeather = true, errorMessage = null)
            }

            weatherRepository.getWeather(city)
                .onSuccess { weather ->
                    _uiState.update {
                        it.copy(
                            weatherInfo = weather,
                            isLoadingWeather = false,
                            weatherLoaded = true,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingWeather = false,
                            errorMessage = error.localizedMessage ?: "Failed to fetch weather"
                        )
                    }
                }
        }
    }

    fun getWeatherJson(): String {
        val weather = _uiState.value.weatherInfo ?: return ""
        val json = gson.toJson(weather)
        return URLEncoder.encode(json, StandardCharsets.UTF_8.toString())
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
