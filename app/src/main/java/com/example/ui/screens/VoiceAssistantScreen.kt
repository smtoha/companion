package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.util.Locale
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ai.AiParsedIntent
import com.example.ui.components.AiOrbExpression
import com.example.ui.components.HorizontalVoiceWaveform
import com.example.ui.components.InteractiveAiOrb
import com.example.ui.components.LavenderAiGlassBackdrop
import com.example.ui.components.MiniAiOrbBadge
import com.example.ui.i18n.strings
import com.example.ui.theme.AiOrbBlue
import com.example.ui.theme.AiOrbViolet
import com.example.ui.theme.CompanionTheme
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.VoiceUiState

// Colours follow the active app style (Emerald Noor, Midnight Aurora or Mati Clay).
private val AiInkDark: Color @Composable get() = CompanionTheme.colors.textPrimary
private val AiInkMuted: Color @Composable get() = CompanionTheme.colors.textSecondary
private val AiLavenderBubble: Color @Composable get() = CompanionTheme.colors.primarySoft
private val AiWhiteGlass: Color @Composable get() = CompanionTheme.colors.cardBg
private val AiBorderWhite: Color @Composable get() = CompanionTheme.colors.borderSubtle
private val AiBrandBrush: Brush @Composable get() = CompanionTheme.colors.fabBrush
private val AiBrand: Color @Composable get() = CompanionTheme.colors.primary

