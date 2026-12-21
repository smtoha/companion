package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.CompanionAlarmScheduler
import com.example.data.AlarmItem
import com.example.data.DefaultCategories
import com.example.data.TaskItem
import com.example.ui.components.CompanionCard
import com.example.ui.components.GlassIconCircleButton
import com.example.ui.i18n.strings
import com.example.ui.theme.AiVioletGlassEnd
import com.example.ui.theme.AiVioletGlassStart
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun TasksScreen(
    tasks: List<TaskItem>,
    alarms: List<AlarmItem>,
    todayDateKey: String,
    onAddOrUpdateTask: (TaskItem, Boolean) -> Unit,
    onToggleTaskCompleted: (TaskItem) -> Unit,
    onDeleteTask: (String) -> Unit,
    onAddOrUpdateAlarm: (AlarmItem, Boolean) -> Unit,
    onToggleAlarmEnabled: (AlarmItem) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onOpenVoiceAssistant: () -> Unit
) {
    val s = strings()
    val c = CompanionTheme.colors
    val context = LocalContext.current

    var modeTab by rememberSaveable { mutableIntStateOf(0) } // 0: Tasks, 1: Calendar, 2: Alarms
    var taskFilter by rememberSaveable { mutableIntStateOf(0) } // 0: All, 1: Today, 2: Upcoming, 3: Done, 4: Overdue
    var calendarHorizon by rememberSaveable { mutableIntStateOf(1) } // 0: Daily, 1: Weekly, 2: Monthly
    var selectedDateKey by rememberSaveable { mutableStateOf(todayDateKey) }

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }

    val canScheduleExact = remember { CompanionAlarmScheduler.canScheduleExactAlarms(context) }

    val filteredTasks = remember(tasks, taskFilter, todayDateKey) {
        when (taskFilter) {
            1 -> tasks.filter { it.dateKey == todayDateKey }
            2 -> tasks.filter { !it.completed && it.dateKey > todayDateKey }
            3 -> tasks.filter { it.completed }
            4 -> tasks.filter { !it.completed && it.dateKey < todayDateKey }
            else -> tasks
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header matching Companion v1.0 Essential Tasks poster
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF17A868)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = s.essentialTasks,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                }

                GlassIconCircleButton(
                    icon = Icons.Filled.Add,
                    contentDescription = if (modeTab == 2) s.addAlarm else s.addTask,
                    onClick = {
                        if (modeTab == 2) {
                            editingAlarm = null
                            showAlarmDialog = true
                        } else {
                            editingTask = null
                            showTaskDialog = true
                        }
                    },
                    modifier = Modifier.testTag("add_task_or_alarm_button")
                )
            }
        }

        // 2. Frosted Glass Segmented Mode Bar (Tasks / Calendar / Alarms)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            if (c.isDark) listOf(Color(0x24FFFFFF), Color(0x10FFFFFF))
                            else listOf(Color(0xD9FFFFFF), Color(0x99EEF4FF))
                        )
                    )
                    .border(1.dp, c.glassBorderTop, RoundedCornerShape(18.dp))
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        Triple(0, s.essentialTasks.substringAfter(" "), Icons.Filled.TaskAlt),
                        Triple(1, s.calendarView, Icons.Filled.CalendarMonth),
                        Triple(2, s.alarms, Icons.Filled.Alarm)
                    ).forEach { (idx, label, icon) ->
                        val active = modeTab == idx
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(Color(0xFF4780FF), Color(0xFF2E62EB)))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { modeTab = idx }
                                .padding(vertical = 10.dp)
                                .testTag("tasks_mode_$idx"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color.White else c.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else c.textSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Exact Alarm Permission Guidance Banner (Android 12+)
        if (!canScheduleExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            item {
                CompanionCard(
                    cornerRadius = 18.dp,
                    borderColor = c.warning.copy(alpha = 0.6f),
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        } catch (_: Exception) {
                        }
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = c.warning)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Tap to allow Exact Alarms in Android settings for on-the-minute prayer & task reminders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary
                        )
                    }
                }
            }
        }

        when (modeTab) {
            // 0: TASKS LIST
            0 -> {
                // Exact Companion v1.0 Filter Pills: Vibrant Royal-Cobalt Blue Active Pill + Frosted White Pills
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(s.all, s.today, s.upcoming, s.done, s.overdue).forEachIndexed { idx, label ->
                            val active = taskFilter == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (active) {
                                            Brush.horizontalGradient(listOf(Color(0xFF4780FF), Color(0xFF2F64EC)))
                                        } else if (c.isDark) {
                                            Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x16FFFFFF)))
                                        } else {
                                            Brush.horizontalGradient(listOf(Color(0xD9FFFFFF), Color(0xB8F3F7FF)))
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        if (active) Color(0x66FFFFFF) else c.glassBorderTop,
                                        RoundedCornerShape(50)
                                    )
                                    .clickable { taskFilter = idx }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color.White else c.textPrimary
                                )
                            }
                        }
                    }
                }

                if (filteredTasks.isEmpty()) {
                    item {
                        CompanionCard(cornerRadius = 22.dp) {
                            Text(
                                text = "No tasks in this view. Tap + to create one or speak to Companion AI below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                    }
                } else {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskItemCard(
                            task = task,
                            todayDateKey = todayDateKey,
                            onToggle = { onToggleTaskCompleted(task) },
                            onEdit = {
                                editingTask = task
                                showTaskDialog = true
                            },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }

            // 1: CALENDAR
            1 -> {
                item {
                    CalendarScheduleCard(
                        tasks = tasks,
                        todayDateKey = todayDateKey,
                        selectedDateKey = selectedDateKey,
                        horizon = calendarHorizon,
                        onSelectHorizon = { calendarHorizon = it },
                        onSelectDate = { selectedDateKey = it }
                    )
                }
                val dayTasks = tasks.filter {
                    when (calendarHorizon) {
                        0 -> it.dateKey == selectedDateKey
                        1 -> it.dateKey >= todayDateKey && it.dateKey <= addDaysToDateKey(todayDateKey, 6)
                        else -> it.dateKey.take(7) == selectedDateKey.take(7)
                    }
                }
                if (dayTasks.isEmpty()) {
                    item {
                        CompanionCard(cornerRadius = 22.dp) {
                            Text(
                                text = "No scheduled tasks for $selectedDateKey.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                    }
                } else {
                    items(dayTasks, key = { "cal_${it.id}" }) { task ->
                        TaskItemCard(
                            task = task,
                            todayDateKey = todayDateKey,
                            onToggle = { onToggleTaskCompleted(task) },
                            onEdit = { editingTask = task; showTaskDialog = true },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }

            // 2: ALARMS
            2 -> {
                if (alarms.isEmpty()) {
                    item {
                        CompanionCard(cornerRadius = 22.dp, onClick = { editingAlarm = null; showAlarmDialog = true }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Alarm, contentDescription = null, tint = c.accentGold)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "No custom alarms yet. Tap + to add an alarm or ask Companion AI (e.g., \"Set an alarm at 9 PM to pay my electricity bill\").",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(alarms, key = { it.id }) { alarm ->
                        CompanionCard(
                            cornerRadius = 22.dp,
                            onClick = { editingAlarm = alarm; showAlarmDialog = true }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = alarm.timeHHmm,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp,
                                        color = if (alarm.enabled) c.textPrimary else c.textSecondary
                                    )
                                    Text(
                                        text = alarm.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Filled.Repeat, contentDescription = null, tint = c.accentGold, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${alarm.repeatRule.replaceFirstChar { it.uppercase() }} • ${alarm.soundType} • Snooze ${alarm.snoozeMinutes}m",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = alarm.enabled,
                                    onCheckedChange = { onToggleAlarmEnabled(alarm) }
                                )
                                IconButton(onClick = { onDeleteAlarm(alarm.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete alarm", tint = c.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Exact Poster Lavender-Periwinkle Frosted Glass "Create a reminder" AI Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            if (c.isDark) listOf(Color(0x555E61E8), Color(0x448E8BFF))
                            else listOf(Color(0xCCDDDDFD), Color(0xCCECEEFF))
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(AiVioletGlassEnd.copy(alpha = 0.7f), AiVioletGlassStart.copy(alpha = 0.35f))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable(onClick = onOpenVoiceAssistant)
                    .testTag("tasks_ai_voice_banner")
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (c.isDark) Color(0xFFD6D4FF) else Color(0xFF4C4AD8),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Create a reminder",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (c.isDark) Color.White else Color(0xFF172042)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.createReminderHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (c.isDark) Color(0xFFE0E5FF) else Color(0xFF475579)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFF4B6BFF), Color(0xFF3452E3)))
                            )
                            .border(1.5.dp, Color(0x88FFFFFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = s.talkToAi,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            initial = editingTask,
            defaultDateKey = todayDateKey,
            onDismiss = { showTaskDialog = false },
            onSave = { task, isEdit ->
                onAddOrUpdateTask(task, isEdit)
                showTaskDialog = false
            }
        )
    }

    if (showAlarmDialog) {
        AlarmEditorDialog(
            initial = editingAlarm,
            defaultDateKey = todayDateKey,
            onDismiss = { showAlarmDialog = false },
            onSave = { alarm, isEdit ->
                onAddOrUpdateAlarm(alarm, isEdit)
                showAlarmDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskItemCard(
    task: TaskItem,
    todayDateKey: String,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val c = CompanionTheme.colors
    val haptic = LocalHapticFeedback.current
    val isOverdue = !task.completed && task.dateKey < todayDateKey
    val priorityColor = when (task.priority) {
        "high" -> c.danger
        "low" -> c.success
        else -> c.warning
    }
    val friendlyDate = when (task.dateKey) {
        todayDateKey -> "Today"
        addDaysToDateKey(todayDateKey, 1) -> "Tomorrow"
        else -> task.dateKey
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggle()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onDelete()
                    true
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val isStart = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val bg = if (isStart) c.success.copy(alpha = 0.88f) else c.danger.copy(alpha = 0.88f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bg)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (isStart) Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    imageVector = if (isStart) Icons.Filled.Check else Icons.Filled.Delete,
                    contentDescription = if (isStart) "Complete task" else "Delete task",
                    tint = Color.White
                )
            }
        }
    ) {
    CompanionCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 48.dp touch target circular emerald checkbox
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggle)
                    .testTag("task_toggle_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(if (task.completed) c.success else Color.Transparent)
                        .border(
                            width = 1.8.dp,
                            color = if (task.completed) c.success else c.textSecondary.copy(alpha = 0.45f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.completed) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (task.completed) c.textSecondary else c.textPrimary,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = if (isOverdue) c.danger else c.accentBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$friendlyDate • ${task.timeHHmm}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue) c.danger else c.textSecondary
                    )
                    Text(
                        text = "• ${task.priority.replaceFirstChar { it.uppercase() }}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = priorityColor
                    )
                    if (task.reminderEnabled) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Reminder active",
                            tint = c.accentGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete task",
                    tint = c.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    }
}

@Composable
private fun CalendarScheduleCard(
    tasks: List<TaskItem>,
    todayDateKey: String,
    selectedDateKey: String,
    horizon: Int,
    onSelectHorizon: (Int) -> Unit,
    onSelectDate: (String) -> Unit
) {
    val c = CompanionTheme.colors
    val days = remember(todayDateKey) {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dowFmt = SimpleDateFormat("EEE", Locale.US)
        (0 until 14).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, offset) }
            Triple(keyFmt.format(cal.time), dowFmt.format(cal.time), cal.get(Calendar.DAY_OF_MONTH).toString())
        }
    }

    CompanionCard(cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Daily", "Weekly", "Monthly").forEachIndexed { idx, label ->
                FilterChip(
                    selected = horizon == idx,
                    onClick = { onSelectHorizon(idx) },
                    label = { Text(label) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEach { (key, dow, dayNum) ->
                val selected = selectedDateKey == key
                val hasTasks = tasks.any { it.dateKey == key && !it.completed }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) c.accentBlue else c.cardBg,
                    border = BorderStroke(1.dp, if (selected) c.accentBlue else c.borderSubtle),
                    modifier = Modifier
                        .width(54.dp)
                        .clickable { onSelectDate(key) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dow,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else c.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = dayNum,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else c.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !hasTasks -> Color.Transparent
                                        selected -> Color.White
                                        else -> c.accentBlue
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskEditorDialog(
    initial: TaskItem?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (TaskItem, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var dateKey by remember { mutableStateOf(initial?.dateKey?.ifBlank { defaultDateKey } ?: defaultDateKey) }
    var timeHHmm by remember { mutableStateOf(initial?.timeHHmm?.ifBlank { "09:00" } ?: "09:00") }
    var priority by remember { mutableStateOf(initial?.priority ?: "medium") }
    var category by remember { mutableStateOf(initial?.category ?: "Personal") }
    var repeatRule by remember { mutableStateOf(initial?.repeatRule ?: "none") }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderEnabled ?: true) }
    var vibrate by remember { mutableStateOf(initial?.vibrate ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Task" else "Edit Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("task_title_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateKey,
                        onValueChange = { dateKey = it },
                        label = { Text("Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = timeHHmm,
                        onValueChange = { timeHHmm = it },
                        label = { Text("Time") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Priority", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low", "medium", "high").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text("Category", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DefaultCategories.taskCategories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Text("Repeat", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("none", "daily", "weekly", "weekdays", "monthly").forEach { rep ->
                        FilterChip(
                            selected = repeatRule == rep,
                            onClick = { repeatRule = rep },
                            label = { Text(rep.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    Text("Alarm Reminder", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(12.dp))
                    Checkbox(checked = vibrate, onCheckedChange = { vibrate = it })
                    Text("Vibrate", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validDate = dateKey.matches(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$"))
                    val validTime = timeHHmm.matches(Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$"))
                    if (title.isNotBlank() && validDate && validTime) {
                        onSave(
                            TaskItem(
                                id = initial?.id ?: "",
                                title = title.trim(),
                                description = description.trim(),
                                dateKey = dateKey,
                                timeHHmm = timeHHmm,
                                priority = priority,
                                category = category,
                                completed = initial?.completed ?: false,
                                reminderEnabled = reminderEnabled,
                                repeatRule = repeatRule,
                                soundType = initial?.soundType ?: "default",
                                vibrate = vibrate
                            ),
                            initial != null
                        )
                    }
                },
                modifier = Modifier.testTag("task_save_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AlarmEditorDialog(
    initial: AlarmItem?,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (AlarmItem, Boolean) -> Unit
) {
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var timeHHmm by remember { mutableStateOf(initial?.timeHHmm?.ifBlank { "07:00" } ?: "07:00") }
    var repeatRule by remember { mutableStateOf(initial?.repeatRule ?: "daily") }
    var soundType by remember { mutableStateOf(initial?.soundType ?: "default") }
    var vibrate by remember { mutableStateOf(initial?.vibrate ?: true) }
    var snoozeMins by remember { mutableIntStateOf(initial?.snoozeMinutes ?: 10) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Alarm" else "Edit Alarm") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Alarm Label (e.g., Pay electricity bill)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = timeHHmm,
                    onValueChange = { timeHHmm = it },
                    label = { Text("Time (24h HH:mm, e.g. 07:00 or 21:00)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Repeat", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("none", "daily", "weekdays", "friday", "weekly").forEach { rep ->
                        FilterChip(
                            selected = repeatRule == rep,
                            onClick = { repeatRule = rep },
                            label = { Text(rep.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text("Sound", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("default", "adhan", "gentle", "urgent").forEach { snd ->
                        FilterChip(
                            selected = soundType == snd,
                            onClick = { soundType = snd },
                            label = { Text(snd.replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = vibrate, onCheckedChange = { vibrate = it })
                    Text("Vibrate", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(12.dp))
                    Text("Snooze: ${snoozeMins}m", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { snoozeMins = if (snoozeMins >= 15) 5 else snoozeMins + 5 }) {
                        Text("Cycle")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val validTime = timeHHmm.matches(Regex("^([01][0-9]|2[0-3]):[0-5][0-9]$"))
                if (label.isNotBlank() && validTime) {
                    onSave(
                        AlarmItem(
                            id = initial?.id ?: "",
                            label = label.trim(),
                            timeHHmm = timeHHmm,
                            dateKey = if (repeatRule == "none") defaultDateKey else "",
                            repeatRule = repeatRule,
                            enabled = true,
                            soundType = soundType,
                            vibrate = vibrate,
                            snoozeMinutes = snoozeMins
                        ),
                        initial != null
                    )
                }
            }) { Text("Save Alarm") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun addDaysToDateKey(base: String, days: Int): String {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            time = fmt.parse(base)!!
            add(Calendar.DAY_OF_MONTH, days)
        }
        fmt.format(cal.time)
    } catch (_: Exception) {
        base
    }
}
