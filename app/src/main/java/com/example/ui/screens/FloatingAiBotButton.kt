package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BentoLime
import com.example.ui.theme.BentoLimeInk
import com.example.ui.theme.BotEyeIce
import com.example.ui.theme.BotGlowBlue
import com.example.ui.theme.BotGlowCyan
import com.example.ui.theme.BotGlowMagenta
import com.example.ui.theme.BotGlowPeach
import com.example.ui.theme.BotGlowViolet
import com.example.ui.theme.DarkObsidian
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Floating animated AI Bot button positioned in the bottom-right corner.
 * Matches the shared glowing cyan-violet-peach speech-bubble emblem with lifelike
 * periodic eye-blinking (including occasional double-blinks) and subtle vertical float.
 */
@Composable
fun FloatingAiBotButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    conflictCount: Int = 0
) {
    // Lifelike blinking loop (single blink most cycles, natural double-blink every 3rd cycle)
    val eyeOpen = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        var cycle = 0
        while (true) {
            val waitMs = when (cycle % 3) {
                0 -> 2800L
                1 -> 3600L
                else -> 2400L
            }
            delay(waitMs)
            // First blink
            eyeOpen.animateTo(0.08f, animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing))
            eyeOpen.animateTo(1f, animationSpec = tween(durationMillis = 105, easing = FastOutSlowInEasing))
            // Occasional playful double-blink
            if (cycle % 3 == 2) {
                delay(120L)
                eyeOpen.animateTo(0.08f, animationSpec = tween(durationMillis = 70, easing = FastOutSlowInEasing))
                eyeOpen.animateTo(1f, animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing))
            }
            cycle++
        }
    }

    // Gentle floating bob + ambient glow pulse (GPU-only via graphicsLayer)
    val floatTransition = rememberInfiniteTransition(label = "ai_bot_float")
    val bobOffset by floatTransition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_bot_bob"
    )
    val glowPulse by floatTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_bot_glow"
    )

    val bubblePath = remember { Path() }

    Box(
        modifier = modifier
            .graphicsLayer { translationY = bobOffset.dp.toPx() }
            .minimumInteractiveComponentSize()
            .size(size)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = if (conflictCount > 0) {
                    "Open AI Timetable Assistant, $conflictCount clashes detected"
                } else {
                    "Open AI Timetable Assistant"
                }
            }
            .testTag("floating_ai_bot_button"),
        contentAlignment = Alignment.Center
    ) {
        // Pure floating glowing speech-bubble bot emblem (no outer circular ring)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            drawGlowingBotBubble(
                path = bubblePath,
                eyeOpenFraction = eyeOpen.value,
                glowAlpha = glowPulse,
                fillInterior = true
            )
        }

        // Crisp electric-lime mini indicator badge if clashes exist
        if (conflictCount > 0) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(20.dp),
                shape = CircleShape,
                color = BentoLime,
                border = BorderStroke(1.5.dp, DarkObsidian),
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (conflictCount > 9) "9+" else conflictCount.toString(),
                        color = BentoLimeInk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 10.sp
                    )
                }
            }
        }
    }
}

/**
 * Compact blinking bot emblem for headers / chat bubbles.
 */
@Composable
fun MiniBlinkingBotGlyph(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    val eyeOpen = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3400L)
            eyeOpen.animateTo(0.08f, animationSpec = tween(75))
            eyeOpen.animateTo(1f, animationSpec = tween(95))
        }
    }
    val bubblePath = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        drawGlowingBotBubble(
            path = bubblePath,
            eyeOpenFraction = eyeOpen.value,
            glowAlpha = 0.85f
        )
    }
}

