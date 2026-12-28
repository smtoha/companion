package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightlightRound
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CompanionRepository
import com.example.data.CurrencyHelper
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.islamic.PrayerName
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.i18n.BanglaStrings
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.strings
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeenScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MoneyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.AppStylePrefs
import com.example.ui.theme.CompanionTheme
import com.example.viewmodel.CompanionViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent BEFORE any Compose UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            CompanionRoot()
        }
    }
}

@Composable
private fun CompanionRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val rootContext = LocalContext.current
    val appStyle by remember(rootContext) { AppStylePrefs.styleFlow(rootContext) }.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        CompanionTheme(themeMode = "light", appStyle = appStyle) {
            CompositionLocalProvider(LocalAppStrings provides EnglishStrings) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            }
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            CompanionAuthenticatedShell(currentUserId = uid)
        }
    }
}

private data class NavDest(
    val index: Int,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun CompanionAuthenticatedShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: CompanionViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val repo = CompanionRepository(context.applicationContext)
                CompanionViewModel(context.applicationContext, repo)
            }
        }
    )

    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val prayerLogs by viewModel.prayerLogs.collectAsStateWithLifecycle()
    val tasbihLogs by viewModel.tasbihLogs.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val categoryBudgets by viewModel.categoryBudgets.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val recurringTransactions by viewModel.recurringTransactions.collectAsStateWithLifecycle()
    val isDetectingLocation by viewModel.isDetectingLocation.collectAsStateWithLifecycle()
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val appStyle by remember(context) { AppStylePrefs.styleFlow(context) }.collectAsStateWithLifecycle()

    // Android 13+ needs the user's OK before any prayer, task or alarm notification can show.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: Home, 1: Deen, 2: Money, 3: Tasks
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showVoiceAssistant by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage!!)
            viewModel.clearSnackbar()
        }
    }

    // Keep Android Home Screen Frosted Glass Widget synced with real live data
    LaunchedEffect(settings, transactions, tasks, prayerLogs, nowMillis / 60_000L) {
        viewModel.refreshHomeWidget()
    }

    val appStrings = if (settings.language == "bn") BanglaStrings else EnglishStrings

    CompanionTheme(themeMode = settings.themeMode, appStyle = appStyle) {
        CompositionLocalProvider(LocalAppStrings provides appStrings) {
            val s = strings()
            val c = CompanionTheme.colors

            val todayKey = viewModel.todayDateKey()
            val monthKey = viewModel.currentMonthKey()
            val todaySchedule = remember(settings, todayKey) { viewModel.computeTodaySchedule(settings) }
            val nextPrayer = viewModel.computeNextPrayer(settings)
            val hijriDate = remember(settings.ramadanDayOffset, todayKey) { viewModel.computeHijriDate(settings) }
            val todayPrayerLog = remember(prayerLogs, todayKey) { prayerLogs.firstOrNull { it.dateKey == todayKey } }

            val destinations = listOf(
                NavDest(0, s.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
                NavDest(1, s.navDeen, Icons.Filled.NightlightRound, Icons.Outlined.NightlightRound, "nav_deen"),
                NavDest(2, s.navMoney, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_money"),
                NavDest(3, s.navTasks, Icons.Filled.CheckBox, Icons.Outlined.CheckBox, "nav_tasks")
            )

            Box(modifier = Modifier.fillMaxSize()) {
                // Full-bleed iOS atmospheric liquid glass mesh backdrop
                LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 840.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = c.navGlassBg,
                                contentColor = c.textPrimary,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                destinations.forEach { dest ->
                                    val active = selectedTab == dest.index
                                    NavigationRailItem(
                                        selected = active,
                                        onClick = { selectedTab = dest.index },
                                        icon = {
                                            Icon(
                                                imageVector = if (active) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = c.accentBlue,
                                            selectedTextColor = c.accentBlue,
                                            indicatorColor = c.accentBlueMuted,
                                            unselectedIconColor = c.textSecondary,
                                            unselectedTextColor = c.textSecondary
                                        ),
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.statusBars,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            floatingActionButton = {
                                // On wide screens (navigation rail) the mic sits in a floating button.
                                if (useRail && !showSettings && !showVoiceAssistant) {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(c.fabBrush)
                                            .clickable { showVoiceAssistant = true }
                                            .testTag("floating_ai_mic_fab"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = s.talkToAi,
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                            },
                            bottomBar = {
                                if (!useRail) {
                                    // Floating iOS Liquid Transparent Glass Navigation Dock
                                    FloatingGlassNavBar(
                                        destinations = destinations,
                                        selectedTab = selectedTab,
                                        onSelectTab = { selectedTab = it },
                                        micLabel = s.talkToAi,
                                        onMicClick = { showVoiceAssistant = true }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                            ) {
                                Crossfade(targetState = selectedTab, label = "mainTab") { tab ->
                                    when (tab) {
                                        0 -> HomeScreen(
                                            settings = settings,
                                            nowMillis = nowMillis,
                                            todaySchedule = todaySchedule,
                                            nextPrayer = nextPrayer,
                                            hijriDate = hijriDate,
                                            todayPrayerLog = todayPrayerLog,
                                            prayerLogs = prayerLogs,
                                            transactions = transactions,
                                            tasks = tasks,
                                            alarms = alarms,
                                            todayDateKey = todayKey,
                                            currentMonthKey = monthKey,
                                            onToggleTask = viewModel::toggleTaskCompleted,
                                            onNavigateDeen = { selectedTab = 1 },
                                            onNavigateMoney = { selectedTab = 2 },
                                            onNavigateTasks = { selectedTab = 3 },
                                            onOpenSettings = { showSettings = true },
                                            onOpenVoiceAssistant = { showVoiceAssistant = true }
                                        )
                                        1 -> DeenScreen(
                                            settings = settings,
                                            todaySchedule = todaySchedule,
                                            nextPrayer = nextPrayer,
                                            hijriDate = hijriDate,
                                            todayPrayerLog = todayPrayerLog,
                                            tasbihLogs = tasbihLogs,
                                            onTogglePrayerDone = { viewModel.togglePrayerDone(it, todayKey) },
                                            onTogglePrayerAlarm = { prayer, enabled ->
                                                val field = when (prayer) {
                                                    PrayerName.FAJR -> "fajrAlarm"
                                                    PrayerName.DHUHR -> "dhuhrAlarm"
                                                    PrayerName.ASR -> "asrAlarm"
                                                    PrayerName.MAGHRIB -> "maghribAlarm"
                                                    PrayerName.ISHA -> "ishaAlarm"
                                                }
                                                viewModel.updateSettings(
                                                    mapOf(field to enabled),
                                                    "${prayer.displayEn} alarm ${if (enabled) "enabled" else "disabled"}"
                                                )
                                            },
                                            onUpdateFastingStatus = { viewModel.updateFastingStatus(it, todayKey) },
                                            onToggleRamadanMode = { enabled ->
                                                viewModel.updateSettings(
                                                    mapOf("ramadanMode" to enabled),
                                                    if (enabled) "Ramadan Mode enabled" else "Ramadan Mode disabled"
                                                )
                                            },
                                            onSaveTasbih = viewModel::saveTasbihSession,
                                            onDeleteTasbih = viewModel::deleteTasbihSession,
                                            isDetectingLocation = isDetectingLocation,
                                            onDetectGpsLocation = viewModel::detectAndSaveGpsLocation,
                                            onOpenSettings = { showSettings = true }
                                        )
                                        2 -> MoneyScreen(
                                            settings = settings,
                                            transactions = transactions,
                                            categoryBudgets = categoryBudgets,
                                            savingsGoals = savingsGoals,
                                            recurringTransactions = recurringTransactions,
                                            todayDateKey = todayKey,
                                            currentMonthKey = monthKey,
                                            onAddOrUpdateTransaction = viewModel::addOrUpdateTransaction,
                                            onDeleteTransaction = viewModel::deleteTransaction,
                                            onSaveCategoryBudget = viewModel::saveCategoryBudget,
                                            onAddSavingsGoal = viewModel::addSavingsGoal,
                                            onAddGoalFunds = viewModel::addFundsToGoal,
                                            onDeleteSavingsGoal = viewModel::deleteSavingsGoal,
                                            onAddRecurring = viewModel::addRecurringTransaction,
                                            onApplyRecurring = viewModel::applyRecurringTransaction,
                                            onDeleteRecurring = viewModel::deleteRecurringTransaction,
                                            onScanReceiptUri = { uri ->
                                                viewModel.scanReceiptFromUri(uri)
                                                showVoiceAssistant = true
                                            },
                                            onExportPdf = { viewModel.exportMonthlyPdfReport(monthKey) }
                                        )
                                        3 -> TasksScreen(
                                            tasks = tasks,
                                            alarms = alarms,
                                            todayDateKey = todayKey,
                                            onAddOrUpdateTask = viewModel::addOrUpdateTask,
                                            onToggleTaskCompleted = viewModel::toggleTaskCompleted,
                                            onDeleteTask = viewModel::deleteTask,
                                            onAddOrUpdateAlarm = viewModel::addOrUpdateAlarm,
                                            onToggleAlarmEnabled = viewModel::toggleAlarmEnabled,
                                            onDeleteAlarm = viewModel::deleteAlarm,
                                            onOpenVoiceAssistant = { showVoiceAssistant = true }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Settings Full-Screen Overlay
                AnimatedVisibility(
                    visible = showSettings,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    SettingsScreen(
                        settings = settings,
                        appStyle = appStyle,
                        onSelectStyle = { AppStylePrefs.setStyle(context, it) },
                        onUpdateSettings = viewModel::updateSettings,
                        onSignOut = {
                            showSettings = false
                            signOutUser(credentialManager, scope)
                        },
                        onBack = { showSettings = false }
                    )
                }

                // Interactive Lavender AI Voice & Chat Assistant Full-Screen Overlay
                AnimatedVisibility(
                    visible = showVoiceAssistant,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    VoiceAssistantScreen(
                        userName = settings.displayName,
                        voiceState = voiceState,
                        messages = aiMessages,
                        currencySymbol = CurrencyHelper.symbol(settings.currencyCode),
                        onStartListeningState = viewModel::setVoiceListening,
                        onTranscriptReady = viewModel::processVoiceTranscript,
                        onVoiceError = viewModel::setVoiceError,
                        onConfirmAction = { edited, messageId ->
                            viewModel.confirmVoiceAction(edited, messageId)
                        },
                        onScanReceiptUri = viewModel::scanReceiptFromUri,
                        onReset = viewModel::resetVoiceState,
                        onClearChat = viewModel::clearAiChat,
                        onClose = {
                            viewModel.resetVoiceState()
                            showVoiceAssistant = false
                        }
                    )
                }
            }
        }
    }
}

/**
 * Bottom bar for the active style: Home and Deen on the left, a round mic button in the middle
 * that opens Companion AI, and Money and Tasks on the right.
 */
@Composable
private fun FloatingGlassNavBar(
    destinations: List<NavDest>,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    micLabel: String,
    onMicClick: () -> Unit
) {
    val c = CompanionTheme.colors
    val dockShape = RoundedCornerShape(32.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(c.navGlassBg)
                .border(width = 1.dp, color = c.borderSubtle, shape = dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEachIndexed { pos, dest ->
                if (pos == destinations.size / 2) {
                    // Space for the centre mic button
                    Spacer(Modifier.width(68.dp))
                }
                val active = selectedTab == dest.index
                val tint = if (active) c.navActive else c.navIdle
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (active && c.navActivePill) c.primary else Color.Transparent)
                        .clickable { onSelectTab(dest.index) }
                        .testTag(dest.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (active) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.label,
                        tint = tint,
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }

        // Centre mic button, lifted above the bar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-20).dp)
                .size(66.dp)
                .clip(CircleShape)
                .background(c.bgPrimary)
                .padding(5.dp)
                .clip(CircleShape)
                .background(c.fabBrush)
                .clickable(onClick = onMicClick)
                .testTag("floating_ai_mic_fab"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Mic,
                contentDescription = micLabel,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}
