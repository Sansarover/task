package com.bobby.cadence.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * The Pomodoro timer: a glass sphere that fills with wavy water as the session runs. [progress] is 0 (empty) to 1 (full).
 * The level glides between the once-a-second updates and a thin line of water always shows, so the idle screen feels alive.
 * With "remove animations" switched on in the phone's settings the waves stand still.
 */
@Composable
fun GlassSphere(
    progress: Float, accent: Color, modifier: Modifier = Modifier, ink: Color = Color.White,
    backdrop: androidx.compose.ui.graphics.ImageBitmap? = null, content: @Composable () -> Unit,
) {
    val ctx = LocalContext.current
    val still = remember {
        try { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } catch (e: Exception) { false }
    }
    val level by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900, easing = LinearEasing), label = "level")
    val wave by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "phase",
    )
    var pos by remember { mutableStateOf(Offset.Zero) }
    // the size of the window, read when drawing (WindowInfo.containerSize needs a newer Compose than this project uses)
    val host = androidx.compose.ui.platform.LocalView.current
    Box(modifier.aspectRatio(1f).onGloballyPositioned { pos = it.positionInRoot() }, contentAlignment = Alignment.Center) {
        // frosted glass: the picture behind the sphere, blurred, so it is see-through instead of black
        if (backdrop != null && android.os.Build.VERSION.SDK_INT >= 31) {
            Canvas(Modifier.fillMaxSize().clip(CircleShape).blur(26.dp, BlurredEdgeTreatment.Rectangle)) {
                val win = androidx.compose.ui.unit.IntSize(host.width.coerceAtLeast(1), host.height.coerceAtLeast(1))
                val iw = backdrop.width.toFloat(); val ih = backdrop.height.toFloat()
                val k = maxOf(win.width / iw, win.height / ih)
                val sw = (win.width / k).toInt().coerceAtLeast(1); val sh = (win.height / k).toInt().coerceAtLeast(1)
                drawImage(
                    backdrop,
                    srcOffset = androidx.compose.ui.unit.IntOffset(((iw - sw) / 2f).toInt(), ((ih - sh) / 2f).toInt()),
                    srcSize = androidx.compose.ui.unit.IntSize(sw, sh),
                    dstOffset = androidx.compose.ui.unit.IntOffset(-pos.x.toInt(), -pos.y.toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(win.width, win.height),
                )
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val t = if (still) 0f else wave
            val r = size.minDimension / 2f
            val c = center
            val rim = 2.dp.toPx()
            // glass body: a light tint of the text colour, so it works on any theme and on a picture
            drawCircle(
                Brush.radialGradient(
                    listOf(ink.copy(alpha = if (backdrop != null) 0.16f else 0.14f), ink.copy(alpha = if (backdrop != null) 0.08f else 0.05f)),
                    center = Offset(c.x - r * 0.25f, c.y - r * 0.35f), radius = r * 1.5f,
                ),
                r, c,
            )

            val sphere = Path().apply { addOval(Rect(c, r - rim)) }
            clipPath(sphere) {
                val shown = level.coerceAtLeast(0.03f)
                val y = (c.y + r) - (2f * r) * shown
                fun wavePath(amp: Float, wl: Float, phase: Float) = Path().apply {
                    moveTo(c.x - r, c.y + r)
                    var x = c.x - r
                    while (x <= c.x + r + 4f) {
                        lineTo(x, y + amp * sin((x / wl) * 2f * PI.toFloat() + phase))
                        x += 4f
                    }
                    lineTo(c.x + r, c.y + r)
                    close()
                }
                val wl = r * 1.1f
                drawPath(wavePath(r * 0.025f, wl, (t * 2f * PI).toFloat() + 2.1f), accent.copy(alpha = 0.55f))
                drawPath(
                    wavePath(r * 0.035f, wl, (-t * 2f * PI).toFloat()),
                    Brush.verticalGradient(
                        listOf(lerp(accent, Color.White, 0.30f), lerp(accent, Color.Black, 0.30f)),
                        startY = y, endY = c.y + r,
                    ),
                )
            }
            // glass on top: soft highlight, rim, bright arc, small specular
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(0.16f), Color.White.copy(0.03f), Color.White.copy(0.08f)),
                    center = Offset(c.x - r * 0.3f, c.y - r * 0.4f), radius = r * 1.8f,
                ),
                r - rim, c,
            )
            drawCircle(ink.copy(0.28f), r - 1.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            drawArc(
                Color.White.copy(0.45f), 200f, 50f, false,
                topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f), size = Size(r * 1.44f, r * 1.44f),
                style = Stroke(5.dp.toPx(), cap = StrokeCap.Round),
            )
            drawOval(
                Color.White.copy(0.35f),
                topLeft = Offset(c.x + r * 0.42f, c.y - r * 0.62f), size = Size(r * 0.10f, r * 0.05f),
            )
        }
        content()
    }
}
