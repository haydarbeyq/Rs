package com.example.service

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.intercom.IntercomPrefs
import com.example.intercom.IntercomStateRepository
import com.example.intercom.LogEntryType
import com.example.intercom.RideLogEntry

class IntercomReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != BluetoothDevice.ACTION_ACL_CONNECTED &&
            action != BluetoothDevice.ACTION_ACL_DISCONNECTED
        ) {
            return
        }

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        val canReadBtName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val deviceName = if (canReadBtName) {
            try {
                device?.name
            } catch (_: SecurityException) {
                null
            }
        } else {
            null
        }

        if (!IntercomPrefs.isMatchingIntercom(context, deviceName)) {
            return
        }

        when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                IntercomStateRepository.setIntercomConnection(true, deviceName)
                IntercomStateRepository.addLogEntry(
                    RideLogEntry(
                        type = LogEntryType.SYSTEM,
                        title = "İnterkom Bağlandı",
                        body = "${deviceName ?: IntercomPrefs.getTargetIntercomName(context)} bağlantısı algılandı."
                    )
                )
                val serviceIntent = Intent(context, IntercomMediaService::class.java).apply {
                    this.action = IntercomMediaService.ACTION_INTERCOM_CONNECTED
                    putExtra(IntercomMediaService.EXTRA_DEVICE_NAME, deviceName)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }

            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                IntercomStateRepository.setIntercomConnection(false, null)
                IntercomStateRepository.addLogEntry(
                    RideLogEntry(
                        type = LogEntryType.SYSTEM,
                        title = "İnterkom Ayrıldı",
                        body = "${deviceName ?: "Kask interkomu"} bağlantısı kesildi."
                    )
                )
            }
        }
    }
}