@Composable
fun VoiceAssistantScreen(
    userName: String,
    voiceState: VoiceUiState,
    messages: List<AiChatMessage>,
    currencySymbol: String,
    onStartListeningState: (String) -> Unit,
    onTranscriptReady: (String) -> Unit,
    onVoiceError: (String) -> Unit,
    onConfirmAction: (AiParsedIntent, String) -> Unit,
    onScanReceiptUri: (Uri) -> Unit,
    onReset: () -> Unit,
    onClearChat: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val s = strings()
    var speechLocale by remember { mutableStateOf("en-US") }
    var manualInput by remember { mutableStateOf("") }
    var voiceReplyEnabled by remember { mutableStateOf(true) }
    var lastSpokenMessageId by remember { mutableStateOf<String?>(null) }
    val firstName = remember(userName) {
        userName.trim().substringBefore(" ").ifBlank { "Friend" }
    }

    // Zero-permission Android Photo Picker for AI Receipt Scanning
    val receiptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onScanReceiptUri(uri)
    }
    fun launchReceiptScanner() {
        receiptPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Spoken TTS Replies so Companion AI talks back hands-free
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        TextToSpeech(context) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
    }
    DisposableEffect(tts) {
        onDispose {
            try {
                tts.stop()
                tts.shutdown()
            } catch (_: Exception) {
            }
        }
    }
    LaunchedEffect(messages.lastOrNull()?.id, voiceReplyEnabled, ttsReady) {
        val latest = messages.lastOrNull()
        if (voiceReplyEnabled && ttsReady && latest != null && !latest.fromUser && !latest.isError && latest.id != lastSpokenMessageId) {
            lastSpokenMessageId = latest.id
            val isBn = speechLocale == "bn-BD" || latest.text.any { it in '\u0980'..'\u09FF' }
            tts.language = if (isBn) Locale("bn", "BD") else Locale.US
            val cleanText = latest.text.replace("*", "").replace("#", "").take(420)
            tts.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, latest.id)
        } else if (!voiceReplyEnabled) {
            tts.stop()
        }
    }

    val speechRecognizer = remember(context) {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                onStartListeningState("")
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the orb or type your question below."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech network unavailable. You can type your message below."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is needed for voice input."
                    else -> "Voice capture unavailable on this device. Type your message below."
                }
                onVoiceError(msg)
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull().orEmpty()
                if (best.isNotBlank()) {
                    onTranscriptReady(best)
                } else {
                    onVoiceError("No speech detected. Try speaking again or type below.")
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) {
                    onStartListeningState(partial)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            try {
                speechRecognizer?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    fun startVoiceCapture() {
        if (speechRecognizer == null) {
            onVoiceError("On-device speech recognition is not installed. Type your English, Bangla, or Banglish message below!")
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        onStartListeningState("")
        speechRecognizer.startListening(intent)
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            onVoiceError("Microphone permission denied. You can still chat by typing below.")
        }
    }

    fun onMicButtonTapped() {
        tts.stop()
        if (voiceState is VoiceUiState.Listening) {
            speechRecognizer?.stopListening()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            startVoiceCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun submitInput() {
        val text = manualInput.trim()
        if (text.isNotBlank()) {
            manualInput = ""
            onTranscriptReady(text)
        }
    }

    val infinite = rememberInfiniteTransition(label = "lavenderAiAnim")
    val floatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "floatPhase"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Reverse),
        label = "pulseVal"
    )

    // Determine active UI mode matching the 3-screen Lavender AI Reference!
    val modeKey = when {
        voiceState is VoiceUiState.Listening -> 1 // Full-focus Listening Mode (Left phone)
        messages.isNotEmpty() || voiceState is VoiceUiState.Analyzing -> 2 // Interactive Multi-Turn Chat Mode (Right phone)
        else -> 0 // Greeting / Welcome Orb Mode (Center phone)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LavenderAiGlassBackdrop(modifier = Modifier.fillMaxSize())

        AnimatedContent(
            targetState = modeKey,
            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
            label = "aiModeTransition"
        ) { mode ->
            when (mode) {
                // =========================================================================
                // MODE 1: ACTIVE VOICE LISTENING (Left Phone of Reference Image 1)
                // =========================================================================
                1 -> {
                    val partial = (voiceState as? VoiceUiState.Listening)?.partialText.orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Subtle top language pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(Modifier.size(48.dp))
                            LanguagePillToggle(
                                speechLocale = speechLocale,
                                onSelect = { speechLocale = it }
                            )
                            Spacer(Modifier.size(48.dp))
                        }

                        // Centerpiece Floating Orb with Tall Glowing Pill Eyes
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            InteractiveAiOrb(
                                expression = AiOrbExpression.LISTENING,
                                floatPhase = floatPhase,
                                pulseScale = pulse,
                                modifier = Modifier
                                    .size(240.dp)
                                    .clickable { onMicButtonTapped() }
                            )
                            Spacer(Modifier.height(14.dp))
                            HorizontalVoiceWaveform(
                                isListening = true,
                                phase = floatPhase,
                                modifier = Modifier.width(120.dp).height(34.dp)
                            )
                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = partial.ifBlank {
                                    if (s.isBangla) "আমি শুনছি... বলুন আপনার কী সাহায্য লাগবে?"
                                    else "Listening... ask me anything or speak a command"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                color = AiInkDark,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }

                        // Bottom 3-Button Glass Dock: [Chat]  [••• Purple Listening Pill]  [✕ Cancel]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AiFrostedCircleButton(
                                icon = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Switch to chat",
                                onClick = {
                                    speechRecognizer?.cancel()
                                    onReset()
                                }
                            )

                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        AiBrandBrush
                                    )
                                    .border(2.5.dp, Color(0xCCFFFFFF), CircleShape)
                                    .clickable { onMicButtonTapped() }
                                    .testTag("voice_mic_action_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreHoriz,
                                    contentDescription = "Finish speaking",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            AiFrostedCircleButton(
                                icon = Icons.Filled.Close,
                                contentDescription = "Cancel listening",
                                onClick = {
                                    speechRecognizer?.cancel()
                                    onReset()
                                }
                            )
                        }
                    }
                }

                // =========================================================================
                // MODE 2: INTERACTIVE MULTI-TURN CHAT (Right Phone of Reference Image 1)
                // =========================================================================
                2 -> {
                    val listState = rememberLazyListState()
                    LaunchedEffect(messages.size, voiceState) {
                        if (messages.isNotEmpty()) {
                            listState.animateScrollToItem(messages.lastIndex)
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                    ) {
                        // Top Header with MiniAiOrbBadge + New Chat + Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MiniAiOrbBadge(modifier = Modifier.size(38.dp))
                                Column {
                                    Text(
                                        text = "Companion AI",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AiInkDark
                                    )
                                    Text(
                                        text = if (voiceState is VoiceUiState.Analyzing) s.analyzing else "Interactive Assistant",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AiInkMuted
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AiFrostedCircleButton(
                                    icon = if (voiceReplyEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = if (voiceReplyEnabled) "Mute voice replies" else "Enable voice replies",
                                    onClick = {
                                        voiceReplyEnabled = !voiceReplyEnabled
                                        if (!voiceReplyEnabled) tts.stop()
                                    },
                                    modifier = Modifier.testTag("toggle_ai_voice_reply_button")
                                )
                                AiFrostedCircleButton(
                                    icon = Icons.Filled.Refresh,
                                    contentDescription = "New chat",
                                    onClick = {
                                        tts.stop()
                                        onClearChat()
                                    }
                                )
                                AiFrostedCircleButton(
                                    icon = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    onClick = {
                                        tts.stop()
                                        onClose()
                                    },
                                    modifier = Modifier.testTag("close_voice_button")
                                )
                            }
                        }

                        // Scrollable Interactive Chat Thread
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                if (msg.fromUser) {
                                    // Right-aligned Soft Frosted Lavender User Bubble (exact Right Phone!)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .widthIn(max = 286.dp)
                                                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp))
                                                .background(AiLavenderBubble)
                                                .border(1.dp, AiBorderWhite.copy(alpha = 0.85f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 6.dp))
                                                .padding(horizontal = 15.dp, vertical = 11.dp)
                                        ) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = AiInkDark
                                            )
                                        }
                                    }
                                } else {
                                    // Left-aligned Crisp Frosted White AI Answer Card (exact Right Phone!)
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.94f)
                                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
                                                .background(
                                                    if (msg.isError) Color(0xEBFFF0F2) else AiWhiteGlass
                                                )
                                                .border(
                                                    1.dp,
                                                    if (msg.isError) Color(0x88E04556) else AiBorderWhite,
                                                    RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
                                                )
                                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                        ) {
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                lineHeight = 22.sp,
                                                color = if (msg.isError) Color(0xFFB42336) else AiInkDark
                                            )
                                        }

                                        // Inline Editable Action Confirmation Card inside the conversation
                                        if (msg.parsedAction != null) {
                                            if (msg.actionConfirmed) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = Color(0xFFE1FAEE),
                                                    border = BorderStroke(1.dp, Color(0xFF17A868).copy(alpha = 0.45f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = Color(0xFF138A54),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(
                                                            text = "Saved: ${msg.parsedAction.title}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = Color(0xFF138A54)
                                                        )
                                                    }
                                                }
                                            } else {
                                                EditableVoiceConfirmationCard(
                                                    parsed = msg.parsedAction,
                                                    currencySymbol = currencySymbol,
                                                    onConfirm = { edited -> onConfirmAction(edited, msg.id) },
                                                    onCancel = onReset
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Live Thinking Bubble with Animated Mini Orb
                            if (voiceState is VoiceUiState.Analyzing) {
                                item(key = "ai_thinking") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(AiWhiteGlass)
                                            .border(1.dp, AiBorderWhite, RoundedCornerShape(20.dp))
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        InteractiveAiOrb(
                                            expression = AiOrbExpression.THINKING,
                                            floatPhase = floatPhase,
                                            pulseScale = pulse,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = s.analyzing,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = AiInkMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Frosted Input Bar
                        BottomLavenderInputBar(
                            value = manualInput,
                            onValueChange = { manualInput = it },
                            placeholder = if (s.isBangla) "যেকোনো কিছু জিজ্ঞাসা করুন..." else "Ask me anything...",
                            onPlusClick = { launchReceiptScanner() },
                            onSubmit = { submitInput() },
                            onMicClick = { onMicButtonTapped() }
                        )
                    }
                }

                // =========================================================================
                // MODE 0: GREETING / WELCOME ORB (Center Phone of Reference Image 1)
                // =========================================================================
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top bar: Language switcher + Close
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LanguagePillToggle(
                                speechLocale = speechLocale,
                                onSelect = { speechLocale = it }
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AiFrostedCircleButton(
                                    icon = if (voiceReplyEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = if (voiceReplyEnabled) "Mute voice replies" else "Enable voice replies",
                                    onClick = {
                                        voiceReplyEnabled = !voiceReplyEnabled
                                        if (!voiceReplyEnabled) tts.stop()
                                    }
                                )
                                AiFrostedCircleButton(
                                    icon = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    onClick = {
                                        tts.stop()
                                        onClose()
                                    },
                                    modifier = Modifier.testTag("close_voice_button")
                                )
                            }
                        }

                        // Centered Greeting + Tappable Floating Smiling Orb
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (s.isBangla) "আসসালামু আলাইকুম, $firstName!\nআজ কীভাবে সাহায্য করতে পারি?"
                                else "Hello, $firstName!\nHow can I help you today?",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 32.sp,
                                color = AiInkDark,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(14.dp))

                            // Floating 3D Translucent Smiling Purple-Blue Jelly Orb (Tap to talk!)
                            InteractiveAiOrb(
                                expression = AiOrbExpression.SMILING,
                                floatPhase = floatPhase,
                                pulseScale = pulse,
                                modifier = Modifier
                                    .size(216.dp)
                                    .clickable { onMicButtonTapped() }
                                    .testTag("ai_smiling_orb")
                            )

                            if (voiceState is VoiceUiState.Error) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xEBFFF0F2),
                                    border = BorderStroke(1.dp, Color(0x66E04556))
                                ) {
                                    Text(
                                        text = voiceState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFB42336),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = if (s.isBangla) "কথা বলতে অর্বে ট্যাপ করুন অথবা নিচে লিখুন"
                                    else "Tap the orb to speak, or choose a prompt",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AiInkMuted
                                )
                            }
                        }

                        // 2x2 Frosted White Quick-Action Suggestion Grid (exact Center Phone!)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickPromptGlassChip(
                                    icon = Icons.Filled.CalendarMonth,
                                    label = if (s.isBangla) "রিমাইন্ডার দিন" else "Add a reminder",
                                    tint = Color(0xFF6B5CE7),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onTranscriptReady("Remind me tomorrow at 7 AM to attend class") }
                                )
                                QuickPromptGlassChip(
                                    icon = Icons.Filled.Lightbulb,
                                    label = if (s.isBangla) "আইডিয়া দিন" else "Give me ideas",
                                    tint = Color(0xFFE69118),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onTranscriptReady("Give me 4 practical habits for a balanced daily routine") }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickPromptGlassChip(
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    label = if (s.isBangla) "খরচ লিখুন" else "Log expense",
                                    tint = Color(0xFF17A868),
                                    modifier = Modifier.weight(1f),
                                    onClick = { onTranscriptReady("Add 500 taka as food expense") }
                                )
                                QuickPromptGlassChip(
                                    icon = Icons.Filled.DocumentScanner,
                                    label = if (s.isBangla) "রসিদ স্ক্যান" else "Scan receipt",
                                    tint = Color(0xFF3B74FF),
                                    modifier = Modifier.weight(1f),
                                    onClick = { launchReceiptScanner() }
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Bottom Frosted Input Bar ("Scan Receipt + Ask me anything... [Mic]")
                        BottomLavenderInputBar(
                            value = manualInput,
                            onValueChange = { manualInput = it },
                            placeholder = if (s.isBangla) "যেকোনো কিছু জিজ্ঞাসা করুন..." else "Ask me anything...",
                            onPlusClick = { launchReceiptScanner() },
                            onSubmit = { submitInput() },
                            onMicClick = { onMicButtonTapped() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiFrostedCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(AiWhiteGlass)
                .border(1.dp, AiBorderWhite, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = AiInkDark,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LanguagePillToggle(
    speechLocale: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AiWhiteGlass)
            .border(1.dp, AiBorderWhite, RoundedCornerShape(50))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf("en-US" to "EN / Banglish", "bn-BD" to "বাংলা").forEach { (code, label) ->
            val active = speechLocale == code
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (active) AiBrandBrush
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { onSelect(code) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) Color.White else AiInkMuted
                )
            }
        }
    }
}

