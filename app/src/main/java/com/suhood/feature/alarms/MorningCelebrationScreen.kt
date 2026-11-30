package com.suhood.feature.alarms

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suhood.core.audio.SampleToneGenerator
import kotlinx.coroutines.delay
import kotlin.math.sin
import kotlin.random.Random

private val Void = Color(0xFF090909)
private val Silver100 = Color(0xFFF5F5F7)
private val Silver300 = Color(0xFFA0A0A0)
private val Silver400 = Color(0xFF707070)
private val GlassBg = Color(0x0DFFFFFF)
private val GlassBorder = Color(0x1AFFFFFF)
private val Gold = Color(0xFFC5A44C)

private data class ConfettiParticle(
    val xFrac: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val rotationSpeed: Float,
    val sway: Float
)

/**
 * Full-screen morning celebration shown after a successful alarm dismissal.
 * Plays a soft original welcome tone once (not the alarm ringtone).
 */
@Composable
fun MorningCelebrationScreen(
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val fade = remember { Animatable(0f) }
    var welcomePlayed by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    val colors = remember {
        listOf(
            Color(0xFFC5A44C),
            Color(0xFFE8E8E8),
            Color(0xFF4A9EFF),
            Color(0xFF32D74B),
            Color(0xFFFF9F0A),
            Color(0xFFC8C8D0)
        )
    }
    val particles = remember {
        List(36) {
            ConfettiParticle(
                xFrac = Random.nextFloat(),
                speed = 0.08f + Random.nextFloat() * 0.18f,
                size = 4f + Random.nextFloat() * 7f,
                color = colors.random(),
                rotationSpeed = -90f + Random.nextFloat() * 180f,
                sway = 12f + Random.nextFloat() * 28f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "confetti")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fall"
    )

    LaunchedEffect(Unit) {
        fade.animateTo(1f, tween(900))
    }

    LaunchedEffect(Unit) {
        if (welcomePlayed) return@LaunchedEffect
        welcomePlayed = true
        delay(280)
        player = playWelcomeTone(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Void)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Soft ambient radial
        Canvas(Modifier.fillMaxSize().alpha(0.55f * fade.value)) {
            drawCircle(
                color = Color(0xFFC5A44C).copy(alpha = 0.12f),
                radius = size.minDimension * 0.45f,
                center = Offset(size.width / 2f, size.height * 0.22f)
            )
        }

        // Confetti
        Canvas(Modifier.fillMaxSize().alpha(fade.value)) {
            val w = size.width
            val h = size.height
            particles.forEachIndexed { i, p ->
                val phase = (t + i * 0.037f) % 1f
                val y = phase * (h + 40f) - 20f
                val x = p.xFrac * w + sin((phase * 6.28f) + i) * p.sway
                val rot = phase * p.rotationSpeed * 3f
                rotate(rot, pivot = Offset(x, y)) {
                    drawRect(
                        color = p.color.copy(alpha = 0.85f),
                        topLeft = Offset(x - p.size / 2f, y - p.size / 2f),
                        size = androidx.compose.ui.geometry.Size(p.size, p.size * 0.55f)
                    )
                }
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .alpha(fade.value)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.28f))

            Text(
                text = "صَبَاحُ الْخَيْرِ",
                color = Silver100,
                fontSize = 40.sp,
                fontWeight = FontWeight.Light,
                textAlign = TextAlign.Center,
                style = androidx.compose.ui.text.TextStyle(
                    textDirection = TextDirection.Rtl
                ),
                lineHeight = 52.sp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Subah Al-Khair",
                color = Gold.copy(alpha = 0.9f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Good Morning",
                color = Silver300,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            )

            Spacer(Modifier.height(36.dp))

            Box(
                Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GlassBg)
                    .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Your morning begins with presence.\nMay this day be gentle and full of barakah.",
                    color = Silver300,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }

            Spacer(Modifier.weight(0.4f))

            Box(
                Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .clickable(onClick = onDone),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Begin the day",
                    color = Silver100,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(36.dp))
        }
    }
}

/** Soft original sine-wave welcome chime (not the alarm ringtone). */
private fun playWelcomeTone(context: Context): MediaPlayer? {
    return runCatching {
        val file = SampleToneGenerator.fileForTrack(context, "morning_welcome_chime", durationSec = 3)
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(file.absolutePath)
            setOnCompletionListener {
                runCatching { it.release() }
            }
            prepare()
            start()
        }
    }.getOrNull()
}
