package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ai.AiConfig
import com.example.ai.AiConfigStore
import com.example.ai.AiProvider
import com.example.ai.CompanionVoiceAiService
import com.example.ui.components.CompanionCard
import com.example.ui.theme.AppStyle
import com.example.ui.theme.AppStylePrefs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CompanionTheme
import com.example.ui.theme.companionColorsFor
import kotlinx.coroutines.launch

/**
 * Three tappable previews, one for each app style. Each shows the style's hero colours,
 * its accent and a sample card so the user can see the look before choosing it.
 */
@Composable
fun AppStylePicker(
    selected: AppStyle,
    onSelect: (AppStyle) -> Unit
) {
    val c = CompanionTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppStyle.entries.forEach { style ->
            val preview = companionColorsFor(style, c.isDark)
            val isSelected = style == selected
            val shape = RoundedCornerShape(18.dp)
            Column(
                modifier = Modifier
                    .width(112.dp)
                    .clip(shape)
                    .background(preview.bgPrimary)
                    .border(if (isSelected) 2.dp else 1.dp, if (isSelected) c.primary else c.borderSubtle, shape)
                    .clickable { onSelect(style) }
                    .padding(8.dp)
                    .testTag("style_option_${style.key}")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(preview.heroColors)),
                    contentAlignment = Alignment.TopEnd
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .padding(5.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = preview.primary, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(preview.primary, preview.accentGold, preview.cardBg).forEach { dot ->
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(dot)
                                .border(1.dp, preview.borderSubtle, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = style.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = preview.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = style.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.textSecondary,
                    maxLines = 2
                )
            }
        }
    }
}

/**
 * "AI setup": lets the user plug in their own OpenAI-compatible provider (key, address, models),
 * test it, and save it on the device. Off = the app's built-in Groq connection.
 */
@Composable
fun AiSetupCard() {
    val c = CompanionTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = remember { AiConfigStore.load(context) }

    var useCustom by remember { mutableStateOf(saved.useCustom) }
    var provider by remember { mutableStateOf(saved.provider) }
    var baseUrl by remember { mutableStateOf(saved.baseUrl) }
    var apiKey by remember { mutableStateOf(saved.apiKey) }
    var textModel by remember { mutableStateOf(saved.textModel) }
    var fallbackModel by remember { mutableStateOf(saved.fallbackModel) }
    var visionModel by remember { mutableStateOf(saved.visionModel) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun draft() = AiConfig(
        useCustom = true,
        provider = provider,
        baseUrl = baseUrl.trim(),
        apiKey = apiKey.trim(),
        textModel = textModel.trim(),
        fallbackModel = fallbackModel.trim(),
        visionModel = visionModel.trim()
    )

    CompanionCard(modifier = Modifier.testTag("ai_setup_card")) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("AI setup", style = MaterialTheme.typography.titleMedium, color = c.accentGold)
                Text(
                    text = if (useCustom) "Using your own AI key" else "Using the built-in Groq connection",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
            }
            Switch(
                checked = useCustom,
                onCheckedChange = { on ->
                    useCustom = on
                    status = null
                    if (!on) {
                        AiConfigStore.reset(context)
                        apiKey = ""
                        provider = AiProvider.GROQ
                        baseUrl = AiProvider.GROQ.baseUrl
                        textModel = AiProvider.GROQ.textModel
                        fallbackModel = AiProvider.GROQ.fallbackModel
                        visionModel = AiProvider.GROQ.visionModel
                        status = true to "Back to the built-in connection."
                    }
                },
                modifier = Modifier.testTag("ai_custom_switch")
            )
        }

        if (useCustom) {
            Spacer(Modifier.height(10.dp))
            Text("Provider", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiProvider.entries.forEach { p ->
                    FilterChip(
                        selected = provider == p,
                        onClick = {
                            provider = p
                            status = null
                            if (p != AiProvider.CUSTOM) baseUrl = p.baseUrl
                            if (p.textModel.isNotBlank()) {
                                textModel = p.textModel
                                fallbackModel = p.fallbackModel
                                visionModel = p.visionModel
                            }
                        },
                        label = { Text(p.label) },
                        modifier = Modifier.testTag("ai_provider_${p.key}")
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it; status = null },
                label = { Text("API address (base URL)") },
                placeholder = { Text("https://api.example.com/v1") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth().testTag("ai_base_url")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it; status = null },
                label = { Text("API key") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showKey) "Hide key" else "Show key"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("ai_api_key")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = textModel,
                onValueChange = { textModel = it; status = null },
                label = { Text("Chat model") },
                placeholder = { Text("model name, e.g. openai/gpt-oss-120b") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("ai_text_model")
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fallbackModel,
                    onValueChange = { fallbackModel = it; status = null },
                    label = { Text("Backup model") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = visionModel,
                    onValueChange = { visionModel = it; status = null },
                    label = { Text("Receipt (vision) model") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "Your key stays on this phone, encrypted. Any OpenAI-compatible service works.",
                style = MaterialTheme.typography.labelSmall,
                color = c.textSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = !testing,
                    onClick = {
                        val cfg = draft()
                        when {
                            cfg.baseUrl.isBlank() || !cfg.baseUrl.startsWith("http") ->
                                status = false to "Enter an address that starts with https://"
                            cfg.apiKey.isBlank() -> status = false to "Enter your API key first."
                            cfg.textModel.isBlank() -> status = false to "Enter a chat model name first."
                            else -> {
                                testing = true
                                status = null
                                scope.launch {
                                    val res = CompanionVoiceAiService(context.applicationContext).testConnection(cfg)
                                    testing = false
                                    status = res.fold(
                                        onSuccess = { true to it },
                                        onFailure = { false to (it.message ?: "Could not connect.") }
                                    )
                                }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("ai_test_button")
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Test connection")
                }
                Button(
                    onClick = {
                        val cfg = draft()
                        if (cfg.baseUrl.isBlank() || cfg.textModel.isBlank()) {
                            status = false to "Add the address and a chat model before saving."
                        } else {
                            AiConfigStore.save(context, cfg)
                            status = true to "Saved. Companion AI now uses ${provider.label}."
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("ai_save_button")
                ) { Text("Save") }
            }
            status?.let { (ok, msg) ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (ok) c.success else c.danger
                )
            }
            if (saved.useCustom && saved.apiKey.isNotBlank()) {
                TextButton(onClick = {
                    AiConfigStore.reset(context)
                    useCustom = false
                    apiKey = ""
                    status = true to "Your key was removed from this phone."
                }) { Text("Remove my key") }
            }
        } else {
            status?.let { (ok, msg) ->
                Spacer(Modifier.height(6.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = if (ok) c.success else c.danger)
            }
        }
    }
}


/**
 * Quick style switcher (opened from the palette button on Home, and shown once on first launch).
 * The change applies right away; Light, Dark or System mode stays in Settings.
 */
@Composable
fun StylePickerDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val c = CompanionTheme.colors
    val current by remember(context) { AppStylePrefs.styleFlow(context) }.collectAsStateWithLifecycle()
    AlertDialog(
        onDismissRequest = {
            AppStylePrefs.setStyle(context, current)
            onDismiss()
        },
        containerColor = c.cardBg,
        title = { Text("Choose your style", color = c.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Tap a style to try it. You can change it any time in Settings > Appearance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.textSecondary
                )
                Spacer(Modifier.height(12.dp))
                AppStylePicker(selected = current, onSelect = { AppStylePrefs.setStyle(context, it) })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                AppStylePrefs.setStyle(context, current)
                onDismiss()
            }) { Text("Done", color = c.primary, fontWeight = FontWeight.Bold) }
        }
    )
}
