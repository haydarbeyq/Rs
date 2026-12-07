package com.example.ui

import android.Manifest
import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.intercom.IntercomPrefs
import com.example.intercom.IntercomStateRepository
import com.example.intercom.LogEntryType
import com.example.intercom.RideLogEntry
import com.example.service.CallAlertListenerService
import com.example.service.IntercomMediaService
import com.example.voice.GreetingManager
import com.example.voice.NavigationLauncher
import com.example.voice.VoiceCommandRouter
import com.example.voice.VoiceIntentResult
import com.example.voice.VoiceListener
import com.example.voice.VoiceSpeaker
import com.example.weather.LiveWeatherData
import com.example.weather.WeatherRepository
import com.example.weather.WeatherUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PermissionStatusSnapshot(
    val bluetoothConnectGranted: Boolean = false,
    val recordAudioGranted: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val readPhoneStateGranted: Boolean = false,
    val coarseLocationGranted: Boolean = false,
    val notificationListenerEnabled: Boolean = false
)

data class RsDostUiState(
    val targetIntercomName: String = IntercomPrefs.DEFAULT_INTERCOM_NAME,
    val autoLaunchEnabled: Boolean = true,
    val autoSpeakGreeting: Boolean = true,
    val callAlertEnabled: Boolean = true,
    val riderName: String = IntercomPrefs.DEFAULT_RIDER_NAME,
    val busyCallMessage: String = GreetingManager.BUSY_CALL_MESSAGE,
    val weatherCity: String = IntercomPrefs.DEFAULT_WEATHER_CITY,
    val greetingText: String = GreetingManager.buildIntercomGreeting(),
    val isIntercomConnected: Boolean = false,
    val connectedDeviceName: String? = null,
    val isDrivingServiceRunning: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val voiceRmsDb: Float = 0f,
    val lastSpokenReply: String = "Kask interkomuna bağlandığında seni sesli karşılayacağım.",
    val lastHeardText: String? = null,
    val voiceErrorMessage: String? = null,
    val weatherState: WeatherUiState = WeatherUiState.Idle,
    val liveWeather: LiveWeatherData? = null,
    val lastCallAlert: String? = null,
    val pairedBluetoothDevices: List<String> = emptyList(),
    val rideLog: List<RideLogEntry> = emptyList(),
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot(),
    val isSpeechRecognitionAvailable: Boolean = true
)

class RsDostViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext

    private val _uiState = MutableStateFlow(
        RsDostUiState(
            targetIntercomName = IntercomPrefs.getTargetIntercomName(appContext),
            autoLaunchEnabled = IntercomPrefs.isAutoLaunchEnabled(appContext),
            autoSpeakGreeting = IntercomPrefs.isAutoSpeakGreetingEnabled(appContext),
            callAlertEnabled = IntercomPrefs.isCallAlertEnabled(appContext),
            riderName = IntercomPrefs.getRiderName(appContext),
            busyCallMessage = IntercomPrefs.getBusyCallMessage(appContext),
            weatherCity = IntercomPrefs.getWeatherCity(appContext),
            greetingText = GreetingManager.buildIntercomGreeting(IntercomPrefs.getRiderName(appContext))
        )
    )
    val uiState: StateFlow<RsDostUiState> = _uiState.asStateFlow()

    private val voiceSpeaker = VoiceSpeaker(
        context = appContext,
        onSpeakingStateChanged = { speaking ->
            _uiState.update { it.copy(isSpeaking = speaking) }
        }
    )

    private val voiceListener = VoiceListener(
        context = appContext,
        onListeningStateChanged = { listening ->
            _uiState.update { it.copy(isListening = listening) }
        },
        onRmsChanged = { rms ->
            _uiState.update { it.copy(voiceRmsDb = rms) }
        },
        onResultText = { spokenText ->
            handleUserCommand(spokenText)
        },
        onErrorMessage = { errMsg ->
            _uiState.update { it.copy(voiceErrorMessage = errMsg) }
        }
    )

    init {
        _uiState.update {
            it.copy(isSpeechRecognitionAvailable = voiceListener.isAvailable())
        }
        observeRepository()
        refreshPermissionsAndDevices()
        refreshWeather()
    }

    private fun observeRepository() {
        viewModelScope.launch {
            IntercomStateRepository.isIntercomConnected.collect { connected ->
                _uiState.update { it.copy(isIntercomConnected = connected) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.connectedDeviceName.collect { name ->
                _uiState.update { it.copy(connectedDeviceName = name) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.isDrivingServiceRunning.collect { running ->
                _uiState.update { it.copy(isDrivingServiceRunning = running) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.weatherState.collect { wState ->
                _uiState.update { it.copy(weatherState = wState) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.latestWeather.collect { live ->
                _uiState.update { it.copy(liveWeather = live) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.lastCallAlert.collect { caller ->
                _uiState.update { it.copy(lastCallAlert = caller) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.rideLog.collect { log ->
                _uiState.update { it.copy(rideLog = log) }
            }
        }
        viewModelScope.launch {
            IntercomStateRepository.voiceTriggerEvents.collect {
                startVoiceListening()
            }
        }
    }

    fun refreshPermissionsAndDevices() {
        val btGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasPermission(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            true
        }
        val audioGranted = hasPermission(Manifest.permission.RECORD_AUDIO)
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }
        val phoneGranted = hasPermission(Manifest.permission.READ_PHONE_STATE)
        val locationGranted = hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        val listenerEnabled = CallAlertListenerService.isNotificationListenerEnabled(appContext)

        val pairedNames = loadPairedBluetoothDevices(btGranted)

        _uiState.update {
            it.copy(
                permissions = PermissionStatusSnapshot(
                    bluetoothConnectGranted = btGranted,
                    recordAudioGranted = audioGranted,
                    postNotificationsGranted = notifGranted,
                    readPhoneStateGranted = phoneGranted,
                    coarseLocationGranted = locationGranted,
                    notificationListenerEnabled = listenerEnabled
                ),
                pairedBluetoothDevices = pairedNames,
                greetingText = GreetingManager.buildIntercomGreeting(it.riderName)
            )
        }
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun loadPairedBluetoothDevices(btGranted: Boolean): List<String> {
        if (!btGranted) return emptyList()
        return try {
            val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = btManager?.adapter ?: return emptyList()
            @Suppress("MissingPermission")
            adapter.bondedDevices
                ?.mapNotNull { device ->
                    try {
                        device.name?.takeIf { it.isNotBlank() }
                    } catch (_: SecurityException) {
                        null
                    }
                }
                ?.distinct()
                ?.sorted()
                ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun refreshWeather() {
        viewModelScope.launch {
            IntercomStateRepository.setWeatherState(WeatherUiState.Loading)
            val result = WeatherRepository.fetchLiveWeather(appContext)
            IntercomStateRepository.setWeatherState(result)
        }
    }

    fun startVoiceListening() {
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            _uiState.update {
                it.copy(voiceErrorMessage = "Sesli komut için önce mikrofon izni vermelisin.")
            }
            return
        }
        _uiState.update { it.copy(voiceErrorMessage = null) }
        voiceSpeaker.stop()
        voiceListener.startListening()
    }

    fun stopVoiceListening() {
        voiceListener.stopListening()
    }

    fun handleUserCommand(inputText: String) {
        val clean = inputText.trim()
        if (clean.isEmpty()) return

        _uiState.update {
            it.copy(
                lastHeardText = clean,
                voiceErrorMessage = null
            )
        }

        IntercomStateRepository.addLogEntry(
            RideLogEntry(
                type = LogEntryType.RIDER_VOICE,
                title = "${_uiState.value.riderName} (Komut)",
                body = clean
            )
        )

        val state = _uiState.value
        when (
            val intentResult = VoiceCommandRouter.processSpokenText(
                spokenText = clean,
                riderName = state.riderName,
                busyCallMessage = state.busyCallMessage,
                liveWeather = state.liveWeather
            )
        ) {
            is VoiceIntentResult.StartRoute -> {
                _uiState.update { it.copy(lastSpokenReply = intentResult.spokenFeedback) }
                IntercomStateRepository.addLogEntry(
                    RideLogEntry(
                        type = LogEntryType.NAVIGATION,
                        title = "Rota: ${intentResult.destination}",
                        body = intentResult.spokenFeedback,
                        routeDestination = intentResult.destination
                    )
                )
                voiceSpeaker.speak(intentResult.spokenFeedback)
                NavigationLauncher.launchGoogleNavigation(appContext, intentResult.destination)
            }

            is VoiceIntentResult.ChatResponse -> {
                _uiState.update { it.copy(lastSpokenReply = intentResult.replyText) }
                IntercomStateRepository.addLogEntry(
                    RideLogEntry(
                        type = LogEntryType.ASSISTANT_REPLY,
                        title = "RS-Dost Yanıtı",
                        body = intentResult.replyText
                    )
                )
                voiceSpeaker.speak(intentResult.replyText)
            }
        }
    }

    fun toggleDrivingService() {
        val running = _uiState.value.isDrivingServiceRunning
        val intent = Intent(appContext, IntercomMediaService::class.java).apply {
            action = if (running) {
                IntercomMediaService.ACTION_STOP_SERVICE
            } else {
                IntercomMediaService.ACTION_INTERCOM_CONNECTED
            }
            putExtra(IntercomMediaService.EXTRA_DEVICE_NAME, _uiState.value.targetIntercomName)
        }
        if (running) {
            appContext.startService(intent)
        } else {
            ContextCompat.startForegroundService(appContext, intent)
        }
    }

    fun speakText(text: String) {
        voiceSpeaker.speak(text)
    }

    fun launchNavigation(destination: String) {
        NavigationLauncher.launchGoogleNavigation(appContext, destination)
    }

    fun updateTargetIntercomName(name: String) {
        IntercomPrefs.setTargetIntercomName(appContext, name)
        _uiState.update { it.copy(targetIntercomName = name) }
    }

    fun updateAutoLaunchEnabled(enabled: Boolean) {
        IntercomPrefs.setAutoLaunchEnabled(appContext, enabled)
        _uiState.update { it.copy(autoLaunchEnabled = enabled) }
    }

    fun updateAutoSpeakGreeting(enabled: Boolean) {
        IntercomPrefs.setAutoSpeakGreetingEnabled(appContext, enabled)
        _uiState.update { it.copy(autoSpeakGreeting = enabled) }
    }

    fun updateCallAlertEnabled(enabled: Boolean) {
        IntercomPrefs.setCallAlertEnabled(appContext, enabled)
        _uiState.update { it.copy(callAlertEnabled = enabled) }
    }

    fun updateRiderName(name: String) {
        IntercomPrefs.setRiderName(appContext, name)
        val effective = IntercomPrefs.getRiderName(appContext)
        _uiState.update {
            it.copy(
                riderName = name,
                greetingText = GreetingManager.buildIntercomGreeting(effective)
            )
        }
    }

    fun updateBusyCallMessage(message: String) {
        IntercomPrefs.setBusyCallMessage(appContext, message)
        _uiState.update { it.copy(busyCallMessage = message) }
    }

    fun updateWeatherCity(city: String) {
        IntercomPrefs.setWeatherCity(appContext, city)
        _uiState.update { it.copy(weatherCity = city) }
    }

    fun clearLog() {
        IntercomStateRepository.clearLog()
    }

    override fun onCleared() {
        voiceListener.destroy()
        voiceSpeaker.shutdown()
        super.onCleared()
    }
}
