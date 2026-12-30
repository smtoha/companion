package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PrayerLog
import com.example.data.TasbihLog
import com.example.data.UserSettings
import com.example.islamic.DailyPrayerSchedule
import com.example.islamic.HijriDate
import com.example.islamic.IslamicContent
import com.example.islamic.NextPrayerInfo
import com.example.islamic.PrayerName
import com.example.islamic.PrayerTimeCalculator
import com.example.islamic.VerifiedDua
import com.example.ui.components.CompanionCard
import com.example.ui.components.DeenMosqueArchBackdrop
import com.example.ui.components.GlassIconCircleButton
import com.example.ui.components.QiblaCompassCard
import com.example.ui.i18n.strings
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.Locale
import androidx.compose.runtime.CompositionLocalProvider
import com.example.islamic.DuaSpeaker
import com.example.islamic.LocalDuaSpeaker

@Composable
fun DeenScreen(
    settings: UserSettings,
    todaySchedule: DailyPrayerSchedule,
    nextPrayer: NextPrayerInfo,
    hijriDate: HijriDate,
    todayPrayerLog: PrayerLog?,
    tasbihLogs: List<TasbihLog>,
    onTogglePrayerDone: (PrayerName) -> Unit,
    onTogglePrayerAlarm: (PrayerName, Boolean) -> Unit,
    onUpdateFastingStatus: (String) -> Unit,
    onToggleRamadanMode: (Boolean) -> Unit,
    onSaveTasbih: (String, String, Int, Int) -> Unit,
    onDeleteTasbih: (String) -> Unit,
    isDetectingLocation: Boolean,
    onDetectGpsLocation: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val s = strings()
    val c = CompanionTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onDetectGpsLocation()
    }

    fun requestGpsCity() {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) onDetectGpsLocation()
        else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    fun togglePrayerWithCelebration(prayer: PrayerName, currentlyDone: Boolean) {
        val doneBefore = todayPrayerLog?.completedCount ?: 0
        if (!currentlyDone && doneBefore == 4) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onTogglePrayerDone(prayer)
    }

    // Reads duas aloud: Arabic voice first, Bangla or English fallback, with a tip if a voice is missing.
    val speaker = remember(context) { DuaSpeaker(context) }
    DisposableEffect(speaker) {
        onDispose { speaker.shutdown() }
    }

    fun speakDua(dua: VerifiedDua) {
        speaker.toggle(
            id = dua.id,
            arabic = dua.arabic,
            banglaPronunciation = dua.banglaTransliteration,
            englishPronunciation = dua.englishTransliteration,
            banglaMeaning = dua.banglaTranslation,
            englishMeaning = dua.englishTranslation,
            preferBangla = s.isBangla
        )
    }

    val tabs = listOf(
        s.tabPrayerTimes,
        if (s.isBangla) "কিবলা" else "Qibla",
        s.tabDuas,
        s.tabLearning,
        s.tabTasbih,
        s.tabRamadan
    )

    CompositionLocalProvider(LocalDuaSpeaker provides speaker) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Top Header matching Companion v1.0 Deen Screen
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
                                c.heroBrush
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mosque,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = s.islamicCompanion,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                }

                GlassIconCircleButton(
                    icon = Icons.Filled.Settings,
                    contentDescription = s.prayerSettings,
                    onClick = onOpenSettings
                )
            }
        }

        // 2. Sky-Blue Dusk Mosque Hero Banner + Slate-Blue Pill Tab Bar with Crisp White Active Pill
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = 1.2.dp,
                            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.06f))),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    DeenMosqueArchBackdrop(modifier = Modifier.fillMaxSize())
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (s.isBangla) "নামাজ মনে প্রশান্তি আনে" else "Prayer Brings Peace",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (s.isBangla) "আল্লাহর আরও কাছাকাছি থাকি • ${hijriDate.format(true)}"
                            else "Let's stay closer to Allah",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xF0FFFFFF)
                        )
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x38FFFFFF),
                            border = BorderStroke(1.dp, Color(0x66FFFFFF))
                        ) {
                            Text(
                                text = "${hijriDate.format(s.isBangla)} • ${settings.calculationMethod}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Slate-Blue Translucent Pill Bar with Crisp White Active Pill (exact poster!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.12f)))
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                        .padding(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val active = selectedTab == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (active) Color.White else Color.Transparent)
                                    .clickable { selectedTab = idx }
                                    .padding(horizontal = 15.dp, vertical = 9.dp)
                                    .testTag("deen_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) c.primary else c.heroText
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Tab Body
        when (selectedTab) {
            // 0: PRAYER TIMES
            0 -> {
                item {
                    CompanionCard(contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = s.fivePrayersToday,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = c.textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onOpenSettings)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = settings.cityName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = c.textSecondary
                                )
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Change location",
                                    tint = c.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        val alarmMap = mapOf(
                            PrayerName.FAJR to settings.fajrAlarm,
                            PrayerName.DHUHR to settings.dhuhrAlarm,
                            PrayerName.ASR to settings.asrAlarm,
                            PrayerName.MAGHRIB to settings.maghribAlarm,
                            PrayerName.ISHA to settings.ishaAlarm
                        )
                        val doneMap = mapOf(
                            PrayerName.FAJR to (todayPrayerLog?.fajrDone == true),
                            PrayerName.DHUHR to (todayPrayerLog?.dhuhrDone == true),
                            PrayerName.ASR to (todayPrayerLog?.asrDone == true),
                            PrayerName.MAGHRIB to (todayPrayerLog?.maghribDone == true),
                            PrayerName.ISHA to (todayPrayerLog?.ishaDone == true)
                        )
                        val dotColors = mapOf(
                            PrayerName.FAJR to c.primary,
                            PrayerName.DHUHR to c.accentGold,
                            PrayerName.ASR to c.primary,
                            PrayerName.MAGHRIB to c.accentGold,
                            PrayerName.ISHA to c.primary
                        )

                        val prayers = todaySchedule.fivePrayers()
                        prayers.forEachIndexed { idx, (prayer, mins) ->
                            val isNext = nextPrayer.prayer == prayer
                            val isDone = doneMap[prayer] == true
                            val isAlarmOn = alarmMap[prayer] == true
                            val dotColor = dotColors[prayer] ?: c.accentBlue

                            val rowBg by animateColorAsState(
                                targetValue = if (isNext) {
                                    c.primarySoft
                                } else Color.Transparent,
                                label = "prayerRowBg"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rowBg)
                                    .then(
                                        if (isNext) {
                                            Modifier.border(
                                                1.dp,
                                                c.primary.copy(alpha = 0.45f),
                                                RoundedCornerShape(16.dp)
                                            )
                                        } else Modifier
                                    )
                                    .clickable { togglePrayerWithCelebration(prayer, isDone) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left Indicator (48.dp touch target for completion toggle)
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { togglePrayerWithCelebration(prayer, isDone) }
                                            .testTag("toggle_prayer_${prayer.key}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isNext) {
                                            // Royal-blue Mosque badge on active Next Prayer row (exact poster!)
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        c.heroBrush
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mosque,
                                                    contentDescription = "Next prayer",
                                                    tint = c.heroText,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else {
                                            // Pastel Halo Colored Dot
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor.copy(alpha = 0.18f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
                                                )
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (s.isBangla) prayer.displayBn else prayer.displayEn,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                            color = c.textPrimary
                                        )
                                        if (isNext) {
                                            Text(
                                                text = "${s.nextPrayer} • ${PrayerTimeCalculator.formatCountdown(nextPrayer.remainingMillis)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = c.accentBlue
                                            )
                                        }
                                    }

                                    Text(
                                        text = PrayerTimeCalculator.formatMinutes12h(mins),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = c.textPrimary
                                    )

                                    Spacer(Modifier.width(4.dp))

                                    // Right action: Amber Bell circle on Next Prayer, Emerald Checkmark or Ring on others + alarm toggle
                                    if (isNext) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { onTogglePrayerAlarm(prayer, !isAlarmOn) }
                                                .testTag("alarm_prayer_${prayer.key}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isAlarmOn) c.accentGold else c.borderSubtle),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isAlarmOn) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                                    contentDescription = "Toggle ${prayer.displayEn} alarm",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        // Completion checkmark circle + subtle alarm toggle via long/tap
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { togglePrayerWithCelebration(prayer, isDone) }
                                                .testTag("alarm_prayer_${prayer.key}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isDone) c.success else Color.Transparent)
                                                    .border(
                                                        width = 1.6.dp,
                                                        color = if (isDone) c.success else c.borderSubtle,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isDone) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = "${prayer.displayEn} prayed",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (idx < prayers.lastIndex && !isNext) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .height(1.dp)
                                        .background(c.borderSubtle.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }
                }

                // Centered Calligraphy "Dua of the Day" Frosted Glass Card with Circular Play Button (exact poster!)
                item {
                    val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % IslamicContent.verifiedDuas.size
                    val dua = IslamicContent.verifiedDuas[dayIdx]
                    DuaCard(
                        dua = dua,
                        isBangla = s.isBangla,
                        headerLabel = s.duaOfTheDay,
                        centeredStyle = true,
                        onReadMore = { selectedTab = 2 },
                        onPlayAudio = { speakDua(dua) }
                    )
                }
            }

            // 1: INTERACTIVE QIBLA COMPASS & LIVE GPS CITY
            1 -> {
                item {
                    QiblaCompassCard(
                        cityName = settings.cityName,
                        latitude = settings.latitude,
                        longitude = settings.longitude,
                        isBangla = s.isBangla,
                        isDetectingLocation = isDetectingLocation,
                        onRequestGpsLocation = { requestGpsCity() }
                    )
                }
            }

            // 2: DUAS
            2 -> {
                item {
                    DuaExplorerSection(
                        isBangla = s.isBangla,
                        onPlayAudio = { speakDua(it) }
                    )
                }
            }

            // 3: NAMAZ LEARNING
            3 -> {
                item {
                    NamazGuideSection(isBangla = s.isBangla)
                }
            }

            // 4: TASBIH
            4 -> {
                item {
                    TasbihSection(
                        isBangla = s.isBangla,
                        history = tasbihLogs,
                        onSaveSession = onSaveTasbih,
                        onDeleteLog = onDeleteTasbih
                    )
                }
            }

            // 5: RAMADAN MODE
            5 -> {
                item {
                    RamadanSection(
                        settings = settings,
                        todaySchedule = todaySchedule,
                        todayPrayerLog = todayPrayerLog,
                        isBangla = s.isBangla,
                        onToggleRamadanMode = onToggleRamadanMode,
                        onUpdateFastingStatus = onUpdateFastingStatus,
                        onPlayAudio = { speakDua(it) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun DuaCard(
    dua: VerifiedDua,
    isBangla: Boolean,
    headerLabel: String? = null,
    centeredStyle: Boolean = false,
    onReadMore: (() -> Unit)? = null,
    onPlayAudio: () -> Unit
) {
    val c = CompanionTheme.colors
    val isPlaying = LocalDuaSpeaker.current?.playingId?.value == dua.id
    CompanionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(c.accentGoldMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mosque,
                        contentDescription = null,
                        tint = c.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = headerLabel ?: if (isBangla) dua.titleBn else dua.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
            }

            // Circular Soft Periwinkle Play Button matching poster (48.dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayAudio),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isPlaying) c.primary else c.accentBlueMuted)
                        .border(1.dp, c.accentBlue.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Stop" else "Listen to Dua",
                        tint = if (isPlaying) c.onPrimary else c.accentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = dua.arabic,
            fontFamily = AmiriFontFamily,
            fontSize = 27.sp,
            lineHeight = 42.sp,
            color = c.textPrimary,
            textAlign = if (centeredStyle) TextAlign.Center else TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        // Bangla pronunciation (উচ্চারণ) is always shown, in both app languages
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.primarySoft.copy(alpha = 0.6f))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = "উচ্চারণ",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = c.primary
            )
            Text(
                text = dua.banglaTransliteration,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
                textAlign = if (centeredStyle) TextAlign.Center else TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
            if (!isBangla) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dua.englishTransliteration,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = c.textSecondary,
                    textAlign = if (centeredStyle) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "\"${if (isBangla) dua.banglaTranslation else dua.englishTranslation}\"",
            style = MaterialTheme.typography.bodyMedium,
            color = c.textSecondary,
            textAlign = if (centeredStyle) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth()
        )
        if (!isBangla && !centeredStyle) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "বাংলা: ${dua.banglaTranslation}",
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary.copy(alpha = 0.85f)
            )
        }
        Spacer(Modifier.height(6.dp))
        if (onReadMore != null) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onReadMore) {
                    Text(
                        text = if (isBangla) "আরও পড়ুন →" else "Read More →",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = c.accentBlue
                    )
                }
            }
        } else {
            Text(
                text = dua.reference,
                style = MaterialTheme.typography.labelSmall,
                color = c.accentBlue
            )
        }
    }
}

@Composable
private fun DuaExplorerSection(
    isBangla: Boolean,
    onPlayAudio: (VerifiedDua) -> Unit
) {
    val c = CompanionTheme.colors
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val filtered = remember(selectedCategory) {
        if (selectedCategory == "All") IslamicContent.verifiedDuas
        else IslamicContent.verifiedDuas.filter { it.category == selectedCategory }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IslamicContent.duaCategories.forEach { cat ->
                val active = selectedCategory == cat
                FilterChip(
                    selected = active,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = c.accentBlue,
                        selectedLabelColor = Color.White,
                        containerColor = c.cardBg,
                        labelColor = c.textSecondary
                    )
                )
            }
        }
        filtered.forEach { dua ->
            DuaCard(dua = dua, isBangla = isBangla, onPlayAudio = { onPlayAudio(dua) })
        }
    }
}

@Composable
private fun NamazLearningSection(isBangla: Boolean) {
    val c = CompanionTheme.colors
    var selectedSection by rememberSaveable { mutableStateOf("Wudu") }
    val lessons = remember(selectedSection) {
        IslamicContent.namazLessons.filter { it.section == selectedSection }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IslamicContent.namazSections.forEach { sec ->
                val active = selectedSection == sec
                FilterChip(
                    selected = active,
                    onClick = { selectedSection = sec },
                    label = { Text(sec) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = c.accentBlue,
                        selectedLabelColor = Color.White,
                        containerColor = c.cardBg,
                        labelColor = c.textSecondary
                    )
                )
            }
        }

        lessons.forEach { lesson ->
            CompanionCard {
                Text(
                    text = if (isBangla) lesson.titleBn else lesson.titleEn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = c.textPrimary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isBangla) lesson.summaryBn else lesson.summaryEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary
                )
                if (lesson.arabicSnippet.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = c.accentBlueMuted,
                        border = BorderStroke(1.dp, c.accentBlue.copy(alpha = 0.28f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = lesson.arabicSnippet,
                                fontFamily = AmiriFontFamily,
                                fontSize = 21.sp,
                                color = c.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = lesson.transliteration,
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                val bullets = if (isBangla) lesson.bulletPointsBn else lesson.bulletPointsEn
                bullets.forEach { point ->
                    Row(
                        modifier = Modifier.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(c.accentBlue)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TasbihSection(
    isBangla: Boolean,
    history: List<TasbihLog>,
    onSaveSession: (String, String, Int, Int) -> Unit,
    onDeleteLog: (String) -> Unit
) {
    val c = CompanionTheme.colors
    val s = strings()
    val haptic = LocalHapticFeedback.current
    var selectedPresetIdx by rememberSaveable { mutableIntStateOf(0) }
    var count by rememberSaveable { mutableIntStateOf(0) }
    var target by rememberSaveable { mutableIntStateOf(33) }

    val preset = IslamicContent.dhikrPresets[selectedPresetIdx]
    val progress = (count.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IslamicContent.dhikrPresets.forEachIndexed { idx, dhikr ->
                val active = selectedPresetIdx == idx
                FilterChip(
                    selected = active,
                    onClick = {
                        selectedPresetIdx = idx
                        target = dhikr.defaultTarget
                        count = 0
                    },
                    label = { Text(if (isBangla) dhikr.titleBn else dhikr.titleEn) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = c.accentBlue,
                        selectedLabelColor = Color.White,
                        containerColor = c.cardBg,
                        labelColor = c.textSecondary
                    )
                )
            }
        }

        CompanionCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = preset.arabic,
                    fontFamily = AmiriFontFamily,
                    fontSize = 28.sp,
                    color = c.accentBlue
                )
                Text(
                    text = if (isBangla) preset.titleBn else preset.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = c.textPrimary
                )

                Spacer(Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(c.accentBlue.copy(alpha = 0.14f), c.cardElevated.copy(alpha = 0.65f))
                            )
                        )
                        .border(1.2.dp, c.glassBorderTop, CircleShape)
                        .clickable {
                            count += 1
                            if (count % target == 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                        .testTag("tasbih_tap_counter"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                        drawArc(
                            color = c.borderSubtle.copy(alpha = 0.55f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = if (count >= target) c.success else c.accentBlue,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$count",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            color = c.textPrimary
                        )
                        Text(
                            text = "/ $target",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textSecondary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = s.tapToCount,
                            style = MaterialTheme.typography.labelSmall,
                            color = c.accentBlue
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(33, 99, 100, 500).forEach { t ->
                        FilterChip(
                            selected = target == t,
                            onClick = { target = t },
                            label = { Text("$t") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = c.accentBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { count = 0 },
                        modifier = Modifier.weight(1f).testTag("tasbih_reset_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = s.reset, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.reset)
                    }
                    Button(
                        onClick = {
                            if (count > 0) {
                                onSaveSession(preset.titleEn, preset.arabic, count, target)
                                count = 0
                            }
                        },
                        enabled = count > 0,
                        modifier = Modifier.weight(1f).testTag("tasbih_save_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = c.accentBlue,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = s.saveSession, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(s.saveSession)
                    }
                }
            }
        }

        CompanionCard {
            Text(
                text = s.tasbihHistory,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = c.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            if (history.isEmpty()) {
                Text(
                    text = if (isBangla) "এখনো কোনো তাসবিহ সেশন সংরক্ষণ করা হয়নি।" else "No saved Tasbih sessions yet. Count and tap Save to track your dhikr history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            } else {
                history.take(8).forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.dhikrTitle, style = MaterialTheme.typography.bodyLarge, color = c.textPrimary)
                            Text(
                                "${log.dateKey} • ${log.count} / ${log.target}",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.accentBlue
                            )
                        }
                        IconButton(onClick = { onDeleteLog(log.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete log",
                                tint = c.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RamadanSection(
    settings: UserSettings,
    todaySchedule: DailyPrayerSchedule,
    todayPrayerLog: PrayerLog?,
    isBangla: Boolean,
    onToggleRamadanMode: (Boolean) -> Unit,
    onUpdateFastingStatus: (String) -> Unit,
    onPlayAudio: (VerifiedDua) -> Unit
) {
    val c = CompanionTheme.colors
    val s = strings()
    val fastingStatus = todayPrayerLog?.fastingStatus ?: "none"
    val timetable = remember(settings) {
        PrayerTimeCalculator.generateRamadanTimetable(settings, Calendar.getInstance())
    }
    val ramadanDuas = remember { IslamicContent.verifiedDuas.filter { it.category == "Ramadan" } }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CompanionCard(borderColor = c.accentGold.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(s.ramadanActive, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.textPrimary)
                    Text(
                        text = "Sehri & Iftar alerts for ${settings.cityName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.textSecondary
                    )
                }
                Switch(
                    checked = settings.ramadanMode,
                    onCheckedChange = onToggleRamadanMode,
                    modifier = Modifier.testTag("ramadan_mode_switch")
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.accentGoldMuted,
                    border = BorderStroke(1.dp, c.accentGold.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(s.sehriEnds, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            PrayerTimeCalculator.formatMinutes12h(todaySchedule.sehriEndMinutes),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = c.accentGold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = c.successMuted,
                    border = BorderStroke(1.dp, c.success.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(s.iftarTime, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            PrayerTimeCalculator.formatMinutes12h(todaySchedule.iftarMinutes),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = c.success
                        )
                    }
                }
            }
        }

        CompanionCard {
            Text(s.fastingToday, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("fasting" to "Fasting", "completed" to "Completed", "missed" to "Missed", "none" to "Not Fasting").forEach { (key, label) ->
                    val active = fastingStatus == key
                    FilterChip(
                        selected = active,
                        onClick = { onUpdateFastingStatus(key) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (key == "completed") c.success else c.accentBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }

        ramadanDuas.forEach { dua ->
            DuaCard(dua = dua, isBangla = isBangla, headerLabel = s.ramadanDuas, onPlayAudio = { onPlayAudio(dua) })
        }

        CompanionCard {
            Text(s.ramadanCalendar, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.textPrimary)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.accentBlueMuted)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Day", style = MaterialTheme.typography.labelSmall, color = c.textSecondary, modifier = Modifier.weight(0.8f))
                Text("Date", style = MaterialTheme.typography.labelSmall, color = c.textSecondary, modifier = Modifier.weight(1.1f))
                Text(s.sehriEnds, style = MaterialTheme.typography.labelSmall, color = c.accentGold, modifier = Modifier.weight(1.2f))
                Text(s.iftarTime, style = MaterialTheme.typography.labelSmall, color = c.success, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
            }
            Spacer(Modifier.height(4.dp))
            timetable.take(15).forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("#${entry.ramadanDay}", style = MaterialTheme.typography.bodySmall, color = c.textPrimary, modifier = Modifier.weight(0.8f))
                    Text(entry.displayDate, style = MaterialTheme.typography.bodySmall, color = c.textSecondary, modifier = Modifier.weight(1.1f))
                    Text(entry.sehriEnd, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, color = c.textPrimary, modifier = Modifier.weight(1.2f))
                    Text(entry.iftar, style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFontFamily, color = c.success, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
                }
            }
        }
    }
}