@Composable
private fun QuickPromptGlassChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(AiWhiteGlass)
            .border(1.dp, AiBorderWhite, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = AiInkDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BottomLavenderInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onPlusClick: () -> Unit,
    onSubmit: () -> Unit,
    onMicClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Frosted white pill containing "+" and "Ask me anything..." input
        Row(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(50))
                .background(AiWhiteGlass)
                .border(1.2.dp, AiBorderWhite, RoundedCornerShape(50))
                .padding(start = 4.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlusClick),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AiLavenderBubble),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DocumentScanner,
                        contentDescription = "Scan receipt photo",
                        tint = AiBrand,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AiInkMuted.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = AiInkDark,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(AiBrand),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("voice_text_command_input")
                )
            }
        }

        // Right Glowing Purple-Blue Circular Action Button (Send when typed, Mic when empty!)
        val hasText = value.isNotBlank()
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    AiBrandBrush
                )
                .border(1.5.dp, Color(0xCCFFFFFF), CircleShape)
                .clickable { if (hasText) onSubmit() else onMicClick() }
                .testTag(if (hasText) "voice_send_command_button" else "voice_mic_action_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (hasText) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                contentDescription = if (hasText) "Send message" else "Speak",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun EditableVoiceConfirmationCard(
    parsed: AiParsedIntent,
    currencySymbol: String,
    onConfirm: (AiParsedIntent) -> Unit,
    onCancel: () -> Unit
) {
    val s = strings()
    var title by remember(parsed) { mutableStateOf(parsed.title) }
    var date by remember(parsed) { mutableStateOf(parsed.date) }
    var time by remember(parsed) { mutableStateOf(parsed.time) }
    var repeat by remember(parsed) { mutableStateOf(parsed.repeat) }
    var category by remember(parsed) { mutableStateOf(parsed.category) }
    var amountText by remember(parsed) { mutableStateOf(if (parsed.amount > 0) parsed.amount.toString() else "") }
    val isFinance = parsed.intent == "create_expense" || parsed.intent == "create_income"

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = AiInkDark,
        unfocusedTextColor = AiInkDark,
        focusedBorderColor = AiOrbBlue,
        unfocusedBorderColor = Color(0xFFC8D2F2),
        focusedLabelColor = AiOrbBlue,
        unfocusedLabelColor = AiInkMuted,
        focusedContainerColor = Color(0xCCFFFFFF),
        unfocusedContainerColor = Color(0x99FFFFFF)
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = AiWhiteGlass,
        border = BorderStroke(1.2.dp, Color(0x8899A7FF)),
        modifier = Modifier.fillMaxWidth().testTag("voice_confirmation_card")
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.editAndConfirm,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AiInkDark
                )
                Surface(shape = RoundedCornerShape(50), color = Color(0xFFE7E2FF)) {
                    Text(
                        text = parsed.intent.replace("_", " ").uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5A4AE3),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (parsed.needsClarification || parsed.validationWarning != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF4E0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Color(0xFFE28A1B), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = parsed.validationWarning ?: parsed.clarificationQuestion,
                            style = MaterialTheme.typography.bodySmall,
                            color = AiInkDark
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isFinance) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("Date") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("Time (HH:mm)") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = repeat,
                    onValueChange = { repeat = it },
                    label = { Text("Repeat (none, daily, weekly, friday)") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(s.cancel, color = AiInkMuted)
                }
                Button(
                    onClick = {
                        onConfirm(
                            parsed.copy(
                                title = title.trim(),
                                date = date.trim(),
                                time = time.trim(),
                                repeat = repeat.trim().lowercase(),
                                category = category.trim(),
                                amount = amountText.toDoubleOrNull() ?: parsed.amount
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("voice_confirm_action_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF3B74FF),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(s.confirm, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
