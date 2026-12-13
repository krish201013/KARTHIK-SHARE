package com.karthik.share

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

val KarthikBg1 = Color(0xFF0B1021)
val KarthikBg2 = Color(0xFF151B3B)
val KarthikTeal = Color(0xFF00E5B0)
val KarthikViolet = Color(0xFF7C5CFF)
val KarthikDanger = Color(0xFFFF5C7A)

val KarthikPalette = listOf(
    Color(0xFF00E5B0), Color(0xFF7C5CFF), Color(0xFFFF9F43), Color(0xFFFF5C7A),
    Color(0xFF4FC3F7), Color(0xFFFFD166)
)

fun karthikType(
    sizeSp: Int,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Normal,
    align: TextAlign? = null,
    letterSpacing: androidx.compose.ui.unit.TextUnit = 0.sp
): TextStyle = TextStyle(
    color = color,
    fontSize = sizeSp.sp,
    fontWeight = weight,
    textAlign = align,
    letterSpacing = letterSpacing
)

/** Slow drifting aurora background: a few soft blurred blobs, cheap (no per-frame heavy work). */
@Composable
fun KarthikAuroraBackground(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val t by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "t"
    )
    Box(
        modifier
            .background(Brush.verticalGradient(listOf(KarthikBg1, KarthikBg2)))
            .drawWithCache {
                onDrawBehind {
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        Brush.radialGradient(
                            listOf(KarthikTeal.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(w * (0.15f + 0.1f * t), h * 0.18f),
                            radius = w * 0.75f
                        ),
                        radius = w * 0.75f,
                        center = Offset(w * (0.15f + 0.1f * t), h * 0.18f)
                    )
                    drawCircle(
                        Brush.radialGradient(
                            listOf(KarthikViolet.copy(alpha = 0.26f), Color.Transparent),
                            center = Offset(w * (0.9f - 0.12f * t), h * 0.75f),
                            radius = w * 0.8f
                        ),
                        radius = w * 0.8f,
                        center = Offset(w * (0.9f - 0.12f * t), h * 0.75f)
                    )
                }
            }
    )
}

/** Soft glass card: translucent fill, faint top highlight, thin glowing rim. */
@Composable
fun Modifier.karthikGlassCard(radius: androidx.compose.ui.unit.Dp = 24.dp, glow: Color = Color.White): Modifier {
    val shape = RoundedCornerShape(radius)
    return this
        .clip(shape)
        .drawWithCache {
            val sheen = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.Transparent))
            val rim = Brush.linearGradient(listOf(glow.copy(alpha = 0.5f), glow.copy(alpha = 0.06f)))
            onDrawBehind {
                drawRect(Color.White.copy(alpha = 0.055f))
                drawRect(sheen)
                drawRoundRect(
                    rim,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx(), radius.toPx())
                )
            }
        }
}

/** Press feedback: compress + rebound on a real spring, not a linear tween. */
@Composable
fun Modifier.karthikSquishy(onTap: () -> Unit): Modifier {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    return this
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    scope.launch { scale.animateTo(0.95f, spring(dampingRatio = 0.55f, stiffness = 500f)) }
                    tryAwaitRelease()
                    scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 420f)) }
                },
                onTap = { onTap() }
            )
        }
}

/** A glowing pin with an expanding pulse ring — used for "me" and for tracked contacts on the map. */
@Composable
fun KarthikPulsePin(color: Color, size: androidx.compose.ui.unit.Dp = 22.dp, active: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "p"
    )
    Box(Modifier.size(size * 3.4f)) {
        Canvas(Modifier.size(size * 3.4f)) {
            if (active) {
                val r = (size.toPx() / 2f) * (1f + pulse * 2.2f)
                drawCircle(color.copy(alpha = (1f - pulse) * 0.35f), radius = r)
            }
            drawCircle(color.copy(alpha = 0.28f), radius = size.toPx() * 0.9f)
            drawCircle(color, radius = size.toPx() / 2f)
            drawCircle(Color.White.copy(alpha = 0.9f), radius = size.toPx() * 0.18f)
        }
    }
}

/** Renders a code as grouped glowing characters, e.g.  K X D  —  7 0 4 2 */
@Composable
fun KarthikCodeDisplay(code: String, color: Color = KarthikTeal) {
    androidx.compose.foundation.layout.Row(
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
    ) {
        for (ch in code) {
            if (ch == '-') {
                Box(Modifier.size(width = 14.dp, height = 3.dp).background(color.copy(alpha = 0.5f)))
            } else {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(color.copy(alpha = 0.14f)),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    androidx.compose.foundation.text.BasicText(
                        ch.toString(),
                        style = karthikType(20, Color.White, FontWeight.Bold)
                    )
                }
            }
        }
    }
}
