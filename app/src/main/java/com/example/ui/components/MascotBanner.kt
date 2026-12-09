package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Mascot illustration banner matching the user's reference screenshots:
 * Cute purple-haired girl in a soft lavender sweater smiling with closed eyes,
 * open hands, surrounded by floating hearts and sparkling stars.
 */
@Composable
fun MascotBanner(
    modifier: Modifier = Modifier
) {
    var animateMascot by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1600L)
        animateMascot = true
    }

    val floatOffset: Float
    val sparkleAlpha: Float
    if (animateMascot) {
        val infiniteTransition = rememberInfiniteTransition(label = "mascotGlow")
        floatOffset = infiniteTransition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatingMotion"
        ).value

        sparkleAlpha = infiniteTransition.animateFloat(
            initialValue = 0.4f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sparkleTwinkle"
        ).value
    } else {
        floatOffset = 0f
        sparkleAlpha = 0.85f
    }

    val reusablePath = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = (size.height / 2f) + floatOffset + 10f

            // Radial background glow behind mascot
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8B5CF6).copy(alpha = 0.25f),
                        Color(0xFF6D28D9).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.width * 0.42f
                ),
                radius = size.width * 0.42f,
                center = Offset(cx, cy)
            )

            // Sparkle Stars
            fun drawSparkle(x: Float, y: Float, radius: Float, alpha: Float) {
                val color = Color(0xFFFDE047).copy(alpha = alpha)
                reusablePath.reset()
                reusablePath.moveTo(x, y - radius)
                reusablePath.quadraticTo(x, y, x + radius, y)
                reusablePath.quadraticTo(x, y, x, y + radius)
                reusablePath.quadraticTo(x, y, x - radius, y)
                reusablePath.quadraticTo(x, y, x, y - radius)
                reusablePath.close()
                drawPath(reusablePath, color)
            }

            drawSparkle(cx - 110f, cy - 40f, 12f, sparkleAlpha)
            drawSparkle(cx + 105f, cy - 35f, 10f, sparkleAlpha * 0.85f)
            drawSparkle(cx - 130f, cy + 30f, 7f, sparkleAlpha * 0.7f)
            drawSparkle(cx + 125f, cy + 25f, 9f, sparkleAlpha * 0.9f)

            // Floating Hearts (matching screenshot hearts)
            fun drawHeart(x: Float, y: Float, scale: Float, alpha: Float) {
                val heartColor = Color(0xFFF472B6).copy(alpha = alpha)
                val s = scale
                reusablePath.reset()
                reusablePath.moveTo(x, y)
                reusablePath.cubicTo(x - 14f * s, y - 14f * s, x - 28f * s, y + 4f * s, x, y + 26f * s)
                reusablePath.cubicTo(x + 28f * s, y + 4f * s, x + 14f * s, y - 14f * s, x, y)
                reusablePath.close()
                drawPath(reusablePath, heartColor)
            }

            drawHeart(cx - 85f, cy - 25f, 0.7f, 0.9f)
            drawHeart(cx + 90f, cy - 10f, 0.6f, 0.85f)

            // Mascot Body & Torso (Lavender Sweater)
            val sweaterColor = Color(0xFFC4B5FD)
            val sweaterShadow = Color(0xFFA78BFA)

            reusablePath.reset()
            reusablePath.moveTo(cx - 45f, cy + 42f)
            reusablePath.quadraticTo(cx - 65f, cy + 70f, cx - 75f, cy + 90f)
            reusablePath.lineTo(cx + 75f, cy + 90f)
            reusablePath.quadraticTo(cx + 65f, cy + 70f, cx + 45f, cy + 42f)
            reusablePath.close()
            drawPath(reusablePath, sweaterColor)

            // High collar
            drawRoundRect(
                color = sweaterShadow,
                topLeft = Offset(cx - 24f, cy + 30f),
                size = Size(48f, 16f),
                cornerRadius = CornerRadius(8f, 8f)
            )

            // Sweater emblem (swirl/flower)
            drawCircle(
                color = Color.White.copy(alpha = 0.5f),
                radius = 11f,
                center = Offset(cx, cy + 58f)
            )
            drawCircle(
                color = Color(0xFF8B5CF6).copy(alpha = 0.4f),
                radius = 6f,
                center = Offset(cx, cy + 58f)
            )

            // Open arms & welcoming hands
            reusablePath.reset()
            reusablePath.moveTo(cx - 50f, cy + 46f)
            reusablePath.quadraticTo(cx - 80f, cy + 50f, cx - 100f, cy + 40f)
            drawPath(reusablePath, sweaterColor, style = Stroke(width = 18f, cap = StrokeCap.Round))
            drawCircle(color = Color(0xFFFFD1B3), radius = 10f, center = Offset(cx - 106f, cy + 36f))

            reusablePath.reset()
            reusablePath.moveTo(cx + 50f, cy + 46f)
            reusablePath.quadraticTo(cx + 80f, cy + 50f, cx + 100f, cy + 40f)
            drawPath(reusablePath, sweaterColor, style = Stroke(width = 18f, cap = StrokeCap.Round))
            drawCircle(color = Color(0xFFFFD1B3), radius = 10f, center = Offset(cx + 106f, cy + 36f))

            // Back Hair (Soft Purple / Lilac)
            val hairColor = Color(0xFFA78BFA)
            val hairHighlight = Color(0xFFC4B5FD)
            drawCircle(color = hairColor, radius = 54f, center = Offset(cx, cy - 8f))

            // Neck
            drawRoundRect(
                color = Color(0xFFFFD1B3),
                topLeft = Offset(cx - 12f, cy + 20f),
                size = Size(24f, 18f),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Cute Face
            val skinColor = Color(0xFFFFE0CC)
            drawCircle(color = skinColor, radius = 38f, center = Offset(cx, cy - 2f))

            // Ears
            drawCircle(color = skinColor, radius = 8f, center = Offset(cx - 36f, cy - 2f))
            drawCircle(color = skinColor, radius = 8f, center = Offset(cx + 36f, cy - 2f))

            // Cute Rosy Cheeks
            drawCircle(
                color = Color(0xFFF472B6).copy(alpha = 0.45f),
                radius = 8f,
                center = Offset(cx - 20f, cy + 6f)
            )
            drawCircle(
                color = Color(0xFFF472B6).copy(alpha = 0.45f),
                radius = 8f,
                center = Offset(cx + 20f, cy + 6f)
            )

            // Front Hair & Bangs
            reusablePath.reset()
            reusablePath.moveTo(cx - 40f, cy - 20f)
            reusablePath.quadraticTo(cx - 20f, cy - 35f, cx, cy - 26f)
            reusablePath.quadraticTo(cx + 20f, cy - 35f, cx + 40f, cy - 20f)
            reusablePath.quadraticTo(cx + 46f, cy - 5f, cx + 42f, cy + 18f)
            reusablePath.quadraticTo(cx + 36f, cy + 8f, cx + 32f, cy - 10f)
            reusablePath.quadraticTo(cx + 12f, cy - 6f, cx, cy - 12f)
            reusablePath.quadraticTo(cx - 12f, cy - 6f, cx - 32f, cy - 10f)
            reusablePath.quadraticTo(cx - 36f, cy + 8f, cx - 42f, cy + 18f)
            reusablePath.quadraticTo(cx - 46f, cy - 5f, cx - 40f, cy - 20f)
            reusablePath.close()
            drawPath(reusablePath, hairColor)

            // Top hair crown curve
            drawCircle(
                color = hairHighlight,
                radius = 16f,
                center = Offset(cx - 8f, cy - 38f)
            )

            // Cheerful Crescent Eyes
            reusablePath.reset()
            reusablePath.moveTo(cx - 22f, cy - 5f)
            reusablePath.quadraticTo(cx - 14f, cy - 13f, cx - 6f, cy - 5f)
            drawPath(reusablePath, Color(0xFF1E1035), style = Stroke(width = 3.2f, cap = StrokeCap.Round))

            reusablePath.reset()
            reusablePath.moveTo(cx + 6f, cy - 5f)
            reusablePath.quadraticTo(cx + 14f, cy - 13f, cx + 22f, cy - 5f)
            drawPath(reusablePath, Color(0xFF1E1035), style = Stroke(width = 3.2f, cap = StrokeCap.Round))

            // Open Happy Mouth with Tongue
            reusablePath.reset()
            reusablePath.moveTo(cx - 8f, cy + 8f)
            reusablePath.quadraticTo(cx, cy + 22f, cx + 8f, cy + 8f)
            reusablePath.close()
            drawPath(reusablePath, Color(0xFF1E1035))

            reusablePath.reset()
            reusablePath.moveTo(cx - 5f, cy + 13f)
            reusablePath.quadraticTo(cx, cy + 21f, cx + 5f, cy + 13f)
            reusablePath.close()
            drawPath(reusablePath, Color(0xFFF472B6))
        }
    }
}
