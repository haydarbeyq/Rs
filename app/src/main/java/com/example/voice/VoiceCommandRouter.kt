package com.example.voice

import com.example.weather.LiveWeatherData
import java.util.Locale

sealed class VoiceIntentResult {
    data class StartRoute(val destination: String, val spokenFeedback: String) : VoiceIntentResult()
    data class ChatResponse(val replyText: String) : VoiceIntentResult()
}

object VoiceCommandRouter {
    fun processSpokenText(
        spokenText: String,
        riderName: String = "Haydar",
        busyCallMessage: String = GreetingManager.BUSY_CALL_MESSAGE,
        liveWeather: LiveWeatherData? = null
    ): VoiceIntentResult {
        val raw = spokenText.trim()
        val lower = raw.lowercase(Locale("tr", "TR"))
        val routeKeywords = listOf("rota", "götür", "git", "yol tarifi", "navigasyon")
        val isRouteCommand = routeKeywords.any { lower.contains(it) }

        if (isRouteCommand) {
            val extractedDest = extractDestination(raw)
            if (extractedDest.isNotBlank()) {
                val roadNote = GreetingManager.buildLiveRoadRiskNote(liveWeather)
                return VoiceIntentResult.StartRoute(
                    destination = extractedDest,
                    spokenFeedback = "$extractedDest için rota başlatılıyor. $roadNote"
                )
            } else {
                return VoiceIntentResult.ChatResponse(
                    "Nereye gitmek istediğini tam yakalayamadım $riderName, örneğin 'Kahramankazan'a git' diyebilirsin."
                )
            }
        }

        val chatReply = CompanionChatEngine.reply(
            userMessage = raw,
            riderName = riderName,
            busyCallMessage = busyCallMessage,
            liveWeather = liveWeather
        )
        return VoiceIntentResult.ChatResponse(chatReply)
    }

    private fun extractDestination(sentence: String): String {
        var cleaned = sentence.trim()
        val trLocale = Locale("tr", "TR")
        val prefixes = listOf(
            "beni ", "bana ", "rota oluştur ", "rota ", "navigasyon ", "yol tarifi "
        )
        for (prefix in prefixes) {
            if (cleaned.lowercase(trLocale).startsWith(prefix)) {
                cleaned = cleaned.substring(prefix.length).trim()
            }
        }
        val suffixes = listOf(
            "götür", "gidelim", "git", "rotası", "rota", "yol tarifi", "adresine"
        )
        for (suffix in suffixes) {
            if (cleaned.lowercase(trLocale).endsWith(suffix)) {
                cleaned = cleaned.substring(0, cleaned.length - suffix.length).trim()
            }
        }
        cleaned = cleaned
            .replace(Regex("'(ya|ye|a|e)$", RegexOption.IGNORE_CASE), "")
            .trim()
        return cleaned
    }
}
