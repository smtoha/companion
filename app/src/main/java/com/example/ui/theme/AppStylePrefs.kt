package com.example.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Keeps the chosen app style on this device. It is a display preference, so it is not synced to
 * Firestore (the settings document's security rules only allow a fixed set of fields).
 */
object AppStylePrefs {
    private const val PREFS = "companion_ui_prefs"
    private const val KEY_STYLE = "app_style"

    @Volatile
    private var state: MutableStateFlow<AppStyle>? = null

    fun styleFlow(context: Context): StateFlow<AppStyle> {
        val existing = state
        if (existing != null) return existing.asStateFlow()
        synchronized(this) {
            val again = state
            if (again != null) return again.asStateFlow()
            val saved = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_STYLE, null)
            val created = MutableStateFlow(AppStyle.fromKey(saved))
            state = created
            return created.asStateFlow()
        }
    }

    /** True once the user has picked a style at least once on this device. */
    fun hasChosen(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains(KEY_STYLE)

    fun setStyle(context: Context, style: AppStyle) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STYLE, style.key)
            .apply()
        styleFlow(context)
        state?.value = style
    }
}
