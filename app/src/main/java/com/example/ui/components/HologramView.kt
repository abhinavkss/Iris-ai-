package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AssistantPhase
import com.example.ui.theme.IrisAmber
import com.example.ui.theme.IrisCrimson
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisCyanBright
import com.example.ui.theme.IrisElectricBlue
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisVoid
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HologramAvatarView(
    phase: AssistantPhase,
    rmsLevel: Float,
    showScanlines: Boolean,
    avatarSize: Dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "hologram_loop")

    val slowRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow_rotation"
    )

    val fastRotation by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_rotation"
    )

    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle"
    )

    val breathScale by infinite.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.022f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )

    val scanProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline_progress"
    )

    val voicePulse by infinite.animateFloat(
        initialValue = 0.15f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_pulse"
    )

    val reactiveBoost by animateFloatAsState(
        targetValue = when (phase) {
            AssistantPhase.LISTENING -> 0.25f + rmsLevel * 0.75f
            AssistantPhase.SPEAKING -> 0.35f + voicePulse * 0.55f
            AssistantPhase.THINKING -> 0.45f
            AssistantPhase.WAKE_ARMED -> 0.22f
            AssistantPhase.ERROR -> 0.4f
            AssistantPhase.STANDBY -> 0.08f
        },
        animationSpec = spring(stiffness = 260f),
        label = "reactive_boost"
    )

    val primaryGlow = when (phase) {
        AssistantPhase.LISTENING -> IrisIceTeal
        AssistantPhase.SPEAKING -> IrisCyanBright
        AssistantPhase.THINKING -> IrisElectricBlue
        AssistantPhase.ERROR -> IrisCrimson
        AssistantPhase.WAKE_ARMED -> IrisCyan
        AssistantPhase.STANDBY -> IrisCyan
    }

    val secondaryGlow = when (phase) {
        AssistantPhase.LISTENING -> IrisCyan
        AssistantPhase.ERROR -> IrisAmber
        else -> IrisElectricBlue
    }

    val outerSpin = if (phase == AssistantPhase.THINKING) fastRotation else slowRotation
    val innerSpin = if (phase == AssistantPhase.THINKING) -orbitAngle * 1.4f else fastRotation

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(avatarSize)
    ) {
        // Layer 1: Ambient radial halo glow behind avatar
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.32f + reactiveBoost * 0.22f),
                        secondaryGlow.copy(alpha = 0.14f + reactiveBoost * 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * (0.98f + reactiveBoost * 0.06f)
                ),
                radius = radius
            )
        }

        // Layer 2: Rotating HUD concentric holographic rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val outerR = minDim * 0.485f
            val midR = minDim * 0.425f
            val innerR = minDim * 0.37f

            // Outer tick ring (36 precision HUD ticks)
            rotate(degrees = outerSpin * 0.5f, pivot = center) {
                for (i in 0 until 36) {
                    val angleRad = (i * 10.0) * PI / 180.0
                    val isMajor = i % 3 == 0
                    val rStart = if (isMajor) outerR - 14f else outerR - 8f
                    val start = Offset(
                        x = center.x + (rStart * cos(angleRad)).toFloat(),
                        y = center.y + (rStart * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (outerR * cos(angleRad)).toFloat(),
                        y = center.y + (outerR * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = primaryGlow.copy(alpha = if (isMajor) 0.72f else 0.30f),
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 2.5f else 1.2f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Segmented orbital arcs (mid ring)
            rotate(degrees = innerSpin, pivot = center) {
                val arcSize = Size(midR * 2f, midR * 2f)
                val arcTopLeft = Offset(center.x - midR, center.y - midR)
                val arcs = listOf(0f to 58f, 95f to 42f, 180f to 74f, 290f to 38f)
                arcs.forEachIndexed { idx, (start, sweep) ->
                    drawArc(
                        color = if (idx % 2 == 0) primaryGlow.copy(alpha = 0.85f) else secondaryGlow.copy(alpha = 0.72f),
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = if (idx % 2 == 0) 4.2f else 2.2f, cap = StrokeCap.Round)
                    )
                }
            }

            // Reactive energy corona ring
            val pulseR = innerR * (0.97f + reactiveBoost * 0.06f)
            drawCircle(
                color = primaryGlow.copy(alpha = 0.25f + reactiveBoost * 0.45f),
                radius = pulseR,
                style = Stroke(width = 2.4f + reactiveBoost * 2.4f)
            )

            // Sweeping orbital nodes
            val nodeAngles = listOf(orbitAngle, orbitAngle + 180f)
            nodeAngles.forEach { deg ->
                val rad = deg * PI / 180.0
                val pos = Offset(
                    x = center.x + (midR * cos(rad)).toFloat(),
                    y = center.y + (midR * sin(rad)).toFloat()
                )
                drawCircle(color = primaryGlow, radius = 6.5f, center = pos)
                drawCircle(color = primaryGlow.copy(alpha = 0.35f), radius = 14f, center = pos)
            }
        }

        // Layer 3: Translucent 3D holographic female AI avatar with seamless radial feathering
        val innerAvatarSize = avatarSize * 0.68f
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(innerAvatarSize)
                .graphicsLayer {
                    scaleX = breathScale + reactiveBoost * 0.028f
                    scaleY = breathScale + reactiveBoost * 0.028f
                }
                .clip(CircleShape)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_iris_avatar_1797878556630),
                contentDescription = stringResource(id = R.string.cd_iris_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Radial dark fade so avatar blends cleanly inside the HUD sphere
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to Color.Transparent,
                        0.66f to Color.Transparent,
                        0.92f to IrisVoid.copy(alpha = 0.65f),
                        1.0f to IrisVoid
                    )
                )

                // Reactive holographic tint pulse
                drawCircle(
                    color = primaryGlow.copy(alpha = 0.05f + reactiveBoost * 0.14f),
                    blendMode = BlendMode.Plus
                )

                // Optional subtle sci-fi scanline beam
                if (showScanlines) {
                    val beamY = size.height * scanProgress
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                primaryGlow.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            startY = beamY - 26f,
                            endY = beamY + 26f
                        ),
                        topLeft = Offset(0f, beamY - 26f),
                        size = Size(size.width, 52f)
                    )
                    // Micro scanlines
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            color = IrisCyan.copy(alpha = 0.035f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += 7f
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceWaveformVisualizer(
    phase: AssistantPhase,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "wave_anim")
    val waveClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_clock"
    )

    val barColor = when (phase) {
        AssistantPhase.LISTENING -> IrisIceTeal
        AssistantPhase.SPEAKING -> IrisCyanBright
        AssistantPhase.THINKING -> IrisElectricBlue
        AssistantPhase.ERROR -> IrisCrimson
        else -> IrisCyan
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
    ) {
        val barCount = 34
        val gap = size.width / (barCount + 1)
        val centerY = size.height / 2f
        val maxHalfHeight = size.height * 0.44f

        for (i in 0 until barCount) {
            val normalizedPos = (i.toFloat() / (barCount - 1)) * 2f - 1f
            val envelope = (1f - abs(normalizedPos)).coerceIn(0.15f, 1f)
            val baseWave = abs(sin(waveClock + i * 0.42f))
            val amplitude = when (phase) {
                AssistantPhase.LISTENING -> (0.22f + rmsLevel * 0.78f) * (0.45f + 0.55f * baseWave)
                AssistantPhase.SPEAKING -> (0.35f + 0.65f * abs(sin(waveClock * 1.4f + i * 0.55f)))
                AssistantPhase.THINKING -> (0.28f + 0.42f * baseWave)
                AssistantPhase.WAKE_ARMED -> (0.14f + 0.16f * baseWave)
                AssistantPhase.ERROR -> 0.22f
                AssistantPhase.STANDBY -> (0.09f + 0.12f * baseWave)
            }
            val halfH = (maxHalfHeight * envelope * amplitude).coerceAtLeast(3f)
            val x = gap * (i + 1)
            drawLine(
                color = barColor.copy(alpha = (0.45f + 0.55f * amplitude).coerceIn(0f, 1f)),
                start = Offset(x, centerY - halfH),
                end = Offset(x, centerY + halfH),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
        }
    }
}
