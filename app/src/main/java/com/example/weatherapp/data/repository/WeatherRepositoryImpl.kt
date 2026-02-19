package com.example.weatherapp.data.repository

import android.util.Log
import com.example.weatherapp.BuildConfig
import com.example.weatherapp.data.model.ForecastResponse
import com.example.weatherapp.data.model.WeatherResponse
import com.example.weatherapp.data.remote.WeatherApi
import com.example.weatherapp.domain.repository.WeatherRepository
import javax.inject.Inject

class WeatherRepositoryImpl @Inject constructor(
    private val api: WeatherApi
) : WeatherRepository {

   // private val apiKey = BuildConfig.WEATHER_API_KEY
   private val apiKey = "886f966888ed74cfde7cc94b3e099792"
    override suspend fun getCurrentWeather(lat: Double, lon: Double): Result<WeatherResponse> {
        return try {
            Log.d("WeatherRepo", "Fetching weather for lat=$lat, lon=$lon, apiKey=$apiKey")
            val response = api.getCurrentWeather(lat, lon, apiKey)
            Log.d("WeatherRepo", "Success: ${response.name}")
            Result.success(response)
        } catch (e: Exception) {
            Log.e("WeatherRepo", "Error: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getWeatherByCity(city: String): Result<WeatherResponse> {
        return try {
            Log.d("WeatherRepo", "Fetching weather for city=$city, apiKey=$apiKey")
            val response = api.getWeatherByCity(city, apiKey)
            Log.d("WeatherRepo", "Success: ${response.name}")
            Result.success(response)
        } catch (e: Exception) {
            Log.e("WeatherRepo", "Error: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getForecast(lat: Double, lon: Double): Result<ForecastResponse> {
        return try {
            Log.d("WeatherRepo", "Fetching forecast for lat=$lat, lon=$lon, apiKey=$apiKey")
            val response = api.getForecast(lat, lon, apiKey)
            Log.d("WeatherRepo", "Success: ${response.city.name}")
            Result.success(response)
        } catch (e: Exception) {
            Log.e("WeatherRepo", "Error: ${e.message}", e)
            Result.failure(e)
        }
    }
}