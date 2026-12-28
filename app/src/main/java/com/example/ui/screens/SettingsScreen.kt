package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import com.example.data.CurrencyHelper
import com.example.data.UserSettings
import com.example.islamic.LocationHelper
import com.example.islamic.PresetCities
import com.example.ui.components.CompanionCard
import com.example.ui.i18n.strings
import com.example.ui.theme.AppStyle
import com.example.ui.theme.CompanionTheme
import kotlinx.coroutines.launch
import java.util.Locale

@SuppressLint("MissingPermission")
@Composable
fun SettingsScreen(
    settings: UserSettings,
    appStyle: AppStyle = AppStyle.EMERALD,
    onSelectStyle: (AppStyle) -> Unit = {},
    onUpdateSettings: (Map<String, Any>, String?) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val s = strings()
    val c = CompanionTheme.colors
    val context = LocalContext.current

    val scope = rememberCoroutineScope()
    var displayName by remember(settings.displayName) { mutableStateOf(settings.displayName) }
    var budgetText by remember(settings.monthlyBudget) { mutableStateOf(settings.monthlyBudget.toLong().toString()) }
    var gpsStatus by remember { mutableStateOf<String?>(null) }

    fun fetchGpsLocation() {
        gpsStatus = "Detecting live GPS location..."
        scope.launch {
            val detected = LocationHelper.detectCurrentCity(context).getOrNull()
            if (detected != null) {
                gpsStatus = "Detected: ${detected.cityName} (${String.format(Locale.US, "%.2f, %.2f", detected.latitude, detected.longitude)})"
                onUpdateSettings(
                    mapOf(
                        "cityName" to detected.cityName,
                        "latitude" to detected.latitude,
                        "longitude" to detected.longitude
                    ),
                    "Location updated to ${detected.cityName}"
                )
            } else {
                gpsStatus = "Unable to get GPS fix. Enable location services or select a city below."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) fetchGpsLocation() else gpsStatus = "Location permission denied."
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    Box(modifier = Modifier.fillMaxSize()) {
        com.example.ui.components.LiquidGlassBackdrop(modifier = Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top App Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    com.example.ui.components.GlassIconCircleButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button")
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = s.settings,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary
                    )
                }
            }

        // 1. Profile
        item {
            CompanionCard {
                Text(s.profile, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                if (settings.email.isNotBlank()) {
                    Text(settings.email, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (displayName.isNotBlank()) {
                                onUpdateSettings(mapOf("displayName" to displayName.trim().take(100)), "Profile updated")
                            }
                        }
                    ) { Text("Save") }
                }
            }
        }

        // 2. Appearance & Language
        item {
            CompanionCard {
                Text(s.appearance, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("dark" to "Dark", "light" to "Light", "system" to "System").forEach { (key, label) ->
                        FilterChip(
                            selected = settings.themeMode == key,
                            onClick = { onUpdateSettings(mapOf("themeMode" to key), "Theme: $label") },
                            label = { Text(label) },
                            modifier = Modifier.testTag("theme_chip_$key")
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Style", style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                AppStylePicker(selected = appStyle, onSelect = onSelectStyle)
                Spacer(Modifier.height(14.dp))
                Text(s.languageLabel, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.language == "en",
                        onClick = { onUpdateSettings(mapOf("language" to "en"), "Language: English") },
                        label = { Text("English") },
                        modifier = Modifier.testTag("lang_chip_en")
                    )
                    FilterChip(
                        selected = settings.language == "bn",
                        onClick = { onUpdateSettings(mapOf("language" to "bn"), "ভাষা: বাংলা") },
                        label = { Text("বাংলা (Bangla)") },
                        modifier = Modifier.testTag("lang_chip_bn")
                    )
                }
            }
        }

        // 2b. AI setup (own API key, address and models)
        item {
            AiSetupCard()
        }

        // 3. Currency & Monthly Budget
        item {
            CompanionCard {
                Text(s.currencyLabel, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyHelper.supportedCurrencies.forEach { (code, sym) ->
                        FilterChip(
                            selected = settings.currencyCode == code,
                            onClick = { onUpdateSettings(mapOf("currencyCode" to code), "Currency: $code") },
                            label = { Text("$code ($sym)") }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = { Text("${s.monthlyBudget} (${CurrencyHelper.symbol(settings.currencyCode)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val b = budgetText.toDoubleOrNull()
                            if (b != null && b >= 0) {
                                onUpdateSettings(mapOf("monthlyBudget" to b), "Monthly budget updated")
                            }
                        }
                    ) { Text("Update") }
                }
            }
        }

        // 4. Location & Prayer Calculation
        item {
            CompanionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.locationLabel, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) fetchGpsLocation()
                            else locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    ) {
                        Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Detect GPS")
                    }
                }
                if (gpsStatus != null) {
                    Text(gpsStatus!!, style = MaterialTheme.typography.labelSmall, color = c.accentBlue)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PresetCities.list.forEach { city ->
                        FilterChip(
                            selected = settings.cityName.equals(city.name, ignoreCase = true),
                            onClick = {
                                onUpdateSettings(
                                    mapOf("cityName" to city.name, "latitude" to city.lat, "longitude" to city.lng),
                                    "City set to ${city.name}"
                                )
                            },
                            label = { Text(city.name) }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(s.prayerCalculation, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("KARACHI", "MWL", "ISNA", "EGYPT", "MAKKAH").forEach { method ->
                        FilterChip(
                            selected = settings.calculationMethod == method,
                            onClick = { onUpdateSettings(mapOf("calculationMethod" to method), "Method: $method") },
                            label = { Text(method) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("HANAFI" to "Hanafi Asr", "SHAFII" to "Shafi'i / Standard Asr").forEach { (key, label) ->
                        FilterChip(
                            selected = settings.asrJuristic == key,
                            onClick = { onUpdateSettings(mapOf("asrJuristic" to key), "Asr: $label") },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("Manual Minute Adjustments", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                Spacer(Modifier.height(6.dp))
                MinuteOffsetRow("Fajr", settings.fajrOffset) { onUpdateSettings(mapOf("fajrOffset" to it), null) }
                MinuteOffsetRow("Dhuhr", settings.dhuhrOffset) { onUpdateSettings(mapOf("dhuhrOffset" to it), null) }
                MinuteOffsetRow("Asr", settings.asrOffset) { onUpdateSettings(mapOf("asrOffset" to it), null) }
                MinuteOffsetRow("Maghrib", settings.maghribOffset) { onUpdateSettings(mapOf("maghribOffset" to it), null) }
                MinuteOffsetRow("Isha", settings.ishaOffset) { onUpdateSettings(mapOf("ishaOffset" to it), null) }
            }
        }

        // 5. Notifications & Prayer Alarms
        item {
            CompanionCard {
                Text(s.notificationsAndAlarms, style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                            Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Allow Alerts")
                        }
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                } catch (_: Exception) {
                                }
                            }
                        ) {
                            Text("Exact Alarms")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Notify Before Prayer (minutes)", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = settings.prayerNotifyMinutesBefore == mins,
                            onClick = { onUpdateSettings(mapOf("prayerNotifyMinutesBefore" to mins), "Alert $mins min before") },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Prayer Alarm Sound", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("adhan" to "Adhan", "default" to "Default", "gentle" to "Gentle").forEach { (key, label) ->
                        FilterChip(
                            selected = settings.prayerAlarmSound == key,
                            onClick = { onUpdateSettings(mapOf("prayerAlarmSound" to key), "Sound: $label") },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SwitchSettingRow("Sehri Ending Notification", settings.sehriAlarm) {
                    onUpdateSettings(mapOf("sehriAlarm" to it), null)
                }
                SwitchSettingRow("Iftar Notification", settings.iftarAlarm) {
                    onUpdateSettings(mapOf("iftarAlarm" to it), null)
                }
            }
        }

        // 6. Cloud Backup & Account Management
        item {
            CompanionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudDone, contentDescription = null, tint = c.success)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.cloudBackup, style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Text(
                            text = "Real-time Firebase Cloud Firestore sync with offline persistence is active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = c.danger, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(s.signOut, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    }
}

@Composable
private fun MinuteOffsetRow(label: String, value: Int, onChange: (Int) -> Unit) {
    val c = CompanionTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { onChange((value - 1).coerceAtLeast(-30)) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
            ) { Text("-") }
            Text(
                text = "${if (value > 0) "+" else ""}${value}m",
                style = MaterialTheme.typography.bodyMedium,
                color = c.accentGold,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            OutlinedButton(
                onClick = { onChange((value + 1).coerceAtMost(30)) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
            ) { Text("+") }
        }
    }
}

@Composable
private fun SwitchSettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = CompanionTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
