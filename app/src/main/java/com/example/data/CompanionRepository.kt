package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CompanionRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleStreamErrors(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // ---- 1. User Settings & Profile ----

    fun observeUserSettings(): Flow<UserSettings?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .handleStreamErrors(uid, path, OperationType.GET)
        )
    }

    suspend fun ensureUserProfileExists(displayName: String, email: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val defaults = UserSettings(
                    userId = uid,
                    displayName = displayName.ifBlank { "Companion User" },
                    email = email
                )
                ref.set(defaults.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(fields: Map<String, Any>): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val payload = fields.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- 2. Daily Prayer & Fasting Logs ----

    fun observePrayerLogs(): Flow<List<PrayerLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/prayerLogs"
        emitAll(
            userDoc(uid).collection("prayerLogs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snap -> snap.toObjects(PrayerLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun upsertPrayerLog(dateKey: String, log: PrayerLog): Result<Unit> {
        var path = "users/unauthenticated/prayerLogs/$dateKey"
        return try {
            val uid = requireUserId()
            require(dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))) { "Invalid dateKey" }
            val ref = userDoc(uid).collection("prayerLogs").document(dateKey)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "fajrDone" to log.fajrDone,
                        "dhuhrDone" to log.dhuhrDone,
                        "asrDone" to log.asrDone,
                        "maghribDone" to log.maghribDone,
                        "ishaDone" to log.ishaDone,
                        "fastingStatus" to log.fastingStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "fajrDone" to log.fajrDone,
                        "dhuhrDone" to log.dhuhrDone,
                        "asrDone" to log.asrDone,
                        "maghribDone" to log.maghribDone,
                        "ishaDone" to log.ishaDone,
                        "fastingStatus" to log.fastingStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- 3. Tasbih Logs ----

    fun observeTasbihLogs(): Flow<List<TasbihLog>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasbihLogs"
        emitAll(
            userDoc(uid).collection("tasbihLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(TasbihLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addTasbihLog(dhikrTitle: String, arabicText: String, count: Int, target: Int, dateKey: String): Result<Unit> {
        var path = "users/unauthenticated/tasbihLogs"
        return try {
            val uid = requireUserId()
            val cleanTitle = dhikrTitle.trim().take(120)
            require(cleanTitle.isNotEmpty() && count in 1..100000 && target in 1..100000) { "Invalid tasbih log" }
            val ref = userDoc(uid).collection("tasbihLogs").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("dhikrTitle", cleanTitle)
                if (arabicText.isNotBlank()) put("arabicText", arabicText.trim().take(200))
                put("count", count)
                put("target", target)
                put("dateKey", dateKey)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTasbihLog(logId: String): Result<Unit> {
        var path = "users/unauthenticated/tasbihLogs/$logId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasbihLogs").document(logId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 4. Financial Transactions ----

    fun observeTransactions(): Flow<List<FinanceTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap -> snap.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addTransaction(tx: FinanceTransaction): Result<String> {
        var path = "users/unauthenticated/transactions"
        return try {
            val uid = requireUserId()
            require(tx.amount > 0.0 && tx.amount <= 1_000_000_000.0) { "Amount must be positive" }
            val cleanTitle = tx.title.trim().take(140)
            val cleanCat = tx.category.trim().take(60)
            val cleanPay = tx.paymentMethod.trim().take(40)
            require(cleanTitle.isNotEmpty() && cleanCat.isNotEmpty() && cleanPay.isNotEmpty()) { "Missing required fields" }
            val ref = userDoc(uid).collection("transactions").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("type", if (tx.type == "income") "income" else "expense")
                put("amount", tx.amount)
                put("category", cleanCat)
                put("title", cleanTitle)
                if (tx.note.isNotBlank()) put("note", tx.note.trim().take(400))
                put("paymentMethod", cleanPay)
                put("dateKey", tx.dateKey)
                put("monthKey", tx.dateKey.take(7))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(tx: FinanceTransaction): Result<Unit> {
        var path = "users/unauthenticated/transactions/${tx.id}"
        return try {
            val uid = requireUserId()
            require(tx.id.isNotBlank() && tx.amount > 0.0) { "Invalid transaction" }
            val ref = userDoc(uid).collection("transactions").document(tx.id)
            path = ref.path
            val payload = buildMap<String, Any> {
                put("type", if (tx.type == "income") "income" else "expense")
                put("amount", tx.amount)
                put("category", tx.category.trim().take(60))
                put("title", tx.title.trim().take(140))
                put("note", tx.note.trim().take(400))
                put("paymentMethod", tx.paymentMethod.trim().take(40))
                put("dateKey", tx.dateKey)
                put("monthKey", tx.dateKey.take(7))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(txId: String): Result<Unit> {
        var path = "users/unauthenticated/transactions/$txId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("transactions").document(txId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 5. Category Budgets & Custom Categories ----

    fun observeCategoryBudgets(): Flow<List<CategoryBudget>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/categoryBudgets"
        emitAll(
            userDoc(uid).collection("categoryBudgets")
                .snapshots()
                .map { snap -> snap.toObjects(CategoryBudget::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun upsertCategoryBudget(categoryName: String, monthlyLimit: Double, customCategory: Boolean): Result<Unit> {
        val safeId = categoryName.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "custom" }.take(60)
        var path = "users/unauthenticated/categoryBudgets/$safeId"
        return try {
            val uid = requireUserId()
            val cleanName = categoryName.trim().take(60)
            require(cleanName.isNotEmpty() && monthlyLimit >= 0.0) { "Invalid category budget" }
            val ref = userDoc(uid).collection("categoryBudgets").document(safeId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "categoryName" to cleanName,
                        "monthlyLimit" to monthlyLimit,
                        "customCategory" to customCategory,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "categoryName" to cleanName,
                        "monthlyLimit" to monthlyLimit,
                        "customCategory" to customCategory,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategoryBudget(budgetId: String): Result<Unit> {
        var path = "users/unauthenticated/categoryBudgets/$budgetId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("categoryBudgets").document(budgetId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 6. Savings Goals ----

    fun observeSavingsGoals(): Flow<List<SavingsGoal>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/savingsGoals"
        emitAll(
            userDoc(uid).collection("savingsGoals")
                .snapshots()
                .map { snap -> snap.toObjects(SavingsGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addSavingsGoal(title: String, targetAmount: Double, savedAmount: Double, deadlineDateKey: String): Result<Unit> {
        var path = "users/unauthenticated/savingsGoals"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty() && targetAmount > 0.0 && savedAmount >= 0.0) { "Invalid savings goal" }
            val ref = userDoc(uid).collection("savingsGoals").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("title", cleanTitle)
                put("targetAmount", targetAmount)
                put("savedAmount", savedAmount)
                if (deadlineDateKey.isNotBlank()) put("deadlineDateKey", deadlineDateKey.take(10))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSavingsGoalProgress(goalId: String, savedAmount: Double): Result<Unit> {
        var path = "users/unauthenticated/savingsGoals/$goalId"
        return try {
            val uid = requireUserId()
            require(goalId.isNotBlank() && savedAmount >= 0.0) { "Invalid goal update" }
            val ref = userDoc(uid).collection("savingsGoals").document(goalId)
            path = ref.path
            ref.update(
                mapOf(
                    "savedAmount" to savedAmount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSavingsGoal(goalId: String): Result<Unit> {
        var path = "users/unauthenticated/savingsGoals/$goalId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("savingsGoals").document(goalId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 7. Essential Tasks ----

    fun observeTasks(): Flow<List<TaskItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks")
                .orderBy("dateKey", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(TaskItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addTask(task: TaskItem): Result<String> {
        var path = "users/unauthenticated/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = task.title.trim().take(160)
            require(cleanTitle.isNotEmpty()) { "Task title is required" }
            val ref = userDoc(uid).collection("tasks").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("title", cleanTitle)
                if (task.description.isNotBlank()) put("description", task.description.trim().take(500))
                put("dateKey", task.dateKey)
                put("timeHHmm", task.timeHHmm)
                put("priority", task.priority.lowercase().takeIf { it in listOf("low", "medium", "high") } ?: "medium")
                put("category", task.category.trim().ifBlank { "Personal" }.take(40))
                put("completed", task.completed)
                put("reminderEnabled", task.reminderEnabled)
                put("repeatRule", task.repeatRule.lowercase().takeIf { it in listOf("none", "daily", "weekly", "weekdays", "monthly") } ?: "none")
                put("soundType", task.soundType.lowercase().takeIf { it in listOf("default", "adhan", "gentle", "urgent") } ?: "default")
                put("vibrate", task.vibrate)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(task: TaskItem): Result<Unit> {
        var path = "users/unauthenticated/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            require(task.id.isNotBlank() && task.title.isNotBlank()) { "Invalid task" }
            val ref = userDoc(uid).collection("tasks").document(task.id)
            path = ref.path
            val payload = mapOf(
                "title" to task.title.trim().take(160),
                "description" to task.description.trim().take(500),
                "dateKey" to task.dateKey,
                "timeHHmm" to task.timeHHmm,
                "priority" to (task.priority.lowercase().takeIf { it in listOf("low", "medium", "high") } ?: "medium"),
                "category" to task.category.trim().ifBlank { "Personal" }.take(40),
                "completed" to task.completed,
                "reminderEnabled" to task.reminderEnabled,
                "repeatRule" to (task.repeatRule.lowercase().takeIf { it in listOf("none", "daily", "weekly", "weekdays", "monthly") } ?: "none"),
                "soundType" to (task.soundType.lowercase().takeIf { it in listOf("default", "adhan", "gentle", "urgent") } ?: "default"),
                "vibrate" to task.vibrate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(taskId: String, completed: Boolean): Result<Unit> {
        var path = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(taskId: String): Result<Unit> {
        var path = "users/unauthenticated/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 8. Dedicated Alarms ----

    fun observeAlarms(): Flow<List<AlarmItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/alarms"
        emitAll(
            userDoc(uid).collection("alarms")
                .orderBy("timeHHmm", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(AlarmItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addAlarm(alarm: AlarmItem): Result<String> {
        var path = "users/unauthenticated/alarms"
        return try {
            val uid = requireUserId()
            val cleanLabel = alarm.label.trim().take(120)
            require(cleanLabel.isNotEmpty()) { "Alarm label required" }
            val ref = userDoc(uid).collection("alarms").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("label", cleanLabel)
                put("timeHHmm", alarm.timeHHmm)
                if (alarm.dateKey.isNotBlank()) put("dateKey", alarm.dateKey.take(10))
                put("repeatRule", alarm.repeatRule.lowercase().takeIf { it in listOf("none", "daily", "weekly", "weekdays", "friday") } ?: "none")
                put("enabled", alarm.enabled)
                put("soundType", alarm.soundType.lowercase().takeIf { it in listOf("default", "adhan", "gentle", "urgent") } ?: "default")
                put("vibrate", alarm.vibrate)
                put("snoozeMinutes", alarm.snoozeMinutes.coerceIn(1, 60))
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAlarm(alarm: AlarmItem): Result<Unit> {
        var path = "users/unauthenticated/alarms/${alarm.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("alarms").document(alarm.id)
            path = ref.path
            ref.update(
                mapOf(
                    "label" to alarm.label.trim().take(120),
                    "timeHHmm" to alarm.timeHHmm,
                    "dateKey" to alarm.dateKey.take(10),
                    "repeatRule" to (alarm.repeatRule.lowercase().takeIf { it in listOf("none", "daily", "weekly", "weekdays", "friday") } ?: "none"),
                    "enabled" to alarm.enabled,
                    "soundType" to (alarm.soundType.lowercase().takeIf { it in listOf("default", "adhan", "gentle", "urgent") } ?: "default"),
                    "vibrate" to alarm.vibrate,
                    "snoozeMinutes" to alarm.snoozeMinutes.coerceIn(1, 60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAlarm(alarmId: String): Result<Unit> {
        var path = "users/unauthenticated/alarms/$alarmId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("alarms").document(alarmId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- 9. Recurring Bills & Income Templates ----

    fun observeRecurringTransactions(): Flow<List<RecurringTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/recurringTransactions"
        emitAll(
            userDoc(uid).collection("recurringTransactions")
                .orderBy("dayOfMonth", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(RecurringTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun addRecurringTransaction(item: RecurringTransaction): Result<String> {
        var path = "users/unauthenticated/recurringTransactions"
        return try {
            val uid = requireUserId()
            require(item.amount > 0.0 && item.amount <= 1_000_000_000.0) { "Amount must be positive" }
            val cleanTitle = item.title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Title required" }
            val ref = userDoc(uid).collection("recurringTransactions").document()
            path = ref.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("type", if (item.type == "income") "income" else "expense")
                put("title", cleanTitle)
                put("amount", item.amount)
                put("category", item.category.trim().ifBlank { "Bills" }.take(60))
                put("paymentMethod", item.paymentMethod.trim().ifBlank { "Bank" }.take(40))
                put("dayOfMonth", item.dayOfMonth.coerceIn(1, 28))
                if (item.lastAppliedMonthKey.isNotBlank()) put("lastAppliedMonthKey", item.lastAppliedMonthKey.take(7))
                put("active", item.active)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markRecurringApplied(templateId: String, monthKey: String): Result<Unit> {
        var path = "users/unauthenticated/recurringTransactions/$templateId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("recurringTransactions").document(templateId)
            path = ref.path
            ref.update(
                mapOf(
                    "lastAppliedMonthKey" to monthKey.take(7),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRecurringTransaction(templateId: String): Result<Unit> {
        var path = "users/unauthenticated/recurringTransactions/$templateId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("recurringTransactions").document(templateId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        @Volatile
        private var configured = false

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val dbId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            if (!configured) {
                synchronized(this) {
                    if (!configured) {
                        try {
                            db.firestoreSettings = firestoreSettings {
                                setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                            }
                        } catch (_: IllegalStateException) {
                            // Settings already applied
                        }
                        configured = true
                    }
                }
            }
            return db
        }
    }
}
