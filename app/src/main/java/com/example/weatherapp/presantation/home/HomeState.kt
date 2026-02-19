package com.example.weatherapp.presentation.home

import com.example.weatherapp.data.model.WeatherResponse

data class HomeState(
    val isLoading: Boolean = false,
    val weather: WeatherResponse? = null,
    val error: String? = null
)

sealed class HomeIntent {
    data class LoadWeatherByLocation(val lat: Double, val lon: Double) : HomeIntent()
    data class SearchCity(val city: String) : HomeIntent()
    object LoadLastOrDefault : HomeIntent()
}