package com.example.viewmodel

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.AiParsedIntent
import com.example.ai.CompanionVoiceAiService
import com.example.ai.VoiceAssistantContext
import com.example.alarm.CHANNEL_BUDGET_ALERTS
import com.example.alarm.CompanionAlarmScheduler
import com.example.data.AlarmItem
import com.example.data.CategoryBudget
import com.example.data.CompanionRepository
import com.example.data.CurrencyHelper
import com.example.data.FinanceTransaction
import com.example.data.PrayerLog
import com.example.data.RecurringTransaction
import com.example.data.SavingsGoal
import com.example.data.TaskItem
import com.example.data.TasbihLog
import com.example.data.UserSettings
import com.example.finance.PdfReportGenerator
import com.example.islamic.DailyPrayerSchedule
import com.example.islamic.HijriDate
import com.example.islamic.LocationHelper
import com.example.islamic.NextPrayerInfo
import com.example.islamic.PrayerName
import com.example.islamic.PrayerTimeCalculator
import com.example.widget.WidgetStateStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private const val TAG = "CompanionViewModel"

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val parsedAction: AiParsedIntent? = null,
    val actionConfirmed: Boolean = false,
    val isError: Boolean = false
)

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data class Listening(val partialText: String = "") : VoiceUiState
    data class Analyzing(val transcript: String) : VoiceUiState
    data class Preview(val parsed: AiParsedIntent) : VoiceUiState
    data class Answer(val transcript: String, val answerText: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

class CompanionViewModel(
    private val appContext: Context,
    private val repository: CompanionRepository,
    private val voiceAiService: CompanionVoiceAiService = CompanionVoiceAiService(appContext)
) : ViewModel() {

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _voiceState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private fun <T> Flow<T>.safeStateIn(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.e(TAG, "Stream error in $label", root)
            _errorBanner.value = root.message ?: "Unable to sync $label"
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = initial
        )

    val userSettings: StateFlow<UserSettings> = repository.observeUserSettings()
        .map { it ?: UserSettings(displayName = Firebase.auth.currentUser?.displayName ?: "Companion User") }
        .safeStateIn(UserSettings(), "settings")

    val prayerLogs: StateFlow<List<PrayerLog>> = repository.observePrayerLogs()
        .safeStateIn(emptyList(), "prayer logs")

    val tasbihLogs: StateFlow<List<TasbihLog>> = repository.observeTasbihLogs()
        .safeStateIn(emptyList(), "tasbih history")

    val transactions: StateFlow<List<FinanceTransaction>> = repository.observeTransactions()
        .safeStateIn(emptyList(), "transactions")

    val categoryBudgets: StateFlow<List<CategoryBudget>> = repository.observeCategoryBudgets()
        .safeStateIn(emptyList(), "category budgets")

    val savingsGoals: StateFlow<List<SavingsGoal>> = repository.observeSavingsGoals()
        .safeStateIn(emptyList(), "savings goals")

    val tasks: StateFlow<List<TaskItem>> = repository.observeTasks()
        .safeStateIn(emptyList(), "tasks")

    private val _isDetectingLocation = MutableStateFlow(false)
    val isDetectingLocation: StateFlow<Boolean> = _isDetectingLocation.asStateFlow()

    val recurringTransactions: StateFlow<List<RecurringTransaction>> =
        repository.observeRecurringTransactions()
            .safeStateIn(emptyList(), "recurring bills")

    val alarms: StateFlow<List<AlarmItem>> = repository.observeAlarms()
        .safeStateIn(emptyList(), "alarms")

    init {
        CompanionAlarmScheduler.ensureNotificationChannels(appContext)
        // Bootstrap profile document if brand new user
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                repository.ensureUserProfileExists(
                    displayName = user.displayName ?: "Companion User",
                    email = user.email ?: ""
                )
            }
        }
        // Live 1-second clock ticker for Next Prayer countdown
        viewModelScope.launch {
            while (isActive) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1_000L)
            }
        }
        // Keep Android native prayer alarms synced with settings
        viewModelScope.launch {
            userSettings.collect { settings ->
                if (settings.userId.isNotBlank()) {
                    CompanionAlarmScheduler.syncAllPrayerAlarms(appContext, settings)
                }
            }
        }
        // Keep Android native task & custom alarms synced
        viewModelScope.launch {
            tasks.collect { taskList ->
                CompanionAlarmScheduler.syncTasksAndAlarms(appContext, taskList, alarms.value)
            }
        }
        viewModelScope.launch {
            alarms.collect { alarmList ->
                CompanionAlarmScheduler.syncTasksAndAlarms(appContext, tasks.value, alarmList)
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearErrorBanner() {
        _errorBanner.value = null
    }

    fun todayDateKey(): String {
        val cal = Calendar.getInstance().apply { timeInMillis = _nowMillis.value }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentMonthKey(): String = todayDateKey().take(7)

    fun computeTodaySchedule(settings: UserSettings): DailyPrayerSchedule {
        val cal = Calendar.getInstance().apply { timeInMillis = _nowMillis.value }
        return PrayerTimeCalculator.calculateForDate(cal, settings)
    }

    fun computeNextPrayer(settings: UserSettings): NextPrayerInfo =
        PrayerTimeCalculator.computeNextPrayer(_nowMillis.value, settings)

    fun computeHijriDate(settings: UserSettings): HijriDate {
        val cal = Calendar.getInstance().apply { timeInMillis = _nowMillis.value }
        return PrayerTimeCalculator.toHijriDate(cal, settings.ramadanDayOffset)
    }

    // ---- Settings Mutations ----

    fun updateSettings(fields: Map<String, Any>, message: String? = null) {
        viewModelScope.launch {
            val res = repository.updateUserSettings(fields)
            if (res.isSuccess) {
                if (message != null) _snackbarMessage.value = message
                refreshHomeWidget()
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update settings"
            }
        }
    }

    fun detectAndSaveGpsLocation() {
        if (_isDetectingLocation.value) return
        viewModelScope.launch {
            _isDetectingLocation.value = true
            try {
                val detected = LocationHelper.detectCurrentCity(appContext).getOrNull()
                if (detected != null) {
                    updateSettings(
                        mapOf(
                            "cityName" to detected.cityName,
                            "latitude" to detected.latitude,
                            "longitude" to detected.longitude
                        ),
                        "Location updated to ${detected.cityName}"
                    )
                } else {
                    _snackbarMessage.value = "Could not detect GPS location. Enable location services or pick a city."
                }
            } finally {
                _isDetectingLocation.value = false
            }
        }
    }

    fun refreshHomeWidget() {
        val settings = userSettings.value
        val nextPrayer = computeNextPrayer(settings)
        val monthKey = currentMonthKey()
        val todayKey = todayDateKey()
        val spent = transactions.value
            .filter { it.type == "expense" && it.monthKey == monthKey }
            .sumOf { it.amount }
        val todayTasks = tasks.value.filter { it.dateKey == todayKey }
        val doneTasks = todayTasks.count { it.completed }
        val todayLog = prayerLogs.value.firstOrNull { it.dateKey == todayKey }
        val prayersDone = todayLog?.completedCount ?: 0

        WidgetStateStore.saveAndRefresh(
            context = appContext,
            city = settings.cityName.ifBlank { "Dhaka" },
            nextPrayerName = nextPrayer.prayer.displayEn,
            nextPrayerTime = nextPrayer.formattedTime,
            spentLabel = CurrencyHelper.format(spent, settings.currencyCode),
            budgetLabel = "of ${CurrencyHelper.format(settings.monthlyBudget, settings.currencyCode)}",
            tasksLabel = "$doneTasks / ${todayTasks.size}",
            prayersLabel = "$prayersDone/5 prayers"
        )
    }

    // ---- Islamic Companion Mutations ----

    fun togglePrayerDone(prayer: PrayerName, dateKey: String = todayDateKey()) {
        viewModelScope.launch {
            val existing = prayerLogs.value.firstOrNull { it.dateKey == dateKey } ?: PrayerLog(dateKey = dateKey)
            val updated = when (prayer) {
                PrayerName.FAJR -> existing.copy(fajrDone = !existing.fajrDone)
                PrayerName.DHUHR -> existing.copy(dhuhrDone = !existing.dhuhrDone)
                PrayerName.ASR -> existing.copy(asrDone = !existing.asrDone)
                PrayerName.MAGHRIB -> existing.copy(maghribDone = !existing.maghribDone)
                PrayerName.ISHA -> existing.copy(ishaDone = !existing.ishaDone)
            }
            val res = repository.upsertPrayerLog(dateKey, updated)
            if (res.isFailure) {
                _snackbarMessage.value = "Failed to update prayer log"
            }
        }
    }

    fun updateFastingStatus(status: String, dateKey: String = todayDateKey()) {
        viewModelScope.launch {
            val existing = prayerLogs.value.firstOrNull { it.dateKey == dateKey } ?: PrayerLog(dateKey = dateKey)
            val res = repository.upsertPrayerLog(dateKey, existing.copy(fastingStatus = status))
            if (res.isSuccess) {
                _snackbarMessage.value = "Fasting status updated"
            } else {
                _snackbarMessage.value = "Failed to save fasting status"
            }
        }
    }

    fun saveTasbihSession(dhikrTitle: String, arabicText: String, count: Int, target: Int) {
        if (count <= 0) return
        viewModelScope.launch {
            val res = repository.addTasbihLog(dhikrTitle, arabicText, count, target, todayDateKey())
            _snackbarMessage.value = if (res.isSuccess) "Tasbih session saved ($count)" else "Failed to save tasbih"
        }
    }

    fun deleteTasbihSession(logId: String) {
        viewModelScope.launch {
            repository.deleteTasbihLog(logId)
        }
    }

    // ---- Finance Mutations ----

    fun addOrUpdateTransaction(tx: FinanceTransaction, isEdit: Boolean) {
        viewModelScope.launch {
            val res = if (isEdit && tx.id.isNotBlank()) {
                repository.updateTransaction(tx)
            } else {
                repository.addTransaction(tx).map { Unit }
            }
            if (res.isSuccess) {
                _snackbarMessage.value = if (isEdit) "Transaction updated" else "Transaction added"
                if (!isEdit && tx.type == "expense" && tx.monthKey == currentMonthKey()) {
                    checkBudgetThresholdAndNotify(tx.amount)
                }
            } else {
                _snackbarMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to save transaction"
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            val res = repository.deleteTransaction(txId)
            _snackbarMessage.value = if (res.isSuccess) "Transaction deleted" else "Delete failed"
        }
    }

    fun saveCategoryBudget(categoryName: String, limit: Double, isCustom: Boolean) {
        viewModelScope.launch {
            val res = repository.upsertCategoryBudget(categoryName, limit, isCustom)
            _snackbarMessage.value = if (res.isSuccess) "Category saved" else "Failed to save category"
        }
    }

    fun deleteCategoryBudget(id: String) {
        viewModelScope.launch {
            repository.deleteCategoryBudget(id)
        }
    }

    fun addSavingsGoal(title: String, target: Double, saved: Double, deadline: String) {
        viewModelScope.launch {
            val res = repository.addSavingsGoal(title, target, saved, deadline)
            _snackbarMessage.value = if (res.isSuccess) "Savings goal created" else "Failed to create goal"
        }
    }

    fun addFundsToGoal(goal: SavingsGoal, delta: Double) {
        viewModelScope.launch {
            val next = (goal.savedAmount + delta).coerceAtLeast(0.0)
            val res = repository.updateSavingsGoalProgress(goal.id, next)
            if (res.isSuccess) _snackbarMessage.value = "Goal progress updated"
        }
    }

    fun deleteSavingsGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteSavingsGoal(goalId)
        }
    }

    fun addRecurringTransaction(item: RecurringTransaction) {
        viewModelScope.launch {
            val res = repository.addRecurringTransaction(item)
            _snackbarMessage.value = if (res.isSuccess) "Recurring item saved" else "Failed to save recurring item"
        }
    }

    fun applyRecurringTransaction(item: RecurringTransaction) {
        viewModelScope.launch {
            val today = todayDateKey()
            val monthKey = currentMonthKey()
            val tx = FinanceTransaction(
                type = item.type,
                amount = item.amount,
                category = item.category,
                title = item.title,
                note = "Recurring (${item.dayOfMonth}th of month)",
                paymentMethod = item.paymentMethod,
                dateKey = today,
                monthKey = monthKey
            )
            val res = repository.addTransaction(tx)
            if (res.isSuccess) {
                repository.markRecurringApplied(item.id, monthKey)
                _snackbarMessage.value = "Logged ${item.title} (${CurrencyHelper.format(item.amount, userSettings.value.currencyCode)})"
                if (tx.type == "expense") {
                    checkBudgetThresholdAndNotify(tx.amount)
                }
                refreshHomeWidget()
            } else {
                _snackbarMessage.value = "Failed to log recurring item"
            }
        }
    }

    fun deleteRecurringTransaction(templateId: String) {
        viewModelScope.launch {
            val res = repository.deleteRecurringTransaction(templateId)
            _snackbarMessage.value = if (res.isSuccess) "Recurring item removed" else "Delete failed"
        }
    }

    fun exportMonthlyPdfReport(monthKey: String = currentMonthKey()) {
        viewModelScope.launch {
            val result = PdfReportGenerator.generateMonthlyReportPdf(
                context = appContext,
                monthKey = monthKey,
                settings = userSettings.value,
                transactions = transactions.value,
                savingsGoals = savingsGoals.value
            )
            result.onSuccess { file ->
                _snackbarMessage.value = "PDF Report generated: ${file.name}"
                PdfReportGenerator.sharePdfFile(appContext, file)
            }.onFailure { err ->
                _snackbarMessage.value = "PDF export failed: ${err.localizedMessage}"
            }
        }
    }

    private fun checkBudgetThresholdAndNotify(addedExpense: Double) {
        val settings = userSettings.value
        val budget = settings.monthlyBudget
        if (budget <= 0.0) return
        val monthKey = currentMonthKey()
        val spentNow = transactions.value
            .filter { it.type == "expense" && it.monthKey == monthKey }
            .sumOf { it.amount } + addedExpense
        val ratio = spentNow / budget
        if (ratio < 0.85) return

        val canPost = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (!canPost) return

        val title = if (ratio >= 1.0) "Monthly Budget Exceeded" else "Budget Limit Warning (${(ratio * 100).toInt()}%)"
        val body = "Spent ${CurrencyHelper.format(spentNow, settings.currencyCode)} of ${CurrencyHelper.format(budget, settings.currencyCode)} this month."
        val notif = NotificationCompat.Builder(appContext, CHANNEL_BUDGET_ALERTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(9001, notif)
        } catch (_: SecurityException) {
        }
    }

    // ---- Tasks & Alarms Mutations ----

    fun addOrUpdateTask(task: TaskItem, isEdit: Boolean) {
        viewModelScope.launch {
            val res = if (isEdit && task.id.isNotBlank()) {
                repository.updateTask(task)
            } else {
                repository.addTask(task).map { Unit }
            }
            _snackbarMessage.value = if (res.isSuccess) {
                if (isEdit) "Task updated" else "Task & reminder scheduled"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save task"
            }
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, !task.completed)
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            CompanionAlarmScheduler.cancelByRequestCode(appContext, "task_$taskId".hashCode())
            val res = repository.deleteTask(taskId)
            _snackbarMessage.value = if (res.isSuccess) "Task deleted" else "Delete failed"
        }
    }

    fun addOrUpdateAlarm(alarm: AlarmItem, isEdit: Boolean) {
        viewModelScope.launch {
            val res = if (isEdit && alarm.id.isNotBlank()) {
                repository.updateAlarm(alarm)
            } else {
                repository.addAlarm(alarm).map { Unit }
            }
            _snackbarMessage.value = if (res.isSuccess) {
                if (isEdit) "Alarm updated" else "Alarm scheduled"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Failed to save alarm"
            }
        }
    }

    fun toggleAlarmEnabled(alarm: AlarmItem) {
        viewModelScope.launch {
            repository.updateAlarm(alarm.copy(enabled = !alarm.enabled))
        }
    }

    fun deleteAlarm(alarmId: String) {
        viewModelScope.launch {
            CompanionAlarmScheduler.cancelByRequestCode(appContext, "alarm_$alarmId".hashCode())
            repository.deleteAlarm(alarmId)
            _snackbarMessage.value = "Alarm deleted"
        }
    }

    // ---- AI Voice Assistant Workflow ----

    fun setVoiceListening(partial: String = "") {
        _voiceState.value = VoiceUiState.Listening(partial)
    }

    fun resetVoiceState() {
        _voiceState.value = VoiceUiState.Idle
    }

    fun clearAiChat() {
        _aiMessages.value = emptyList()
        _voiceState.value = VoiceUiState.Idle
    }

    fun setVoiceError(message: String) {
        _voiceState.value = VoiceUiState.Error(message)
    }

    fun processVoiceTranscript(transcript: String) {
        val clean = transcript.trim()
        if (clean.isBlank()) {
            _voiceState.value = VoiceUiState.Error("No speech detected. Please try speaking or typing your command.")
            return
        }
        val userMsgId = "u_${System.currentTimeMillis()}"
        val historyBefore = _aiMessages.value.takeLast(6).map { it.fromUser to it.text }
        _aiMessages.value = _aiMessages.value + AiChatMessage(
            id = userMsgId,
            fromUser = true,
            text = clean
        )
        viewModelScope.launch {
            _voiceState.value = VoiceUiState.Analyzing(clean)
            try {
                val settings = userSettings.value
                val cal = Calendar.getInstance()
                val dayFmt = SimpleDateFormat("EEEE", Locale.US)
                val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
                val monthKey = currentMonthKey()
                val todayKey = todayDateKey()
                val monthTxs = transactions.value.filter { it.monthKey == monthKey }
                val pendingToday = tasks.value.filter { !it.completed && it.dateKey == todayKey }
                val upcomingText = tasks.value
                    .filter { !it.completed && it.dateKey >= todayKey }
                    .take(5)
                    .joinToString("; ") { "${it.title} (${it.dateKey} ${it.timeHHmm})" }

                val ctx = VoiceAssistantContext(
                    userName = settings.displayName.substringBefore(" ").ifBlank { "Friend" },
                    todayDateKey = todayKey,
                    currentTimeHHmm = timeFmt.format(cal.time),
                    dayOfWeek = dayFmt.format(cal.time),
                    timeZoneId = TimeZone.getDefault().id,
                    currencyCode = settings.currencyCode,
                    monthlyExpenseTotal = monthTxs.filter { it.type == "expense" }.sumOf { it.amount },
                    monthlyIncomeTotal = monthTxs.filter { it.type == "income" }.sumOf { it.amount },
                    monthlyBudget = settings.monthlyBudget,
                    pendingTasksToday = pendingToday.size,
                    upcomingTaskSummary = upcomingText,
                    todayPrayerSchedule = computeTodaySchedule(settings),
                    recentHistory = historyBefore
                )

                val parsed = voiceAiService.extractIntent(clean, ctx)
                val replyId = "a_${System.currentTimeMillis()}"
                if (parsed.requiresConfirmation) {
                    val intro = parsed.replyText.ifBlank {
                        "I've prepared this for you. Review or edit any details below and tap Confirm!"
                    }
                    _aiMessages.value = _aiMessages.value + AiChatMessage(
                        id = replyId,
                        fromUser = false,
                        text = intro,
                        parsedAction = parsed
                    )
                    _voiceState.value = VoiceUiState.Preview(parsed)
                } else {
                    val answer = parsed.replyText.ifBlank { "I checked your Companion data." }
                    _aiMessages.value = _aiMessages.value + AiChatMessage(
                        id = replyId,
                        fromUser = false,
                        text = answer
                    )
                    _voiceState.value = VoiceUiState.Answer(clean, answer)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice AI timed out", e)
                val msg = "Companion AI timed out. Please check your connection and try again."
                _aiMessages.value = _aiMessages.value + AiChatMessage("e_${System.currentTimeMillis()}", false, msg, isError = true)
                _voiceState.value = VoiceUiState.Error(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI failed", e)
                val msg = e.localizedMessage ?: "Failed to analyze your command."
                _aiMessages.value = _aiMessages.value + AiChatMessage("e_${System.currentTimeMillis()}", false, msg, isError = true)
                _voiceState.value = VoiceUiState.Error(msg)
            }
        }
    }

    fun scanReceiptFromUri(uri: Uri) {
        val userMsgId = "u_${System.currentTimeMillis()}"
        _aiMessages.value = _aiMessages.value + AiChatMessage(
            id = userMsgId,
            fromUser = true,
            text = "Scanned a receipt photo"
        )
        viewModelScope.launch {
            _voiceState.value = VoiceUiState.Analyzing("Reading receipt with Companion AI...")
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
                if (bitmap == null) {
                    val msg = "Couldn't load the selected receipt image. Please try another photo."
                    _aiMessages.value = _aiMessages.value + AiChatMessage("e_${System.currentTimeMillis()}", false, msg, isError = true)
                    _voiceState.value = VoiceUiState.Error(msg)
                    return@launch
                }

                val settings = userSettings.value
                val cal = Calendar.getInstance()
                val dayFmt = SimpleDateFormat("EEEE", Locale.US)
                val timeFmt = SimpleDateFormat("HH:mm", Locale.US)
                val monthKey = currentMonthKey()
                val todayKey = todayDateKey()
                val monthTxs = transactions.value.filter { it.monthKey == monthKey }
                val pendingToday = tasks.value.filter { !it.completed && it.dateKey == todayKey }

                val ctx = VoiceAssistantContext(
                    userName = settings.displayName.substringBefore(" ").ifBlank { "Friend" },
                    todayDateKey = todayKey,
                    currentTimeHHmm = timeFmt.format(cal.time),
                    dayOfWeek = dayFmt.format(cal.time),
                    timeZoneId = TimeZone.getDefault().id,
                    currencyCode = settings.currencyCode,
                    monthlyExpenseTotal = monthTxs.filter { it.type == "expense" }.sumOf { it.amount },
                    monthlyIncomeTotal = monthTxs.filter { it.type == "income" }.sumOf { it.amount },
                    monthlyBudget = settings.monthlyBudget,
                    pendingTasksToday = pendingToday.size,
                    upcomingTaskSummary = "",
                    todayPrayerSchedule = computeTodaySchedule(settings)
                )

                val parsed = voiceAiService.analyzeReceiptBitmap(bitmap, ctx)
                val replyId = "a_${System.currentTimeMillis()}"
                val intro = parsed.replyText.ifBlank {
                    "I read your receipt! Review or tweak the amount and category below, then tap Confirm."
                }
                _aiMessages.value = _aiMessages.value + AiChatMessage(
                    id = replyId,
                    fromUser = false,
                    text = intro,
                    parsedAction = parsed.copy(requiresConfirmation = parsed.amount > 0.0 || parsed.intent == "create_expense")
                )
                _voiceState.value = VoiceUiState.Preview(parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Receipt scan failed", e)
                val msg = e.localizedMessage ?: "Couldn't read that receipt. Try a clearer photo."
                _aiMessages.value = _aiMessages.value + AiChatMessage("e_${System.currentTimeMillis()}", false, msg, isError = true)
                _voiceState.value = VoiceUiState.Error(msg)
            }
        }
    }

    fun confirmVoiceAction(edited: AiParsedIntent, messageId: String? = null, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            var confirmReply = "Saved!"
            when (edited.intent) {
                "create_reminder" -> {
                    val alarm = AlarmItem(
                        label = edited.title,
                        timeHHmm = edited.time,
                        dateKey = edited.date,
                        repeatRule = if (edited.repeat == "monthly") "none" else edited.repeat,
                        enabled = true,
                        soundType = "default",
                        vibrate = true,
                        snoozeMinutes = 10
                    )
                    val task = TaskItem(
                        title = edited.title,
                        description = "Created via Companion AI",
                        dateKey = edited.date,
                        timeHHmm = edited.time,
                        priority = edited.priority,
                        category = edited.category.ifBlank { "Personal" },
                        completed = false,
                        reminderEnabled = true,
                        repeatRule = if (edited.repeat == "friday") "weekly" else edited.repeat,
                        soundType = "default",
                        vibrate = true
                    )
                    val taskRes = repository.addTask(task)
                    repository.addAlarm(alarm)
                    confirmReply = if (taskRes.isSuccess) {
                        "Scheduled reminder \"${edited.title}\" for ${edited.date} at ${edited.time}."
                    } else {
                        "Failed to schedule reminder."
                    }
                    _snackbarMessage.value = confirmReply
                }
                "create_task" -> {
                    val task = TaskItem(
                        title = edited.title,
                        description = "Created via Companion AI",
                        dateKey = edited.date,
                        timeHHmm = edited.time,
                        priority = edited.priority,
                        category = edited.category.ifBlank { "Personal" },
                        completed = false,
                        reminderEnabled = true,
                        repeatRule = if (edited.repeat == "friday") "weekly" else edited.repeat,
                        soundType = "default",
                        vibrate = true
                    )
                    val res = repository.addTask(task)
                    confirmReply = if (res.isSuccess) "Created task \"${edited.title}\" for ${edited.date}." else "Failed to create task."
                    _snackbarMessage.value = confirmReply
                }
                "create_expense", "create_income" -> {
                    if (edited.amount <= 0.0) {
                        _voiceState.value = VoiceUiState.Error("Amount must be greater than zero.")
                        return@launch
                    }
                    val tx = FinanceTransaction(
                        type = if (edited.intent == "create_income") "income" else "expense",
                        amount = edited.amount,
                        category = edited.category.ifBlank { "Other" },
                        title = edited.title,
                        note = "Logged via Companion AI",
                        paymentMethod = edited.paymentMethod.ifBlank { "Cash" },
                        dateKey = edited.date,
                        monthKey = edited.date.take(7)
                    )
                    val res = repository.addTransaction(tx)
                    if (res.isSuccess) {
                        confirmReply = "Saved ${CurrencyHelper.format(tx.amount, userSettings.value.currencyCode)} (${tx.category}) on ${tx.dateKey}."
                        _snackbarMessage.value = confirmReply
                        if (tx.type == "expense" && tx.monthKey == currentMonthKey()) {
                            checkBudgetThresholdAndNotify(tx.amount)
                        }
                    } else {
                        confirmReply = "Failed to save transaction."
                        _snackbarMessage.value = confirmReply
                    }
                }
            }
            if (messageId != null) {
                _aiMessages.value = _aiMessages.value.map { msg ->
                    if (msg.id == messageId) msg.copy(actionConfirmed = true, text = confirmReply) else msg
                }
            }
            _voiceState.value = VoiceUiState.Idle
            onDone()
        }
    }
}
