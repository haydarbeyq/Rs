package com.example.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.intercom.IntercomPrefs
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object WeatherRepository {
    private const val BASE_URL = "https://api.openweathermap.org/"
    private const val PLACEHOLDER_KEY = "MY_OPENWEATHER_API_KEY"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()
    }

    private val api: OpenWeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenWeatherApi::class.java)
    }

    fun hasValidConfiguredKey(): Boolean {
        val key = BuildConfig.OPENWEATHER_API_KEY.trim()
        return key.isNotEmpty() && key != PLACEHOLDER_KEY
    }

    suspend fun fetchLiveWeather(context: Context): WeatherUiState = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.OPENWEATHER_API_KEY.trim()
        if (apiKey.isEmpty() || apiKey == PLACEHOLDER_KEY) {
            return@withContext WeatherUiState.MissingApiKey
        }

        val coords = getBestLastKnownLocation(context)
        val fallbackCity = IntercomPrefs.getWeatherCity(context)

        try {
            val response = if (coords != null) {
                api.getWeatherByCoordinates(
                    lat = coords.latitude,
                    lon = coords.longitude,
                    apiKey = apiKey
                )
            } else {
                api.getWeatherByCity(
                    cityQuery = fallbackCity,
                    apiKey = apiKey
                )
            }

            val main = response.main
                ?: return@withContext WeatherUiState.Error("Hava durumu yanıtı eksik geldi.")

            val primaryCondition = response.weather?.firstOrNull()
            val rainCode = primaryCondition?.id in 200..599
            val rainGroup = primaryCondition?.main?.lowercase() in setOf("rain", "drizzle", "thunderstorm")
            val rainVolume = (response.rain?.oneHour ?: 0.0) > 0.0 || (response.rain?.threeHours ?: 0.0) > 0.0
            val isRaining = rainCode || rainGroup || rainVolume

            val live = LiveWeatherData(
                cityName = response.name?.takeIf { it.isNotBlank() } ?: fallbackCity.substringBefore(","),
                temperatureC = main.temp,
                feelsLikeC = main.feelsLike,
                humidity = main.humidity,
                windSpeedMs = response.wind?.speed,
                isRaining = isRaining,
                conditionMain = primaryCondition?.main,
                descriptionTr = primaryCondition?.description?.replaceFirstChar { it.uppercase() },
                updatedAtMillis = System.currentTimeMillis(),
                usedDeviceLocation = coords != null
            )
            WeatherUiState.Success(live)
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                401 -> "OpenWeatherMap API anahtarı geçersiz veya henüz aktif değil."
                404 -> "Şehir bulunamadı: $fallbackCity"
                else -> "Hava servisi hatası (HTTP ${e.code()})."
            }
            WeatherUiState.Error(msg)
        } catch (_: IOException) {
            WeatherUiState.Error("İnternet bağlantısı kurulamadı; çevrimdışı sürüş devam ediyor.")
        } catch (e: Exception) {
            WeatherUiState.Error(e.localizedMessage ?: "Canlı hava durumu alınamadı.")
        }
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(context: Context): Location? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        var best: Location? = null
        for (provider in providers) {
            try {
                if (!lm.isProviderEnabled(provider)) continue
                val loc = lm.getLastKnownLocation(provider) ?: continue
                if (best == null || loc.time > best.time) {
                    best = loc
                }
            } catch (_: SecurityException) {
                // Ignored cleanly
            } catch (_: Exception) {
                // Ignored cleanly
            }
        }
        return best
    }
}
