package com.example.weather

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class OpenWeatherResponse(
    val name: String? = null,
    val main: MainMetrics? = null,
    val weather: List<WeatherCondition>? = null,
    val wind: WindMetrics? = null,
    val rain: RainMetrics? = null,
    val snow: RainMetrics? = null
)

@JsonClass(generateAdapter = true)
data class MainMetrics(
    val temp: Double,
    @Json(name = "feels_like") val feelsLike: Double? = null,
    val humidity: Int? = null
)

@JsonClass(generateAdapter = true)
data class WeatherCondition(
    val id: Int,
    val main: String,
    val description: String
)

@JsonClass(generateAdapter = true)
data class WindMetrics(
    val speed: Double? = null
)

@JsonClass(generateAdapter = true)
data class RainMetrics(
    @Json(name = "1h") val oneHour: Double? = null,
    @Json(name = "3h") val threeHours: Double? = null
)

data class LiveWeatherData(
    val cityName: String,
    val temperatureC: Double,
    val feelsLikeC: Double?,
    val humidity: Int?,
    val windSpeedMs: Double?,
    val isRaining: Boolean,
    val conditionMain: String?,
    val descriptionTr: String?,
    val updatedAtMillis: Long,
    val usedDeviceLocation: Boolean
)

sealed class WeatherUiState {
    data object Idle : WeatherUiState()
    data object Loading : WeatherUiState()
    data class Success(val data: LiveWeatherData) : WeatherUiState()
    data object MissingApiKey : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}
