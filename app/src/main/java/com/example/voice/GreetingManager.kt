package com.example.voice

import com.example.weather.LiveWeatherData
import java.util.Calendar
import kotlin.math.roundToInt

object GreetingManager {
    const val BUSY_CALL_MESSAGE = "Merhaba Haydar Bey, şu an müsait değil, sonra arayınız."

    fun buildIntercomGreeting(
        riderName: String = "Haydar",
        hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): String {
        return if (hourOfDay in 6..17) {
            "Merhaba $riderName, nasılsın?"
        } else {
            "İyi geceler $riderName Bey, nasılsın?"
        }
    }

    fun buildRoadRiskNote(temperatureC: Double?, isRaining: Boolean): String {
        val notes = mutableListOf<String>()
        if (temperatureC != null && temperatureC <= 3.0) {
            notes.add("hava soğuk (${temperatureC.roundToInt()}°C), köprü ve viyadüklerde gizli buzlanmaya dikkat")
        } else if (temperatureC != null && temperatureC <= 8.0) {
            notes.add("zemin serin (${temperatureC.roundToInt()}°C), lastik tutuşuna ve fren mesafesine dikkat")
        }
        if (isRaining) {
            notes.add("ıslak zemin ve yağış var, takip mesafesini artır")
        }
        return if (notes.isEmpty()) {
            if (temperatureC == null) {
                "Anlık hava verisi alınamadı, dikkatli sürüşe devam et."
            } else {
                "Yol koşulu normal görünüyor (${temperatureC.roundToInt()}°C)."
            }
        } else {
            "Dikkat: " + notes.joinToString(", ") + "."
        }
    }

    fun buildLiveRoadRiskNote(weather: LiveWeatherData?): String {
        if (weather == null) {
            return buildRoadRiskNote(temperatureC = null, isRaining = false)
        }
        val baseAdvice = buildRoadRiskNote(
            temperatureC = weather.temperatureC,
            isRaining = weather.isRaining
        )
        val descPart = weather.descriptionTr?.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
        return "${weather.cityName}$descPart: $baseAdvice"
    }
}
