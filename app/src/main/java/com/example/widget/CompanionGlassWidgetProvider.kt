package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

object WidgetStateStore {
    private const val PREFS_NAME = "companion_widget_prefs"
    private const val KEY_CITY = "city"
    private const val KEY_NEXT_PRAYER = "next_prayer"
    private const val KEY_NEXT_TIME = "next_time"
    private const val KEY_SPENT = "spent"
    private const val KEY_BUDGET = "budget"
    private const val KEY_TASKS = "tasks"
    private const val KEY_PRAYERS_DONE = "prayers_done"

    data class Snapshot(
        val city: String,
        val nextPrayerName: String,
        val nextPrayerTime: String,
        val spentLabel: String,
        val budgetLabel: String,
        val tasksLabel: String,
        val prayersLabel: String
    )

    fun saveAndRefresh(
        context: Context,
        city: String,
        nextPrayerName: String,
        nextPrayerTime: String,
        spentLabel: String,
        budgetLabel: String,
        tasksLabel: String,
        prayersLabel: String
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_CITY, city)
            .putString(KEY_NEXT_PRAYER, nextPrayerName)
            .putString(KEY_NEXT_TIME, nextPrayerTime)
            .putString(KEY_SPENT, spentLabel)
            .putString(KEY_BUDGET, budgetLabel)
            .putString(KEY_TASKS, tasksLabel)
            .putString(KEY_PRAYERS_DONE, prayersLabel)
            .apply()

        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, CompanionGlassWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isNotEmpty()) {
            ids.forEach { id ->
                CompanionGlassWidgetProvider.updateWidget(context, manager, id)
            }
        }
    }

    fun load(context: Context): Snapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return Snapshot(
            city = prefs.getString(KEY_CITY, "Dhaka") ?: "Dhaka",
            nextPrayerName = prefs.getString(KEY_NEXT_PRAYER, "Fajr") ?: "Fajr",
            nextPrayerTime = prefs.getString(KEY_NEXT_TIME, "5:00 AM") ?: "5:00 AM",
            spentLabel = prefs.getString(KEY_SPENT, "৳0") ?: "৳0",
            budgetLabel = prefs.getString(KEY_BUDGET, "of ৳20,000") ?: "of ৳20,000",
            tasksLabel = prefs.getString(KEY_TASKS, "0 / 0") ?: "0 / 0",
            prayersLabel = prefs.getString(KEY_PRAYERS_DONE, "0/5 prayers") ?: "0/5 prayers"
        )
    }
}

class CompanionGlassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val snapshot = WidgetStateStore.load(context)
            val views = RemoteViews(context.packageName, R.layout.widget_companion_glass)
            views.setTextViewText(
                R.id.widget_subtitle,
                "COMPANION • ${snapshot.city.uppercase()}"
            )
            views.setTextViewText(
                R.id.widget_next_prayer,
                "${snapshot.nextPrayerName} • ${snapshot.nextPrayerTime}"
            )
            views.setTextViewText(R.id.widget_spending_value, snapshot.spentLabel)
            views.setTextViewText(R.id.widget_budget_caption, snapshot.budgetLabel)
            views.setTextViewText(R.id.widget_tasks_value, snapshot.tasksLabel)
            views.setTextViewText(R.id.widget_prayers_caption, snapshot.prayersLabel)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