private fun DrawScope.drawGlowingBotBubble(
    path: Path,
    eyeOpenFraction: Float,
    glowAlpha: Float,
    fillInterior: Boolean = false
) {
    val w = size.width
    val h = size.height

    // Build organic tilted speech-bubble bot silhouette matching the shared emblem
    path.reset()
    path.moveTo(w * 0.14f, h * 0.44f)
    // Top-left sweeping arc to top-right dome
    path.cubicTo(
        w * 0.12f, h * 0.14f,
        w * 0.34f, h * 0.08f,
        w * 0.62f, h * 0.14f
    )
    // Right rounded slope
    path.cubicTo(
        w * 0.87f, h * 0.19f,
        w * 0.94f, h * 0.36f,
        w * 0.89f, h * 0.54f
    )
    // Lower-right curve inward to tail top
    path.cubicTo(
        w * 0.85f, h * 0.66f,
        w * 0.77f, h * 0.72f,
        w * 0.69f, h * 0.75f
    )
    // Rounded speech tail dipping down-right
    path.cubicTo(
        w * 0.65f, h * 0.89f,
        w * 0.59f, h * 0.95f,
        w * 0.52f, h * 0.93f
    )
    path.cubicTo(
        w * 0.45f, h * 0.91f,
        w * 0.44f, h * 0.82f,
        w * 0.43f, h * 0.77f
    )
    // Bottom-left smooth curve back up
    path.cubicTo(
        w * 0.22f, h * 0.77f,
        w * 0.15f, h * 0.63f,
        w * 0.14f, h * 0.44f
    )
    path.close()

    val strokeBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to BotGlowBlue,
            0.28f to BotGlowCyan,
            0.62f to BotGlowViolet,
            0.78f to BotGlowMagenta,
            1.0f to BotGlowPeach
        ),
        start = Offset(w * 0.25f, h * 0.08f),
        end = Offset(w * 0.58f, h * 0.95f)
    )

    val baseStroke = w * 0.095f

    if (fillInterior) {
        drawPath(
            path = path,
            color = DarkObsidian.copy(alpha = 0.94f)
        )
    }

    // Soft outer glow layers (zero blur maskFilter overhead for maximum Android compatibility & speed)
    drawPath(
        path = path,
        brush = strokeBrush,
        alpha = 0.18f * glowAlpha,
        style = Stroke(width = baseStroke * 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        brush = strokeBrush,
        alpha = 0.34f * glowAlpha,
        style = Stroke(width = baseStroke * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Crisp glowing outline
    drawPath(
        path = path,
        brush = strokeBrush,
        style = Stroke(width = baseStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Two tall rounded pill eyes with vertical white -> ice cyan gradient + smooth blink compression
    val eyeW = w * 0.145f
    val maxEyeH = h * 0.32f
    val minEyeH = h * 0.036f
    val currentEyeH = (minEyeH + (maxEyeH - minEyeH) * eyeOpenFraction.coerceIn(0f, 1f))
    val eyeCenterY = h * 0.45f
    val eyeTopY = eyeCenterY - currentEyeH / 2f
    val corner = CornerRadius(eyeW / 2f, eyeW / 2f)

    val leftEyeX = w * 0.305f
    val rightEyeX = w * 0.515f

    val eyeBrush = Brush.verticalGradient(
        colors = listOf(Color.White, Color.White, BotEyeIce),
        startY = eyeTopY,
        endY = eyeTopY + currentEyeH
    )

    // Subtle eye aura
    drawRoundRect(
        color = BotEyeIce.copy(alpha = 0.24f * glowAlpha),
        topLeft = Offset(leftEyeX - eyeW * 0.14f, eyeTopY - 2f),
        size = Size(eyeW * 1.28f, currentEyeH + 4f),
        cornerRadius = corner
    )
    drawRoundRect(
        color = BotEyeIce.copy(alpha = 0.24f * glowAlpha),
        topLeft = Offset(rightEyeX - eyeW * 0.14f, eyeTopY - 2f),
        size = Size(eyeW * 1.28f, currentEyeH + 4f),
        cornerRadius = corner
    )

    drawRoundRect(
        brush = eyeBrush,
        topLeft = Offset(leftEyeX, eyeTopY),
        size = Size(eyeW, currentEyeH),
        cornerRadius = corner
    )
    drawRoundRect(
        brush = eyeBrush,
        topLeft = Offset(rightEyeX, eyeTopY),
        size = Size(eyeW, currentEyeH),
        cornerRadius = corner
    )
}

/**
 * Ultra-lightweight concentric topographic wave lines inspired by the shared AI Buddy UI template.
 */
@Composable
fun TopographicContourOverlay(
    lineColor: Color,
    modifier: Modifier = Modifier,
    ringCount: Int = 8
) {
    val path = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        for (i in 0 until ringCount) {
            val t = i / ringCount.toFloat()
            val insetX = w * (0.04f + t * 0.055f)
            val insetY = h * (0.04f + t * 0.06f)
            path.reset()
            path.moveTo(w * 0.56f + insetX, -h * 0.05f)
            path.cubicTo(
                w * 0.36f + insetX * 1.2f, h * 0.36f + insetY * 0.4f,
                w * 0.42f + insetX * 0.7f, h * 0.88f - insetY * 0.6f,
                w * 1.06f, h * 0.62f + insetY * 0.7f
            )
            drawPath(
                path = path,
                color = lineColor.copy(alpha = (0.28f - t * 0.025f).coerceAtLeast(0.05f)),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Serene iridescent liquid-glass AI orb inspired by the left screen of the shared template.
 */
@Composable
fun IridescentAiOrb(
    isActive: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp
) {
    val transition = rememberInfiniteTransition(label = "iridescent_orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isActive) 2600 else 6400,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_phase"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = if (isActive) 1.05f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 950 else 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = breathe
                scaleY = breathe
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = this.size.minDimension * 0.42f

            // Ambient outer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BotGlowCyan.copy(alpha = if (isActive) 0.28f else 0.16f),
                        BotGlowViolet.copy(alpha = if (isActive) 0.18f else 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = radius * 1.38f
                ),
                radius = radius * 1.38f,
                center = Offset(cx, cy)
            )

            // Outer translucent pearl glass ring
            drawCircle(
                color = Color(0xFF060911),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Flowing cyan plasma lobe
            val cyanOffset = Offset(
                x = cx + cos(phase) * radius * 0.28f,
                y = cy + sin(phase) * radius * 0.24f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BotGlowCyan.copy(alpha = 0.85f),
                        BotGlowBlue.copy(alpha = 0.42f),
                        Color.Transparent
                    ),
                    center = cyanOffset,
                    radius = radius * 0.82f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Flowing violet/magenta lobe
            val violetOffset = Offset(
                x = cx + cos(phase + 2.1f) * radius * 0.30f,
                y = cy + sin(phase + 2.1f) * radius * 0.28f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BotGlowViolet.copy(alpha = 0.82f),
                        BotGlowMagenta.copy(alpha = 0.36f),
                        Color.Transparent
                    ),
                    center = violetOffset,
                    radius = radius * 0.78f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Warm peach-rose specular lobe
            val peachOffset = Offset(
                x = cx + cos(phase + 4.3f) * radius * 0.26f,
                y = cy + sin(phase + 4.3f) * radius * 0.26f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BotGlowPeach.copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    center = peachOffset,
                    radius = radius * 0.55f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Deep obsidian glass core offset slightly for 3D liquid-bubble depth
            val coreOffset = Offset(
                x = cx + cos(phase + 0.6f) * radius * 0.14f,
                y = cy - radius * 0.08f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF04060C).copy(alpha = 0.94f),
                        Color(0xFF070B14).copy(alpha = 0.65f),
                        Color.Transparent
                    ),
                    center = coreOffset,
                    radius = radius * 0.68f
                ),
                radius = radius,
                center = Offset(cx, cy)
            )

            // Specular metallic glass rim
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.55f),
                        BotGlowCyan.copy(alpha = 0.48f),
                        Color.White.copy(alpha = 0.14f),
                        BotGlowViolet.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.55f)
                    ),
                    center = Offset(cx, cy)
                ),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 3.2.dp.toPx())
            )
        }
    }
}
