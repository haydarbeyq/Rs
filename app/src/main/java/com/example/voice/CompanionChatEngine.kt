package com.example.voice

import com.example.weather.LiveWeatherData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CompanionChatEngine {
    fun reply(
        userMessage: String,
        riderName: String = "Haydar",
        busyCallMessage: String = GreetingManager.BUSY_CALL_MESSAGE,
        liveWeather: LiveWeatherData? = null
    ): String {
        val clean = userMessage.trim()
        if (clean.isEmpty()) {
            return "Seni dinliyorum $riderName, nereye gidelim veya ne konuşalım?"
        }
        val lower = clean.lowercase(Locale("tr", "TR"))
        return when {
            "nasılsın" in lower || "naber" in lower ->
                "İyiyim $riderName, RS-Dost kaskında seninle yolda. Senin keyfin ve yolun nasıl?"

            "saat kaç" in lower || "saat" in lower -> {
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                "Saat şu an $timeStr $riderName."
            }

            "arama" in lower || "telefon" in lower || "müsait" in lower ->
                "Sürüşte gelen aramalar için mesajımız hazır: \"$busyCallMessage\""

            "çevirme" in lower || "polis" in lower || "denetim" in lower ->
                "Anlık çevirme sensörüm yok; şerit ve hız kurallarına uyarak güvenli ilerleyelim."

            "soğuk" in lower || "buz" in lower || "yağmur" in lower || "hava" in lower || "sıcaklık" in lower || "yol" in lower ->
                GreetingManager.buildLiveRoadRiskNote(liveWeather)

            "teşekkür" in lower || "sağ ol" in lower ->
                "Her zaman yanındayım $riderName, tekerine taş değmesin."

            else ->
                "Seni duydum $riderName: \"$clean\". Yol boyunca buradayım, kafanı dağıtmayacak şekilde eşlik ediyorum."
        }
    }
}
