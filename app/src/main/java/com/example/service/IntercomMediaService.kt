package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.intercom.IntercomPrefs
import com.example.intercom.IntercomStateRepository
import com.example.intercom.LogEntryType
import com.example.intercom.RideLogEntry
import com.example.voice.GreetingManager
import com.example.voice.VoiceSpeaker
import com.example.weather.WeatherRepository
import com.example.weather.WeatherUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class IntercomMediaService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var speaker: VoiceSpeaker? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        speaker = VoiceSpeaker(this)
        setupMediaSession()
        IntercomStateRepository.setDrivingServiceRunning(true)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val deviceName = intent?.getStringExtra(EXTRA_DEVICE_NAME)
            ?: IntercomStateRepository.connectedDeviceName.value
            ?: IntercomPrefs.getTargetIntercomName(this)

        when (action) {
            ACTION_STOP_SERVICE -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_TRIGGER_VOICE -> {
                startForegroundWithNotification(deviceName)
                IntercomStateRepository.emitVoiceTrigger()
                val launchUi = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(EXTRA_TRIGGER_VOICE, true)
                }
                startActivity(launchUi)
            }

            ACTION_SPEAK_TEXT -> {
                startForegroundWithNotification(deviceName)
                val textToSpeak = intent.getStringExtra(EXTRA_SPEAK_TEXT).orEmpty()
                if (textToSpeak.isNotBlank()) {
                    speaker?.speak(textToSpeak)
                }
            }

            ACTION_INTERCOM_CONNECTED -> {
                startForegroundWithNotification(deviceName)
                greetAndAnnounceWeather()
            }

            else -> {
                startForegroundWithNotification(deviceName)
            }
        }
        return START_STICKY
    }

    private fun greetAndAnnounceWeather() {
        serviceScope.launch {
            val riderName = IntercomPrefs.getRiderName(this@IntercomMediaService)
            val greeting = GreetingManager.buildIntercomGreeting(riderName)
            val weatherState = WeatherRepository.fetchLiveWeather(this@IntercomMediaService)
            IntercomStateRepository.setWeatherState(weatherState)
            val weatherData = (weatherState as? WeatherUiState.Success)?.data
            val roadAdvice = GreetingManager.buildLiveRoadRiskNote(weatherData)
            val fullSpeech = "$greeting $roadAdvice"

            IntercomStateRepository.addLogEntry(
                RideLogEntry(
                    type = LogEntryType.ASSISTANT_REPLY,
                    title = "Kask Karşılaması",
                    body = fullSpeech
                )
            )
            if (IntercomPrefs.isAutoSpeakGreetingEnabled(this@IntercomMediaService)) {
                speaker?.speak(fullSpeech)
            }
        }
    }

    private fun setupMediaSession() {
        val session = MediaSession(this, "RSDostMediaSession")
        val state = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SKIP_TO_NEXT
            )
            .setState(PlaybackState.STATE_PAUSED, 0L, 1.0f)
            .build()
        session.setPlaybackState(state)
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                handleIntercomButtonPress()
            }

            override fun onPause() {
                handleIntercomButtonPress()
            }

            override fun onSkipToNext() {
                handleIntercomButtonPress()
            }
        })
        session.isActive = true
        mediaSession = session
    }

    private fun handleIntercomButtonPress() {
        IntercomStateRepository.emitVoiceTrigger()
        IntercomStateRepository.addLogEntry(
            RideLogEntry(
                type = LogEntryType.SYSTEM,
                title = "İnterkom Tuşu",
                body = "BLIC Y20 medya tuşu algılandı, sesli dinleme tetiklendi."
            )
        )
        speaker?.speak("Dinliyorum.")
    }

    private fun startForegroundWithNotification(deviceName: String) {
        val notification = buildNotification(deviceName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    private fun buildNotification(deviceName: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, IntercomMediaService::class.java).apply { action = ACTION_TRIGGER_VOICE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, IntercomMediaService::class.java).apply { action = ACTION_STOP_SERVICE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.notification_title_active))
            .setContentText("Hedef İnterkom: $deviceName")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.notification_action_voice), voiceIntent)
            .addAction(0, getString(R.string.notification_action_stop), stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        IntercomStateRepository.setDrivingServiceRunning(false)
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        speaker?.shutdown()
        speaker = null
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "rs_dost_driving_channel"
        private const val NOTIFICATION_ID = 2048

        const val ACTION_START_SERVICE = "com.example.action.START_DRIVING"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_DRIVING"
        const val ACTION_INTERCOM_CONNECTED = "com.example.action.INTERCOM_CONNECTED"
        const val ACTION_TRIGGER_VOICE = "com.example.action.TRIGGER_VOICE"
        const val ACTION_SPEAK_TEXT = "com.example.action.SPEAK_TEXT"

        const val EXTRA_DEVICE_NAME = "extra_device_name"
        const val EXTRA_SPEAK_TEXT = "extra_speak_text"
        const val EXTRA_TRIGGER_VOICE = "extra_trigger_voice"
    }
}
