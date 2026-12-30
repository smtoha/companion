package com.example.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class CompanionAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CompanionAlarmScheduler.ensureNotificationChannels(context)
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, 1001)
        val title = intent.getStringExtra(EXTRA_ALARM_TITLE) ?: "Companion Reminder"
        val body = intent.getStringExtra(EXTRA_ALARM_BODY) ?: ""
        val channelId = intent.getStringExtra(EXTRA_ALARM_CHANNEL) ?: CHANNEL_TASK_ALARMS
        val repeatRule = intent.getStringExtra(EXTRA_ALARM_REPEAT) ?: "none"
        val vibrate = intent.getBooleanExtra(EXTRA_ALARM_VIBRATE, true)
        val snoozeMins = intent.getIntExtra(EXTRA_ALARM_SNOOZE_MINS, 10)
        val timeHHmm = intent.getStringExtra(EXTRA_ALARM_TIME_HHMM) ?: "09:00"
        val soundType = intent.getStringExtra(EXTRA_ALARM_SOUND) ?: "default"

        val nm = NotificationManagerCompat.from(context)

        when (intent.action) {
            ACTION_ALARM_DISMISS -> {
                nm.cancel(alarmId)
                return
            }
            ACTION_ALARM_SNOOZE -> {
                nm.cancel(alarmId)
                val snoozeTrigger = System.currentTimeMillis() + snoozeMins * 60_000L
                // Use a separate request code: re-using alarmId would replace (and so cancel)
                // the alarm's next regular time, which broke daily repeating alarms.
                CompanionAlarmScheduler.scheduleExactSafe(
                    context = context,
                    requestCode = if (title.endsWith("(Snoozed)")) alarmId else CompanionAlarmScheduler.snoozeRequestCode(alarmId),
                    triggerAtMillis = snoozeTrigger,
                    title = if (title.endsWith("(Snoozed)")) title else "$title (Snoozed)",
                    body = body,
                    channelId = channelId,
                    repeatRule = "none",
                    vibrate = vibrate,
                    snoozeMinutes = snoozeMins,
                    timeHHmm = timeHHmm,
                    soundType = soundType
                )
                return
            }
        }

        // Post notification if permitted
        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        if (canPost) {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPi = PendingIntent.getActivity(
                context, alarmId, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val snoozeIntent = Intent(context, CompanionAlarmReceiver::class.java).apply {
                action = ACTION_ALARM_SNOOZE
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_ALARM_TITLE, title)
                putExtra(EXTRA_ALARM_BODY, body)
                putExtra(EXTRA_ALARM_CHANNEL, channelId)
                putExtra(EXTRA_ALARM_SNOOZE_MINS, snoozeMins)
                putExtra(EXTRA_ALARM_VIBRATE, vibrate)
                putExtra(EXTRA_ALARM_TIME_HHMM, timeHHmm)
                putExtra(EXTRA_ALARM_SOUND, soundType)
            }
            val snoozePi = PendingIntent.getBroadcast(
                context, alarmId + 17, snoozeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dismissIntent = Intent(context, CompanionAlarmReceiver::class.java).apply {
                action = ACTION_ALARM_DISMISS
                putExtra(EXTRA_ALARM_ID, alarmId)
            }
            val dismissPi = PendingIntent.getBroadcast(
                context, alarmId + 31, dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val postChannel = if (channelId == CHANNEL_PRAYER_ALARMS) {
                CompanionAlarmScheduler.prayerChannelFor(context, soundType)
            } else channelId
            val notification = NotificationCompat.Builder(context, postChannel)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(contentPi)
                .addAction(0, "Snooze ${snoozeMins}m", snoozePi)
                .addAction(0, "Dismiss", dismissPi)
                .apply {
                    if (vibrate) setVibrate(longArrayOf(0, 400, 250, 400))
                }
                .build()

            try {
                nm.notify(alarmId, notification)
            } catch (_: SecurityException) {
            }
        }

        // Prayer, Sehri and Iftar times change a little every day, so recalculate them for
        // tomorrow instead of repeating today's clock time (which slowly drifted out of date).
        val isPrayerAlarm = channelId == CHANNEL_PRAYER_ALARMS && repeatRule != "none"
        val prayerRescheduled = isPrayerAlarm &&
            CompanionAlarmScheduler.restorePrayerAlarmsFromCache(context, System.currentTimeMillis() + 60_000L)

        // Schedule next occurrence if recurring
        if (repeatRule != "none" && !prayerRescheduled) {
            val nextTrigger = CompanionAlarmScheduler.parseDateTimeToNextTrigger(
                dateKey = "",
                timeHHmm = timeHHmm,
                repeatRule = repeatRule,
                nowMillis = System.currentTimeMillis() + 60_000L
            )
            if (nextTrigger != null) {
                CompanionAlarmScheduler.scheduleExactSafe(
                    context = context,
                    requestCode = alarmId,
                    triggerAtMillis = nextTrigger,
                    title = title,
                    body = body,
                    channelId = channelId,
                    repeatRule = repeatRule,
                    vibrate = vibrate,
                    snoozeMinutes = snoozeMins,
                    timeHHmm = timeHHmm,
                    soundType = soundType
                )
            }
        }
    }
}

class CompanionBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                CompanionAlarmScheduler.rescheduleAllFromLocalCache(context)
            }
        }
    }
}
