package com.example.weatherapp.domain.repository

import com.example.weatherapp.data.model.ForecastResponse
import com.example.weatherapp.data.model.WeatherResponse

interface WeatherRepository {
    suspend fun getCurrentWeather(lat: Double, lon: Double): Result<WeatherResponse>
    suspend fun getWeatherByCity(city: String): Result<WeatherResponse>
    suspend fun getForecast(lat: Double, lon: Double): Result<ForecastResponse>
}