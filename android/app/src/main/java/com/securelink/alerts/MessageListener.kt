package com.securelink.alerts

import android.Manifest
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.securelink.R

private const val CHANNEL = "securelink_local_messages"
private const val ALERT_ID = 2101
private val policy = AlertPolicy()

/** Only the explicit user preference persists. Never store message content or identifiers. */
object AlertSettings {
    private fun prefs(context: Context) = context.getSharedPreferences("alert_opt_in", Context.MODE_PRIVATE)
    fun enabled(context: Context): Boolean = prefs(context).getBoolean("opted_in_v1", false)
    fun channelAvailable(context: Context): Boolean = Build.VERSION.SDK_INT < 26 ||
        context.getSystemService(NotificationManager::class.java)?.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean("opted_in_v1", enabled).apply()
        policy.enabled = enabled
        if (!enabled) context.getSystemService(NotificationManager::class.java)?.cancel(ALERT_ID)
    }
}

class MessageListener : NotificationListenerService() {
    private val checks = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate)
    private var pending = 0
    override fun onListenerDisconnected() {
        checks.coroutineContext.cancelChildren()
        super.onListenerDisconnected()
    }
    override fun onDestroy() {
        checks.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            policy.enabled = AlertSettings.enabled(this)
            val manager by lazy { getSystemService(NotificationManager::class.java) }
            if (!policy.accepts(sbn.packageName, canDisplay = {
                    sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0 &&
                        manager?.let(::canDisplay) == true
                })) return
            val notification = sbn.notification
            // Only the current preview; never enumerate active notifications or message history.
            val extras = notification.extras ?: return
            val preview = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?.takeUnless { it.isBlank() } ?: extras.getCharSequence(Notification.EXTRA_TEXT) ?: return
            val sample = preview.take(MessageTriage.MAX_CHARS).toString()
            if (sample.isBlank() || pending >= 8) return
            val fingerprint = 31 * sbn.packageName.hashCode() + sample.hashCode()
            checks.launch {
                pending++
                try {
                    if (!withContext(Dispatchers.Default) { MessageTriage.isSuspicious(sample) }) return@launch
                    if (!policy.enabled || !policy.first(fingerprint, SystemClock.elapsedRealtime())) return@launch
                    manager?.takeIf(::canDisplay)?.notify(ALERT_ID, buildAlert())
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: RuntimeException) {
                    // No preview data in diagnostics.
                } finally { pending-- }
            }
        } catch (_: SecurityException) {
            // Permission may have changed during delivery.
        } catch (_: android.os.BadParcelableException) {
            // Ignore unreadable previews without recording their contents.
        }
    }

    private fun canDisplay(manager: NotificationManager): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return false
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 26) {
            if (manager.getNotificationChannel(CHANNEL) == null) {
                manager.createNotificationChannel(NotificationChannel(
                    CHANNEL, getString(R.string.message_alert_channel), NotificationManager.IMPORTANCE_HIGH
                ).apply { lockscreenVisibility = Notification.VISIBILITY_PRIVATE })
            }
            val channel = manager.getNotificationChannel(CHANNEL) ?: return false
            if (channel.importance == NotificationManager.IMPORTANCE_NONE) return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun buildAlert(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL)
            else Notification.Builder(this).setPriority(Notification.PRIORITY_HIGH)
        return builder.setSmallIcon(R.drawable.ic_shield_alert)
            .setContentTitle(getString(R.string.message_alert_title))
            .setContentText(getString(R.string.message_alert_body))
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setLocalOnly(true)
            .setAutoCancel(true)
            .build()
    }
}