package com.example.myapplication.ui.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.WeatherRepository
import com.example.myapplication.model.WeatherResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class WeatherViewModel(
    private val weatherRepository: WeatherRepository
) : ViewModel() {

    private val _weatherState = MutableStateFlow<WeatherState>(WeatherState.Loading)
    val weatherState: StateFlow<WeatherState> = _weatherState

    @Suppress("TooGenericExceptionCaught")
    fun fetchWeather(lat: Double, lon: Double) {
        val cached = weatherRepository.getCachedWeather(lat, lon)
        _weatherState.value = cached?.let {
            WeatherState.Success(it.weather, it.updatedAt, it.isStale)
        } ?: WeatherState.Loading
        viewModelScope.launch {
            try {
                val snapshot = weatherRepository.getWeatherSnapshot(lat, lon)
                _weatherState.value = WeatherState.Success(
                    snapshot.weather,
                    snapshot.updatedAt,
                    snapshot.isStale
                )
            } catch (e: Exception) {
                _weatherState.value = WeatherState.Error(
                    "An error occurred: ${e.message ?: "Unable to load weather data"}"
                )
            }
        }
    }

    sealed class WeatherState {
        object Loading : WeatherState()
        data class Success(
            val weatherData: WeatherResponse,
            val updatedAt: Long? = null,
            val isStale: Boolean = false
        ) : WeatherState()
        data class Error(val message: String) : WeatherState()
    }
}
