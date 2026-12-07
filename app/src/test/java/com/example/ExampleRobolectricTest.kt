package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.intercom.IntercomPrefs
import com.example.voice.GreetingManager
import com.example.voice.VoiceCommandRouter
import com.example.voice.VoiceIntentResult
import com.example.weather.LiveWeatherData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("RS-Dost", appName)
  }

  @Test
  fun `intercom prefs matches BLIC Y20`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertTrue(IntercomPrefs.isMatchingIntercom(context, "BLIC Y20 Pro"))
  }

  @Test
  fun `greeting manager builds live weather road risk note`() {
    val coldRainy = LiveWeatherData(
      cityName = "Ankara",
      temperatureC = 2.0,
      feelsLikeC = -1.0,
      humidity = 85,
      windSpeedMs = 4.2,
      isRaining = true,
      conditionMain = "Rain",
      descriptionTr = "Hafif yağmurlu",
      updatedAtMillis = 0L,
      usedDeviceLocation = false
    )
    val note = GreetingManager.buildLiveRoadRiskNote(coldRainy)
    assertTrue(note.contains("Ankara"))
    assertTrue(note.contains("gizli buzlanmaya dikkat"))
    assertTrue(note.contains("ıslak zemin"))
  }

  @Test
  fun `voice router extracts destination and includes live weather`() {
    val weather = LiveWeatherData(
      cityName = "Ankara",
      temperatureC = 18.0,
      feelsLikeC = 18.0,
      humidity = 40,
      windSpeedMs = 2.0,
      isRaining = false,
      conditionMain = "Clear",
      descriptionTr = "Açık",
      updatedAtMillis = 0L,
      usedDeviceLocation = true
    )
    val result = VoiceCommandRouter.processSpokenText("Kahramankazan'a git", liveWeather = weather)
    assertTrue(result is VoiceIntentResult.StartRoute)
    val route = result as VoiceIntentResult.StartRoute
    assertEquals("Kahramankazan", route.destination)
    assertTrue(route.spokenFeedback.contains("18°C"))
  }
}
