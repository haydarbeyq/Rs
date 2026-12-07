package com.example.intercom

import android.content.Context
import com.example.voice.GreetingManager

object IntercomPrefs {
    private const val PREFS_NAME = "rs_dost_intercom_prefs"
    private const val KEY_TARGET_NAME = "target_intercom_name"
    private const val KEY_AUTO_ENABLED = "auto_launch_enabled"
    private const val KEY_RIDER_NAME = "rider_name"
    private const val KEY_BUSY_MESSAGE = "busy_call_message"
    private const val KEY_WEATHER_CITY = "weather_city"
    private const val KEY_CALL_ALERT_ENABLED = "call_alert_enabled"
    private const val KEY_AUTO_GREETING = "auto_speak_greeting"

    const val DEFAULT_INTERCOM_NAME = "BLIC Y20"
    const val DEFAULT_RIDER_NAME = "Haydar"
    const val DEFAULT_WEATHER_CITY = "Ankara,TR"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun setTargetIntercomName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_TARGET_NAME, name.trim()).apply()
    }

    fun getTargetIntercomName(context: Context): String {
        val p = prefs(context)
        return if (!p.contains(KEY_TARGET_NAME)) {
            DEFAULT_INTERCOM_NAME
        } else {
            p.getString(KEY_TARGET_NAME, DEFAULT_INTERCOM_NAME).orEmpty()
        }
    }

    fun setAutoLaunchEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_ENABLED, enabled).apply()
    }

    fun isAutoLaunchEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_ENABLED, true)

    fun isMatchingIntercom(context: Context, connectedDeviceName: String?): Boolean {
        if (!isAutoLaunchEnabled(context)) return false
        val target = getTargetIntercomName(context).trim()
        val actual = connectedDeviceName?.trim().orEmpty()
        if (target.isEmpty() || actual.isEmpty()) return false
        return actual.contains(target, ignoreCase = true)
    }

    fun setRiderName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_RIDER_NAME, name.trim().ifEmpty { DEFAULT_RIDER_NAME }).apply()
    }

    fun getRiderName(context: Context): String =
        prefs(context).getString(KEY_RIDER_NAME, DEFAULT_RIDER_NAME)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_RIDER_NAME

    fun setBusyCallMessage(context: Context, message: String) {
        prefs(context).edit().putString(KEY_BUSY_MESSAGE, message.trim()).apply()
    }

    fun getBusyCallMessage(context: Context): String =
        prefs(context).getString(KEY_BUSY_MESSAGE, GreetingManager.BUSY_CALL_MESSAGE)
            ?.takeIf { it.isNotBlank() } ?: GreetingManager.BUSY_CALL_MESSAGE

    fun setWeatherCity(context: Context, city: String) {
        prefs(context).edit().putString(KEY_WEATHER_CITY, city.trim().ifEmpty { DEFAULT_WEATHER_CITY }).apply()
    }

    fun getWeatherCity(context: Context): String =
        prefs(context).getString(KEY_WEATHER_CITY, DEFAULT_WEATHER_CITY)
            ?.takeIf { it.isNotBlank() } ?: DEFAULT_WEATHER_CITY

    fun setCallAlertEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_CALL_ALERT_ENABLED, enabled).apply()
    }

    fun isCallAlertEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CALL_ALERT_ENABLED, true)

    fun setAutoSpeakGreetingEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_GREETING, enabled).apply()
    }

    fun isAutoSpeakGreetingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_GREETING, true)
}
