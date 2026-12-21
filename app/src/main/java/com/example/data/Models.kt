package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Companion User",
    val email: String = "",
    val themeMode: String = "light",
    val language: String = "en",
    val currencyCode: String = "BDT",
    val cityName: String = "Dhaka",
    val latitude: Double = 23.8103,
    val longitude: Double = 90.4125,
    val calculationMethod: String = "KARACHI",
    val asrJuristic: String = "HANAFI",
    val fajrOffset: Int = 0,
    val dhuhrOffset: Int = 0,
    val asrOffset: Int = 0,
    val maghribOffset: Int = 0,
    val ishaOffset: Int = 0,
    val monthlyBudget: Double = 20000.0,
    val ramadanMode: Boolean = false,
    val ramadanDayOffset: Int = 0,
    val fajrAlarm: Boolean = true,
    val dhuhrAlarm: Boolean = true,
    val asrAlarm: Boolean = true,
    val maghribAlarm: Boolean = true,
    val ishaAlarm: Boolean = true,
    val sehriAlarm: Boolean = true,
    val iftarAlarm: Boolean = true,
    val prayerNotifyMinutesBefore: Int = 10,
    val prayerAlarmSound: String = "adhan",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("displayName", displayName.trim().ifBlank { "Companion User" }.take(100))
        if (email.isNotBlank()) put("email", email.trim().take(160))
        put("themeMode", themeMode)
        put("language", language)
        put("currencyCode", currencyCode)
        put("cityName", cityName.trim().ifBlank { "Dhaka" }.take(100))
        put("latitude", latitude.coerceIn(-90.0, 90.0))
        put("longitude", longitude.coerceIn(-180.0, 180.0))
        put("calculationMethod", calculationMethod)
        put("asrJuristic", asrJuristic)
        put("fajrOffset", fajrOffset.coerceIn(-60, 60))
        put("dhuhrOffset", dhuhrOffset.coerceIn(-60, 60))
        put("asrOffset", asrOffset.coerceIn(-60, 60))
        put("maghribOffset", maghribOffset.coerceIn(-60, 60))
        put("ishaOffset", ishaOffset.coerceIn(-60, 60))
        put("monthlyBudget", monthlyBudget.coerceIn(0.0, 1_000_000_000.0))
        put("ramadanMode", ramadanMode)
        put("ramadanDayOffset", ramadanDayOffset.coerceIn(-3, 3))
        put("fajrAlarm", fajrAlarm)
        put("dhuhrAlarm", dhuhrAlarm)
        put("asrAlarm", asrAlarm)
        put("maghribAlarm", maghribAlarm)
        put("ishaAlarm", ishaAlarm)
        put("sehriAlarm", sehriAlarm)
        put("iftarAlarm", iftarAlarm)
        put("prayerNotifyMinutesBefore", prayerNotifyMinutesBefore.coerceIn(0, 60))
        put("prayerAlarmSound", prayerAlarmSound)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PrayerLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false,
    val fastingStatus: String = "none",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val completedCount: Int
        get() = listOf(fajrDone, dhuhrDone, asrDone, maghribDone, ishaDone).count { it }
}

@Keep
@IgnoreExtraProperties
data class TasbihLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dhikrTitle: String = "",
    val arabicText: String = "",
    val count: Int = 0,
    val target: Int = 33,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "expense", // "expense" | "income"
    val amount: Double = 0.0,
    val category: String = "Food",
    val title: String = "",
    val note: String = "",
    val paymentMethod: String = "Cash",
    val dateKey: String = "",
    val monthKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CategoryBudget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val categoryName: String = "",
    val monthlyLimit: Double = 0.0,
    val customCategory: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavingsGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val deadlineDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val dateKey: String = "",
    val timeHHmm: String = "09:00",
    val priority: String = "medium", // "low" | "medium" | "high"
    val category: String = "Personal",
    val completed: Boolean = false,
    val reminderEnabled: Boolean = true,
    val repeatRule: String = "none", // "none" | "daily" | "weekly" | "weekdays" | "monthly"
    val soundType: String = "default", // "default" | "adhan" | "gentle" | "urgent"
    val vibrate: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlarmItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val timeHHmm: String = "07:00",
    val dateKey: String = "",
    val repeatRule: String = "none", // "none" | "daily" | "weekly" | "weekdays" | "friday"
    val enabled: Boolean = true,
    val soundType: String = "default", // "default" | "adhan" | "gentle" | "urgent"
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecurringTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "expense", // "expense" | "income"
    val title: String = "",
    val amount: Double = 0.0,
    val category: String = "Bills",
    val paymentMethod: String = "Bank",
    val dayOfMonth: Int = 1, // 1..28
    val lastAppliedMonthKey: String = "", // YYYY-MM when last logged
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object CurrencyHelper {
    val supportedCurrencies = listOf(
        "BDT" to "৳",
        "USD" to "$",
        "EUR" to "€",
        "GBP" to "£",
        "SAR" to "﷼",
        "INR" to "₹"
    )

    fun symbol(code: String): String =
        supportedCurrencies.firstOrNull { it.first == code }?.second ?: "৳"

    fun format(amount: Double, currencyCode: String): String {
        val sym = symbol(currencyCode)
        val absVal = kotlin.math.abs(amount)
        val sign = if (amount < 0) "-" else ""
        val formatted = if (absVal == absVal.toLong().toDouble()) {
            String.format("%,d", absVal.toLong())
        } else {
            String.format("%,.2f", absVal)
        }
        return "$sign$sym$formatted"
    }
}

object DefaultCategories {
    val expenseCategories = listOf(
        "Food", "Transport", "Education", "Shopping",
        "Entertainment", "Bills", "Health", "Family", "Other"
    )
    val incomeCategories = listOf(
        "Salary", "Freelance", "Allowance", "Business", "Gift", "Other"
    )
    val paymentMethods = listOf("Cash", "bKash", "Nagad", "Card", "Bank")
    val taskCategories = listOf("Personal", "University", "Work", "Family", "Important", "Other")
}
