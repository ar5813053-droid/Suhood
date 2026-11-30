package com.suhood.feature.alarms

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale
import java.util.Random
import kotlin.math.max

private val Void = Color(0xFF000000)
private val Silver100 = Color(0xFFE8E8E8)
private val Silver200 = Color(0xFFC8C8C8)
private val Silver300 = Color(0xFFA0A0A0)
private val Silver400 = Color(0xFF707070)
private val GlassBg = Color(0x0AFFFFFF)
private val GlassBorder = Color(0x17FFFFFF)
private val GlassBorderLight = Color(0x24FFFFFF)
private val AccentBlue = Color(0xFF4A9EFF)
private val AccentGreen = Color(0xFF32D74B)
private val AccentRed = Color(0xFFFF453A)
private val AccentOrange = Color(0xFFFF9F0A)
private val Gold = Color(0xFFC5A44C)

@Composable
fun DismissChallengeHost(
    challenge: String,
    difficulty: Int,
    label: String,
    clock: String,
    onSnooze: () -> Unit,
    onSolved: () -> Unit
) {
    when (challenge.uppercase(Locale.US)) {
        "TAP" -> TapChallengeScreen(
            target = AlarmChallengeLogic.resolveTapTarget(difficulty),
            label = label,
            clock = clock,
            onSnooze = onSnooze,
            onSolved = onSolved
        )
        "SPEAK_TO_STOP" -> SpeakToStopScreen(
            label = label,
            clock = clock,
            onSnooze = onSnooze,
            onSolved = onSolved
        )
        "MATH" -> MathChallengeScreen(
            difficulty = difficulty.coerceIn(1, 5),
            label = label,
            clock = clock,
            onSnooze = onSnooze,
            onSolved = onSolved
        )
        "MEMORY" -> MathChallengeScreen(
            // MEMORY falls back to a slightly harder math set until a full quiz bank ships
            difficulty = max(2, difficulty.coerceIn(1, 5)),
            label = label,
            clock = clock,
            onSnooze = onSnooze,
            onSolved = onSolved
        )
        else -> SimpleStopScreen(onSolved = onSolved, onSnooze = onSnooze)
    }
}

@Composable
private fun SimpleStopScreen(onSolved: () -> Unit, onSnooze: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Alarm", color = Silver200, fontSize = 20.sp)
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(AccentOrange)
                .clickable(onClick = onSolved),
            contentAlignment = Alignment.Center
        ) {
            Text("Stop alarm", color = Color.Black, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onSnooze) {
            Text("Snooze 5 min", color = Silver400)
        }
    }
}

/* ─────────────────────── TAP CHALLENGE ─────────────────────── */

@Composable
fun TapChallengeScreen(
    target: Int,
    label: String,
    clock: String,
    onSnooze: () -> Unit,
    onSolved: () -> Unit
) {
    var taps by remember { mutableIntStateOf(0) }
    val remaining = (target - taps).coerceAtLeast(0)
    val progress = if (target > 0) taps.toFloat() / target else 0f
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    LaunchedEffect(taps) {
        if (taps >= target) onSolved()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Void)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(clock, color = Silver300, fontSize = 15.sp)
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassBg)
                    .border(0.5.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Silver200)
                )
                Spacer(Modifier.width(7.dp))
                Text("ALARM", color = Silver200, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
            }
            Text("", Modifier.width(40.dp))
        }

        Spacer(Modifier.weight(0.35f))

        Text("WAKE UP", color = Silver400, fontSize = 13.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
        Text(clock, color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
        if (label.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(label, color = Silver300, fontSize = 16.sp)
        }

        Spacer(Modifier.height(28.dp))

        Column(Modifier.fillMaxWidth().widthIn(max = 320.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Tap progress", color = Silver400, fontSize = 12.sp, letterSpacing = 0.4.sp)
                Text("$taps of $target", color = Silver200, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Silver300.copy(alpha = 0.6f), Silver100.copy(alpha = 0.9f))
                            )
                        )
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                val show = target.coerceAtMost(20)
                repeat(show) { i ->
                    val filled = i < taps
                    Box(
                        Modifier
                            .padding(horizontal = 3.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (filled) Silver100.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                0.5.dp,
                                if (filled) Silver200.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.12f),
                                CircleShape
                            )
                    )
                }
            }
        }

        Spacer(Modifier.weight(0.45f))

        Box(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(GlassBg)
                .border(0.5.dp, GlassBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$remaining", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text("TAPS REMAINING", color = Silver400, fontSize = 11.sp, letterSpacing = 0.8.sp)
            }
        }

        Spacer(Modifier.height(28.dp))

        val pulse = rememberInfiniteTransition(label = "tapPulse")
        val ringScale by pulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(2000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ring"
        )

        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(216.dp)
                    .scale(ringScale)
                    .border(0.5.dp, Color.White.copy(alpha = 0.03f), CircleShape)
            )
            Box(
                Modifier
                    .size(184.dp)
                    .scale(ringScale)
                    .border(0.5.dp, Color.White.copy(alpha = 0.06f), CircleShape)
            )
            Box(
                Modifier
                    .size(148.dp)
                    .scale(if (pressed) 0.94f else 1f)
                    .clip(CircleShape)
                    .background(if (pressed) Color.White.copy(alpha = 0.08f) else GlassBg)
                    .border(0.5.dp, GlassBorderLight, CircleShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) { taps++ },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("👆", fontSize = 32.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("TAP", color = Silver200, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onSnooze) {
            Text("Snooze 5 min", color = Silver400, fontSize = 13.sp)
        }
        Spacer(Modifier.height(32.dp))
    }
}

