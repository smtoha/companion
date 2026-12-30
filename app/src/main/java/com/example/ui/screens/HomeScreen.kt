package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AlarmItem
import com.example.data.CurrencyHelper
import com.example.data.FinanceTransaction
import com.example.data.PrayerLog
import com.example.data.TaskItem
import com.example.data.UserSettings
import com.example.islamic.DailyPrayerSchedule
import com.example.islamic.HijriDate
import com.example.islamic.NextPrayerInfo
import com.example.islamic.PrayerTimeCalculator
import com.example.ui.components.CompanionCard
import com.example.ui.components.GlassIconCircleButton
import com.example.ui.components.MiniExpenseSparkline
import com.example.ui.components.MiniTaskSparklineBars
import com.example.ui.components.SectionHeader
import com.example.ui.components.StreakConsistencyCard
import com.example.ui.components.TwilightMosqueBackdrop
import com.example.ui.i18n.strings
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: UserSettings,
    nowMillis: Long,
    todaySchedule: DailyPrayerSchedule,
    nextPrayer: NextPrayerInfo,
    hijriDate: HijriDate,
    todayPrayerLog: PrayerLog?,
    prayerLogs: List<PrayerLog>,
    transactions: List<FinanceTransaction>,
    tasks: List<TaskItem>,
    alarms: List<AlarmItem>,
    todayDateKey: String,
    currentMonthKey: String,
    onToggleTask: (TaskItem) -> Unit,
    onNavigateDeen: () -> Unit,
    onNavigateMoney: () -> Unit,
    onNavigateTasks: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoiceAssistant: () -> Unit
) {
    val s = strings()
    val c = CompanionTheme.colors
    val styleContext = androidx.compose.ui.platform.LocalContext.current
    // Show the style picker once on first launch, and any time from the palette button.
    var showStyleDialog by androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(!com.example.ui.theme.AppStylePrefs.hasChosen(styleContext))
    }
    if (showStyleDialog) {
        StylePickerDialog(onDismiss = { showStyleDialog = false })
    }
    val haptic = LocalHapticFeedback.current
    val photoUrl = remember { Firebase.auth.currentUser?.photoUrl?.toString() }

    val formattedDate = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(Date(nowMillis))
    }

    // Dynamic financial metrics
    val monthTxs = remember(transactions, currentMonthKey) {
        transactions.filter { it.monthKey == currentMonthKey }
    }
    val monthlyExpense = remember(monthTxs) {
        monthTxs.filter { it.type == "expense" }.sumOf { it.amount }
    }
    val remainingBudget = settings.monthlyBudget - monthlyExpense

    // Dynamic task & upcoming reminder metrics
    val todayTasks = remember(tasks, todayDateKey) {
        tasks.filter { it.dateKey == todayDateKey }
    }
    val completedToday = todayTasks.count { it.completed }
    val remainingToday = (todayTasks.size - completedToday).coerceAtLeast(0)
    val upcomingTasks = remember(tasks, todayDateKey) {
        tasks.filter { !it.completed && it.dateKey >= todayDateKey }.take(3)
    }
    val activeAlarms = remember(alarms) { alarms.filter { it.enabled }.take(2) }

    val anyPrayerAlarmOn = settings.fajrAlarm || settings.dhuhrAlarm || settings.asrAlarm || settings.maghribAlarm || settings.ishaAlarm
    val showRamadanCard = settings.ramadanMode || hijriDate.isRamadan

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp)
    ) {
        // 1. Greeting Header with User Avatar & Settings (exact Companion v1.0 layout)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${s.greeting} 👋",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "$formattedDate  •  ${hijriDate.format(s.isBangla)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GlassIconCircleButton(
                        icon = Icons.Filled.Palette,
                        contentDescription = "Change style",
                        onClick = { showStyleDialog = true },
                        tint = c.primary,
                        modifier = Modifier.testTag("open_style_button")
                    )
                    GlassIconCircleButton(
                        icon = Icons.Filled.Settings,
                        contentDescription = s.settings,
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    )

                    // Circular User Profile Avatar (48.dp touch target)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(c.heroBrush)
                                .border(2.dp, Color.White.copy(alpha = 0.90f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = settings.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                val initials = settings.displayName
                                    .split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercase() }
                                    .ifBlank { "C" }
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Sky-Blue Dusk Mosque Hero Next Prayer Card (exact Companion v1.0 card!)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(c.cardRadius))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(c.cardRadius)
                    )
                    .clickable(onClick = onNavigateDeen)
                    .testTag("home_next_prayer_card")
            ) {
                TwilightMosqueBackdrop(modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.nextPrayer,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = c.heroSub
                        )
                        Icon(
                            imageVector = if (anyPrayerAlarmOn) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                            contentDescription = s.prayerAlarmOn,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    val prayerTitle = if (s.isBangla) nextPrayer.prayer.displayBn else nextPrayer.prayer.displayEn
                    Text(
                        text = prayerTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Text(
                        text = nextPrayer.formattedTime,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 31.sp,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )

                    Spacer(Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = c.heroSub,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        val countdown = PrayerTimeCalculator.formatCountdown(nextPrayer.remainingMillis)
                        Text(
                            text = if (s.isBangla) "$countdown বাকি" else "$countdown left",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = c.heroText
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Full-width Frosted White Bottom Pill ("● Prayer Alarm ON  >")
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (anyPrayerAlarmOn) c.heroAccent else c.heroSub.copy(alpha = 0.5f))
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = if (anyPrayerAlarmOn) s.prayerAlarmOn else s.prayerAlarmOff,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.heroText
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = c.heroSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Ramadan Sehri & Iftar Frosted Glass Strip (when active)
        if (showRamadanCard) {
            item {
                CompanionCard(
                    onClick = onNavigateDeen,
                    borderColor = c.accentGold.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.NightlightRound,
                                contentDescription = s.sehriEnds,
                                tint = c.accentGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(s.sehriEnds, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                Text(
                                    PrayerTimeCalculator.formatMinutes12h(todaySchedule.sehriEndMinutes),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.accentGoldMuted,
                            border = BorderStroke(1.dp, c.accentGold.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = s.ramadanActive,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = c.accentGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(s.iftarTime, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                Text(
                                    PrayerTimeCalculator.formatMinutes12h(todaySchedule.iftarMinutes),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = c.textPrimary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.WbSunny,
                                contentDescription = s.iftarTime,
                                tint = c.warning,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Two-Column Frosted Glass KPI Tiles with Mini Sparklines (exact Companion v1.0 detail!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Monthly Spending Glass Tile + Mini Blue Wave Sparkline
                CompanionCard(
                    modifier = Modifier.weight(1f).testTag("home_money_card"),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onNavigateMoney
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.primarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = s.monthlySpending,
                            tint = c.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = s.monthlySpending,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = CurrencyHelper.format(monthlyExpense, settings.currencyCode),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = c.textPrimary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "of ${CurrencyHelper.format(settings.monthlyBudget, settings.currencyCode)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remainingBudget < 0) c.danger else c.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        MiniExpenseSparkline(
                            modifier = Modifier
                                .width(48.dp)
                                .height(26.dp)
                        )
                    }
                }

                // Today's Tasks Glass Tile + Mini Teal Bar Sparkline
                CompanionCard(
                    modifier = Modifier.weight(1f).testTag("home_tasks_card"),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onNavigateTasks
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(c.accentGoldMuted),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = s.todaysTasks,
                            tint = c.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = s.todaysTasks,
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "$completedToday / ${todayTasks.size}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = c.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "$remainingToday ${s.remaining}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f)
                        )
                        MiniTaskSparklineBars(
                            modifier = Modifier
                                .width(48.dp)
                                .height(26.dp)
                        )
                    }
                }
            }
        }

        // 4b. 7-Day Prayer & Task Consistency Heatmap + Streak Badge
        item {
            StreakConsistencyCard(
                prayerLogs = prayerLogs,
                tasks = tasks,
                todayDateKey = todayDateKey,
                isBangla = s.isBangla
            )
        }

        // 5. "Upcoming" Individual Frosted Glass Cards (exact Companion v1.0 rows!)
        item {
            SectionHeader(
                title = if (s.isBangla) "আসন্ন রিমাইন্ডার" else "Upcoming",
                actionLabel = "${s.viewAll} →",
                onActionClick = onNavigateTasks
            )
            Spacer(Modifier.height(8.dp))

            val displayTasks = upcomingTasks.ifEmpty { todayTasks.take(3) }
            if (displayTasks.isEmpty() && activeAlarms.isEmpty()) {
                CompanionCard(
                    cornerRadius = 20.dp,
                    onClick = onOpenVoiceAssistant,
                    modifier = Modifier.testTag("home_ai_voice_banner")
                ) {
                    Text(
                        text = if (s.isBangla) "কোনো আসন্ন কাজ নেই। Companion AI দিয়ে দ্রুত রিমাইন্ডার যোগ করুন।"
                        else "No upcoming reminders yet. Tap here or the mic button to add one with Companion AI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.textSecondary
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    displayTasks.forEachIndexed { idx, task ->
                        val badgeTint = if (idx % 2 == 0) c.primary else c.accentGold
                        CompanionCard(
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleTask(task)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(badgeTint.copy(alpha = 0.15f))
                                        .border(1.dp, badgeTint.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (task.completed) Icons.Filled.Check
                                        else if (idx % 2 == 0) Icons.Filled.Schedule
                                        else Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = badgeTint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (task.completed) c.textSecondary else c.textPrimary,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val dateWord = if (task.dateKey == todayDateKey) {
                                        if (s.isBangla) "আজ" else "Today"
                                    } else task.dateKey
                                    Text(
                                        text = "$dateWord • ${task.timeHHmm}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = c.textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    activeAlarms.forEach { alarm ->
                        CompanionCard(
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onClick = onNavigateTasks
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(c.success.copy(alpha = 0.15f))
                                        .border(1.dp, c.success.copy(alpha = 0.25f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = c.success,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = alarm.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${alarm.repeatRule.replaceFirstChar { it.uppercase() }} • ${alarm.timeHHmm}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = c.textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
