package com.example.intercom

import com.example.weather.LiveWeatherData
import com.example.weather.WeatherUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class LogEntryType {
    SYSTEM,
    RIDER_VOICE,
    ASSISTANT_REPLY,
    NAVIGATION,
    CALL_ALERT
}

data class RideLogEntry(
    val id: Long = System.nanoTime(),
    val timestamp: String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()),
    val type: LogEntryType,
    val title: String,
    val body: String,
    val routeDestination: String? = null
)

object IntercomStateRepository {
    private val _isIntercomConnected = MutableStateFlow(false)
    val isIntercomConnected: StateFlow<Boolean> = _isIntercomConnected.asStateFlow()

    private val _connectedDeviceName = MutableStateFlow<String?>(null)
    val connectedDeviceName: StateFlow<String?> = _connectedDeviceName.asStateFlow()

    private val _isDrivingServiceRunning = MutableStateFlow(false)
    val isDrivingServiceRunning: StateFlow<Boolean> = _isDrivingServiceRunning.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _latestWeather = MutableStateFlow<LiveWeatherData?>(null)
    val latestWeather: StateFlow<LiveWeatherData?> = _latestWeather.asStateFlow()

    private val _lastCallAlert = MutableStateFlow<String?>(null)
    val lastCallAlert: StateFlow<String?> = _lastCallAlert.asStateFlow()

    private val _rideLog = MutableStateFlow<List<RideLogEntry>>(emptyList())
    val rideLog: StateFlow<List<RideLogEntry>> = _rideLog.asStateFlow()

    private val _voiceTriggerEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val voiceTriggerEvents = _voiceTriggerEvents.asSharedFlow()

    fun setIntercomConnection(connected: Boolean, deviceName: String?) {
        _isIntercomConnected.value = connected
        _connectedDeviceName.value = if (connected) deviceName else null
    }

    fun setDrivingServiceRunning(running: Boolean) {
        _isDrivingServiceRunning.value = running
    }

    fun setWeatherState(state: WeatherUiState) {
        _weatherState.value = state
        if (state is WeatherUiState.Success) {
            _latestWeather.value = state.data
        }
    }

    fun setLastCallAlert(callerInfo: String?) {
        _lastCallAlert.value = callerInfo
    }

    fun addLogEntry(entry: RideLogEntry) {
        _rideLog.update { current -> (listOf(entry) + current).take(60) }
    }

    fun clearLog() {
        _rideLog.value = emptyList()
    }

    fun emitVoiceTrigger() {
        _voiceTriggerEvents.tryEmit(Unit)
    }
}