/* ─────────────────────── SPEAK TO STOP ─────────────────────── */

private enum class SpeakState { IDLE, LISTENING, ERROR, SUCCESS }

@Composable
fun SpeakToStopScreen(
    label: String,
    clock: String,
    onSnooze: () -> Unit,
    onSolved: () -> Unit
) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(SpeakState.IDLE) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var lastHeard by remember { mutableStateOf("") }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    fun buildIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.US.toString())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        putExtra(RecognizerIntent.EXTRA_PROMPT, AlarmChallengeLogic.AWAKE_PHRASE)
    }

    fun startListening() {
        val r = recognizer
        if (r == null) {
            errorMsg = "Speech recognition is not available on this device"
            state = SpeakState.ERROR
            return
        }
        errorMsg = null
        lastHeard = ""
        state = SpeakState.LISTENING
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                errorMsg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that — try again"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard — try again"
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network issue — try again"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission is required"
                    else -> "Couldn't hear you — try again"
                }
                state = SpeakState.ERROR
            }
            override fun onResults(results: Bundle?) {
                val texts = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                lastHeard = texts.firstOrNull().orEmpty()
                val match = texts.any { AlarmChallengeLogic.matchesAwakePhrase(it) }
                if (match) {
                    state = SpeakState.SUCCESS
                    onSolved()
                } else {
                    errorMsg = if (lastHeard.isBlank()) {
                        "Please say \"I am awake\""
                    } else {
                        "Heard \"$lastHeard\" — say \"I am awake\""
                    }
                    state = SpeakState.ERROR
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        runCatching { r.startListening(buildIntent()) }
            .onFailure {
                errorMsg = "Could not start microphone"
                state = SpeakState.ERROR
            }
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening() else {
            errorMsg = "Microphone permission is required"
            state = SpeakState.ERROR
        }
    }

    fun onMicTap() {
        val has = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!has) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        startListening()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recognizer?.cancel() }
            runCatching { recognizer?.destroy() }
        }
    }

    if (state == SpeakState.LISTENING) {
        ListeningStateUI(
            clock = clock,
            onCancel = {
                runCatching { recognizer?.cancel() }
                state = SpeakState.IDLE
            }
        )
        return
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Void)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(clock, color = Silver300, fontSize = 15.sp)
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassBg)
                    .border(0.5.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Silver200))
                Spacer(Modifier.width(7.dp))
                Text("ALARM", color = Silver200, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
            }
            Text("", Modifier.width(40.dp))
        }

        Spacer(Modifier.weight(0.35f))

        Text("VOICE CHALLENGE", color = Silver400, fontSize = 12.sp, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Are You\nAwake?",
            color = Color.White,
            fontSize = 38.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.Center,
            lineHeight = 44.sp,
            letterSpacing = (-0.5).sp
        )
        if (label.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(label, color = Silver300, fontSize = 14.sp)
        }

        Spacer(Modifier.height(28.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(GlassBg)
                .border(0.5.dp, GlassBorderLight, RoundedCornerShape(20.dp))
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("SAY THIS PHRASE", color = Silver400, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(10.dp))
            Text("\"${AlarmChallengeLogic.AWAKE_PHRASE}\"", color = Silver100, fontSize = 22.sp)
            Spacer(Modifier.height(6.dp))
            Text("Speak clearly into your device", color = Silver400, fontSize = 12.sp)
        }

        if (errorMsg != null) {
            Spacer(Modifier.height(16.dp))
            Text(errorMsg!!, color = AccentRed, fontSize = 13.sp, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.weight(0.4f))

        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(220.dp).border(0.5.dp, Color.White.copy(alpha = 0.05f), CircleShape))
            Box(Modifier.size(180.dp).border(0.5.dp, Color.White.copy(alpha = 0.05f), CircleShape))
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(GlassBg)
                    .border(0.5.dp, GlassBorderLight, CircleShape)
                    .clickable(onClick = { onMicTap() }),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.material3.Icon(
                        Icons.Filled.Mic,
                        contentDescription = "Speak",
                        tint = Silver200,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("SPEAK", color = Silver300, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Tap the mic to begin", color = Silver400, fontSize = 13.sp)

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onSnooze) {
            Text("Snooze 5 min", color = Silver400, fontSize = 13.sp)
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ListeningStateUI(clock: String, onCancel: () -> Unit) {
    val pulse = rememberInfiniteTransition(label = "listen")
    val scale by pulse.animateFloat(
        0.85f, 1f,
        infiniteRepeatable(tween(2400), RepeatMode.Restart),
        label = "orb"
    )

    Column(
        Modifier
            .fillMaxSize()
            .background(Void)
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(clock, color = Silver300, fontSize = 15.sp)
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Silver200))
                Spacer(Modifier.width(7.dp))
                Text("LISTENING", color = Silver200, fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
            }
            Text("", Modifier.width(40.dp))
        }

        Spacer(Modifier.weight(0.3f))
        Text("MICROPHONE ACTIVE", color = Silver400, fontSize = 13.sp, letterSpacing = 0.8.sp)
        Spacer(Modifier.height(14.dp))
        Text("Listening…", color = Color.White, fontSize = 40.sp, fontWeight = FontWeight.Light)
        Spacer(Modifier.height(8.dp))
        Text("Speak your phrase now", color = Silver400, fontSize = 15.sp)

        Spacer(Modifier.weight(0.25f))

        // Waveform bars
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(72.dp)
        ) {
            val heights = listOf(20, 36, 52, 44, 64, 56, 68, 48, 60, 40, 54, 32, 46, 28, 18)
            heights.forEachIndexed { i, h ->
                val anim = rememberInfiniteTransition(label = "w$i")
                val s by anim.animateFloat(
                    0.35f, 1f,
                    infiniteRepeatable(
                        tween(900 + (i % 5) * 40, delayMillis = i * 40),
                        RepeatMode.Reverse
                    ),
                    label = "ws$i"
                )
                Box(
                    Modifier
                        .width(4.dp)
                        .height((h * s).dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Silver100.copy(alpha = 0.75f))
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        Box(contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .size(260.dp)
                    .scale(scale)
                    .border(0.5.dp, Color.White.copy(alpha = 0.08f), CircleShape)
            )
            Box(
                Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Icon(
                    Icons.Filled.Mic,
                    contentDescription = null,
                    tint = Silver200,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = 300.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(GlassBg)
                .border(0.5.dp, GlassBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("SAY", color = Silver400, fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text("\"${AlarmChallengeLogic.AWAKE_PHRASE}\"", color = Silver100, fontSize = 18.sp)
        }

        Spacer(Modifier.height(20.dp))
        TextButton(onClick = onCancel) {
            Text("Cancel", color = Silver400, fontSize = 13.sp)
        }
        Spacer(Modifier.height(32.dp))
    }
}

/* ─────────────────────── MATH CHALLENGE ─────────────────────── */

@Composable
fun MathChallengeScreen(
    difficulty: Int,
    label: String,
    clock: String,
    onSnooze: () -> Unit,
    onSolved: () -> Unit
) {
    val rng = remember { Random() }
    fun gen(): Pair<String, Int> {
        return when (difficulty.coerceIn(1, 5)) {
            1 -> {
                val a = rng.nextInt(9) + 2
                val b = rng.nextInt(9) + 2
                "$a + $b" to (a + b)
            }
            2 -> {
                val a = rng.nextInt(12) + 3
                val b = rng.nextInt(9) + 2
                "$a × $b" to (a * b)
            }
            else -> {
                val a = rng.nextInt(40) + 12
                val b = rng.nextInt(8) + 3
                "$a × $b" to (a * b)
            }
        }
    }

    var problem by remember { mutableStateOf(gen()) }
    var options by remember {
        mutableStateOf(buildOptions(problem.second, rng))
    }
    var selected by remember { mutableStateOf<Int?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var correctCount by remember { mutableIntStateOf(0) }
    val needed = when (difficulty.coerceIn(1, 5)) {
        1 -> 1
        2 -> 2
        else -> 3
    }

    fun nextProblem() {
        problem = gen()
        options = buildOptions(problem.second, rng)
        selected = null
        feedback = null
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Void)
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(48.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("SUHOOD", color = Silver400, fontSize = 11.sp, letterSpacing = 2.sp)
            Text("Math Puzzle", color = Silver400, fontSize = 12.sp)
        }

        Spacer(Modifier.height(20.dp))
        Text(clock, color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = (-1).sp)
        Text(
            if (feedback == "wrong") "Try again" else "Solve to dismiss",
            color = if (feedback == "wrong") AccentRed.copy(alpha = 0.85f) else Silver400,
            fontSize = 13.sp
        )
        if (label.isNotBlank()) {
            Text(label, color = Silver300, fontSize = 14.sp)
        }

        Spacer(Modifier.height(16.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GlassBg)
                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Question ${correctCount + 1} of $needed", color = Silver400, fontSize = 12.sp)
                Text("${(correctCount * 100 / needed.coerceAtLeast(1))}%", color = Silver300, fontSize = 12.sp)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth((correctCount.toFloat() / needed).coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(AccentBlue)
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(GlassBg)
                .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                .padding(vertical = 28.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("SOLVE TO DISMISS", color = Silver400, fontSize = 11.sp, letterSpacing = 1.2.sp)
            Spacer(Modifier.height(16.dp))
            Text(problem.first, color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(8.dp))
            Text("= ?", color = Silver400, fontSize = 22.sp, fontWeight = FontWeight.Light)
        }

        Spacer(Modifier.height(14.dp))
        val rows = options.chunked(2)
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { value ->
                    val isSel = selected == value
                    val isCorrect = feedback != null && value == problem.second
                    val isWrong = feedback == "wrong" && isSel
                    val borderC = when {
                        isCorrect -> AccentGreen.copy(alpha = 0.7f)
                        isWrong -> AccentRed.copy(alpha = 0.7f)
                        isSel -> AccentBlue.copy(alpha = 0.6f)
                        else -> GlassBorder
                    }
                    val bg = when {
                        isCorrect -> AccentGreen.copy(alpha = 0.12f)
                        isWrong -> AccentRed.copy(alpha = 0.1f)
                        isSel -> AccentBlue.copy(alpha = 0.12f)
                        else -> GlassBg
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .border(1.dp, borderC, RoundedCornerShape(16.dp))
                            .clickable(enabled = feedback == null) {
                                selected = value
                                if (value == problem.second) {
                                    feedback = "right"
                                    correctCount++
                                    if (correctCount >= needed) {
                                        onSolved()
                                    } else {
                                        // brief pause then next
                                    }
                                } else {
                                    feedback = "wrong"
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "$value",
                            color = when {
                                isCorrect -> AccentGreen
                                isWrong -> AccentRed
                                else -> Color.White
                            },
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Light
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        if (feedback == "right" && correctCount < needed) {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AccentBlue.copy(alpha = 0.85f))
                    .clickable { nextProblem() },
                contentAlignment = Alignment.Center
            ) {
                Text("Next question →", color = Color.White, fontWeight = FontWeight.Medium)
            }
        } else if (feedback == "wrong") {
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AccentRed.copy(alpha = 0.75f))
                    .clickable { nextProblem() },
                contentAlignment = Alignment.Center
            ) {
                Text("Try new question", color = Color.White, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(Modifier.weight(1f))
        TextButton(onClick = onSnooze) {
            Text("Snooze 5 min", color = Silver400)
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun buildOptions(correct: Int, rng: Random): List<Int> {
    val set = linkedSetOf(correct)
    var guard = 0
    while (set.size < 4 && guard++ < 40) {
        val delta = rng.nextInt(9) + 1
        val candidate = if (rng.nextBoolean()) correct + delta else (correct - delta).coerceAtLeast(1)
        set.add(candidate)
    }
    while (set.size < 4) set.add(correct + set.size + 3)
    return set.shuffled(rng)
}
