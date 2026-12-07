package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.DirectionsBike
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.RsDostUiState
import com.example.voice.GreetingManager
import com.example.weather.WeatherUiState
import kotlin.math.roundToInt

@Composable
fun CockpitScreen(
    uiState: RsDostUiState,
    onToggleVoice: () -> Unit,
    onSubmitCommand: (String) -> Unit,
    onToggleDrivingMode: () -> Unit,
    onRefreshWeather: () -> Unit,
    onRequestWeatherPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    var typedCommand by rememberSaveable { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeroCockpitCard(
                uiState = uiState,
                onToggleDrivingMode = onToggleDrivingMode
            )

            WeatherRiskCard(
                weatherState = uiState.weatherState,
                liveWeather = uiState.liveWeather,
                hasLocationPermission = uiState.permissions.coarseLocationGranted,
                onRefreshWeather = onRefreshWeather,
                onRequestLocationPermission = onRequestWeatherPermissions
            )

            VoiceOrbSection(
                isListening = uiState.isListening,
                isSpeaking = uiState.isSpeaking,
                rmsDb = uiState.voiceRmsDb,
                lastHeardText = uiState.lastHeardText,
                lastSpokenReply = uiState.lastSpokenReply,
                voiceErrorMessage = uiState.voiceErrorMessage,
                onToggleVoice = onToggleVoice
            )

            QuickCommandChipsRow(
                onSelectCommand = { command ->
                    onSubmitCommand(command)
                }
            )

            ManualCommandInputBar(
                value = typedCommand,
                onValueChange = { typedCommand = it },
                onSend = {
                    val trimmed = typedCommand.trim()
                    if (trimmed.isNotEmpty()) {
                        onSubmitCommand(trimmed)
                        typedCommand = ""
                    }
                }
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun HeroCockpitCard(
    uiState: RsDostUiState,
    onToggleDrivingMode: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_rider_cockpit_1796621829819),
                contentDescription = stringResource(id = R.string.cockpit_banner_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colorScheme.background.copy(alpha = 0.78f),
                                colorScheme.background.copy(alpha = 0.45f),
                                colorScheme.background.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (uiState.isIntercomConnected) {
                            colorScheme.secondaryContainer.copy(alpha = 0.92f)
                        } else {
                            colorScheme.surfaceVariant.copy(alpha = 0.92f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (uiState.isIntercomConnected) colorScheme.secondary else colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isIntercomConnected) {
                                    Icons.Filled.BluetoothConnected
                                } else {
                                    Icons.Filled.BluetoothSearching
                                },
                                contentDescription = null,
                                tint = if (uiState.isIntercomConnected) {
                                    colorScheme.secondary
                                } else {
                                    colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (uiState.isIntercomConnected) {
                                    "${uiState.connectedDeviceName ?: uiState.targetIntercomName} • ${stringResource(R.string.intercom_connected)}"
                                } else {
                                    "${uiState.targetIntercomName} • ${stringResource(R.string.intercom_waiting)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isIntercomConnected) {
                                    colorScheme.onSecondaryContainer
                                } else {
                                    colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (uiState.isDrivingServiceRunning) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colorScheme.primaryContainer.copy(alpha = 0.95f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DirectionsBike,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Sürüş Aktif",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = uiState.greetingText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onBackground
                    )
                    Button(
                        onClick = onToggleDrivingMode,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isDrivingServiceRunning) {
                                colorScheme.error
                            } else {
                                colorScheme.primary
                            },
                            contentColor = if (uiState.isDrivingServiceRunning) {
                                colorScheme.onError
                            } else {
                                colorScheme.onPrimary
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_driving_mode_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isDrivingServiceRunning) {
                                Icons.Filled.Stop
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isDrivingServiceRunning) {
                                stringResource(R.string.driving_mode_stop)
                            } else {
                                stringResource(R.string.driving_mode_start)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherRiskCard(
    weatherState: WeatherUiState,
    liveWeather: com.example.weather.LiveWeatherData?,
    hasLocationPermission: Boolean,
    onRefreshWeather: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isColdOrRainy = liveWeather != null && (liveWeather.temperatureC <= 8.0 || liveWeather.isRaining)
    val accentColor = when {
        weatherState is WeatherUiState.MissingApiKey -> colorScheme.tertiary
        isColdOrRainy -> colorScheme.tertiary
        liveWeather != null -> colorScheme.secondary
        else -> colorScheme.primary
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            liveWeather?.isRaining == true -> Icons.Filled.WaterDrop
                            isColdOrRainy -> Icons.Filled.WarningAmber
                            else -> Icons.Filled.WbSunny
                        },
                        contentDescription = null,
                        tint = accentColor
                    )
                    Column {
                        Text(
                            text = "Canlı Yol & Hava Durumu",
                            style = MaterialTheme.typography.titleMedium,
                            color = colorScheme.onSurface
                        )
                        if (liveWeather != null) {
                            Text(
                                text = "${liveWeather.cityName} • ${liveWeather.descriptionTr ?: ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (weatherState is WeatherUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = accentColor
                        )
                    } else if (liveWeather != null) {
                        Text(
                            text = "${liveWeather.temperatureC.roundToInt()}°C",
                            style = MaterialTheme.typography.headlineMedium,
                            color = accentColor
                        )
                    }
                    IconButton(
                        onClick = onRefreshWeather,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("refresh_weather_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.weather_refresh_cd),
                            tint = colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (weatherState) {
                is WeatherUiState.MissingApiKey -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "Canlı OpenWeatherMap verisi için AI Studio Secrets panelinden OPENWEATHER_API_KEY tanımlayın.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                is WeatherUiState.Error -> {
                    Text(
                        text = weatherState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.error
                    )
                }

                else -> {
                    val advice = GreetingManager.buildLiveRoadRiskNote(liveWeather)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Thermostat,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = advice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurface
                            )
                        }
                    }

                    if (liveWeather != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val rainLabel = if (liveWeather.isRaining) "Yağış: Var" else "Yağış: Yok"
                            val windLabel = liveWeather.windSpeedMs?.let { "Rüzgar: ${it.roundToInt()} m/s" } ?: "Rüzgar: -"
                            val sourceLabel = if (liveWeather.usedDeviceLocation) "GPS Konumu" else "Kayıtlı Şehir"
                            Text(
                                text = "$rainLabel • $windLabel • $sourceLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!hasLocationPermission) {
                        AssistChip(
                            onClick = onRequestLocationPermission,
                            label = { Text("Konum izniyle bulunduğun yeri ölç") },
                            modifier = Modifier.testTag("grant_weather_location_chip")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceOrbSection(
    isListening: Boolean,
    isSpeaking: Boolean,
    rmsDb: Float,
    lastHeardText: String?,
    lastSpokenReply: String,
    voiceErrorMessage: String?,
    onToggleVoice: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val orbColor = when {
        isListening -> colorScheme.secondary
        isSpeaking -> colorScheme.primary
        else -> colorScheme.primary
    }

    val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rmsBoost by animateFloatAsState(
        targetValue = if (isListening) (1f + (rmsDb.coerceIn(0f, 12f) / 30f)) else 1f,
        animationSpec = spring(),
        label = "rms"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(144.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseRadius = size.minDimension / 2.6f
                    val outerRadius = baseRadius * (if (isListening) rmsBoost * 1.25f else idlePulse * 1.18f)
                    drawCircle(
                        color = orbColor.copy(alpha = if (isListening || isSpeaking) 0.24f else 0.10f),
                        radius = outerRadius
                    )
                    drawCircle(
                        color = orbColor.copy(alpha = 0.45f),
                        radius = baseRadius * 1.08f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(orbColor, orbColor.copy(alpha = 0.8f))
                            )
                        )
                        .clickable(onClick = onToggleVoice)
                        .testTag("voice_orb_button")
                ) {
                    Icon(
                        imageVector = when {
                            isListening -> Icons.Filled.GraphicEq
                            isSpeaking -> Icons.Filled.VolumeUp
                            else -> Icons.Filled.Mic
                        },
                        contentDescription = stringResource(
                            when {
                                isListening -> R.string.voice_orb_listening
                                isSpeaking -> R.string.voice_orb_speaking
                                else -> R.string.voice_orb_idle
                            }
                        ),
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Text(
                text = when {
                    isListening -> stringResource(R.string.voice_orb_listening)
                    isSpeaking -> stringResource(R.string.voice_orb_speaking)
                    else -> stringResource(R.string.voice_orb_idle)
                },
                style = MaterialTheme.typography.titleLarge,
                color = orbColor
            )

            AnimatedVisibility(visible = !lastHeardText.isNullOrBlank()) {
                Text(
                    text = "Sen: \"${lastHeardText.orEmpty()}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = lastSpokenReply,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(14.dp)
                )
            }

            AnimatedVisibility(visible = !voiceErrorMessage.isNullOrBlank()) {
                Text(
                    text = voiceErrorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun QuickCommandChipsRow(
    onSelectCommand: (String) -> Unit
) {
    val chips = listOf(
        "Kahramankazan'a git" to Icons.Filled.Navigation,
        "Nasılsın?" to Icons.Filled.GraphicEq,
        "Saat kaç?" to Icons.Filled.GraphicEq,
        "Hava nasıl?" to Icons.Filled.Thermostat,
        "Arama mesajı" to Icons.Filled.VolumeUp
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEachIndexed { index, (label, icon) ->
            AssistChip(
                onClick = { onSelectCommand(label) },
                leadingIcon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(label) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    labelColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("quick_command_chip_$index")
            )
        }
    }
}

@Composable
private fun ManualCommandInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(stringResource(R.string.command_input_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSend() }),
            modifier = Modifier
                .weight(1f)
                .testTag("manual_command_input")
        )
        FilledIconButton(
            onClick = onSend,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .size(52.dp)
                .testTag("send_command_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = stringResource(R.string.send_command_cd)
            )
        }
    }
}
