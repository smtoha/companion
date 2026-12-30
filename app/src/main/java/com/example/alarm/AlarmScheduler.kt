package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.data.AlarmItem
import com.example.data.TaskItem
import com.example.data.UserSettings
import com.example.islamic.PrayerName
import com.example.islamic.PrayerTimeCalculator
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

private const val TAG = "CompanionAlarmScheduler"
private const val PREFS_NAME = "companion_alarm_registry"
private const val KEY_ALARMS_JSON = "scheduled_alarms_json"
private const val KEY_PRAYER_SETTINGS_JSON = "prayer_settings_json"

/** Logical id stored with prayer alarms. The real notification channel is picked by [CompanionAlarmScheduler.prayerChannelFor]. */
const val CHANNEL_PRAYER_ALARMS = "companion_prayer_alarms"
private const val CHANNEL_PRAYER_DEFAULT_SOUND = "companion_prayer_alarms_v2"
private const val CHANNEL_PRAYER_ADHAN = "companion_prayer_adhan"
private const val SNOOZE_REQUEST_OFFSET = 0x3C0FFEE
const val CHANNEL_TASK_ALARMS = "companion_task_alarms"
const val CHANNEL_BUDGET_ALERTS = "companion_budget_alerts"

const val ACTION_ALARM_TRIGGER = "com.example.companion.ACTION_ALARM_TRIGGER"
const val ACTION_ALARM_SNOOZE = "com.example.companion.ACTION_ALARM_SNOOZE"
const val ACTION_ALARM_DISMISS = "com.example.companion.ACTION_ALARM_DISMISS"

const val EXTRA_ALARM_ID = "extra_alarm_id"
const val EXTRA_ALARM_TITLE = "extra_alarm_title"
const val EXTRA_ALARM_BODY = "extra_alarm_body"
const val EXTRA_ALARM_CHANNEL = "extra_alarm_channel"
const val EXTRA_ALARM_REPEAT = "extra_alarm_repeat"
const val EXTRA_ALARM_VIBRATE = "extra_alarm_vibrate"
const val EXTRA_ALARM_SNOOZE_MINS = "extra_alarm_snooze_mins"
const val EXTRA_ALARM_TIME_HHMM = "extra_alarm_time_hhmm"
const val EXTRA_ALARM_SOUND = "extra_alarm_sound"

object CompanionAlarmScheduler {

    /**
     * Raw resource id of the Adhan audio, or 0 when none is bundled. To use a real Adhan, put an
     * audio file named adhan.mp3 (or adhan.ogg) in app/src/main/res/raw/.
     */
    fun adhanResId(context: Context): Int =
        context.resources.getIdentifier("adhan", "raw", context.packageName)

    /** The notification channel a prayer alarm should post to, based on its sound choice. */
    fun prayerChannelFor(context: Context, soundType: String): String =
        if (soundType == "adhan" && adhanResId(context) != 0) CHANNEL_PRAYER_ADHAN else CHANNEL_PRAYER_DEFAULT_SOUND

