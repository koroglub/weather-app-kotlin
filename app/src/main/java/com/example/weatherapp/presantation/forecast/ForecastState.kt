package com.example.weatherapp.presentation.forecast

import com.example.weatherapp.data.model.ForecastResponse

data class ForecastState(
    val isLoading: Boolean = false,
    val forecast: ForecastResponse? = null,
    val error: String? = null
)

sealed class ForecastIntent {
    data class LoadForecast(val lat: Double, val lon: Double) : ForecastIntent()
}