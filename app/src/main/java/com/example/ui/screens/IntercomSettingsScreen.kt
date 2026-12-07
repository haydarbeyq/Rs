package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.RsDostUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntercomSettingsScreen(
    uiState: RsDostUiState,
    onTargetIntercomChange: (String) -> Unit,
    onAutoLaunchChange: (Boolean) -> Unit,
    onAutoSpeakGreetingChange: (Boolean) -> Unit,
    onCallAlertChange: (Boolean) -> Unit,
    onRiderNameChange: (String) -> Unit,
    onBusyCallMessageChange: (String) -> Unit,
    onWeatherCityChange: (String) -> Unit,
    onRefreshWeather: () -> Unit,
    onRefreshDevicesAndPermissions: () -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onOpenNotificationListenerSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Filled.Bluetooth,
                                contentDescription = null,
                                tint = colorScheme.secondary
                            )
                            Text(
                                text = "Kask İnterkom Eşleşmesi",
                                style = MaterialTheme.typography.titleLarge,
                                color = colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onRefreshDevicesAndPermissions,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_bt_devices_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Eşleşmiş cihazları yenile"
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.targetIntercomName,
                        onValueChange = onTargetIntercomChange,
                        label = { Text("Hedef İnterkom Adı") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("target_intercom_input")
                    )

                    if (uiState.pairedBluetoothDevices.isNotEmpty()) {
                        Text(
                            text = "Telefonda Eşleşmiş Bluetooth Cihazları:",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.pairedBluetoothDevices.forEach { deviceName ->
                                val selected = uiState.targetIntercomName.equals(deviceName, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = { onTargetIntercomChange(deviceName) },
                                    label = { Text(deviceName) }
                                )
                            }
                        }
                    } else {
                        Text(
                            text = if (uiState.permissions.bluetoothConnectGranted) {
                                "Eşleşmiş Bluetooth cihazı bulunamadı. Telefon ayarlarından BLIC Y20'yi eşleştir."
                            } else {
                                "Eşleşmiş cihazları listelemek için Bluetooth izni gerekir."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    SettingToggleRow(
                        title = "Otomatik Sürüş Başlatma",
                        subtitle = "BLIC Y20 bağlandığında sürüş servisini otomatik aç",
                        checked = uiState.autoLaunchEnabled,
                        onCheckedChange = onAutoLaunchChange,
                        testTag = "auto_launch_switch"
                    )

                    SettingToggleRow(
                        title = "Bağlantıda Sesli Karşılama",
                        subtitle = "Karşılama ve canlı hava yol riskini kaska oku",
                        checked = uiState.autoSpeakGreeting,
                        onCheckedChange = onAutoSpeakGreetingChange,
                        testTag = "auto_greeting_switch"
                    )

                    SettingToggleRow(
                        title = "Gelen Arama Bildirim Takibi",
                        subtitle = "Sürüş sırasında gelen aramaları sesli bildir",
                        checked = uiState.callAlertEnabled,
                        onCheckedChange = onCallAlertChange,
                        testTag = "call_alert_switch"
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = colorScheme.primary
                        )
                        Text(
                            text = "Sürücü & Hava Şehri",
                            style = MaterialTheme.typography.titleLarge,
                            color = colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = uiState.riderName,
                        onValueChange = onRiderNameChange,
                        label = { Text("Sürücü Adı") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rider_name_input")
                    )

                    OutlinedTextField(
                        value = uiState.busyCallMessage,
                        onValueChange = onBusyCallMessageChange,
                        label = { Text("Meşgul Arama Mesajı") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("busy_message_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.weatherCity,
                            onValueChange = onWeatherCityChange,
                            label = { Text("Yedek Hava Şehri (GPS yoksa)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("weather_city_input")
                        )
                        OutlinedButton(
                            onClick = onRefreshWeather,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("apply_city_weather_button")
                        ) {
                            Text("Güncelle")
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "İzinler & Sistem Erişimi",
                        style = MaterialTheme.typography.titleLarge,
                        color = colorScheme.onSurface
                    )

                    PermissionRow(
                        icon = Icons.Filled.Bluetooth,
                        label = "Bluetooth İnterkom Bağlantısı",
                        granted = uiState.permissions.bluetoothConnectGranted
                    )
                    PermissionRow(
                        icon = Icons.Filled.Mic,
                        label = "Mikrofon (Sesli Komut)",
                        granted = uiState.permissions.recordAudioGranted
                    )
                    PermissionRow(
                        icon = Icons.Filled.LocationOn,
                        label = "Konum (Yakın Hava Riski)",
                        granted = uiState.permissions.coarseLocationGranted
                    )
                    PermissionRow(
                        icon = Icons.Filled.NotificationsActive,
                        label = "Sürüş Modu Bildirimi",
                        granted = uiState.permissions.postNotificationsGranted
                    )
                    PermissionRow(
                        icon = Icons.Filled.Phone,
                        label = "Arama Durumu Okuma",
                        granted = uiState.permissions.readPhoneStateGranted
                    )

                    Button(
                        onClick = onRequestRuntimePermissions,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("request_permissions_button")
                    ) {
                        Text("Eksik İzinleri İste")
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PermissionRow(
                                icon = Icons.Filled.SettingsInputAntenna,
                                label = "Çağrı Bildirim Dinleyicisi",
                                granted = uiState.permissions.notificationListenerEnabled
                            )
                            OutlinedButton(
                                onClick = onOpenNotificationListenerSettings,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_notification_listener_settings_button")
                            ) {
                                Text(
                                    if (uiState.permissions.notificationListenerEnabled) {
                                        "Bildirim Erişimi Ayarlarını Aç"
                                    } else {
                                        "Bildirim Erişimini Etkinleştir"
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    label: String,
    granted: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (granted) colorScheme.secondary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurface
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                contentDescription = if (granted) "Verildi" else "Eksik",
                tint = if (granted) colorScheme.secondary else colorScheme.tertiary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (granted) "Hazır" else "Gerekli",
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) colorScheme.secondary else colorScheme.tertiary
            )
        }
    }
}