    /** Request code for a snoozed copy, so snoozing never replaces the alarm's next regular time. */
    fun snoozeRequestCode(requestCode: Int): Int = requestCode xor SNOOZE_REQUEST_OFFSET

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // The first version's prayer channel could not change its sound; replace it.
        if (nm.getNotificationChannel(CHANNEL_PRAYER_ALARMS) != null) {
            nm.deleteNotificationChannel(CHANNEL_PRAYER_ALARMS)
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val prayerChannel = NotificationChannel(
            CHANNEL_PRAYER_DEFAULT_SOUND,
            "Prayer & Ramadan Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications and Adhan reminders for five daily prayers, Sehri, and Iftar."
            enableVibration(true)
            setSound(alarmSound, audioAttrs)
        }

        val taskChannel = NotificationChannel(
            CHANNEL_TASK_ALARMS,
            "Tasks & Custom Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Scheduled task reminders and custom alarms with snooze and dismiss controls."
            enableVibration(true)
            setSound(alarmSound, audioAttrs)
        }

        val budgetChannel = NotificationChannel(
            CHANNEL_BUDGET_ALERTS,
            "Budget & Finance Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Overspending and monthly budget threshold notifications."
        }

        nm.createNotificationChannel(prayerChannel)
        val adhanId = adhanResId(context)
        if (adhanId != 0) {
            val adhanChannel = NotificationChannel(
                CHANNEL_PRAYER_ADHAN,
                "Adhan (prayer call)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Plays the Adhan at prayer times."
                enableVibration(true)
                setSound(Uri.parse("android.resource://${context.packageName}/$adhanId"), audioAttrs)
            }
            nm.createNotificationChannel(adhanChannel)
        }
        nm.createNotificationChannel(taskChannel)
        nm.createNotificationChannel(budgetChannel)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun syncAllPrayerAlarms(
        context: Context,
        settings: UserSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureNotificationChannels(context)
        savePrayerSettingsCache(context, settings)

        val now = nowMillis
        val todayCal = Calendar.getInstance()
        val todaySchedule = PrayerTimeCalculator.calculateForDate(todayCal, settings)
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val tomorrowSchedule = PrayerTimeCalculator.calculateForDate(tomorrowCal, settings)

        val prayerToggleMap = mapOf(
            PrayerName.FAJR to settings.fajrAlarm,
            PrayerName.DHUHR to settings.dhuhrAlarm,
            PrayerName.ASR to settings.asrAlarm,
            PrayerName.MAGHRIB to settings.maghribAlarm,
            PrayerName.ISHA to settings.ishaAlarm
        )

        for (prayer in PrayerName.entries) {
            val reqId = "prayer_${prayer.key}".hashCode()
            val enabled = prayerToggleMap[prayer] == true
            if (!enabled) {
                cancelByRequestCode(context, reqId)
                continue
            }
            val leadMins = settings.prayerNotifyMinutesBefore.coerceIn(0, 60)
            val todayMins = (todaySchedule.timeMinutesFor(prayer) - leadMins).coerceAtLeast(0)
            var triggerCal = calendarAtMinutes(todayCal, todayMins)
            if (triggerCal.timeInMillis <= now + 5_000L) {
                val tomMins = (tomorrowSchedule.timeMinutesFor(prayer) - leadMins).coerceAtLeast(0)
                triggerCal = calendarAtMinutes(tomorrowCal, tomMins)
            }
            val body = if (leadMins > 0) {
                "${prayer.displayEn} starts in $leadMins min (${PrayerTimeCalculator.formatMinutes12h(todaySchedule.timeMinutesFor(prayer))})"
            } else {
                "It is time for ${prayer.displayEn} prayer (${settings.cityName})"
            }
            scheduleExactSafe(
                context = context,
                requestCode = reqId,
                triggerAtMillis = triggerCal.timeInMillis,
                title = "${prayer.displayEn} Prayer",
                body = body,
                channelId = CHANNEL_PRAYER_ALARMS,
                repeatRule = "daily",
                vibrate = true,
                snoozeMinutes = 5,
                timeHHmm = String.format("%02d:%02d", triggerCal.get(Calendar.HOUR_OF_DAY), triggerCal.get(Calendar.MINUTE)),
                soundType = settings.prayerAlarmSound
            )
        }

        // Ramadan Sehri & Iftar alerts
        val sehriId = "ramadan_sehri".hashCode()
        val iftarId = "ramadan_iftar".hashCode()
        if (settings.ramadanMode && settings.sehriAlarm) {
            var cal = calendarAtMinutes(todayCal, todaySchedule.sehriEndMinutes)
            if (cal.timeInMillis <= now + 5_000L) {
                cal = calendarAtMinutes(tomorrowCal, tomorrowSchedule.sehriEndMinutes)
            }
            scheduleExactSafe(
                context, sehriId, cal.timeInMillis,
                title = "Sehri Ending Soon",
                body = "Sehri ends at ${PrayerTimeCalculator.formatMinutes12h(todaySchedule.sehriEndMinutes)} (${settings.cityName})",
                channelId = CHANNEL_PRAYER_ALARMS,
                repeatRule = "daily",
                vibrate = true,
                snoozeMinutes = 5,
                timeHHmm = String.format("%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)),
                soundType = settings.prayerAlarmSound
            )
        } else {
            cancelByRequestCode(context, sehriId)
        }

        if (settings.ramadanMode && settings.iftarAlarm) {
            var cal = calendarAtMinutes(todayCal, todaySchedule.iftarMinutes)
            if (cal.timeInMillis <= now + 5_000L) {
                cal = calendarAtMinutes(tomorrowCal, tomorrowSchedule.iftarMinutes)
            }
            scheduleExactSafe(
                context, iftarId, cal.timeInMillis,
                title = "Iftar Time",
                body = "Maghrib & Iftar time at ${PrayerTimeCalculator.formatMinutes12h(todaySchedule.iftarMinutes)}",
                channelId = CHANNEL_PRAYER_ALARMS,
                repeatRule = "daily",
                vibrate = true,
                snoozeMinutes = 5,
                timeHHmm = String.format("%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)),
                soundType = settings.prayerAlarmSound
            )
        } else {
            cancelByRequestCode(context, iftarId)
        }
    }

    fun syncTasksAndAlarms(context: Context, tasks: List<TaskItem>, alarms: List<AlarmItem>) {
        ensureNotificationChannels(context)
        val now = System.currentTimeMillis()
        val registry = JSONArray()

        for (task in tasks) {
            val reqId = "task_${task.id}".hashCode()
            if (task.completed || !task.reminderEnabled) {
                cancelByRequestCode(context, reqId)
                continue
            }
            val triggerMillis = parseDateTimeToNextTrigger(task.dateKey, task.timeHHmm, task.repeatRule, now)
            if (triggerMillis != null) {
                scheduleExactSafe(
                    context = context,
                    requestCode = reqId,
                    triggerAtMillis = triggerMillis,
                    title = task.title,
                    body = task.description.ifBlank { "${task.category} • ${task.priority.replaceFirstChar { it.uppercase() }} priority" },
                    channelId = CHANNEL_TASK_ALARMS,
                    repeatRule = task.repeatRule,
                    vibrate = task.vibrate,
                    snoozeMinutes = 10,
                    timeHHmm = task.timeHHmm,
                    soundType = task.soundType
                )
                registry.put(JSONObject().apply {
                    put("requestCode", reqId)
                    put("title", task.title)
                    put("body", task.description.ifBlank { task.category })
                    put("dateKey", task.dateKey)
                    put("timeHHmm", task.timeHHmm)
                    put("repeatRule", task.repeatRule)
                    put("vibrate", task.vibrate)
                    put("snoozeMinutes", 10)
                    put("soundType", task.soundType)
                })
            }
        }

        for (alarm in alarms) {
            val reqId = "alarm_${alarm.id}".hashCode()
            if (!alarm.enabled) {
                cancelByRequestCode(context, reqId)
                continue
            }
            val triggerMillis = parseDateTimeToNextTrigger(alarm.dateKey, alarm.timeHHmm, alarm.repeatRule, now)
            if (triggerMillis != null) {
                scheduleExactSafe(
                    context = context,
                    requestCode = reqId,
                    triggerAtMillis = triggerMillis,
                    title = alarm.label,
                    body = "Alarm • ${alarm.timeHHmm}",
                    channelId = CHANNEL_TASK_ALARMS,
                    repeatRule = alarm.repeatRule,
                    vibrate = alarm.vibrate,
                    snoozeMinutes = alarm.snoozeMinutes,
                    timeHHmm = alarm.timeHHmm,
                    soundType = alarm.soundType
                )
                registry.put(JSONObject().apply {
                    put("requestCode", reqId)
                    put("title", alarm.label)
                    put("body", "Alarm • ${alarm.timeHHmm}")
                    put("dateKey", alarm.dateKey)
                    put("timeHHmm", alarm.timeHHmm)
                    put("repeatRule", alarm.repeatRule)
                    put("vibrate", alarm.vibrate)
                    put("snoozeMinutes", alarm.snoozeMinutes)
                    put("soundType", alarm.soundType)
                })
            }
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ALARMS_JSON, registry.toString())
            .apply()
    }

    /**
     * Recalculates every prayer, Sehri and Iftar alarm from the saved settings, so each one fires at
     * that day's real time (prayer times shift a little every day). Returns false if nothing is saved.
     */
    fun restorePrayerAlarmsFromCache(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val prayerJsonStr = prefs.getString(KEY_PRAYER_SETTINGS_JSON, null)
        if (prayerJsonStr.isNullOrBlank()) return false
        return try {
                val obj = JSONObject(prayerJsonStr)
                val cachedSettings = UserSettings(
                    cityName = obj.optString("cityName", "Dhaka"),
                    latitude = obj.optDouble("latitude", 23.8103),
                    longitude = obj.optDouble("longitude", 90.4125),
                    calculationMethod = obj.optString("calculationMethod", "KARACHI"),
                    asrJuristic = obj.optString("asrJuristic", "HANAFI"),
                    fajrOffset = obj.optInt("fajrOffset", 0),
                    dhuhrOffset = obj.optInt("dhuhrOffset", 0),
                    asrOffset = obj.optInt("asrOffset", 0),
                    maghribOffset = obj.optInt("maghribOffset", 0),
                    ishaOffset = obj.optInt("ishaOffset", 0),
                    ramadanMode = obj.optBoolean("ramadanMode", false),
                    fajrAlarm = obj.optBoolean("fajrAlarm", true),
                    dhuhrAlarm = obj.optBoolean("dhuhrAlarm", true),
                    asrAlarm = obj.optBoolean("asrAlarm", true),
                    maghribAlarm = obj.optBoolean("maghribAlarm", true),
                    ishaAlarm = obj.optBoolean("ishaAlarm", true),
                    sehriAlarm = obj.optBoolean("sehriAlarm", true),
                    iftarAlarm = obj.optBoolean("iftarAlarm", true),
                    prayerNotifyMinutesBefore = obj.optInt("prayerNotifyMinutesBefore", 10),
                    prayerAlarmSound = obj.optString("prayerAlarmSound", "adhan")
                )
                syncAllPrayerAlarms(context, cachedSettings, nowMillis)
                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to restore prayer settings cache", e)
                false
            }
    }

    fun rescheduleAllFromLocalCache(context: Context) {
        ensureNotificationChannels(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        // 1. Reschedule prayer alarms with recalculated local timezone times
        restorePrayerAlarmsFromCache(context)

        // 2. Reschedule task & custom alarms
        val alarmsJsonStr = prefs.getString(KEY_ALARMS_JSON, null) ?: return
        val now = System.currentTimeMillis()
        try {
            val arr = JSONArray(alarmsJsonStr)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val trigger = parseDateTimeToNextTrigger(
                    o.optString("dateKey", ""),
                    o.optString("timeHHmm", "09:00"),
                    o.optString("repeatRule", "none"),
                    now
                ) ?: continue
                scheduleExactSafe(
                    context = context,
                    requestCode = o.getInt("requestCode"),
                    triggerAtMillis = trigger,
                    title = o.optString("title", "Reminder"),
                    body = o.optString("body", ""),
                    channelId = CHANNEL_TASK_ALARMS,
                    repeatRule = o.optString("repeatRule", "none"),
                    vibrate = o.optBoolean("vibrate", true),
                    snoozeMinutes = o.optInt("snoozeMinutes", 10),
                    timeHHmm = o.optString("timeHHmm", "09:00"),
                    soundType = o.optString("soundType", "default")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to restore scheduled alarms cache", e)
        }
    }

    fun scheduleExactSafe(
        context: Context,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        channelId: String,
        repeatRule: String,
        vibrate: Boolean,
        snoozeMinutes: Int,
        timeHHmm: String,
        soundType: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CompanionAlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
            putExtra(EXTRA_ALARM_ID, requestCode)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_BODY, body)
            putExtra(EXTRA_ALARM_CHANNEL, channelId)
            putExtra(EXTRA_ALARM_REPEAT, repeatRule)
            putExtra(EXTRA_ALARM_VIBRATE, vibrate)
            putExtra(EXTRA_ALARM_SNOOZE_MINS, snoozeMinutes)
            putExtra(EXTRA_ALARM_TIME_HHMM, timeHHmm)
            putExtra(EXTRA_ALARM_SOUND, soundType)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
                }
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm permission denied; falling back to inexact alarm", e)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule alarm $requestCode", e)
        }
    }

    fun cancelByRequestCode(context: Context, requestCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CompanionAlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    fun parseDateTimeToNextTrigger(
        dateKey: String,
        timeHHmm: String,
        repeatRule: String,
        nowMillis: Long
    ): Long? {
        val timeParts = timeHHmm.split(":")
        val hour = timeParts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: return null
        val minute = timeParts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: return null

        val cal = Calendar.getInstance()
        if (dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) {
            val dParts = dateKey.split("-")
            cal.set(Calendar.YEAR, dParts[0].toInt())
            cal.set(Calendar.MONTH, dParts[1].toInt() - 1)
            cal.set(Calendar.DAY_OF_MONTH, dParts[2].toInt())
        }
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        if (cal.timeInMillis > nowMillis + 2_000L) {
            return cal.timeInMillis
        }

        // Advance recurring alarms into the future
        return when (repeatRule.lowercase()) {
            "daily" -> {
                while (cal.timeInMillis <= nowMillis + 2_000L) {
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                }
                cal.timeInMillis
            }
            "weekly" -> {
                while (cal.timeInMillis <= nowMillis + 2_000L) {
                    cal.add(Calendar.WEEK_OF_YEAR, 1)
                }
                cal.timeInMillis
            }
            "friday" -> {
                cal.timeInMillis = nowMillis
                cal.set(Calendar.HOUR_OF_DAY, hour)
                cal.set(Calendar.MINUTE, minute)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.FRIDAY || cal.timeInMillis <= nowMillis + 2_000L) {
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                }
                cal.timeInMillis
            }
            "weekdays" -> {
                while (cal.timeInMillis <= nowMillis + 2_000L ||
                    cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                    cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                ) {
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                }
                cal.timeInMillis
            }
            "monthly" -> {
                while (cal.timeInMillis <= nowMillis + 2_000L) {
                    cal.add(Calendar.MONTH, 1)
                }
                cal.timeInMillis
            }
            else -> null // One-time alarm in the past
        }
    }

    private fun calendarAtMinutes(base: Calendar, totalMinutes: Int): Calendar {
        return (base.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, totalMinutes / 60)
            set(Calendar.MINUTE, totalMinutes % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun savePrayerSettingsCache(context: Context, settings: UserSettings) {
        val obj = JSONObject().apply {
            put("cityName", settings.cityName)
            put("latitude", settings.latitude)
            put("longitude", settings.longitude)
            put("calculationMethod", settings.calculationMethod)
            put("asrJuristic", settings.asrJuristic)
            put("fajrOffset", settings.fajrOffset)
            put("dhuhrOffset", settings.dhuhrOffset)
            put("asrOffset", settings.asrOffset)
            put("maghribOffset", settings.maghribOffset)
            put("ishaOffset", settings.ishaOffset)
            put("ramadanMode", settings.ramadanMode)
            put("fajrAlarm", settings.fajrAlarm)
            put("dhuhrAlarm", settings.dhuhrAlarm)
            put("asrAlarm", settings.asrAlarm)
            put("maghribAlarm", settings.maghribAlarm)
            put("ishaAlarm", settings.ishaAlarm)
            put("sehriAlarm", settings.sehriAlarm)
            put("iftarAlarm", settings.iftarAlarm)
            put("prayerNotifyMinutesBefore", settings.prayerNotifyMinutesBefore)
            put("prayerAlarmSound", settings.prayerAlarmSound)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRAYER_SETTINGS_JSON, obj.toString())
            .apply()
    }
}
