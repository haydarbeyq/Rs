package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.content.ContextCompat
import com.example.intercom.IntercomPrefs
import com.example.intercom.IntercomStateRepository
import com.example.intercom.LogEntryType
import com.example.intercom.RideLogEntry

class CallAlertListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (!IntercomPrefs.isCallAlertEnabled(this)) return

        val isCallCategory = notification.category == Notification.CATEGORY_CALL
        val isMessagingCall = sbn.packageName in CALL_PACKAGES &&
            (notification.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.contains("arıyor", ignoreCase = true) == true ||
                notification.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.contains("calling", ignoreCase = true) == true)

        if (!isCallCategory && !isMessagingCall) return

        val callerTitle = notification.extras
            ?.getCharSequence(Notification.EXTRA_TITLE)
            ?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: "Bilinmeyen Arayan"

        val busyMessage = IntercomPrefs.getBusyCallMessage(this)
        IntercomStateRepository.setLastCallAlert(callerTitle)
        IntercomStateRepository.addLogEntry(
            RideLogEntry(
                type = LogEntryType.CALL_ALERT,
                title = "Gelen Arama: $callerTitle",
                body = "Hazır meşgul mesajı: \"$busyMessage\""
            )
        )

        if (IntercomStateRepository.isDrivingServiceRunning.value ||
            IntercomStateRepository.isIntercomConnected.value
        ) {
            val speakIntent = Intent(this, IntercomMediaService::class.java).apply {
                action = IntercomMediaService.ACTION_SPEAK_TEXT
                putExtra(
                    IntercomMediaService.EXTRA_SPEAK_TEXT,
                    "Gelen arama: $callerTitle. Meşgul mesajınız hazır."
                )
            }
            ContextCompat.startForegroundService(this, speakIntent)
        }
    }

    companion object {
        private val CALL_PACKAGES = setOf(
            "com.android.dialer",
            "com.google.android.dialer",
            "com.samsung.android.dialer",
            "com.whatsapp"
        )

        fun isNotificationListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ).orEmpty()
            val expected = ComponentName(context, CallAlertListenerService::class.java).flattenToString()
            return flat.split(":").any { it.equals(expected, ignoreCase = true) }
        }
    }
}
