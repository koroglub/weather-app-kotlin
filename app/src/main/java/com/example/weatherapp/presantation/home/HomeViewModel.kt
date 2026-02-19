package com.example.weatherapp.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherapp.domain.repository.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: WeatherRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    // Varsayılan başkentler
    private val defaultCities = listOf(
        Pair(48.8566, 2.3522),   // Paris
        Pair(51.5074, -0.1278),  // Londra
        Pair(40.4168, -3.7038),  // Madrid
        Pair(52.5200, 13.4050),  // Berlin
        Pair(41.9028, 12.4964),  // Roma
        Pair(59.9139, 10.7522),  // Oslo
        Pair(55.6761, 12.5683),  // Kopenhag
        Pair(48.2082, 16.3738),  // Viyana
        Pair(50.0755, 14.4378),  // Prag
        Pair(47.4979, 19.0402)   // Budapeşte
    )

    fun handleIntent(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.LoadWeatherByLocation -> loadWeather(intent.lat, intent.lon)
            is HomeIntent.SearchCity -> searchCity(intent.city)
            is HomeIntent.LoadLastOrDefault -> loadLastOrDefault()
            else -> {}
        }
    }

    private fun loadWeather(lat: Double, lon: Double) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            repository.getCurrentWeather(lat, lon)
                .onSuccess { weather ->
                    _state.value = HomeState(weather = weather)
                    // Son konumu kaydet
                    saveLastLocation(lat, lon)
                }
                .onFailure { error ->
                    _state.value = HomeState(error = error.message)
                }
        }
    }

    private fun searchCity(city: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            repository.getWeatherByCity(city)
                .onSuccess { weather ->
                    _state.value = HomeState(weather = weather)
                    // Arama başarılıysa koordinatları kaydet
                    saveLastLocation(weather.coord.lat, weather.coord.lon)
                }
                .onFailure { error ->
                    _state.value = HomeState(error = error.message)
                }
        }
    }

    private fun loadLastOrDefault() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            // Önce son konumu kontrol et
            val prefs = context.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
            val lastLat = prefs.getFloat("last_lat", Float.MIN_VALUE).toDouble()
            val lastLon = prefs.getFloat("last_lon", Float.MIN_VALUE).toDouble()

            if (lastLat != Float.MIN_VALUE.toDouble()) {
                // Son konum var, onu kullan
                repository.getCurrentWeather(lastLat, lastLon)
                    .onSuccess { weather ->
                        _state.value = HomeState(weather = weather)
                    }
                    .onFailure {
                        // Son konum da başarısız olursa rastgele başkent
                        loadRandomCapital()
                    }
            } else {
                // Hiç konum yok, rastgele başkent
                loadRandomCapital()
            }
        }
    }

    private suspend fun loadRandomCapital() {
        val randomCity = defaultCities.random()
        repository.getCurrentWeather(randomCity.first, randomCity.second)
            .onSuccess { weather ->
                _state.value = HomeState(weather = weather)
            }
            .onFailure { error ->
                _state.value = HomeState(error = error.message)
            }
    }

    private fun saveLastLocation(lat: Double, lon: Double) {
        val prefs = context.getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
        prefs.edit()
            .putFloat("last_lat", lat.toFloat())
            .putFloat("last_lon", lon.toFloat())
            .apply()
    }
}