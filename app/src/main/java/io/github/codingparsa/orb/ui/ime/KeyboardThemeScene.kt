package io.github.codingparsa.orb.ui.ime

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.luminance
import io.github.codingparsa.orb.data.OrbAppPalette
import io.github.codingparsa.orb.data.OrbKeyboardTheme
import io.github.codingparsa.orb.ui.theme.orbBrand
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.cos

private const val TAU = 6.2831855f

private fun sf(v: Float): Float = sin(v.toDouble()).toFloat()
private fun cf(v: Float): Float = cos(v.toDouble()).toFloat()
private fun frac(v: Float): Float = v - floor(v)
private fun hash01(seed: Int): Float {
    val x = (seed * 1103515245 + 12345) and 0x7fffffff
    return (x % 100000) / 100000f
}

/** Position 0..1 on a smooth back-and-forth (ping-pong) path plus facing direction (+1 / -1). */
internal data class PatrolPose(val progress: Float, val direction: Float)

internal fun patrol(t: Float, speed: Float, phase: Float): PatrolPose {
    val u = frac(t * speed + phase)
    return if (u < 0.5f) PatrolPose(u * 2f, 1f) else PatrolPose(2f - u * 2f, -1f)
}

/**
 * Monotonic theme clock: one unit ≈ 24 seconds. Unlike a repeating 0..1 animation,
 * it never snaps back to zero, so periodic waves stay smooth and traveling elements
 * (camel, cows, shooting stars, rain, leaves, bubbles) loop on their own seamless
 * schedules instead of jumping to the start every 24 seconds.
 */
@Composable
internal fun rememberThemeTime(): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var originNanos = 0L
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (originNanos == 0L) originNanos = frameNanos
                time.floatValue = ((frameNanos - originNanos) / 1_000_000_000.0).toFloat() / 24f
            }
        }
    }
    return time
}

@Composable
internal fun MicBoxThemeScene(
    theme: OrbKeyboardTheme,
    palette: KeyboardPalette,
    time: () -> Float,
    modifier: Modifier = Modifier,
    appPalette: OrbAppPalette = OrbAppPalette.AURORA,
) {
    // Frosted glass: keep the animated hero crisp, let the blurred keyboard backdrop show
    // through a light base wash, then finish with a readable tinted glass coat + top sheen.
    Box(modifier.clipToBounds()) {
        Canvas(Modifier.matchParentSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val t = time()
            drawRect(Brush.verticalGradient(listOf(palette.sheetTop.copy(alpha = 0.34f), palette.sheetBottom.copy(alpha = 0.26f))))
            drawThemeScene(theme, palette, t, micBox = true, appPalette = appPalette)
        }
        Canvas(Modifier.matchParentSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val dark = palette.keyText.luminance() > 0.5f
            drawRect(
                Brush.verticalGradient(
                    listOf(palette.sheetTop.copy(alpha = 0.34f), palette.sheetBottom.copy(alpha = 0.46f)),
                ),
            )
            val veil = if (dark) Color.Black else Color.White
            drawRect(veil.copy(alpha = if (dark) 0.08f else 0.12f))
            // Glass top-edge sheen and bottom contact shade.
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.20f), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.42f,
                ),
            )
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.12f)),
                    startY = size.height * 0.62f,
                    endY = size.height,
                ),
            )
        }
    }
}

@Composable
internal fun KeyboardThemeBackdrop(
    theme: OrbKeyboardTheme,
    palette: KeyboardPalette,
    time: () -> Float,
    modifier: Modifier = Modifier,
    appPalette: OrbAppPalette = OrbAppPalette.AURORA,
) {
    Canvas(modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawKeyboardScene(theme, palette, time(), appPalette)
    }
}

private fun DrawScope.softGlow(center: Offset, radius: Float, color: Color, alpha: Float) {
    if (radius <= 0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawStars(t: Float, color: Color, count: Int, unit: Float, yMax: Float = size.height) {
    for (i in 0 until count) {
        val x = hash01(i * 17 + 3) * size.width
        val y = hash01(i * 29 + 7) * yMax
        val tw = 0.45f + 0.55f * (0.5f + 0.5f * sf(TAU * (t * (2.0f + (i % 3)) + hash01(i + 91))))
        val r = (0.7f + 1.5f * hash01(i + 41)) * unit
        drawCircle(color.copy(alpha = 0.25f + 0.65f * tw), r, Offset(x, y))
    }
}

private fun DrawScope.drawCloud(x: Float, y: Float, s: Float, color: Color, alpha: Float) {
    val c = color.copy(alpha = alpha)
    drawOval(c, Offset(x - s * 0.9f, y - s * 0.35f), Size(s * 1.8f, s * 0.72f))
    drawCircle(c, s * 0.42f, Offset(x - s * 0.35f, y - s * 0.28f))
    drawCircle(c, s * 0.52f, Offset(x + s * 0.08f, y - s * 0.42f))
    drawCircle(c, s * 0.36f, Offset(x + s * 0.5f, y - s * 0.2f))
}

private fun DrawScope.drawHills(color: Color, baseY: Float, amp: Float, phase: Float, unit: Float, seed: Float) {
    val path = Path()
    val w = size.width
    path.moveTo(0f, size.height)
    path.lineTo(0f, baseY + amp * sf(phase + seed))
    var x = 0f
    val step = max(8f, w / 14f)
    while (x <= w) {
        val y = baseY + amp * sf(x / w * TAU + phase + seed)
        path.lineTo(x, y)
        x += step
    }
    path.lineTo(w, size.height)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawMountain(color: Color, baseY: Float, peakX: Float, peakY: Float, width: Float) {
    val path = Path()
    path.moveTo(peakX - width, baseY)
    path.lineTo(peakX, peakY)
    path.lineTo(peakX + width, baseY)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawPine(x: Float, baseY: Float, height: Float, width: Float, color: Color, snow: Boolean = false) {
    drawRect(color, Offset(x - width * 0.07f, baseY - height * 0.22f), Size(width * 0.14f, height * 0.22f))
    for (i in 0..2) {
        val cy = baseY - height * (0.22f + i * 0.23f)
        val ww = width * (1f - i * 0.23f)
        val hh = height * 0.38f
        val p = Path()
        p.moveTo(x, cy - hh)
        p.lineTo(x - ww * 0.5f, cy)
        p.lineTo(x + ww * 0.5f, cy)
        p.close()
        drawPath(p, color)
        if (snow) {
            val sp = Path()
            sp.moveTo(x, cy - hh)
            sp.lineTo(x - ww * 0.22f, cy - hh * 0.45f)
            sp.lineTo(x + ww * 0.1f, cy - hh * 0.52f)
            sp.lineTo(x + ww * 0.28f, cy - hh * 0.25f)
            sp.lineTo(x + ww * 0.5f, cy)
            sp.lineTo(x + ww * 0.22f, cy - hh * 0.12f)
            sp.lineTo(x - ww * 0.12f, cy - hh * 0.1f)
            sp.close()
            drawPath(sp, Color.White.copy(alpha = 0.82f))
        }
    }
}

private fun DrawScope.drawWaveBand(y: Float, amp: Float, phase: Float, color: Color, stroke: Boolean = false, strokeWidth: Float = 1.5f) {
    val w = size.width
    val path = Path()
    path.moveTo(0f, y + amp * sf(phase))
    var x = 0f
    val step = max(6f, w / 48f)
    while (x <= w) {
        path.lineTo(x, y + amp * sf(x / w * TAU * 2f + phase))
        x += step
    }
    if (stroke) {
        drawPath(path, color, style = Stroke(strokeWidth))
    } else {
        path.lineTo(w, size.height)
        path.lineTo(0f, size.height)
        path.close()
        drawPath(path, color)
    }
}

private fun DrawScope.drawFlame(cx: Float, baseY: Float, width: Float, height: Float, t: Float, seed: Int, outer: Color, mid: Color, inner: Color) {
    fun flamePath(scaleW: Float, scaleH: Float, wobble: Float): Path {
        val w = width * scaleW
        val h = height * scaleH
        val sway = sf(t * TAU * (2.2f + seed * 0.13f) + seed) * wobble * w
        val p = Path()
        p.moveTo(cx - w * 0.5f, baseY)
        p.cubicTo(cx - w * 0.62f, baseY - h * 0.35f, cx - w * 0.18f + sway * 0.5f, baseY - h * 0.55f, cx + sway, baseY - h)
        p.cubicTo(cx + w * 0.24f + sway * 0.5f, baseY - h * 0.5f, cx + w * 0.6f, baseY - h * 0.34f, cx + w * 0.5f, baseY)
        p.close()
        return p
    }
    drawPath(flamePath(1f, 1f, 0.18f), outer)
    drawPath(flamePath(0.68f, 0.76f, 0.14f), mid)
    drawPath(flamePath(0.36f, 0.5f, 0.09f), inner)
}

private fun DrawScope.drawEmber(x: Float, y: Float, r: Float, color: Color) {
    drawCircle(color, r, Offset(x, y))
    softGlow(Offset(x, y), r * 3.5f, color, 0.35f)
}

private fun DrawScope.drawFish(x: Float, y: Float, s: Float, t: Float, color: Color, flip: Boolean, unit: Float) {
    val dir = if (flip) -1f else 1f
    val wag = sf(t * TAU * 4f + x * 0.02f) * 0.18f
    rotate(wag * 12f * dir, Offset(x, y)) {
        // tail
        val tail = Path()
        tail.moveTo(x - dir * s * 0.75f, y)
        tail.lineTo(x - dir * s * 1.35f, y - s * 0.42f)
        tail.lineTo(x - dir * s * 1.18f, y)
        tail.lineTo(x - dir * s * 1.35f, y + s * 0.42f)
        tail.close()
        drawPath(tail, color.copy(alpha = 0.92f))
        // body
        drawOval(color, Offset(x - s * 0.85f, y - s * 0.42f), Size(s * 1.65f, s * 0.84f))
        // top fin
        val fin = Path()
        fin.moveTo(x - dir * s * 0.15f, y - s * 0.36f)
        fin.lineTo(x + dir * s * 0.15f, y - s * 0.76f)
        fin.lineTo(x + dir * s * 0.45f, y - s * 0.33f)
        fin.close()
        drawPath(fin, color.copy(alpha = 0.8f))
        // eye
        val ex = x + dir * s * 0.42f
        drawCircle(Color.White.copy(alpha = 0.92f), s * 0.13f, Offset(ex, y - s * 0.08f))
        drawCircle(Color(0xFF152030), s * 0.065f, Offset(ex + dir * s * 0.02f, y - s * 0.08f))
        // highlight stripe
        drawLine(
            Color.White.copy(alpha = 0.35f),
            Offset(x - dir * s * 0.4f, y - s * 0.16f),
            Offset(x + dir * s * 0.2f, y - s * 0.2f),
            strokeWidth = max(1f, 1.2f * unit),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawBubble(x: Float, y: Float, r: Float, alpha: Float = 0.65f) {
    drawCircle(Color.White.copy(alpha = alpha * 0.25f), r, Offset(x, y))
    drawCircle(Color.White.copy(alpha = alpha), r, Offset(x, y), style = Stroke(max(1f, r * 0.16f)))
    drawCircle(Color.White.copy(alpha = alpha), r * 0.22f, Offset(x - r * 0.32f, y - r * 0.32f))
}

private fun DrawScope.drawSeaweed(x: Float, baseY: Float, h: Float, t: Float, color: Color, seed: Int, unit: Float) {
    val path = Path()
    path.moveTo(x, baseY)
    val segs = 6
    for (i in 1..segs) {
        val p = i / segs.toFloat()
        val sway = sf(t * TAU * 1.4f + p * 4.2f + seed) * h * 0.12f * p
        path.quadraticTo(
            x + sway, baseY - h * (p - 0.08f),
            x + sway * 1.4f, baseY - h * p,
        )
    }
    drawPath(path, color, style = Stroke(max(2f, 2.2f * unit), cap = StrokeCap.Round))
}

private fun DrawScope.drawCow(x: Float, groundY: Float, s: Float, t: Float, facingLeft: Boolean, body: Color, spot: Color, horn: Color, unit: Float) {
    val dir = if (facingLeft) -1f else 1f
    val graze = 0.5f + 0.5f * sf(t * TAU * 3f + x * 0.01f)
    val stepPhase = t * TAU * 3f + x * 0.02f
    val bob = sf(stepPhase * 2f) * s * 0.03f
    // four individually stepping legs (diagonal gait)
    val legW = max(1f, s * 0.15f)
    val legs = listOf(-0.42f to 0f, -0.22f to 1.6f, 0.18f to 0.7f, 0.38f to 2.3f)
    legs.forEachIndexed { i, (off, phase) ->
        val p = stepPhase + phase
        val swing = sf(p) * s * 0.11f
        val lift = max(0f, -cf(p)) * s * 0.10f
        val hip = Offset(x + off * s, groundY - s * 0.36f + bob)
        val knee = Offset(x + off * s + swing * 0.45f, groundY - s * 0.19f - lift * 0.35f + bob * 0.4f)
        val hoof = Offset(x + off * s + swing, groundY - lift)
        drawLine(body.copy(alpha = 0.95f), hip, knee, strokeWidth = legW, cap = StrokeCap.Round)
        drawLine(body.copy(alpha = 0.95f), knee, hoof, strokeWidth = legW * 0.85f, cap = StrokeCap.Round)
        drawLine(
            Color(0xFF3A2B26).copy(alpha = 0.85f),
            hoof,
            Offset(hoof.x + dir * s * 0.05f, hoof.y - s * 0.01f),
            strokeWidth = max(1f, legW * 1.05f),
            cap = StrokeCap.Round,
        )
    }
    // tail with fly-swat swish
    val tailPath = Path()
    tailPath.moveTo(x - dir * s * 0.62f, groundY - s * 0.62f + bob)
    tailPath.quadraticTo(
        x - dir * s * 0.95f, groundY - s * (0.48f + 0.1f * sf(t * TAU * 4f)) + bob,
        x - dir * s * 0.82f + sf(t * TAU * 2f + x * 0.02f) * s * 0.08f, groundY - s * 0.22f + bob,
    )
    drawPath(tailPath, body.copy(alpha = 0.95f), style = Stroke(max(1f, s * 0.07f), cap = StrokeCap.Round))
    drawCircle(spot.copy(alpha = 0.8f), s * 0.07f, Offset(x - dir * s * 0.82f + sf(t * TAU * 2f + x * 0.02f) * s * 0.08f, groundY - s * 0.2f + bob))
    // body
    drawOval(body, Offset(x - s * 0.66f, groundY - s * 0.78f + bob), Size(s * 1.32f, s * 0.56f))
    // spots (belly patch + back patch)
    drawCircle(spot.copy(alpha = 0.8f), s * 0.17f, Offset(x - s * 0.28f, groundY - s * 0.62f + bob))
    drawCircle(spot.copy(alpha = 0.7f), s * 0.12f, Offset(x + s * 0.12f, groundY - s * 0.48f + bob))
    drawOval(spot.copy(alpha = 0.55f), Offset(x - s * 0.1f, groundY - s * 0.36f + bob), Size(s * 0.3f, s * 0.2f))
    // head + neck
    val headX = x + dir * s * 0.68f
    val headY = groundY - s * (0.7f + graze * 0.22f) + bob
    drawLine(
        body,
        Offset(x + dir * s * 0.45f, groundY - s * 0.66f + bob),
        Offset(headX, headY + s * 0.12f),
        strokeWidth = s * 0.24f,
        cap = StrokeCap.Round,
    )
    drawOval(Color(0xFFFFE8D6), Offset(headX - s * 0.24f, headY - s * 0.18f), Size(s * 0.46f, s * 0.34f))
    drawOval(Color(0xFFFFC9B6), Offset(headX + dir * s * 0.06f - s * 0.12f, headY + s * 0.02f), Size(s * 0.24f, s * 0.16f))
    // pink nose + chewing mouth
    val chew = if (graze > 0.55f) s * 0.02f * sf(t * TAU * 6f) else 0f
    drawCircle(Color(0xFFD98C84), s * 0.035f, Offset(headX + dir * s * 0.12f, headY + s * 0.06f + chew))
    // ear
    drawOval(body, Offset(headX - dir * s * 0.2f - s * 0.08f, headY - s * 0.22f), Size(s * 0.18f, s * 0.1f))
    // horns
    drawLine(horn, Offset(headX - s * 0.08f, headY - s * 0.26f), Offset(headX - s * 0.16f, headY - s * 0.38f), strokeWidth = max(1f, s * 0.055f), cap = StrokeCap.Round)
    drawLine(horn, Offset(headX + s * 0.1f, headY - s * 0.25f), Offset(headX + s * 0.2f, headY - s * 0.36f), strokeWidth = max(1f, s * 0.055f), cap = StrokeCap.Round)
    // ear flick
    val earFlick = sf(t * TAU * 2f + x * 0.03f) * 0.04f * s
    drawOval(Color(0xFFFADFD0).copy(alpha = 0.7f), Offset(headX - dir * s * 0.18f - s * 0.07f, headY - s * 0.21f + earFlick), Size(s * 0.1f, s * 0.06f))
    // eye
    drawCircle(Color(0xFF2A211D), s * 0.038f, Offset(headX + dir * s * 0.03f, headY - s * 0.03f))
    drawCircle(Color.White.copy(alpha = 0.8f), s * 0.013f, Offset(headX + dir * s * 0.03f - s * 0.012f, headY - s * 0.042f))
}

private fun DrawScope.drawButterfly(x: Float, y: Float, s: Float, t: Float, c1: Color, c2: Color) {
    val flap = 0.35f + 0.65f * abs(sf(t * TAU * 5f + x * 0.03f))
    drawOval(c1.copy(alpha = 0.88f), Offset(x - s * flap, y - s * 0.55f), Size(s * flap, s * 0.7f))
    drawOval(c2.copy(alpha = 0.88f), Offset(x, y - s * 0.55f), Size(s * flap, s * 0.7f))
    drawOval(c1.copy(alpha = 0.78f), Offset(x - s * 0.62f * flap, y + s * 0.02f), Size(s * 0.62f * flap, s * 0.42f))
    drawOval(c2.copy(alpha = 0.78f), Offset(x, y + s * 0.02f), Size(s * 0.62f * flap, s * 0.42f))
    drawLine(Color(0xFF352820), Offset(x, y - s * 0.35f), Offset(x, y + s * 0.28f), strokeWidth = max(1f, s * 0.11f), cap = StrokeCap.Round)
}

private fun DrawScope.drawCat(x: Float, groundY: Float, s: Float, phase: Float, jump: Float, color: Color, eye: Color) {
    val y = groundY - s * 0.5f - jump * s * 1.2f
    // body
    drawOval(color, Offset(x - s * 0.55f, y - s * 0.32f), Size(s * 1.1f, s * 0.56f))
    // head
    val hx = x + s * 0.48f
    val hy = y - s * 0.36f
    drawCircle(color, s * 0.27f, Offset(hx, hy))
    // ears
    val ear = Path()
    ear.moveTo(hx - s * 0.2f, hy - s * 0.18f)
    ear.lineTo(hx - s * 0.16f, hy - s * 0.46f)
    ear.lineTo(hx + s * 0.02f, hy - s * 0.23f)
    ear.close()
    drawPath(ear, color)
    val ear2 = Path()
    ear2.moveTo(hx + s * 0.02f, hy - s * 0.23f)
    ear2.lineTo(hx + s * 0.2f, hy - s * 0.45f)
    ear2.lineTo(hx + s * 0.24f, hy - s * 0.15f)
    ear2.close()
    drawPath(ear2, color)
    // eyes
    drawCircle(eye, s * 0.055f, Offset(hx + s * 0.05f, hy - s * 0.02f))
    drawCircle(eye, s * 0.042f, Offset(hx + s * 0.16f, hy - s * 0.02f))
    // tail
    val tail = Path()
    val wag = sf(phase * TAU * 3f) * s * 0.12f
    tail.moveTo(x - s * 0.5f, y - s * 0.05f)
    tail.cubicTo(x - s * 0.95f, y - s * 0.2f, x - s * 0.92f, y - s * 0.7f + wag, x - s * 0.66f, y - s * 0.66f + wag)
    drawPath(tail, color, style = Stroke(max(2f, s * 0.11f), cap = StrokeCap.Round))
    // legs
    drawLine(color, Offset(x - s * 0.32f, y + s * 0.1f), Offset(x - s * 0.4f, groundY - jump * s * 1.2f), strokeWidth = max(2f, s * 0.13f), cap = StrokeCap.Round)
    drawLine(color, Offset(x + s * 0.18f, y + s * 0.1f), Offset(x + s * 0.1f, groundY - jump * s * 1.2f), strokeWidth = max(2f, s * 0.13f), cap = StrokeCap.Round)
}

private fun DrawScope.drawCar(x: Float, groundY: Float, s: Float, color: Color, flip: Boolean, unit: Float) {
    val dir = if (flip) -1f else 1f
    // body
    drawRoundRect(color, Offset(x - s * 0.9f, groundY - s * 0.45f), Size(s * 1.8f, s * 0.42f), CornerRadius(s * 0.14f))
    // roof
    drawRoundRect(color.copy(alpha = 0.95f), Offset(x - s * 0.45f, groundY - s * 0.72f), Size(s * 0.95f, s * 0.32f), CornerRadius(s * 0.1f))
    // windows
    drawRoundRect(Color(0xFFB8E7FF).copy(alpha = 0.85f), Offset(x - s * 0.33f, groundY - s * 0.67f), Size(s * 0.33f, s * 0.2f), CornerRadius(s * 0.04f))
    drawRoundRect(Color(0xFFB8E7FF).copy(alpha = 0.85f), Offset(x + s * 0.05f, groundY - s * 0.67f), Size(s * 0.33f, s * 0.2f), CornerRadius(s * 0.04f))
    // wheels
    drawCircle(Color(0xFF14121A), s * 0.16f, Offset(x - s * 0.52f, groundY - s * 0.06f))
    drawCircle(Color(0xFF14121A), s * 0.16f, Offset(x + s * 0.52f, groundY - s * 0.06f))
    drawCircle(Color(0xFF8A8A98), s * 0.07f, Offset(x - s * 0.52f, groundY - s * 0.06f))
    drawCircle(Color(0xFF8A8A98), s * 0.07f, Offset(x + s * 0.52f, groundY - s * 0.06f))
    // lights
    val frontX = x + dir * s * 0.95f
    softGlow(Offset(frontX, groundY - s * 0.28f), s * 0.55f, Color(0xFFFFF2B0), 0.45f)
    drawCircle(Color(0xFFFFF2B0), max(1f, s * 0.07f), Offset(frontX, groundY - s * 0.28f))
    drawCircle(Color(0xFFFF5A5A), max(1f, s * 0.06f), Offset(x - dir * s * 0.92f, groundY - s * 0.28f))
}

private fun DrawScope.drawLeaf(x: Float, y: Float, s: Float, rot: Float, color: Color, vein: Color) {
    rotate(rot, Offset(x, y)) {
        val p = Path()
        p.moveTo(x - s, y)
        p.quadraticTo(x - s * 0.1f, y - s * 0.62f, x + s, y)
        p.quadraticTo(x - s * 0.1f, y + s * 0.62f, x - s, y)
        p.close()
        drawPath(p, color)
        drawLine(vein, Offset(x - s * 0.75f, y), Offset(x + s * 0.75f, y), strokeWidth = max(1f, s * 0.08f), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawPetal(x: Float, y: Float, s: Float, rot: Float, color: Color) {
    rotate(rot, Offset(x, y)) {
        drawOval(color.copy(alpha = 0.86f), Offset(x - s * 0.65f, y - s * 0.32f), Size(s * 1.3f, s * 0.64f))
        drawCircle(Color.White.copy(alpha = 0.25f), s * 0.2f, Offset(x - s * 0.1f, y - s * 0.08f))
    }
}

private fun DrawScope.drawSnowflake(x: Float, y: Float, s: Float, alpha: Float) {
    val c = Color.White.copy(alpha = alpha)
    for (i in 0..2) {
        val a = i * PI_F / 3f
        val dx = cf(a) * s
        val dy = sf(a) * s
        drawLine(c, Offset(x - dx, y - dy), Offset(x + dx, y + dy), strokeWidth = max(1f, s * 0.22f), cap = StrokeCap.Round)
    }
}

private const val PI_F = 3.1415927f

private fun DrawScope.drawMoon(cx: Float, cy: Float, r: Float, color: Color, glow: Color, unit: Float) {
    softGlow(Offset(cx, cy), r * 2.8f, glow, 0.38f)
    val outer = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
    val cut = Path().apply { addOval(Rect(cx - r * 0.35f, cy - r * 1.22f, cx + r * 1.45f, cy + r * 0.92f)) }
    val crescent = Path().apply {
        addPath(outer)
        op(this, cut, PathOperation.Difference)
    }
    drawPath(crescent, color)
    drawCircle(color.copy(alpha = 0.28f), r * 0.22f, Offset(cx - r * 0.28f, cy - r * 0.16f))
    drawCircle(color.copy(alpha = 0.2f), r * 0.14f, Offset(cx - r * 0.42f, cy + r * 0.2f))
}

private fun DrawScope.drawJellyfish(x: Float, y: Float, s: Float, t: Float, color: Color, unit: Float) {
    val pulse = 1f + 0.09f * sf(t * TAU * 2.2f + x * 0.01f)
    softGlow(Offset(x, y), s * 2.4f, color, 0.28f)
    val dome = Path()
    dome.moveTo(x - s * pulse, y)
    dome.cubicTo(x - s * pulse, y - s * 1.15f, x + s * pulse, y - s * 1.15f, x + s * pulse, y)
    dome.quadraticTo(x, y + s * 0.18f, x - s * pulse, y)
    dome.close()
    drawPath(dome, color.copy(alpha = 0.72f))
    for (i in -2..2) {
        val px = x + i * s * 0.32f
        val path = Path()
        path.moveTo(px, y + s * 0.08f)
        val sway = sf(t * TAU * 1.6f + i) * s * 0.22f
        path.cubicTo(px + sway, y + s * 0.55f, px - sway, y + s * 0.95f, px + sway * 0.7f, y + s * 1.45f)
        drawPath(path, color.copy(alpha = 0.5f), style = Stroke(max(1f, s * 0.09f), cap = StrokeCap.Round))
    }
    drawCircle(Color.White.copy(alpha = 0.35f), s * 0.24f, Offset(x - s * 0.28f, y - s * 0.48f))
}

private fun DrawScope.drawPalm(x: Float, baseY: Float, h: Float, t: Float, trunk: Color, leaf: Color, unit: Float) {
    val sway = sf(t * TAU * 0.7f + x * 0.01f) * h * 0.035f
    val topX = x + sway
    val topY = baseY - h
    val trunkPath = Path()
    trunkPath.moveTo(x - h * 0.035f, baseY)
    trunkPath.quadraticTo(x + sway * 0.5f - h * 0.02f, baseY - h * 0.5f, topX, topY)
    trunkPath.lineTo(topX + h * 0.045f, topY + h * 0.02f)
    trunkPath.quadraticTo(x + sway * 0.5f + h * 0.03f, baseY - h * 0.5f, x + h * 0.035f, baseY)
    trunkPath.close()
    drawPath(trunkPath, trunk)
    for (i in 0 until 6) {
        val a = -PI_F * 0.92f + i * (PI_F * 0.84f / 5f)
        val len = h * (0.36f + 0.05f * (i % 2))
        val flop = sf(t * TAU * 0.8f + i) * h * 0.025f
        val leafPath = Path()
        leafPath.moveTo(topX, topY)
        leafPath.quadraticTo(
            topX + cf(a) * len * 0.55f,
            topY + sf(a) * len * 0.55f - len * 0.12f,
            topX + cf(a) * len,
            topY + sf(a) * len + flop,
        )
        leafPath.quadraticTo(
            topX + cf(a) * len * 0.5f,
            topY + sf(a) * len * 0.5f + len * 0.07f,
            topX, topY,
        )
        drawPath(leafPath, leaf.copy(alpha = 0.9f))
    }
}

private fun DrawScope.drawBird(x: Float, y: Float, s: Float, flap: Float, color: Color) {
    val wing = 0.25f + 0.75f * flap
    val p = Path()
    p.moveTo(x - s, y + s * 0.25f * wing)
    p.quadraticTo(x - s * 0.4f, y - s * 0.25f * wing, x, y)
    p.quadraticTo(x + s * 0.4f, y - s * 0.25f * wing, x + s, y + s * 0.25f * wing)
    drawPath(p, color, style = Stroke(max(1f, s * 0.16f), cap = StrokeCap.Round))
}

private fun DrawScope.drawLantern(x: Float, y: Float, s: Float, t: Float, color: Color, glow: Color, unit: Float) {
    val flick = 0.9f + 0.1f * sf(t * TAU * 3f + x * 0.02f)
    softGlow(Offset(x, y), s * 2.3f, glow, 0.34f * flick)
    drawRoundRect(color.copy(alpha = 0.92f), Offset(x - s * 0.45f, y - s * 0.55f), Size(s * 0.9f, s * 1.1f), CornerRadius(s * 0.25f))
    drawRect(color.copy(alpha = 0.55f), Offset(x - s * 0.3f, y + s * 0.5f), Size(s * 0.6f, s * 0.12f))
    drawLine(Color(0xFF5A3A22).copy(alpha = 0.5f), Offset(x, y + s * 0.6f), Offset(x, y + s * 0.92f), strokeWidth = max(1f, s * 0.06f))
    drawCircle(Color(0xFFFFF2B0), s * 0.16f * flick, Offset(x, y))
}

private fun DrawScope.drawBook(x: Float, y: Float, s: Float, color: Color, page: Color) {
    val p = Path()
    p.moveTo(x - s, y)
    p.quadraticTo(x - s * 0.4f, y - s * 0.25f, x, y)
    p.quadraticTo(x + s * 0.4f, y - s * 0.25f, x + s, y)
    p.lineTo(x + s, y + s * 0.55f)
    p.quadraticTo(x + s * 0.4f, y + s * 0.3f, x, y + s * 0.55f)
    p.quadraticTo(x - s * 0.4f, y + s * 0.3f, x - s, y + s * 0.55f)
    p.close()
    drawPath(p, color)
    drawLine(page.copy(alpha = 0.7f), Offset(x, y + s * 0.08f), Offset(x, y + s * 0.5f), strokeWidth = max(1f, s * 0.08f))
}

private fun DrawScope.drawCitySkyline(baseY: Float, t: Float, building: Color, window: Color, unit: Float, seed: Int) {
    val w = size.width
    var x = -8f * unit
    var idx = 0
    while (x < w + 8f * unit) {
        val bw = (18f + 22f * hash01(seed + idx * 13)) * unit
        val bh = (35f + 75f * hash01(seed + idx * 31 + 3)) * unit
        val top = baseY - bh
        drawRect(building, Offset(x, top), Size(bw, bh))
        var wy = top + 8f * unit
        var row = 0
        while (wy < baseY - 8f * unit) {
            var wx = x + 5f * unit
            var col = 0
            while (wx < x + bw - 5f * unit) {
                val lit = hash01(seed + idx * 97 + row * 11 + col * 7 + (t * 4f).toInt() / 2) > 0.42f
                if (lit) {
                    drawRect(window.copy(alpha = 0.55f + 0.35f * hash01(idx + row + col)), Offset(wx, wy), Size(3.2f * unit, 4.2f * unit))
                }
                wx += 7f * unit
                col++
            }
            wy += 8.5f * unit
            row++
        }
        x += bw + 3f * unit
        idx++
    }
}

// ---- Main scene dispatcher ----
private fun DrawScope.drawThemeScene(
    theme: OrbKeyboardTheme,
    p: KeyboardPalette,
    t: Float,
    micBox: Boolean,
    appPalette: OrbAppPalette = OrbAppPalette.AURORA,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val u = w / 360f
    val ground = h
    val dark = p.keyText.luminance() > 0.5f
    val accent = p.accent
    val white = Color.White

    when (theme) {
        OrbKeyboardTheme.ORB -> {
            // Signature mic-box hero: deep brand glass, pearlescent orb and orbital ring.
            val brand = orbBrand(appPalette)
            softGlow(Offset(w * 0.78f, h * 0.46f), h * 0.95f, brand.end, 0.28f)
            softGlow(Offset(w * 0.18f, h * 0.25f), h * 0.8f, brand.mid, 0.22f)
            softGlow(Offset(w * 0.55f, h * 0.95f), h * 0.65f, brand.deep, 0.18f)
            drawStars(t, Color(0xFFEAF6FF), if (micBox) 18 else 36, u)
            // layered aurora curtains sweeping bottom-left to top-right
            for (i in 0 until 3) {
                val baseY = h * (0.94f - i * 0.14f)
                val phase = t * TAU * 0.7f + i * 1.9f
                val path = Path()
                path.moveTo(-w * 0.08f, baseY + sf(phase) * h * 0.05f)
                val steps = 28
                for (st in 1..steps) {
                    val x = w * st / steps
                    val p0 = st / steps.toFloat()
                    val y = baseY - p0 * h * 0.18f + sf(phase + p0 * 5.2f) * h * 0.05f
                    path.lineTo(x, y)
                }
                val ribbon = listOf(brand.mid, brand.end, brand.start)[i]
                drawPath(path, ribbon.copy(alpha = 0.24f - i * 0.04f), style = Stroke((7f - i) * u, cap = StrokeCap.Round))
                drawPath(path, Color.White.copy(alpha = 0.20f), style = Stroke(max(1f, 1.1f * u), cap = StrokeCap.Round))
            }
            // pearlescent glass orb on the right with orbital halo
            val ox = w * 0.80f
            val oy = h * 0.48f
            val orbPulse = 1f + 0.035f * sf(t * TAU * 2f)
            val orbR = h * (if (micBox) 0.20f else 0.12f) * orbPulse
            softGlow(Offset(ox, oy), orbR * 3.6f, brand.mid, 0.30f)
            rotate(-16f + sf(t * TAU * 0.5f) * 5f, Offset(ox, oy)) {
                drawOval(
                    brand.start.copy(alpha = 0.45f),
                    Offset(ox - orbR * 2.35f, oy - orbR * 0.55f),
                    Size(orbR * 4.7f, orbR * 1.1f),
                    style = Stroke(max(1f, 1.3f * u)),
                )
                drawCircle(brand.warmStart, max(1.2f, orbR * 0.16f), Offset(ox + orbR * 2.2f, oy - orbR * 0.35f))
            }
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF8FEFF), brand.start, brand.end, brand.deep,
                    ),
                    center = Offset(ox - orbR * 0.38f, oy - orbR * 0.42f),
                    radius = orbR * 1.9f,
                ),
                orbR,
                Offset(ox, oy),
            )
            drawCircle(Color.White.copy(alpha = 0.30f), orbR * 0.28f, Offset(ox - orbR * 0.34f, oy - orbR * 0.38f))
            drawCircle(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.6f), Color.Transparent, Color.Black.copy(alpha = 0.16f)),
                    start = Offset(ox - orbR, oy - orbR),
                    end = Offset(ox + orbR, oy + orbR),
                ),
                orbR,
                Offset(ox, oy),
                style = Stroke(max(1f, 1.4f * u)),
            )
            // floating glassy particles
            for (i in 0 until 10) {
                val px = w * (0.08f + 0.84f * hash01(i + 13)) + sf(t * TAU + i) * 7f * u
                val py = h * (0.14f + 0.72f * hash01(i + 57)) + cf(t * TAU * 0.7f + i * 1.3f) * 5f * u
                val r = (1.1f + 1.8f * hash01(i + 5)) * u
                val glowA = 0.35f + 0.35f * (0.5f + 0.5f * sf(t * TAU * 1.4f + i))
                softGlow(Offset(px, py), r * 4f, brand.mid, glowA * 0.6f)
                drawCircle(brand.start.copy(alpha = glowA), r, Offset(px, py))
            }
        }

        OrbKeyboardTheme.SAND -> {
            softGlow(Offset(w * 0.76f, h * 0.34f), h * 0.9f, Color(0xFFFFB347), 0.42f)
            drawCircle(Color(0xFFFFE0A0), h * 0.14f, Offset(w * 0.76f, h * 0.34f))
            drawStars(t, Color(0xFFFFE8C4), if (micBox) 5 else 16, u, h * 0.55f)
            val dune1 = Path()
            dune1.moveTo(0f, h)
            dune1.lineTo(0f, h * 0.72f)
            for (s in 0..20) {
                val x = w * s / 20f
                dune1.lineTo(x, h * 0.72f + sf(x / w * 3.4f + 0.8f) * h * 0.045f)
            }
            dune1.lineTo(w, h); dune1.close()
            drawPath(dune1, Color(0xFF8A4B2E).copy(alpha = 0.72f))
            drawHills(Color(0xFF5E2E22).copy(alpha = 0.85f), h * 0.86f, h * 0.025f, t * 0.4f, u, 0.7f)
            // camel silhouette walking back and forth across the dunes (clean v0.3 shape,
            // individually stepping legs, mirrored when walking left)
            val camelPose = patrol(t, 0.55f, 0.05f)
            val camelBase = h * 0.925f
            val cs = 14f * u
            val camelMargin = cs * 1.45f
            val camelX = camelMargin + camelPose.progress * (w - camelMargin * 2f)
            val bob = sf(t * TAU * 4f) * cs * 0.035f
            val cc = Color(0xFF2A1515)
            val stride = t * TAU * 3.2f
            drawOval(Color.Black.copy(alpha = 0.16f), Offset(camelX - cs * 1.05f, camelBase + cs * 0.02f), Size(cs * 2.1f, cs * 0.2f))
            scale(scaleX = camelPose.direction, scaleY = 1f, pivot = Offset(camelX, camelBase)) {
                // body with two humps (compact original silhouette)
                drawOval(cc, Offset(camelX - cs * 0.7f, camelBase - cs * 1.05f + bob), Size(cs * 1.4f, cs * 0.58f))
                drawCircle(cc, cs * 0.28f, Offset(camelX - cs * 0.12f, camelBase - cs * 1.28f + bob))
                drawCircle(cc, cs * 0.24f, Offset(camelX + cs * 0.22f, camelBase - cs * 1.22f + bob))
                // neck + head with a gentle walk nod
                val headBob = sf(t * TAU * 3.2f + 0.8f) * cs * 0.045f
                drawLine(cc, Offset(camelX + cs * 0.56f, camelBase - cs * 0.92f + bob), Offset(camelX + cs * 0.8f, camelBase - cs * 1.3f + headBob), strokeWidth = cs * 0.22f, cap = StrokeCap.Round)
                drawOval(cc, Offset(camelX + cs * 0.7f, camelBase - cs * 1.44f + headBob), Size(cs * 0.42f, cs * 0.24f))
                // four legs stepping one after another (diagonal gait, no long stray strokes)
                val legOffsets = listOf(-0.48f, -0.28f, 0.18f, 0.38f)
                legOffsets.forEachIndexed { idx, off ->
                    val phase = stride + idx * 1.45f
                    val swing = sf(phase) * cs * 0.11f
                    val lift = max(0f, -cf(phase)) * cs * 0.10f
                    drawLine(
                        cc,
                        Offset(camelX + off * cs, camelBase - cs * 0.62f + bob),
                        Offset(camelX + off * cs + swing, camelBase - lift),
                        strokeWidth = cs * 0.16f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            // drifting sand motes
            for (i in 0 until if (micBox) 8 else 18) {
                val px = frac(t * (0.08f + 0.06f * hash01(i + 3)) + hash01(i + 11)) * (w + 20f * u) - 10f * u
                val py = h * (0.5f + 0.4f * hash01(i + 29)) + sf(t * TAU * 1.2f + i) * 3f * u
                drawCircle(Color(0xFFFFD9A0).copy(alpha = 0.25f), (0.8f + 1.2f * hash01(i + 7)) * u, Offset(px, py))
            }
        }

        OrbKeyboardTheme.MEADOW -> {
            val sky = Color(0xFF8FD3FF)
            softGlow(Offset(w * 0.16f, h * 0.22f), h * 0.7f, Color(0xFFFFF2A8), 0.45f)
            drawCircle(Color(0xFFFFF0A0), h * 0.11f, Offset(w * 0.16f, h * 0.22f))
            for (i in 0 until if (micBox) 3 else 5) {
                val cx = frac(t * 0.06f + i * 0.27f) * (w + 120f * u) - 60f * u
                drawCloud(cx, h * (0.18f + 0.1f * (i % 2)), (22f + 8f * (i % 3)) * u, white, 0.62f)
            }
            drawHills(Color(0xFF8FD07A).copy(alpha = 0.85f), h * 0.68f, h * 0.035f, t * 0.6f, u, 0.4f)
            drawHills(Color(0xFF5FB25B), h * 0.78f, h * 0.03f, t * 0.6f + 1.4f, u, 1.3f)
            // grass
            val grassColor = Color(0xFF3D8B43)
            for (i in 0 until if (micBox) 28 else 50) {
                val gx = w * hash01(i + 33)
                val gh = (5f + 7f * hash01(i + 71)) * u
                val sway = sf(t * TAU * 2.2f + i * 0.7f) * 2.4f * u
                drawLine(grassColor, Offset(gx, ground), Offset(gx + sway, ground - gh), strokeWidth = max(1f, 1.5f * u), cap = StrokeCap.Round)
            }
            // flowers
            for (i in 0 until 8) {
                val fx = w * hash01(i + 181)
                val fy = ground - (7f + 8f * hash01(i + 21)) * u
                drawCircle(listOf(Color(0xFFFFD166), Color(0xFFFF8FB1), white)[i % 3], 1.8f * u, Offset(fx, fy))
            }
            // cows
            val cowBody = Color(0xFFF8F3EA)
            val cowSpot = Color(0xFF3A2E2A)
            val horn = Color(0xFFE6D3A3)
            val cowS = 28f * u
            val cowPose1 = patrol(t, 0.42f, 0.10f)
            val cowPose2 = patrol(t, 0.36f, 0.58f)
            val cowMargin = 32f * u
            val x1 = cowMargin + cowPose1.progress * (w - cowMargin * 2f)
            drawCow(x1, ground - 1f * u, cowS, t, facingLeft = cowPose1.direction < 0f, body = cowBody, spot = cowSpot, horn = horn, unit = u)
            val x2 = cowMargin + cowPose2.progress * (w - cowMargin * 2f)
            drawCow(x2, ground - 1f * u, cowS * 0.88f, t + 0.4f, facingLeft = cowPose2.direction < 0f, body = Color(0xFFF3E7D6), spot = Color(0xFF6A4A35), horn = horn, unit = u)
            // butterflies
            for (i in 0 until 3) {
                val bx = w * (0.2f + 0.55f * hash01(i + 91)) + sf(t * TAU * 0.7f + i * 2f) * 28f * u
                val by = h * 0.42f + cf(t * TAU * 0.9f + i * 1.4f) * 14f * u
                drawButterfly(bx, by, 6f * u, t + i * 0.2f, Color(0xFFFFD166), Color(0xFFFF8FB1))
            }
        }

        OrbKeyboardTheme.CAMPFIRE -> {
            drawStars(t, Color(0xFFFFE7C4), if (micBox) 8 else 24, u, h * 0.7f)
            drawPine(w * 0.08f, ground, h * 0.78f, 46f * u, Color(0xFF0E1613))
            drawPine(w * 0.92f, ground, h * 0.9f, 52f * u, Color(0xFF0B100F))
            if (!micBox) {
                drawPine(w * 0.25f, ground, h * 0.5f, 38f * u, Color(0xFF101A16))
                drawPine(w * 0.75f, ground, h * 0.55f, 40f * u, Color(0xFF0D1512))
            }
            val fcx = w * 0.5f
            val fbase = ground
            softGlow(Offset(fcx, fbase - h * 0.18f), h * 0.65f, Color(0xFFFF7A2F), 0.4f)
            drawRect(Color(0xFF2A1B15), Offset(fcx - 22f * u, fbase - 4f * u), Size(44f * u, 4f * u))
            // logs
            drawLine(Color(0xFF3D2A1D), Offset(fcx - 20f * u, fbase - 3f * u), Offset(fcx + 16f * u, fbase - 8f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            drawLine(Color(0xFF4A3221), Offset(fcx - 16f * u, fbase - 8f * u), Offset(fcx + 20f * u, fbase - 3f * u), strokeWidth = 5f * u, cap = StrokeCap.Round)
            val flameH = if (micBox) min(h * 0.68f, 46f * u) else min(h * 0.42f, 120f * u)
            drawFlame(fcx, fbase - 2f * u, 34f * u, flameH, t, 1, Color(0xFFFF4D2A), Color(0xFFFF9F2F), Color(0xFFFFE08A))
            drawFlame(fcx - 14f * u, fbase - 1f * u, 18f * u, flameH * 0.6f, t, 3, Color(0xFFFF5A2F), Color(0xFFFFB347), Color(0xFFFFF0A8))
            drawFlame(fcx + 15f * u, fbase - 1f * u, 16f * u, flameH * 0.55f, t, 7, Color(0xFFFF5A2F), Color(0xFFFFB347), Color(0xFFFFF0A8))
            if (micBox) {
                drawFlame(w * 0.06f, fbase, 16f * u, flameH * 0.46f, t, 11, Color(0xFFFF4D2A), Color(0xFFFF9F2F), Color(0xFFFFE08A))
                drawFlame(w * 0.94f, fbase, 16f * u, flameH * 0.42f, t, 13, Color(0xFFFF4D2A), Color(0xFFFF9F2F), Color(0xFFFFE08A))
            }
            for (i in 0 until if (micBox) 12 else 26) {
                val life = frac(t * (0.35f + 0.25f * hash01(i + 5)) + hash01(i + 19))
                val ex = fcx + (hash01(i + 41) - 0.5f) * 70f * u * (0.4f + life) + sf(t * TAU * 1.5f + i) * 5f * u
                val ey = fbase - life * h * 0.85f
                val ea = (1f - life) * 0.85f
                drawEmber(ex, ey, max(1f, (1f + 1.5f * hash01(i + 3)) * u), Color(0xFFFFB347).copy(alpha = ea))
            }
            for (i in 0 until 3) {
                val sy = fbase - flameH * (0.8f + i * 0.28f)
                val sx = fcx + sf(t * TAU * 0.5f + i) * 10f * u
                drawCircle(Color(0xFF8F7B72).copy(alpha = 0.10f), (10f + i * 4f) * u, Offset(sx, sy))
            }
        }

        OrbKeyboardTheme.AQUARIUM -> {
            // light rays
            for (i in 0 until 4) {
                val x = w * (0.12f + i * 0.25f)
                val pth = Path()
                pth.moveTo(x, 0f)
                pth.lineTo(x + 18f * u, 0f)
                pth.lineTo(x + 78f * u, h)
                pth.lineTo(x + 34f * u, h)
                pth.close()
                drawPath(pth, Color.White.copy(alpha = 0.055f))
            }
            drawWaveBand(h * 0.12f, 3f * u, t * TAU * 1.2f, Color.White.copy(alpha = 0.14f), stroke = true, strokeWidth = 1.5f * u)
            // sand
            val sand = Path()
            sand.moveTo(0f, h)
            sand.lineTo(0f, h - 8f * u)
            for (s in 0..18) {
                val x = w * s / 18f
                sand.lineTo(x, h - 8f * u - 4f * u * sf(x / w * TAU * 2f + 0.5f))
            }
            sand.lineTo(w, h)
            sand.close()
            drawPath(sand, Color(0xFFD8C28A).copy(alpha = 0.78f))
            for (i in 0 until 6) {
                drawCircle(Color(0xFFB7A06C).copy(alpha = 0.65f), (2f + 2f * hash01(i + 7)) * u, Offset(w * hash01(i + 11), h - 5f * u * hash01(i + 3) - 2f * u))
            }
            // seaweed
            drawSeaweed(w * 0.07f, h - 4f * u, 36f * u, t, Color(0xFF1D8A73), 1, u)
            drawSeaweed(w * 0.11f, h - 4f * u, 28f * u, t, Color(0xFF2EB88A), 2, u)
            drawSeaweed(w * 0.93f, h - 4f * u, 42f * u, t, Color(0xFF1D8A73), 3, u)
            drawSeaweed(w * 0.88f, h - 4f * u, 26f * u, t, Color(0xFF2EB88A), 4, u)
            // fish
            val colors = listOf(Color(0xFFFF9F43), Color(0xFF4DE1D0), Color(0xFFFFD166), Color(0xFFFF6B9A), Color(0xFF7FD8FF))
            val nFish = if (micBox) 4 else 8
            for (i in 0 until nFish) {
                val speed = 0.14f + 0.05f * (i % 3)
                val dirLeft = i % 2 == 0
                val fxRaw = frac(t * speed * (if (dirLeft) -1f else 1f) + hash01(i + 31))
                val fx = fxRaw * (w + 100f * u) - 50f * u
                val fy = h * (0.2f + 0.56f * hash01(i + 67)) + sf(t * TAU * 1.5f + i) * 4f * u
                val fs = (12f + 7f * hash01(i + 9)) * u * if (micBox) 0.95f else 1.15f
                drawFish(fx, fy, fs, t + i * 0.3f, colors[i % colors.size].copy(alpha = 0.86f), flip = dirLeft, unit = u)
            }
            // bubbles
            for (i in 0 until if (micBox) 10 else 22) {
                val life = frac(t * (0.25f + 0.2f * hash01(i + 13)) + hash01(i + 29))
                val bx = w * hash01(i + 53) + sf(life * TAU + i) * 4f * u
                val by = h * (1.02f - life * 0.96f)
                val fade = (1f - life).coerceIn(0f, 1f).let { (it * 8f).coerceAtMost(1f) }
                drawBubble(bx, by, (1.5f + 2.2f * hash01(i + 3)) * u, 0.55f * fade)
            }
        }

        OrbKeyboardTheme.CITY -> {
            softGlow(Offset(w * 0.82f, h * 0.16f), h * 0.55f, Color(0xFFFFB347), 0.25f)
            drawMoon(w * 0.85f, h * 0.16f, 9f * u, Color(0xFFFFE7B0), Color(0xFFFFE7B0), u)
            drawStars(t, white, if (micBox) 6 else 20, u, h * 0.45f)
            val skylineBase = h * (0.82f)
            drawCitySkyline(skylineBase, t, Color(0xFF130D24).copy(alpha = 0.92f), Color(0xFFFFD166), u, 11)
            // road
            drawRect(Color(0xFF1C1630), Offset(0f, skylineBase), Size(w, h - skylineBase))
            drawRect(Color(0xFFFFB347).copy(alpha = 0.4f), Offset(0f, skylineBase), Size(w, 1.2f * u))
            val dashShift = (t * 8f) % 1f
            var dx = -40f * u + dashShift * 40f * u
            while (dx < w) {
                drawRoundRect(Color(0xFFFFE7A8).copy(alpha = 0.55f), Offset(dx, skylineBase + (h - skylineBase) * 0.5f), Size(18f * u, 1.6f * u), CornerRadius(1f * u))
                dx += 40f * u
            }
            // cars
            val carColors = listOf(Color(0xFFFF6B6B), Color(0xFF4DE1D0), Color(0xFFFFD166), Color(0xFF7C5CFF))
            val nCars = if (micBox) 2 else 4
            for (i in 0 until nCars) {
                val dirLeft = i % 2 == 0
                val cx = frac(t * (0.22f + 0.06f * i) * (if (dirLeft) -1f else 1f) + hash01(i + 17)) * (w + 120f * u) - 60f * u
                val cy = skylineBase + (h - skylineBase) * (if (dirLeft) 0.7f else 0.9f)
                drawCar(cx, cy, (10f + 3f * (i % 2)) * u, carColors[i % carColors.size].copy(alpha = 0.9f), flip = dirLeft, unit = u)
            }
            for (i in 0 until 3) {
                val lx = w * (0.18f + i * 0.32f)
                softGlow(Offset(lx, skylineBase - 10f * u), 16f * u, Color(0xFFFFD166), 0.22f)
                drawLine(Color(0xFF5B4B78), Offset(lx, skylineBase), Offset(lx, skylineBase - 16f * u), strokeWidth = 1.5f * u)
                drawCircle(Color(0xFFFFE7A8), 2f * u, Offset(lx, skylineBase - 16f * u))
            }
        }

        OrbKeyboardTheme.CAT -> {
            softGlow(Offset(w * 0.2f, h * 0.25f), h * 0.65f, Color(0xFFFFC38A), 0.30f)
            // window / sun shape
            drawCircle(Color(0xFFFFE0B2).copy(alpha = 0.35f), 18f * u, Offset(w * 0.18f, h * 0.25f))
            // cozy rug/floor
            drawOval(Color(0xFF3C2030).copy(alpha = 0.55f), Offset(w * 0.12f, h - 10f * u), Size(w * 0.76f, 16f * u))
            // yarn ball
            val yarnX = w * 0.76f
            val yarnY = h - 9f * u
            drawCircle(Color(0xFFFFB08A), 5.5f * u, Offset(yarnX, yarnY))
            drawArc(Color(0xFFD97A55).copy(alpha = 0.8f), -30f, 210f, false, Offset(yarnX - 5.5f * u, yarnY - 5.5f * u), Size(11f * u, 11f * u), style = Stroke(1.1f * u))
            // jumping cat
            val cycle = frac(t * 0.65f + 0.05f)
            val jump = 0.75f * abs(sf(cycle * PI_F)) * (if (micBox) 0.72f else 1f)
            val catX = -28f * u + cycle * (w + 56f * u)
            val catS = 20f * u
            drawCat(catX, h - 10f * u, catS, cycle, jump, Color(0xFF24131E), Color(0xFFFFE08A))
            // butterfly
            val butterflyPose = patrol(t, 0.55f, 0.15f)
            val bx = w * (0.25f + 0.5f * butterflyPose.progress)
            val by = h * 0.42f + sf(t * TAU * 2f) * 8f * u
            drawButterfly(bx, by, 5.5f * u, t, Color(0xFFFFD166), Color(0xFFFF8FB1))
            // paw prints drifting
            for (i in 0 until 4) {
                val px = frac(t * 0.05f + i * 0.27f) * (w + 24f * u) - 12f * u
                val py = h * (0.32f + 0.5f * hash01(i + 9)) + sf(t * TAU + i) * 3f * u
                val a = 0.13f * (0.5f + 0.5f * sf(t * TAU + i))
                drawCircle(Color(0xFFFFE0D6).copy(alpha = a), 2.6f * u, Offset(px, py))
                for (k in 0..2) {
                    drawCircle(Color(0xFFFFE0D6).copy(alpha = a), 1.1f * u, Offset(px - 2.2f * u + k * 2.2f * u, py - 2.8f * u))
                }
            }
        }

        OrbKeyboardTheme.RAIN -> {
            val flash = if (frac(t * 2.0f) < 0.03f) 1f - frac(t * 2.0f) / 0.03f else 0f
            if (flash > 0f) drawRect(Color.White.copy(alpha = 0.12f * flash))
            // clouds top
            for (i in 0 until 4) {
                drawCloud(w * (0.12f + i * 0.28f), h * 0.12f + (i % 2) * 4f * u, 28f * u, Color(0xFF6C8095), 0.45f)
            }
            // rain streaks
            for (i in 0 until if (micBox) 26 else 64) {
                val speed = 0.8f + 0.5f * hash01(i + 3)
                val life = frac(t * speed + hash01(i + 17))
                val x = w * hash01(i + 43) + life * 16f * u
                val y = -10f * u + life * (h + 20f * u)
                val len = (5f + 7f * hash01(i + 23)) * u
                drawLine(Color(0xFFB8D8F0).copy(alpha = 0.18f + 0.25f * hash01(i + 7)), Offset(x, y), Offset(x - len * 0.3f, y + len), strokeWidth = 1.1f * u, cap = StrokeCap.Round)
            }
            // droplets sliding down glass
            for (i in 0 until if (micBox) 7 else 16) {
                val x = w * hash01(i + 71)
                val life = frac(t * (0.08f + 0.05f * hash01(i + 13)) + hash01(i + 37))
                val y = h * (0.12f + 0.82f * life)
                val r = (1.8f + 2.3f * hash01(i + 5)) * u
                drawLine(Color(0xFFBFE2FF).copy(alpha = 0.16f), Offset(x, y - r * 5f), Offset(x, y), strokeWidth = r * 0.8f, cap = StrokeCap.Round)
                drawCircle(Color(0xFFCFE9FF).copy(alpha = 0.45f), r, Offset(x, y))
                drawCircle(white.copy(alpha = 0.65f), r * 0.3f, Offset(x - r * 0.25f, y - r * 0.3f))
            }
            // ripples
            for (i in 0 until 4) {
                val life = frac(t * 0.9f + i * 0.25f)
                val rx = w * (0.2f + i * 0.18f)
                val ry = h * 0.88f
                drawOval(Color(0xFFCFE9FF).copy(alpha = (1f - life) * 0.35f), Offset(rx - life * 14f * u, ry - life * 4f * u), Size(life * 28f * u, life * 8f * u), style = Stroke(1.2f * u))
            }
        }

        OrbKeyboardTheme.AUTUMN -> {
            softGlow(Offset(w * 0.78f, h * 0.22f), h * 0.65f, Color(0xFFFFB347), 0.36f)
            drawHills(Color(0xFF6E3D24).copy(alpha = 0.65f), h * 0.7f, h * 0.03f, t * 0.5f, u, 0.6f)
            drawHills(Color(0xFF4B2818).copy(alpha = 0.8f), h * 0.8f, h * 0.025f, t * 0.5f + 1.1f, u, 1.4f)
            // branch silhouette
            val branch = Path()
            branch.moveTo(0f, h * 0.2f)
            branch.cubicTo(w * 0.1f, h * 0.22f, w * 0.17f, h * 0.12f, w * 0.28f, h * 0.15f)
            drawPath(branch, Color(0xFF2E1A12), style = Stroke(3f * u, cap = StrokeCap.Round))
            val colors = listOf(Color(0xFFFFB347), Color(0xFFE76F2E), Color(0xFFFFD166), Color(0xFFC84B31))
            for (i in 0 until if (micBox) 10 else 24) {
                val speed = 0.22f + 0.2f * hash01(i + 5)
                val life = frac(t * speed + hash01(i + 17))
                val x = w * hash01(i + 29) + sf(life * TAU * 1.5f + i) * 14f * u + life * 20f * u
                val y = -12f * u + life * (h + 24f * u)
                val s = (3.8f + 2.8f * hash01(i + 7)) * u
                drawLeaf(x, y, s, life * 360f + i * 45f, colors[i % colors.size].copy(alpha = 0.75f), Color(0xFF6E3D24).copy(alpha = 0.5f))
            }
            // wind streaks
            for (i in 0 until 3) {
                val wy = h * (0.35f + i * 0.16f)
                val wx = -w * 0.4f + frac(t * 0.6f + i * 0.3f) * w * 1.6f
                drawLine(Color(0xFFFFE0B2).copy(alpha = 0.12f), Offset(wx, wy), Offset(wx + 60f * u, wy - 5f * u), strokeWidth = 1.4f * u, cap = StrokeCap.Round)
            }
        }

        OrbKeyboardTheme.SAKURA -> {
            softGlow(Offset(w * 0.2f, h * 0.2f), h * 0.65f, Color(0xFFFFD0E0), 0.5f)
            drawCircle(Color(0xFFFFF5F8).copy(alpha = 0.55f), 18f * u, Offset(w * 0.18f, h * 0.22f))
            drawMountain(Color(0xFFD9A7C0).copy(alpha = 0.35f), h * 0.82f, w * 0.78f, h * 0.52f, w * 0.24f)
            drawMountain(Color(0xFFC08CA8).copy(alpha = 0.3f), h * 0.84f, w * 0.32f, h * 0.6f, w * 0.18f)
            // branch
            val branch = Path()
            branch.moveTo(w, h * 0.08f)
            branch.cubicTo(w * 0.86f, h * 0.15f, w * 0.78f, h * 0.04f, w * 0.62f, h * 0.18f)
            branch.cubicTo(w * 0.55f, h * 0.22f, w * 0.48f, h * 0.2f, w * 0.42f, h * 0.25f)
            drawPath(branch, Color(0xFF5A3648), style = Stroke(2.6f * u, cap = StrokeCap.Round))
            for (i in 0 until 10) {
                val bx = w * (0.48f + 0.05f * i) + sf(i * 2f) * 5f * u
                val by = h * (0.12f + 0.018f * i) + cf(i * 1.7f) * 6f * u
                for (k in 0..4) {
                    val a = k * TAU / 5f
                    drawCircle(Color(0xFFFF8FB1).copy(alpha = 0.8f), 2.7f * u, Offset(bx + cf(a) * 2.8f * u, by + sf(a) * 2.8f * u))
                }
                drawCircle(Color(0xFFFFE08A), 1.3f * u, Offset(bx, by))
            }
            // falling petals
            for (i in 0 until if (micBox) 14 else 34) {
                val speed = 0.16f + 0.16f * hash01(i + 5)
                val life = frac(t * speed + hash01(i + 23))
                val x = w * hash01(i + 37) + sf(life * TAU * 2f + i) * 16f * u
                val y = -8f * u + life * (h + 16f * u)
                val s = (2.6f + 2.2f * hash01(i + 11)) * u
                drawPetal(x, y, s, life * 280f + i * 53f, Color(0xFFFF9FBD).copy(alpha = 0.75f))
            }
        }

        OrbKeyboardTheme.OCEAN -> {
            softGlow(Offset(w * 0.5f, -h * 0.1f), h * 0.9f, Color(0xFF58D6FF), 0.22f)
            // god rays
            for (i in 0 until 5) {
                val x = w * (0.08f + i * 0.2f)
                val path = Path()
                path.moveTo(x, 0f)
                path.lineTo(x + 14f * u, 0f)
                path.lineTo(x + 78f * u + sf(t * TAU * 0.5f + i) * 10f * u, h)
                path.lineTo(x + 38f * u, h)
                path.close()
                drawPath(path, Color(0xFF9FE6FF).copy(alpha = 0.06f))
            }
            drawJellyfish(w * 0.18f, h * 0.42f, 10f * u, t, Color(0xFF8FE8FF), u)
            drawJellyfish(w * 0.82f, h * 0.62f, 8f * u, t + 0.4f, Color(0xFFB89CFF), u)
            if (!micBox) {
                drawJellyfish(w * 0.55f, h * 0.28f, 7f * u, t + 0.7f, Color(0xFF7DF9FF), u)
            }
            // fish silhouettes
            for (i in 0 until if (micBox) 3 else 7) {
                val left = i % 2 == 0
                val fx = frac(t * (0.05f + 0.03f * (i % 3)) * (if (left) -1f else 1f) + hash01(i + 41)) * (w + 80f * u) - 40f * u
                val fy = h * (0.25f + 0.55f * hash01(i + 17)) + sf(t * TAU + i) * 4f * u
                drawFish(fx, fy, (7f + 4f * hash01(i + 3)) * u, t + i, Color(0xFF2F7F9F).copy(alpha = 0.55f), flip = left, unit = u)
            }
            for (i in 0 until if (micBox) 10 else 24) {
                val life = frac(t * (0.12f + 0.1f * hash01(i + 13)) + hash01(i + 31))
                val bx = w * hash01(i + 53) + sf(life * TAU + i) * 5f * u
                val by = h * (1.02f - life * 0.95f)
                val fade = ((1f - life) * 8f).coerceIn(0f, 1f)
                drawBubble(bx, by, (1.2f + 1.8f * hash01(i + 3)) * u, 0.45f * fade)
            }
            drawWaveBand(h * 0.88f, 4f * u, t * TAU * 1.2f, Color(0xFF0A3556).copy(alpha = 0.45f))
        }

        OrbKeyboardTheme.GALAXY -> {
            softGlow(Offset(w * 0.25f, h * 0.35f), h * 0.75f, Color(0xFF7C4DFF), 0.35f)
            softGlow(Offset(w * 0.72f, h * 0.65f), h * 0.65f, Color(0xFFFF4D8D), 0.22f)
            softGlow(Offset(w * 0.52f, h * 0.4f), h * 0.5f, Color(0xFF4DE1D0), 0.12f)
            drawStars(t, white, if (micBox) 22 else 70, u)
            // ringed planet
            val px = w * 0.78f
            val py = h * 0.32f
            val pr = h * (if (micBox) 0.16f else 0.1f)
            softGlow(Offset(px, py), pr * 2.8f, Color(0xFFFFB86B), 0.22f)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFE0B2), Color(0xFFFF9F5A), Color(0xFF7C4DFF)),
                    center = Offset(px - pr * 0.35f, py - pr * 0.35f),
                    radius = pr * 1.7f,
                ),
                pr,
                Offset(px, py),
            )
            rotate(-22f, Offset(px, py)) {
                drawOval(
                    Color(0xFFFFD166).copy(alpha = 0.55f),
                    Offset(px - pr * 2.1f, py - pr * 0.42f),
                    Size(pr * 4.2f, pr * 0.84f),
                    style = Stroke(max(1.2f, pr * 0.14f)),
                )
            }
            // shooting star (long hidden gap between passes + sin fade in/out for a seamless loop)
            val life = frac(t * 0.9f + 0.15f)
            if (life < 0.35f) {
                val p = life / 0.35f
                val fade = sf(p * PI_F).coerceIn(0f, 1f)
                val sx = w * (0.1f + life * 1.5f)
                val sy = h * (0.12f + life * 0.55f)
                drawLine(Color.White.copy(alpha = fade * 0.9f), Offset(sx - 20f * u, sy - 9f * u), Offset(sx, sy), strokeWidth = 1.8f * u, cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = fade), 1.6f * u, Offset(sx, sy))
            }
            for (i in 0 until 3) {
                val a = t * TAU + i * 2.1f
                drawCircle(Color(0xFFFFE8A8).copy(alpha = 0.8f), 1.4f * u, Offset(px + cf(a) * pr * 2.4f, py + sf(a) * pr * 1.1f))
            }
        }

        OrbKeyboardTheme.AURORA -> {
            drawStars(t, white, if (micBox) 14 else 40, u, h * 0.7f)
            // aurora ribbons
            for (i in 0 until 4) {
                val baseY = h * (0.22f + i * 0.12f)
                val phase = t * TAU * (0.6f + i * 0.08f) + i
                val pth = Path()
                pth.moveTo(-w * 0.05f, baseY)
                val steps = 30
                for (s in 1..steps) {
                    val x = w * s / steps
                    val y = baseY + sf(phase + s * 0.28f) * h * 0.06f
                    pth.lineTo(x, y)
                }
                val c = listOf(Color(0xFF6BFFB8), Color(0xFF4DE1D0), Color(0xFF7C5CFF), Color(0xFFB8FF6B))[i]
                drawPath(pth, c.copy(alpha = 0.18f), style = Stroke(10f * u, cap = StrokeCap.Round))
                drawPath(pth, c.copy(alpha = 0.5f), style = Stroke(2.4f * u, cap = StrokeCap.Round))
            }
            drawMountain(Color(0xFF08151C), h * 0.9f, w * 0.2f, h * 0.62f, w * 0.26f)
            drawMountain(Color(0xFF0C1F28), h * 0.92f, w * 0.75f, h * 0.68f, w * 0.3f)
            drawHills(Color(0xFF102C32), h * 0.9f, h * 0.025f, t * 0.4f, u, 0.2f)
            for (i in 0 until 8) {
                val x = w * hash01(i + 27)
                val y = h * (0.3f + 0.5f * hash01(i + 9))
                drawCircle(Color.White.copy(alpha = 0.15f), 1.4f * u, Offset(x, y))
            }
        }

        OrbKeyboardTheme.FIREFLIES -> {
            drawPine(w * 0.08f, ground, h * 0.9f, 50f * u, Color(0xFF06140F))
            drawPine(w * 0.93f, ground, h * 1.0f, 56f * u, Color(0xFF05110D))
            if (!micBox) {
                drawPine(w * 0.26f, ground, h * 0.68f, 42f * u, Color(0xFF091C15))
                drawPine(w * 0.76f, ground, h * 0.72f, 46f * u, Color(0xFF081A13))
            }
            // tall grass
            for (i in 0 until 30) {
                val gx = w * hash01(i + 7)
                val gh = (9f + 10f * hash01(i + 19)) * u
                val sway = sf(t * TAU * 1.2f + i) * 3f * u
                drawLine(Color(0xFF0B2419), Offset(gx, ground), Offset(gx + sway, ground - gh), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            // fireflies
            for (i in 0 until if (micBox) 12 else 30) {
                val px = w * hash01(i + 31) + sf(t * TAU * (0.4f + 0.25f * hash01(i + 3)) + i) * 24f * u
                val py = h * (0.2f + 0.7f * hash01(i + 57)) + cf(t * TAU * 0.5f + i * 1.7f) * 18f * u
                val pulse = 0.5f + 0.5f * sf(t * TAU * (1.2f + hash01(i + 13)) + i)
                val r = (1.2f + 1.4f * hash01(i + 9)) * u
                softGlow(Offset(px, py), r * 6f, Color(0xFFE7FF7A), 0.30f * pulse)
                drawCircle(Color(0xFFF5FF9A).copy(alpha = 0.55f + 0.45f * pulse), r, Offset(px, py))
            }
        }

        OrbKeyboardTheme.SNOW -> {
            softGlow(Offset(w * 0.2f, h * 0.2f), h * 0.7f, Color.White, 0.28f)
            drawHills(Color(0xFFFFFFFF).copy(alpha = 0.65f), h * 0.82f, h * 0.025f, 0.3f, u, 0.3f)
            drawHills(Color(0xFFDDEEF8), h * 0.9f, h * 0.02f, 0.8f, u, 1.2f)
            drawPine(w * 0.1f, ground, h * 0.66f, 40f * u, Color(0xFF2D5A4A), snow = true)
            drawPine(w * 0.9f, ground, h * 0.78f, 46f * u, Color(0xFF244B3E), snow = true)
            // cozy cabin
            val cx = w * (if (micBox) 0.72f else 0.78f)
            val cy = h * 0.88f
            val cs = 16f * u
            drawRect(Color(0xFF6B4A3A), Offset(cx - cs * 0.6f, cy - cs * 0.65f), Size(cs * 1.2f, cs * 0.65f))
            val roof = Path()
            roof.moveTo(cx - cs * 0.8f, cy - cs * 0.62f)
            roof.lineTo(cx, cy - cs * 1.15f)
            roof.lineTo(cx + cs * 0.8f, cy - cs * 0.62f)
            roof.close()
            drawPath(roof, Color(0xFF3A2A2A))
            drawRect(Color.White.copy(alpha = 0.8f), Offset(cx - cs * 0.78f, cy - cs * 0.88f), Size(cs * 1.56f, cs * 0.16f))
            softGlow(Offset(cx, cy - cs * 0.4f), cs * 1.1f, Color(0xFFFFD166), 0.35f)
            drawRect(Color(0xFFFFD166), Offset(cx - cs * 0.18f, cy - cs * 0.5f), Size(cs * 0.36f, cs * 0.3f))
            // chimney smoke
            for (i in 0 until 3) {
                val life = frac(t * 0.4f + i * 0.3f)
                drawCircle(Color.White.copy(alpha = (1f - life) * 0.3f), (2f + life * 4f) * u, Offset(cx + cs * 0.35f + sf(life * 5f + i) * 3f * u, cy - cs * 1.05f - life * 14f * u))
            }
            // snowflakes
            for (i in 0 until if (micBox) 28 else 64) {
                val speed = 0.10f + 0.16f * hash01(i + 5)
                val life = frac(t * speed + hash01(i + 17))
                val x = w * hash01(i + 31) + sf(life * TAU * 2f + i) * 12f * u
                val y = -8f * u + life * (h + 16f * u)
                val s = (1.2f + 2.2f * hash01(i + 7)) * u
                if (i % 5 == 0) drawSnowflake(x, y, s * 1.7f, 0.55f) else drawCircle(Color.White.copy(alpha = 0.55f + 0.35f * hash01(i + 3)), s, Offset(x, y))
            }
        }

        OrbKeyboardTheme.ZEN -> {
            // sand ripples
            for (i in 0 until 7) {
                val y = h * (0.3f + i * 0.11f)
                val pth = Path()
                pth.moveTo(0f, y)
                var x = 0f
                while (x <= w) {
                    pth.lineTo(x, y + sf(x / w * TAU * 2.2f + i * 0.8f) * 2.2f * u)
                    x += 8f * u
                }
                drawPath(pth, Color(0xFFB9A77F).copy(alpha = 0.35f), style = Stroke(1.2f * u))
            }
            // pond
            val pondC = Offset(w * 0.55f, h * 0.72f)
            drawOval(Color(0xFF9CCBC2).copy(alpha = 0.72f), Offset(pondC.x - w * 0.3f, pondC.y - h * 0.16f), Size(w * 0.6f, h * 0.34f))
            drawOval(Color.White.copy(alpha = 0.25f), Offset(pondC.x - w * 0.24f, pondC.y - h * 0.12f), Size(w * 0.42f, h * 0.08f), style = Stroke(1.2f * u))
            // koi fish circling
            for (i in 0 until 2) {
                val a = t * TAU * (if (i == 0) 0.45f else -0.35f) + i * 2.4f
                val rx = w * (0.16f + i * 0.03f)
                val ry = h * (if (micBox) 0.09f else 0.10f)
                val fx = pondC.x + cf(a) * rx
                val fy = pondC.y + sf(a) * ry
                drawFish(fx, fy, (8f + i * 2f) * u, t + i, if (i == 0) Color(0xFFFF7A3D).copy(alpha = 0.9f) else Color.White.copy(alpha = 0.88f), flip = sf(a) < 0f, unit = u)
            }
            // lily pad + leaf
            val lx = pondC.x - w * 0.12f
            val ly = pondC.y + h * 0.05f
            drawOval(Color(0xFF5C9A63), Offset(lx - 7f * u, ly - 2.5f * u), Size(14f * u, 5f * u))
            drawCircle(Color(0xFFFFB7C5), 2.4f * u, Offset(lx + 2f * u, ly - 2f * u))
            // bamboo edges
            drawLine(Color(0xFF5F8F4E), Offset(w * 0.05f, h), Offset(w * 0.06f, 0f), strokeWidth = 3.5f * u)
            drawLine(Color(0xFF4F7B41), Offset(w * 0.09f, h), Offset(w * 0.085f, h * 0.2f), strokeWidth = 2.2f * u)
            for (i in 0 until 4) {
                val by = h * (0.15f + i * 0.22f)
                drawLine(Color(0xFF3F6636), Offset(w * 0.05f, by), Offset(w * 0.06f, by + 1f * u), strokeWidth = 4f * u)
            }
            // drifting leaf (glides back and forth without snapping)
            val leafPose = patrol(t, 0.32f, 0.2f)
            val leafX = w * (0.2f + 0.55f * leafPose.progress)
            val leafY = h * (0.18f + 0.12f * leafPose.progress) + sf(t * TAU * 0.8f) * 4f * u
            drawLeaf(leafX, leafY, 4.5f * u, sf(t * TAU * 0.35f) * 28f + 20f, Color(0xFFC85A2A).copy(alpha = 0.8f), Color(0xFF8A3A1A))
        }

        OrbKeyboardTheme.BEACH -> {
            softGlow(Offset(w * 0.78f, h * 0.24f), h * 0.75f, Color(0xFFFFF0A8), 0.45f)
            drawCircle(Color(0xFFFFF3B0), 13f * u, Offset(w * 0.78f, h * 0.24f))
            // sea waves
            drawWaveBand(h * 0.62f, 5f * u, t * TAU * 1.1f, Color(0xFF3FA8B8).copy(alpha = 0.35f))
            drawWaveBand(h * 0.72f, 5f * u, t * TAU * 1.3f + 1.2f, Color(0xFF2A8FA3).copy(alpha = 0.5f))
            drawWaveBand(h * 0.82f, 4f * u, t * TAU * 1.5f + 2.1f, Color(0xFF67C8D1).copy(alpha = 0.55f))
            for (i in 0 until 3) {
                val life = frac(t * 0.5f + i * 0.3f)
                val fade = sf(life * PI_F).coerceIn(0f, 1f)
                val wy = h * (0.78f + i * 0.04f)
                drawLine(Color.White.copy(alpha = 0.35f * fade), Offset(w * (0.1f + i * 0.25f) + life * 20f * u, wy), Offset(w * (0.1f + i * 0.25f) + 34f * u + life * 20f * u, wy), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            // sand
            drawRect(Color(0xFFF4D8A6).copy(alpha = 0.75f), Offset(0f, h * 0.9f), Size(w, h * 0.1f))
            // palm
            drawPalm(w * 0.12f, ground - 2f * u, h * (if (micBox) 0.9f else 0.52f), t, Color(0xFF3D2A1D), Color(0xFF2E8B57), u)
            // gulls
            for (i in 0 until 3) {
                val bx = w * (0.25f + 0.2f * i) + sf(t * TAU * 0.4f + i) * 26f * u
                val by = h * (0.24f + 0.05f * i)
                drawBird(bx, by, 7f * u, 0.5f + 0.5f * sf(t * TAU * 1.6f + i), Color(0xFF17384A).copy(alpha = 0.68f))
            }
        }

        OrbKeyboardTheme.COFFEE -> {
            softGlow(Offset(w * 0.75f, h * 0.4f), h * 0.7f, Color(0xFFE7A55C), 0.25f)
            // bokeh
            for (i in 0 until 8) {
                val bx = w * hash01(i + 9) + sf(t * TAU * 0.15f + i) * 6f * u
                val by = h * hash01(i + 27) + cf(t * TAU * 0.18f + i) * 4f * u
                drawCircle(Color(0xFFFFD9A0).copy(alpha = 0.09f), (6f + 10f * hash01(i + 3)) * u, Offset(bx, by))
            }
            // cup
            val cx = w * 0.78f
            val baseY = h * 0.9f
            val cs = 16f * u
            drawOval(Color(0xFF23150F).copy(alpha = 0.45f), Offset(cx - cs * 1.1f, baseY + 1f * u), Size(cs * 2.2f, cs * 0.32f))
            val cup = Path()
            cup.moveTo(cx - cs * 0.62f, baseY - cs * 0.85f)
            cup.lineTo(cx + cs * 0.62f, baseY - cs * 0.85f)
            cup.lineTo(cx + cs * 0.48f, baseY)
            cup.lineTo(cx - cs * 0.48f, baseY)
            cup.close()
            drawPath(cup, Color(0xFFF2E3D0))
            drawOval(Color(0xFF4A2A1A), Offset(cx - cs * 0.56f, baseY - cs * 0.95f), Size(cs * 1.12f, cs * 0.28f))
            drawArc(Color(0xFFF2E3D0), -80f, 200f, false, Offset(cx + cs * 0.42f, baseY - cs * 0.68f), Size(cs * 0.72f, cs * 0.66f), style = Stroke(2.4f * u, cap = StrokeCap.Round))
            // steam
            for (i in 0 until 3) {
                val path = Path()
                val sx = cx - cs * 0.3f + i * cs * 0.3f
                path.moveTo(sx, baseY - cs * 0.95f)
                for (s in 1..5) {
                    val p = s / 5f
                    val wig = sf(t * TAU * 0.8f + i * 1.7f + p * 4f) * 3f * u
                    path.lineTo(sx + wig, baseY - cs * (0.95f + p * 1.3f))
                }
                drawPath(path, Color.White.copy(alpha = 0.22f), style = Stroke(1.8f * u, cap = StrokeCap.Round))
            }
            // floating beans
            for (i in 0 until if (micBox) 5 else 10) {
                val bx = w * hash01(i + 41) + sf(t * TAU * 0.2f + i) * 10f * u
                val by = frac(t * 0.05f + hash01(i + 13)) * (h + 20f * u) - 10f * u
                drawOval(Color(0xFF6B4226).copy(alpha = 0.65f), Offset(bx - 2.4f * u, by - 1.5f * u), Size(4.8f * u, 3f * u))
                drawLine(Color(0xFF3D2415).copy(alpha = 0.65f), Offset(bx - 2f * u, by), Offset(bx + 2f * u, by), strokeWidth = 0.8f * u)
            }
        }

        OrbKeyboardTheme.NEON -> {
            softGlow(Offset(w * 0.78f, h * 0.32f), h * 0.7f, Color(0xFFFF3FD8), 0.28f)
            softGlow(Offset(w * 0.2f, h * 0.4f), h * 0.65f, Color(0xFF38F2FF), 0.20f)
            // neon sun
            val sunX = w * 0.72f
            val sunY = h * 0.34f
            val sr = h * (if (micBox) 0.2f else 0.12f)
            drawCircle(Color(0xFFFFD166).copy(alpha = 0.65f), sr, Offset(sunX, sunY))
            drawCircle(Color(0xFFFF3FD8).copy(alpha = 0.42f), sr * 1.25f, Offset(sunX, sunY), style = Stroke(1.5f * u))
            // perspective grid horizon
            val horizon = h * 0.62f
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFF3FD8).copy(alpha = 0.15f), Color.Transparent), startY = horizon, endY = h), Offset(0f, horizon), Size(w, h - horizon))
            val vp = Offset(w * 0.5f, horizon)
            for (i in -7..7) {
                drawLine(Color(0xFF38F2FF).copy(alpha = 0.40f), vp, Offset(w * 0.5f + i * w * 0.13f, h), strokeWidth = max(1f, 1.0f * u))
            }
            for (i in 0 until 6) {
                val z = frac(t * 0.4f + i / 6f)
                val y = horizon + (h - horizon) * (z * z)
                drawLine(Color(0xFFFF5FE0).copy(alpha = 0.45f), Offset(0f, y), Offset(w, y), strokeWidth = max(1f, 1.0f * u))
            }
            // scan lines / glitches
            for (i in 0 until 4) {
                val y = h * hash01(i + 77) + sf(t * TAU * 0.6f + i) * 6f * u
                drawLine(Color(0xFF38F2FF).copy(alpha = 0.12f), Offset(0f, y), Offset(w, y), strokeWidth = 0.8f * u)
            }
            // neon dots
            for (i in 0 until 8) {
                val px = w * hash01(i + 11)
                val py = h * hash01(i + 23)
                val a = 0.3f + 0.4f * (0.5f + 0.5f * sf(t * TAU * 2f + i))
                drawCircle(if (i % 2 == 0) Color(0xFFFF3FD8) else Color(0xFF38F2FF), 1.5f * u, Offset(px, py), alpha = a)
            }
        }

        OrbKeyboardTheme.INK -> {
            // wash mountains/waves
            drawMountain(Color(0xFF2B2520).copy(alpha = 0.16f), h * 0.88f, w * 0.22f, h * 0.48f, w * 0.32f)
            drawMountain(Color(0xFF2B2520).copy(alpha = 0.10f), h * 0.9f, w * 0.74f, h * 0.55f, w * 0.28f)
            drawHills(Color(0xFF2B2520).copy(alpha = 0.09f), h * 0.86f, h * 0.025f, t * 0.4f, u, 0.3f)
            // brush strokes
            for (i in 0 until 4) {
                val y = h * (0.28f + i * 0.16f)
                val phase = t * TAU * 0.25f + i * 1.2f
                val pth = Path()
                val x0 = w * (0.08f + 0.1f * i)
                pth.moveTo(x0, y)
                pth.cubicTo(x0 + w * 0.18f, y - 8f * u + sf(phase) * 4f * u, x0 + w * 0.32f, y + 9f * u, x0 + w * 0.5f, y + sf(phase * 1.3f) * 3f * u)
                drawPath(pth, Color(0xFF2B2520).copy(alpha = 0.24f), style = Stroke((1.8f + i * 0.6f) * u, cap = StrokeCap.Round))
            }
            // ink drop ripple
            val life = frac(t * 0.5f)
            val dx = w * 0.75f
            val dy = h * 0.6f
            for (i in 0 until 3) {
                val l = frac(life + i * 0.22f)
                drawCircle(Color(0xFF2B2520).copy(alpha = (1f - l) * 0.22f), l * 18f * u, Offset(dx, dy), style = Stroke(1.5f * u))
            }
            // red seal
            val sx = w * 0.88f
            val sy = h * 0.24f
            drawRoundRect(Color(0xFFA8322A).copy(alpha = 0.82f), Offset(sx - 7f * u, sy - 7f * u), Size(14f * u, 14f * u), CornerRadius(2f * u))
            drawRect(Color(0xFFFFFCF5), Offset(sx - 3.5f * u, sy - 4f * u), Size(7f * u, 8f * u), alpha = 0.75f)
            drawLine(Color(0xFFA8322A), Offset(sx - 1.8f * u, sy - 2.5f * u), Offset(sx + 1.8f * u, sy - 2.5f * u), strokeWidth = 1.1f * u)
            drawLine(Color(0xFFA8322A), Offset(sx, sy - 3.5f * u), Offset(sx, sy + 3f * u), strokeWidth = 1.1f * u)
            // floating ink dots
            for (i in 0 until 8) {
                val px = w * hash01(i + 31) + sf(t * TAU * 0.3f + i) * 8f * u
                val py = frac(t * 0.06f + hash01(i + 7)) * h
                drawCircle(Color(0xFF2B2520).copy(alpha = 0.10f), (1f + 2f * hash01(i + 3)) * u, Offset(px, py))
            }
        }

        OrbKeyboardTheme.CANDY -> {
            softGlow(Offset(w * 0.25f, h * 0.25f), h * 0.65f, Color(0xFFFFD1EA), 0.45f)
            // clouds
            for (i in 0 until if (micBox) 3 else 5) {
                val cx = frac(t * 0.05f + i * 0.28f) * (w + 120f * u) - 60f * u
                drawCloud(cx, h * (0.22f + 0.08f * (i % 2)), (22f + 8f * (i % 3)) * u, Color.White, 0.65f)
            }
            // rainbow arc
            val colors = listOf(Color(0xFFFF8FB1), Color(0xFFFFC857), Color(0xFF9BE7C4), Color(0xFF9BC4FF))
            colors.forEachIndexed { i, c ->
                drawArc(c.copy(alpha = 0.25f), 200f, 140f, false, Offset(w * 0.08f + i * 4f * u, h * 0.30f + i * 4f * u), Size(w * 0.84f - i * 8f * u, h * 0.9f - i * 8f * u), style = Stroke(4f * u, cap = StrokeCap.Round))
            }
            // floating hearts and stars
            for (i in 0 until if (micBox) 9 else 22) {
                val px = w * hash01(i + 17) + sf(t * TAU * 0.5f + i) * 8f * u
                val py = frac(-t * (0.06f + 0.05f * hash01(i + 3)) + hash01(i + 41)) * h
                val s = (2.6f + 2.2f * hash01(i + 9)) * u
                if (i % 3 == 0) {
                    val p = Path()
                    p.moveTo(px, py + s)
                    p.cubicTo(px - s * 1.5f, py - s * 0.2f, px - s * 0.55f, py - s * 1.1f, px, py - s * 0.35f)
                    p.cubicTo(px + s * 0.55f, py - s * 1.1f, px + s * 1.5f, py - s * 0.2f, px, py + s)
                    p.close()
                    drawPath(p, Color(0xFFFF8FB1).copy(alpha = 0.55f))
                } else {
                    val tw = 0.5f + 0.5f * sf(t * TAU * 2f + i)
                    drawCircle(Color(0xFFFFE08A).copy(alpha = 0.35f + 0.45f * tw), s * 0.75f, Offset(px, py))
                }
            }
        }

        OrbKeyboardTheme.JUNGLE -> {
            softGlow(Offset(w * 0.75f, h * 0.2f), h * 0.7f, Color(0xFF9BFFB8), 0.22f)
            // waterfall / stream
            val fallX = w * 0.68f
            drawRect(Brush.verticalGradient(listOf(Color(0xFF9FEFFF).copy(alpha = 0.35f), Color(0xFF6EE7A8).copy(alpha = 0.2f))), Offset(fallX, 0f), Size(w * 0.06f, h))
            for (i in 0 until 4) {
                val life = frac(t * 0.7f + i * 0.25f)
                drawLine(Color.White.copy(alpha = (1f - life) * 0.35f), Offset(fallX + w * 0.012f + i * 4f * u, life * h), Offset(fallX + w * 0.012f + i * 4f * u, life * h + 14f * u), strokeWidth = 1.3f * u)
            }
            // big leaves corners
            val leafColors = listOf(Color(0xFF1E7A4C), Color(0xFF2E9C64), Color(0xFF55C285))
            for (i in 0 until 5) {
                val x = if (i % 2 == 0) 14f * u else w - 14f * u
                val y = h * (0.15f + i * 0.2f)
                val rot = (if (i % 2 == 0) 30f else 150f) + sf(t * TAU * 0.5f + i) * 8f
                drawLeaf(x, y, (28f + i * 2f) * u, rot, leafColors[i % leafColors.size].copy(alpha = 0.55f), Color(0xFF0E3D27).copy(alpha = 0.6f))
            }
            // hanging vines
            for (i in 0 until 4) {
                val vx = w * (0.15f + i * 0.23f)
                val pth = Path()
                pth.moveTo(vx, 0f)
                pth.quadraticTo(vx + sf(t * TAU * 0.4f + i) * 8f * u, h * 0.2f, vx + 3f * u, h * 0.34f)
                drawPath(pth, Color(0xFF2A7A4D).copy(alpha = 0.55f), style = Stroke(1.7f * u, cap = StrokeCap.Round))
            }
            // butterfly / toucan-like bird
            val birdPose = patrol(t, 0.5f, 0.1f)
            val bx = w * (0.25f + 0.4f * birdPose.progress)
            val by = h * 0.3f + sf(t * TAU * 1.2f) * 8f * u
            drawBird(bx, by, 8f * u, 0.4f + 0.6f * sf(t * TAU * 2f), Color(0xFFFFD166).copy(alpha = 0.8f))
            for (i in 0 until 6) {
                val fx = w * hash01(i + 13) + sf(t * TAU * 0.4f + i) * 20f * u
                val fy = h * (0.35f + 0.5f * hash01(i + 7)) + cf(t * TAU * 0.5f + i) * 12f * u
                val pulse = 0.5f + 0.5f * sf(t * TAU * 1.5f + i)
                softGlow(Offset(fx, fy), 8f * u, Color(0xFFD7FF6B), 0.22f * pulse)
                drawCircle(Color(0xFFE7FF9A).copy(alpha = 0.7f * pulse), 1.3f * u, Offset(fx, fy))
            }
        }

        OrbKeyboardTheme.LAVA -> {
            softGlow(Offset(w * 0.5f, h), h * 0.7f, Color(0xFFFF5A2A), 0.35f)
            // volcano
            val vx = w * 0.22f
            val volcano = Path()
            volcano.moveTo(vx - 34f * u, h * 0.84f)
            volcano.lineTo(vx - 8f * u, h * 0.36f)
            volcano.lineTo(vx + 8f * u, h * 0.36f)
            volcano.lineTo(vx + 34f * u, h * 0.84f)
            volcano.close()
            drawPath(volcano, Color(0xFF1B0C0B))
            softGlow(Offset(vx, h * 0.36f), 12f * u, Color(0xFFFF7A2F), 0.55f)
            // smoke
            for (i in 0 until 3) {
                val life = frac(t * 0.4f + i * 0.3f)
                drawCircle(Color(0xFF6E4034).copy(alpha = 0.18f * (1f - life)), (5f + life * 8f) * u, Offset(vx + sf(life * 4f + i) * 6f * u, h * 0.34f - life * h * 0.25f))
            }
            // lava waves
            drawWaveBand(h * 0.82f, 4f * u, t * TAU * 1.2f, Color(0xFFFF4D1A).copy(alpha = 0.85f))
            drawWaveBand(h * 0.88f, 3f * u, t * TAU * 1.5f + 1.2f, Color(0xFFFFB347).copy(alpha = 0.85f))
            drawWaveBand(h * 0.93f, 2.5f * u, t * TAU * 1.8f + 2.1f, Color(0xFFFFE08A).copy(alpha = 0.9f))
            // cracks / sparks
            for (i in 0 until if (micBox) 10 else 26) {
                val life = frac(t * (0.3f + 0.2f * hash01(i + 5)) + hash01(i + 7))
                val ex = w * hash01(i + 11) + sf(t * TAU * 1.5f + i) * 5f * u
                val ey = h - life * h * 0.85f
                drawEmber(ex, ey, (1f + 1.4f * hash01(i + 3)) * u, Color(0xFFFFB347).copy(alpha = (1f - life) * 0.9f))
            }
            // bubbles in lava
            for (i in 0 until 4) {
                val life = frac(t * 0.8f + i * 0.25f)
                val bx = w * (0.2f + i * 0.2f)
                drawCircle(Color(0xFFFFD166).copy(alpha = (1f - life) * 0.6f), (2f + life * 4f) * u, Offset(bx, h * 0.9f), style = Stroke(1.5f * u))
            }
        }

        OrbKeyboardTheme.CIRCUIT -> {
            // circuit traces
            val c1 = Color(0xFF38F2FF)
            for (i in 0 until 6) {
                val y = h * (0.12f + i * 0.15f)
                val x = (hash01(i + 3) * 40f + 10f) * u
                val pth = Path()
                pth.moveTo(-10f * u, y)
                pth.lineTo(x, y)
                pth.lineTo(x + 14f * u, y + 12f * u)
                pth.lineTo(x + (80f + 30f * i) * u, y + 12f * u)
                drawPath(pth, c1.copy(alpha = 0.22f), style = Stroke(1.4f * u, cap = StrokeCap.Round))
                val pulseLife = frac(t * (0.25f + 0.07f * i) + hash01(i + 19))
                val px = x + 40f * u + pulseLife * (40f + 15f * i) * u
                softGlow(Offset(px, y + 12f * u), 6f * u, c1, 0.4f)
                drawCircle(c1, 1.7f * u, Offset(px, y + 12f * u))
                drawCircle(c1.copy(alpha = 0.5f), 2.6f * u, Offset(x, y), style = Stroke(1.2f * u))
            }
            // moving vertical traces
            for (i in 0 until 4) {
                val x = w * (0.2f + i * 0.22f)
                drawLine(c1.copy(alpha = 0.16f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f * u)
                val y = frac(t * (0.3f + i * 0.05f) + i * 0.27f) * h
                drawCircle(Color(0xFF9FFFFF), 2f * u, Offset(x, y))
                softGlow(Offset(x, y), 8f * u, c1, 0.4f)
            }
            // chip outline
            val chipW = w * 0.2f
            val chipH = min(h * 0.3f, 38f * u)
            val cx = w * 0.5f
            val cy = h * 0.48f
            drawRoundRect(c1.copy(alpha = 0.18f), Offset(cx - chipW / 2f, cy - chipH / 2f), Size(chipW, chipH), CornerRadius(4f * u), style = Stroke(1.3f * u))
            for (i in 0 until 5) {
                val px = cx - chipW / 2f + chipW * i / 4f
                drawLine(c1.copy(alpha = 0.35f), Offset(px, cy - chipH / 2f), Offset(px, cy - chipH / 2f - 8f * u), strokeWidth = 1.2f * u)
                drawLine(c1.copy(alpha = 0.35f), Offset(px, cy + chipH / 2f), Offset(px, cy + chipH / 2f + 8f * u), strokeWidth = 1.2f * u)
            }
            drawCircle(c1.copy(alpha = 0.55f), 2f * u, Offset(cx, cy))
        }

        OrbKeyboardTheme.LANTERNS -> {
            drawStars(t, Color(0xFFFFF2D8), if (micBox) 12 else 36, u, h * 0.65f)
            drawHills(Color(0xFF171126).copy(alpha = 0.8f), h * 0.88f, h * 0.025f, t * 0.3f, u, 0.2f)
            drawMountain(Color(0xFF1B1430).copy(alpha = 0.85f), h * 0.9f, w * 0.22f, h * 0.64f, w * 0.25f)
            for (i in 0 until if (micBox) 8 else 20) {
                val speed = 0.08f + 0.07f * hash01(i + 3)
                val life = frac(t * speed + hash01(i + 29))
                val x = w * hash01(i + 57) + sf(t * TAU * 0.4f + i) * 10f * u
                val y = h * (1.04f - life * 1.0f)
                val s = (3.6f + 3.2f * hash01(i + 13)) * u * (0.7f + life * 0.5f)
                drawLantern(x, y, s, t + i, Color(0xFFFFB65C), Color(0xFFFF8A3D), u)
            }
        }

        OrbKeyboardTheme.MANDALA -> {
            val cx = w * 0.5f
            val cy = h * 0.5f
            val baseR = min(w, h) * (if (micBox) 0.48f else 0.32f)
            softGlow(Offset(cx, cy), baseR * 2.2f, p.accent, 0.20f)
            val breathe = 1f + 0.04f * sf(t * TAU * 2f)
            val spin = t * 10f
            rotate(spin, Offset(cx, cy)) {
                for (ring in 0 until 5) {
                    val r = baseR * (0.28f + ring * 0.18f) * breathe
                    drawCircle(p.accent.copy(alpha = 0.28f - ring * 0.035f), r, Offset(cx, cy), style = Stroke((1.2f + ring * 0.2f) * u))
                    val petals = 8 + ring * 4
                    for (i in 0 until petals) {
                        val a = i * TAU / petals + ring * 0.3f
                        val px = cx + cf(a) * r
                        val py = cy + sf(a) * r
                        drawCircle(p.accent.copy(alpha = 0.35f), (1.2f + ring * 0.25f) * u, Offset(px, py))
                        if (ring == 3) {
                            drawLine(p.accent.copy(alpha = 0.22f), Offset(cx, cy), Offset(cx + cf(a) * r * 1.15f, cy + sf(a) * r * 1.15f), strokeWidth = 1f * u)
                        }
                    }
                }
                for (i in 0 until 8) {
                    val a = i * TAU / 8f
                    drawOval(
                        p.accent.copy(alpha = 0.16f),
                        Offset(cx + cf(a) * baseR * 0.45f - baseR * 0.16f, cy + sf(a) * baseR * 0.45f - baseR * 0.05f),
                        Size(baseR * 0.32f, baseR * 0.1f),
                    )
                }
            }
            drawCircle(Color(0xFFFFF2C4), baseR * 0.08f * breathe, Offset(cx, cy))
            for (i in 0 until 10) {
                val px = w * hash01(i + 13)
                val py = h * hash01(i + 31)
                val tw = 0.4f + 0.6f * (0.5f + 0.5f * sf(t * TAU * 1.5f + i))
                drawCircle(p.accent.copy(alpha = 0.28f + 0.4f * tw), 1.2f * u, Offset(px, py))
            }
        }

        OrbKeyboardTheme.BIRDS -> {
            val sunY = h * 0.68f
            softGlow(Offset(w * 0.76f, sunY), h * 0.9f, Color(0xFFFFD166), 0.42f)
            drawCircle(Color(0xFFFFE4A0), h * 0.14f, Offset(w * 0.76f, sunY))
            for (i in 0 until 4) {
                val cx = frac(t * 0.06f + i * 0.27f) * (w + 120f * u) - 60f * u
                drawCloud(cx, h * (0.24f + 0.08f * (i % 2)), 26f * u, Color(0xFFFFE8D0), 0.38f)
            }
            drawHills(Color(0xFF332C55).copy(alpha = 0.7f), h * 0.84f, h * 0.025f, t * 0.4f, u, 0.2f)
            drawHills(Color(0xFF241F42).copy(alpha = 0.85f), h * 0.93f, h * 0.02f, t * 0.4f + 1.2f, u, 1.1f)
            val flock = if (micBox) 7 else 16
            for (i in 0 until flock) {
                val speed = 0.10f + 0.03f * (i % 3)
                val bx = frac(t * speed + hash01(i + 7)) * (w + 80f * u) - 40f * u
                val row = (i % 4) * 5f * u
                val by = h * (0.2f + 0.16f * hash01(i + 17)) + row
                drawBird(bx, by, (5f + 3f * hash01(i + 3)) * u, 0.5f + 0.5f * sf(t * TAU * 2.8f + i), Color(0xFF1E1838).copy(alpha = 0.72f))
            }
        }

        OrbKeyboardTheme.PORCELAIN -> {
            softGlow(Offset(w * 0.25f, h * 0.25f), h * 0.7f, Color.White, 0.35f)
            // porcelain blue swirls / waves along bottom and sides
            for (i in 0 until 4) {
                val y = h * (0.66f + i * 0.1f)
                drawWaveBand(y, 4f * u, t * TAU * 0.7f + i * 0.9f, p.accent.copy(alpha = 0.14f + i * 0.03f), stroke = true, strokeWidth = (1.2f + i * 0.2f) * u)
            }
            // blue blossoms
            for (i in 0 until if (micBox) 7 else 16) {
                val bx = w * hash01(i + 11) + sf(t * TAU * 0.3f + i) * 8f * u
                val by = h * (0.18f + 0.6f * hash01(i + 37)) + cf(t * TAU * 0.35f + i) * 5f * u
                val s = (2.2f + 1.8f * hash01(i + 3)) * u
                for (k in 0..4) {
                    val a = k * TAU / 5f + t * 0.4f
                    drawCircle(p.accent.copy(alpha = 0.38f), s, Offset(bx + cf(a) * s * 0.9f, by + sf(a) * s * 0.9f))
                }
                drawCircle(Color.White.copy(alpha = 0.65f), s * 0.45f, Offset(bx, by))
            }
            // blue cloud curls
            for (i in 0 until 3) {
                val cx = frac(t * 0.05f + i * 0.33f) * (w + 80f * u) - 40f * u
                drawCloud(cx, h * (0.16f + 0.06f * i), 20f * u, p.accent, 0.25f)
            }
        }

        OrbKeyboardTheme.HIGH_CONTRAST -> {
            // crisp high-contrast moving bands and rings
            for (i in 0 until 5) {
                val x = frac(t * 0.25f + i * 0.2f) * (w + 120f * u) - 60f * u
                val pth = Path()
                pth.moveTo(x, 0f)
                pth.lineTo(x + 26f * u, 0f)
                pth.lineTo(x - 4f * u, h)
                pth.lineTo(x - 30f * u, h)
                pth.close()
                drawPath(pth, Color.White.copy(alpha = 0.07f))
            }
            val cx = w * 0.5f
            val cy = h * 0.5f
            val r = min(w, h) * 0.3f
            drawCircle(Color(0xFFFFD400), r * (0.8f + 0.12f * sf(t * TAU)), Offset(cx, cy), style = Stroke(2.2f * u))
            drawCircle(Color.White.copy(alpha = 0.35f), r * 1.35f, Offset(cx, cy), style = Stroke(1.4f * u))
            drawLine(Color.White.copy(alpha = 0.25f), Offset(cx - r * 1.5f, cy), Offset(cx + r * 1.5f, cy), strokeWidth = 1.2f * u)
        }

        OrbKeyboardTheme.MIDNIGHT -> {
            drawStars(t, Color(0xFFEAF1FF), if (micBox) 20 else 64, u, h * 0.8f)
            drawMoon(w * 0.82f, h * 0.24f, h * (if (micBox) 0.15f else 0.09f), Color(0xFFFFF2C4), Color(0xFFFFE7A0), u)
            for (i in 0 until 3) {
                val cx = frac(t * 0.04f + i * 0.3f) * (w + 100f * u) - 50f * u
                drawCloud(cx, h * (0.28f + 0.12f * i), 26f * u, Color(0xFF54628F), 0.28f)
            }
            // shooting star (hidden reset + sin fade in/out)
            val life = frac(t * 0.85f + 0.35f)
            if (life < 0.25f) {
                val p = life / 0.25f
                val fade = sf(p * PI_F).coerceIn(0f, 1f)
                val sx = w * (0.12f + life * 2.2f)
                val sy = h * (0.14f + life * 0.55f)
                drawLine(Color.White.copy(alpha = fade * 0.85f), Offset(sx - 16f * u, sy - 7f * u), Offset(sx, sy), strokeWidth = 1.5f * u, cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = fade), 1.5f * u, Offset(sx, sy))
            }
            drawHills(Color(0xFF0B1128).copy(alpha = 0.85f), h * 0.88f, h * 0.025f, t * 0.3f, u, 0.2f)
            drawHills(Color(0xFF0E1530).copy(alpha = 0.9f), h * 0.94f, h * 0.02f, t * 0.3f + 1.3f, u, 1.2f)
        }
    }
}

// ---- Complementary ambient keyboard scenes (kept distinct from the mic-box hero) ----
private fun DrawScope.drawKeyboardScene(
    theme: OrbKeyboardTheme,
    p: KeyboardPalette,
    t: Float,
    appPalette: OrbAppPalette = OrbAppPalette.AURORA,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val u = w / 360f
    val white = Color.White
    val ground = h

    fun glowBlob(x: Float, y: Float, r: Float, color: Color, alpha: Float) {
        softGlow(Offset(x, y), r, color, alpha)
    }
    fun bokeh(count: Int, color: Color, seed: Int, maxAlpha: Float = 0.16f) {
        for (i in 0 until count) {
            val bx = w * hash01(seed + i * 7) + sf(t * TAU * 0.18f + i) * 8f * u
            val by = h * hash01(seed + i * 13 + 5) + cf(t * TAU * 0.22f + i) * 6f * u
            val br = (5f + 10f * hash01(seed + i * 3)) * u
            drawCircle(color.copy(alpha = maxAlpha * (0.5f + 0.5f * hash01(i + seed))), br, Offset(bx, by))
        }
    }

    when (theme) {
        OrbKeyboardTheme.ORB -> {
            // Ambient brand curtains + stardust only (the orb hero stays in the mic box).
            val brand = orbBrand(appPalette)
            softGlow(Offset(w * 0.15f, h * 0.2f), h * 0.7f, brand.mid, 0.20f)
            softGlow(Offset(w * 0.88f, h * 0.4f), h * 0.7f, brand.end, 0.18f)
            glowBlob(w * 0.5f, h * 0.95f, h * 0.55f, brand.deep, 0.14f)
            drawStars(t, Color(0xFFEAF6FF), 64, u)
            for (i in 0 until 4) {
                val baseX = w * (0.05f + i * 0.24f)
                val pth = Path()
                pth.moveTo(baseX, -h * 0.05f)
                for (seg in 1..16) {
                    val q = seg / 16f
                    val x = baseX + q * w * 0.22f + sf(t * TAU * 0.5f + i * 1.3f + q * 4.6f) * 12f * u
                    val y = q * h * (0.62f + i * 0.06f)
                    pth.lineTo(x, y)
                }
                val rc = listOf(brand.mid, brand.end, brand.start, brand.warmStart)[i]
                drawPath(pth, rc.copy(alpha = 0.12f), style = Stroke(14f * u, cap = StrokeCap.Round))
                drawPath(pth, rc.copy(alpha = 0.35f), style = Stroke(2f * u, cap = StrokeCap.Round))
            }
            for (i in 0 until 10) {
                val x = w * hash01(i + 71) + sf(t * TAU * 0.4f + i) * 10f * u
                val y = h * hash01(i + 37) + cf(t * TAU * 0.35f + i) * 8f * u
                val a = 0.35f + 0.4f * (0.5f + 0.5f * sf(t * TAU * 1.3f + i))
                drawCircle(brand.start, 1.4f * u, Offset(x, y), alpha = a)
            }
            // subtle glassy refraction streaks
            for (i in 0 until 2) {
                val pth = Path()
                val x = -w * 0.1f + frac(t * 0.12f + i * 0.5f) * w * 1.2f
                pth.moveTo(x, 0f)
                pth.lineTo(x + 24f * u, 0f)
                pth.lineTo(x - 20f * u, h)
                pth.lineTo(x - 44f * u, h)
                pth.close()
                drawPath(pth, white.copy(alpha = 0.035f))
            }
        }

        OrbKeyboardTheme.INK -> {
            // Misty ink horizon with swaying bamboo brushwork
            // (the wash mountains, ink ripple and red seal stay in the mic box).
            drawHills(Color(0xFF2B2520).copy(alpha = 0.08f), h * 0.88f, h * 0.03f, t * 0.25f, u, 0.4f)
            for (i in 0 until 6) {
                val y = h * (0.14f + i * 0.14f)
                val pth = Path()
                val x0 = -w * 0.08f
                pth.moveTo(x0, y)
                pth.cubicTo(
                    w * 0.22f, y - 18f * u + sf(t * TAU * 0.2f + i) * 6f * u,
                    w * 0.4f, y + 20f * u, w * 1.08f, y - 4f * u,
                )
                drawPath(pth, Color(0xFF2B2520).copy(alpha = 0.12f - i * 0.012f), style = Stroke((1.4f + i * 0.4f) * u, cap = StrokeCap.Round))
            }
            val ink = Color(0xFF2B2520)
            for (i in 0 until 2) {
                val bx = w * (0.86f + i * 0.07f) + sf(t * TAU * 0.2f + i) * 4f * u
                val pth = Path()
                pth.moveTo(bx, h)
                pth.quadraticTo(bx + 8f * u, h * 0.5f, bx - 4f * u, h * 0.08f)
                drawPath(pth, ink.copy(alpha = 0.22f + i * 0.05f), style = Stroke((3.2f - i * 0.6f) * u, cap = StrokeCap.Round))
                for (node in 1..4) {
                    val ny = h * (0.2f + node * 0.16f)
                    val nx = bx + sf(node * 0.7f) * 4f * u
                    drawLine(ink.copy(alpha = 0.24f), Offset(nx - 5f * u, ny), Offset(nx + 5f * u, ny), strokeWidth = 1.1f * u)
                    if (node % 2 == 0) {
                        val dir = if ((node + i) % 2 == 0) 1f else -1f
                        drawLeaf(
                            nx + dir * 8f * u, ny - 3f * u, 6f * u,
                            if (dir > 0) -28f + sf(t * TAU * 0.4f + node) * 6f else 208f,
                            ink.copy(alpha = 0.20f), ink.copy(alpha = 0.14f),
                        )
                    }
                }
            }
            for (i in 0 until 20) {
                val x = w * hash01(i + 17) + sf(t * TAU * 0.25f + i) * 12f * u
                val y = frac(t * 0.03f + hash01(i + 33)) * (h + 20f * u) - 10f * u
                drawCircle(ink.copy(alpha = 0.09f), (1f + 2.4f * hash01(i + 5)) * u, Offset(x, y))
            }
        }

        OrbKeyboardTheme.PORCELAIN -> {
            // Delicate blue porcelain lattice, willow branch and drifting blue dots
            // (the waves, blossoms and cloud curls stay in the mic box).
            glowBlob(w * 0.78f, h * 0.18f, h * 0.6f, white, 0.35f)
            for (i in 0 until 4) {
                val y = h * (0.15f + i * 0.24f)
                val pth = Path()
                pth.moveTo(0f, y)
                var x = 0f
                while (x <= w) {
                    pth.quadraticTo(x + 14f * u, y - 12f * u, x + 28f * u, y)
                    x += 28f * u
                }
                drawPath(pth, p.accent.copy(alpha = 0.10f), style = Stroke(1.2f * u))
            }
            val branch = Path()
            branch.moveTo(w * 1.02f, h * 0.12f)
            branch.cubicTo(w * 0.82f, h * 0.16f, w * 0.72f, h * 0.3f, w * 0.58f, h * 0.36f)
            drawPath(branch, p.accent.copy(alpha = 0.35f), style = Stroke(2.2f * u, cap = StrokeCap.Round))
            for (i in 0 until 9) {
                val lx = w * (0.96f - i * 0.045f) + sf(i * 1.7f) * 3f * u
                val ly = h * (0.13f + i * 0.03f) + cf(i * 1.3f) * 4f * u
                val sway = sf(t * TAU * 0.5f + i) * 4f * u
                drawLeaf(lx, ly, 5f * u, 120f + sway, p.accent.copy(alpha = 0.32f), p.accent.copy(alpha = 0.22f))
            }
            for (i in 0 until 22) {
                val dx = w * hash01(i + 13) + sf(t * TAU * 0.25f + i) * 8f * u
                val dy = h * hash01(i + 37) + cf(t * TAU * 0.3f + i) * 6f * u
                drawCircle(p.accent.copy(alpha = 0.12f), (1f + 1.6f * hash01(i + 3)) * u, Offset(dx, dy))
            }
        }

        OrbKeyboardTheme.MIDNIGHT -> {
            // Milky Way band, constellation lines and low mist
            // (the moon, clouds and shooting star stay in the mic box).
            drawStars(t, Color(0xFFEAF1FF), 110, u, h * 0.9f)
            rotate(-18f, Offset(w * 0.5f, h * 0.45f)) {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, Color(0xFF7C8CFF).copy(alpha = 0.10f), Color(0xFFB8A8FF).copy(alpha = 0.14f), Color.Transparent),
                        start = Offset(0f, h * 0.35f), end = Offset(w, h * 0.45f),
                    ),
                    Offset(0f, h * 0.36f), Size(w, h * 0.2f),
                )
                for (i in 0 until 90) {
                    val x = w * hash01(i * 13 + 5)
                    val y = h * (0.36f + 0.2f * hash01(i * 7 + 3))
                    val a = 0.20f + 0.45f * (0.5f + 0.5f * sf(t * TAU * 1.2f + i))
                    drawCircle(Color(0xFFDDE4FF).copy(alpha = a), (0.7f + 1.1f * hash01(i + 11)) * u, Offset(x, y))
                }
            }
            val pts = listOf(
                Offset(w * 0.16f, h * 0.22f), Offset(w * 0.30f, h * 0.14f),
                Offset(w * 0.38f, h * 0.30f), Offset(w * 0.58f, h * 0.24f),
                Offset(w * 0.74f, h * 0.10f),
            )
            for (k in 0 until pts.size - 1) {
                val reveal = 0.5f + 0.5f * sf(t * TAU * 0.25f + k * 1.2f)
                drawLine(
                    Color(0xFFB8C8FF).copy(alpha = 0.25f), pts[k],
                    Offset(pts[k].x + (pts[k + 1].x - pts[k].x) * reveal, pts[k].y + (pts[k + 1].y - pts[k].y) * reveal),
                    strokeWidth = 1f * u,
                )
            }
            pts.forEach {
                softGlow(it, 8f * u, Color(0xFFEAF1FF), 0.25f)
                drawCircle(white, 1.6f * u, it)
            }
            for (i in 0 until 3) {
                drawWaveBand(h * (0.72f + i * 0.1f), 6f * u, t * TAU * 0.25f + i, Color(0xFF5B6FA8).copy(alpha = 0.08f), stroke = true, strokeWidth = 14f * u)
            }
        }

        OrbKeyboardTheme.SAND -> {
            // Dunes, wind ripples, swaying desert grass and sand motes
            // (the stepping camel and sun stay in the mic box).
            drawStars(t, Color(0xFFFFE8C4), 30, u, h * 0.55f)
            val dune1 = Path()
            dune1.moveTo(0f, h); dune1.lineTo(0f, h * 0.70f)
            for (st in 0..24) {
                val x = w * st / 24f
                dune1.lineTo(x, h * 0.70f + sf(x / w * 3.1f + 0.5f) * h * 0.04f)
            }
            dune1.lineTo(w, h); dune1.close()
            drawPath(dune1, Color(0xFF7A422C).copy(alpha = 0.42f))
            drawHills(Color(0xFF4A241E).copy(alpha = 0.62f), h * 0.86f, h * 0.03f, sf(t * 0.3f), u, 0.8f)
            for (i in 0 until 4) {
                val y = h * (0.74f + i * 0.055f)
                val pth = Path()
                pth.moveTo(0f, y)
                var x = 0f
                while (x <= w) {
                    pth.lineTo(x, y + sf(x / w * TAU * 2f + i * 0.7f + t * 0.2f) * 2.2f * u)
                    x += 10f * u
                }
                drawPath(pth, Color(0xFFFFD9A0).copy(alpha = 0.12f), style = Stroke(1.1f * u))
            }
            for (i in 0 until 7) {
                val gx = w * (0.08f + i * 0.14f)
                val gy = h * (0.88f + 0.02f * (i % 2))
                for (b in -2..2) {
                    val sway = sf(t * TAU * 1.3f + i + b * 0.4f) * 3f * u
                    drawLine(
                        Color(0xFF3D211B).copy(alpha = 0.55f), Offset(gx, gy),
                        Offset(gx + b * 2.4f * u + sway, gy - (7f + abs(b) * 2f) * u),
                        strokeWidth = 1.2f * u, cap = StrokeCap.Round,
                    )
                }
            }
            for (i in 0 until 26) {
                val x = frac(-t * (0.06f + 0.04f * hash01(i + 3)) + hash01(i + 11)) * (w + 30f * u) - 15f * u
                val y = h * (0.42f + 0.5f * hash01(i + 29)) + sf(t * TAU * 0.8f + i) * 5f * u
                drawCircle(Color(0xFFFFD9A0).copy(alpha = 0.16f), (0.8f + 1.4f * hash01(i + 7)) * u, Offset(x, y))
            }
        }

        OrbKeyboardTheme.HIGH_CONTRAST -> {
            for (i in 0 until 8) {
                val x = frac(t * 0.2f + i * 0.125f) * (w + 160f * u) - 80f * u
                val pth = Path()
                pth.moveTo(x, 0f); pth.lineTo(x + 30f * u, 0f); pth.lineTo(x - 12f * u, h); pth.lineTo(x - 42f * u, h); pth.close()
                drawPath(pth, Color.White.copy(alpha = 0.055f))
            }
            val grid = Color.White.copy(alpha = 0.12f)
            for (i in 1..3) drawLine(grid, Offset(0f, h * i / 4f), Offset(w, h * i / 4f), strokeWidth = 1f * u)
            for (i in 1..3) drawLine(grid, Offset(w * i / 4f, 0f), Offset(w * i / 4f, h), strokeWidth = 1f * u)
            drawCircle(Color(0xFFFFD400).copy(alpha = 0.65f), 3f * u, Offset(w * 0.5f, h * 0.5f))
        }

        OrbKeyboardTheme.MEADOW -> {
            // Sunlit hills, wind-swept grass and drifting dandelion seeds
            // (the cows, sun disc and butterflies stay in the mic box).
            glowBlob(w * 0.18f, h * 0.22f, h * 0.7f, Color(0xFFFFF2A8), 0.20f)
            drawHills(Color(0xFF8FD07A).copy(alpha = 0.42f), h * 0.72f, h * 0.035f, t * 0.4f, u, 0.4f)
            drawHills(Color(0xFF5FB25B).copy(alpha = 0.52f), h * 0.82f, h * 0.03f, t * 0.4f + 1.2f, u, 1.3f)
            for (i in 0 until 46) {
                val gx = w * hash01(i + 31)
                val gh = (6f + 10f * hash01(i + 71)) * u
                val sway = sf(t * TAU * 1.6f + i * 0.6f) * 3.5f * u
                drawLine(Color(0xFF2F7A3A).copy(alpha = 0.5f), Offset(gx, ground), Offset(gx + sway, ground - gh), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            for (i in 0 until 22) {
                val fx = w * hash01(i + 181)
                val fy = h * (0.58f + 0.4f * hash01(i + 51))
                drawCircle(listOf(Color(0xFFFFD166), Color(0xFFFF8FB1), white)[i % 3].copy(alpha = 0.55f), (1.4f + 1.2f * hash01(i + 9)) * u, Offset(fx, fy))
            }
            // dandelion seeds riding the breeze
            for (i in 0 until 12) {
                val life = frac(t * (0.06f + 0.05f * hash01(i + 3)) + hash01(i + 11))
                val fade = sf(life * PI_F).coerceIn(0f, 1f)
                val sx = w * hash01(i + 31) + life * w * 0.18f + sf(t * TAU * 0.5f + i) * 10f * u
                val sy = h * (0.55f - life * 0.42f)
                val r = 2.4f * u
                drawLine(white.copy(alpha = 0.30f * fade), Offset(sx, sy), Offset(sx, sy + r * 2f), strokeWidth = 0.7f * u)
                for (k in 0..4) {
                    val a = -PI_F / 2f + k * TAU / 5f + sf(t * TAU * 0.4f + i) * 0.4f
                    drawLine(white.copy(alpha = 0.24f * fade), Offset(sx, sy), Offset(sx + cf(a) * r * 1.8f, sy + sf(a) * r * 1.8f), strokeWidth = 0.6f * u)
                }
            }
        }

        OrbKeyboardTheme.CAMPFIRE -> {
            // Moonlit pine forest with a small glowing tent and drifting embers
            // (the hero campfire stays in the mic box).
            drawStars(t, Color(0xFFFFE7C4), 30, u, h * 0.65f)
            drawPine(w * 0.08f, ground, h * 0.9f, 54f * u, Color(0xFF0A120F).copy(alpha = 0.85f))
            drawPine(w * 0.24f, ground, h * 0.62f, 42f * u, Color(0xFF0D1814).copy(alpha = 0.7f))
            drawPine(w * 0.78f, ground, h * 0.68f, 46f * u, Color(0xFF0C1713).copy(alpha = 0.75f))
            drawPine(w * 0.93f, ground, h * 0.98f, 58f * u, Color(0xFF09100E).copy(alpha = 0.85f))
            val tx = w * 0.69f
            val ty = h * 0.9f
            val ts = 22f * u
            glowBlob(tx, ty - ts * 0.4f, ts * 2.2f, Color(0xFFFF7A2F), 0.18f)
            val tent = Path()
            tent.moveTo(tx - ts, ty); tent.lineTo(tx, ty - ts); tent.lineTo(tx + ts, ty); tent.close()
            drawPath(tent, Color(0xFF2A1E18).copy(alpha = 0.75f))
            val door = Path()
            door.moveTo(tx - ts * 0.22f, ty); door.lineTo(tx, ty - ts * 0.55f); door.lineTo(tx + ts * 0.22f, ty); door.close()
            drawPath(door, Color(0xFFFFB347).copy(alpha = 0.65f))
            drawLine(Color(0xFF3D2A1D).copy(alpha = 0.8f), Offset(tx - ts * 1.08f, ty), Offset(tx - ts * 0.8f, ty - ts * 0.06f), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            glowBlob(w * 0.5f, h, h * 0.5f, Color(0xFFFF7A2F), 0.22f)
            for (i in 0 until 38) {
                val life = frac(t * (0.25f + 0.22f * hash01(i + 5)) + hash01(i + 19))
                val ex = w * hash01(i + 41) + sf(t * TAU * 1.2f + i) * 8f * u
                val ey = h - life * h * 0.8f
                drawEmber(ex, ey, (1f + 1.5f * hash01(i + 3)) * u, Color(0xFFFFB347).copy(alpha = (1f - life) * 0.8f))
            }
            for (i in 0 until 4) {
                drawOval(
                    Color(0xFFFF9F5A).copy(alpha = 0.06f),
                    Offset(w * (-0.1f + i * 0.3f) + sf(t * TAU * 0.3f + i) * 8f * u, h * 0.82f),
                    Size(w * 0.34f, h * 0.1f),
                )
            }
        }

        OrbKeyboardTheme.AQUARIUM -> {
            // Caustic light bands, coral silhouettes and bubbles
            // (the hero fish and swaying seaweed stay in the mic box).
            for (i in 0 until 3) {
                drawWaveBand(
                    h * (0.14f + i * 0.1f), 3f * u, t * TAU * (1.1f - i * 0.1f) + i,
                    white.copy(alpha = 0.10f - i * 0.02f), stroke = true, strokeWidth = (1.6f - i * 0.2f) * u,
                )
            }
            glowBlob(w * 0.2f, h * 0.25f, h * 0.6f, Color(0xFF7DF9FF), 0.18f)
            val coralColors = listOf(Color(0xFFFF7A8A), Color(0xFFFFB347), Color(0xFF7FD8FF), Color(0xFFFF9FD0))
            for (i in 0 until 4) {
                val bx = w * (0.16f + i * 0.23f) + sf(t * TAU * 0.35f + i) * 5f * u
                val c = coralColors[i]
                val topH = (26f + 12f * (i % 2)) * u
                drawLine(c.copy(alpha = 0.55f), Offset(bx, ground), Offset(bx + sf(i * 1.7f) * 6f * u, ground - topH), strokeWidth = 4.5f * u, cap = StrokeCap.Round)
                for (b in 0 until 3) {
                    val side = if (b % 2 == 0) 1f else -1f
                    val startY = ground - topH * (0.35f + b * 0.2f)
                    val tipX = bx + side * (10f + b * 4f) * u + sf(t * TAU * 0.6f + i + b) * 2f * u
                    val tipY = startY - (10f + b * 4f) * u
                    drawLine(c.copy(alpha = 0.45f), Offset(bx, startY), Offset(tipX, tipY), strokeWidth = 3f * u, cap = StrokeCap.Round)
                    drawCircle(c.copy(alpha = 0.40f), 3f * u, Offset(tipX, tipY))
                }
                drawOval(c.copy(alpha = 0.22f), Offset(bx - 9f * u, ground - 5f * u), Size(18f * u, 7f * u))
            }
            val sand = Path()
            sand.moveTo(0f, h); sand.lineTo(0f, h - 8f * u)
            for (st in 0..20) {
                val x = w * st / 20f
                sand.lineTo(x, h - 8f * u - 4f * u * sf(x / w * TAU * 2f + 0.4f))
            }
            sand.lineTo(w, h); sand.close()
            drawPath(sand, Color(0xFFD8C28A).copy(alpha = 0.32f))
            for (i in 0 until 16) {
                val life = frac(t * (0.14f + 0.12f * hash01(i + 13)) + hash01(i + 29))
                drawBubble(w * hash01(i + 53) + sf(life * TAU + i) * 4f * u, h * (1.02f - life * 0.96f), (1.2f + 1.8f * hash01(i + 3)) * u, 0.4f)
            }
            bokeh(10, Color(0xFF7DF9FF), 31, 0.10f)
        }

        OrbKeyboardTheme.CITY -> {
            // Abstract lit building facades, traffic light trails and bokeh
            // (the skyline, moon and hero cars stay in the mic box).
            glowBlob(w * 0.22f, h * 0.32f, h * 0.6f, Color(0xFF7C5CFF), 0.16f)
            glowBlob(w * 0.82f, h * 0.66f, h * 0.55f, Color(0xFFFFB347), 0.14f)
            for (col in 0 until 8) {
                val colX = w * (0.07f + col * 0.12f)
                val topY = h * (0.14f + 0.16f * hash01(col + 3))
                for (row in 0 until 9) {
                    val wy = h - row * (h - topY) / 9f - 6f * u
                    if (hash01(col * 17 + row * 5 + 1) > 0.34f) {
                        val a = 0.10f + 0.20f * (0.5f + 0.5f * sf(t * TAU * 0.4f + col + row * 1.3f))
                        drawRoundRect(Color(0xFFFFD166).copy(alpha = a), Offset(colX, wy), Size(7f * u, 3.5f * u), CornerRadius(1f * u))
                    }
                }
            }
            for (i in 0 until 12) {
                val speed = 0.2f + 0.06f * (i % 3)
                val life = frac(t * speed + hash01(i + 17))
                val left = i % 2 == 0
                val y = h * (0.62f + 0.3f * hash01(i + 9))
                val len = (30f + 30f * hash01(i + 5)) * u
                val x = if (left) w * (1.05f - life * 1.1f) else w * (life * 1.1f - 0.05f)
                val col = listOf(Color(0xFFFF6B6B), Color(0xFFFFD166), Color(0xFF4DE1D0))[i % 3]
                drawLine(
                    col.copy(alpha = 0.38f * (0.5f + 0.5f * sf(life * PI_F))),
                    Offset(x, y), Offset(x + if (left) len else -len, y),
                    strokeWidth = 1.8f * u, cap = StrokeCap.Round,
                )
            }
            bokeh(12, Color(0xFFFFD166), 33, 0.12f)
        }

        OrbKeyboardTheme.CAT -> {
            glowBlob(w * 0.84f, h * 0.18f, h * 0.55f, Color(0xFFFFC38A), 0.18f)
            for (i in 0 until 18) {
                val px = frac(t * 0.045f + i * 0.055f) * (w + 40f * u) - 20f * u
                val py = h * (0.15f + 0.72f * hash01(i + 9)) + sf(t * TAU + i) * 4f * u
                val a = 0.11f * (0.5f + 0.5f * sf(t * TAU + i))
                drawCircle(Color(0xFFFFE0D6).copy(alpha = a), 2.4f * u, Offset(px, py))
                for (k in 0..2) drawCircle(Color(0xFFFFE0D6).copy(alpha = a), 1.0f * u, Offset(px - 2f * u + k * 2f * u, py - 2.6f * u))
            }
            // rolling yarn balls
            for (i in 0 until 3) {
                val life = frac(t * (0.45f + i * 0.1f) + i * 0.3f)
                val bx = life * (w + 30f * u) - 15f * u
                val by = h * (0.45f + 0.35f * hash01(i + 7))
                val r = (5f + i * 1.5f) * u
                drawCircle(Color(0xFFFFB08A).copy(alpha = 0.55f), r, Offset(bx, by))
                drawArc(Color(0xFFD97A55).copy(alpha = 0.6f), -30f, 210f, false, Offset(bx - r, by - r), Size(r * 2f, r * 2f), style = Stroke(1f * u))
            }
            bokeh(10, Color(0xFFFFD6C2), 31, 0.14f)
        }

        OrbKeyboardTheme.RAIN -> {
            // Rain on a window with warm city bokeh and running droplets
            // (storm clouds and puddle ripples stay in the mic box).
            glowBlob(w * 0.25f, h * 0.72f, h * 0.7f, Color(0xFF3B82F6), 0.16f)
            glowBlob(w * 0.78f, h * 0.32f, h * 0.6f, Color(0xFFFFB347), 0.12f)
            val bokehColors = listOf(Color(0xFF9DC9E8), Color(0xFFFFD166), Color(0xFFFF8FB1), Color(0xFF7CC4FF))
            for (i in 0 until 14) {
                val bx = w * hash01(i * 7 + 3)
                val by = h * (0.2f + 0.68f * hash01(i * 11 + 5))
                val br = (5f + 12f * hash01(i * 5 + 1)) * u
                drawCircle(bokehColors[i % bokehColors.size].copy(alpha = 0.10f), br, Offset(bx, by))
            }
            bokeh(16, Color(0xFF9DC9E8), 73, 0.14f)
            for (i in 0 until 70) {
                val speed = 0.8f + 0.5f * hash01(i + 3)
                val life = frac(t * speed + hash01(i + 17))
                val x = w * hash01(i + 43) + life * 20f * u
                val y = -10f * u + life * (h + 20f * u)
                val len = (7f + 10f * hash01(i + 23)) * u
                drawLine(Color(0xFFB8D8F0).copy(alpha = 0.10f + 0.18f * hash01(i + 7)), Offset(x, y), Offset(x - len * 0.3f, y + len), strokeWidth = 1f * u, cap = StrokeCap.Round)
            }
            for (i in 0 until 12) {
                val x = w * hash01(i + 71)
                val life = frac(t * (0.08f + 0.05f * hash01(i + 13)) + hash01(i + 37))
                val fade = minOf(life * 10f, (1f - life) * 10f).coerceIn(0f, 1f)
                val y = h * (0.12f + 0.82f * life)
                val r = (1.8f + 2.3f * hash01(i + 5)) * u
                drawLine(Color(0xFFBFE2FF).copy(alpha = 0.14f * fade), Offset(x, y - r * 5f), Offset(x, y), strokeWidth = r * 0.8f, cap = StrokeCap.Round)
                drawCircle(Color(0xFFCFE9FF).copy(alpha = 0.40f * fade), r, Offset(x, y))
                drawCircle(white.copy(alpha = 0.55f * fade), r * 0.3f, Offset(x - r * 0.25f, y - r * 0.3f))
            }
            for (i in 0 until 3) {
                val gy = h * (0.22f + i * 0.28f)
                drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, gy), Offset(w, gy + 6f * u), strokeWidth = (2f + i) * u, cap = StrokeCap.Round)
            }
        }

        OrbKeyboardTheme.AUTUMN -> {
            // Swirling leaves, acorns and wind ribbons
            // (the branch silhouette and hills stay in the mic box).
            glowBlob(w * 0.85f, h * 0.18f, h * 0.55f, Color(0xFFFFB347), 0.18f)
            for (i in 0 until 4) {
                val wy = h * (0.2f + i * 0.17f)
                val wx = -w * 0.35f + frac(t * 0.4f + i * 0.28f) * w * 1.6f
                val pth = Path()
                pth.moveTo(wx, wy)
                pth.cubicTo(wx + 36f * u, wy - 12f * u, wx + 70f * u, wy + 14f * u, wx + 120f * u, wy - 4f * u)
                drawPath(pth, Color(0xFFFFE0B2).copy(alpha = 0.12f), style = Stroke(1.6f * u, cap = StrokeCap.Round))
            }
            val colors = listOf(Color(0xFFFFB347), Color(0xFFE76F2E), Color(0xFFFFD166), Color(0xFFC84B31))
            for (i in 0 until 40) {
                val speed = 0.16f + 0.16f * hash01(i + 5)
                val life = frac(t * speed + hash01(i + 17))
                val x = w * hash01(i + 29) + sf(life * TAU * 1.5f + i) * 18f * u + life * 26f * u
                val y = -12f * u + life * (h + 24f * u)
                val sz = (2.8f + 2.4f * hash01(i + 7)) * u
                drawLeaf(x, y, sz, life * 360f + i * 45f, colors[i % colors.size].copy(alpha = 0.55f), Color(0xFF6E3D24).copy(alpha = 0.4f))
            }
            for (i in 0 until 7) {
                val life = frac(t * (0.12f + 0.08f * hash01(i + 3)) + hash01(i + 19))
                val ax = w * hash01(i * 13 + 7) + sf(t * TAU * 0.6f + i) * 12f * u
                val ay = -10f * u + life * (h + 20f * u)
                drawOval(Color(0xFF7A4A28).copy(alpha = 0.5f), Offset(ax - 2.4f * u, ay - 3f * u), Size(4.8f * u, 6f * u))
                drawRect(Color(0xFF4E2E18).copy(alpha = 0.55f), Offset(ax - 2.8f * u, ay - 3.8f * u), Size(5.6f * u, 1.8f * u))
            }
            bokeh(10, Color(0xFFFFB347), 23, 0.10f)
        }

        OrbKeyboardTheme.SAKURA -> {
            // Petal breeze, wind ribbons and a soft torii silhouette
            // (the cherry branch, blossoms and mountains stay in the mic box).
            glowBlob(w * 0.82f, h * 0.22f, h * 0.65f, Color(0xFFFFD0E0), 0.34f)
            val tx = w * 0.82f
            val ty = h
            val ts = 28f * u
            val ink = Color(0xFF8A3A52).copy(alpha = 0.25f)
            drawRect(ink, Offset(tx - ts * 0.9f, ty - ts * 1.7f), Size(ts * 1.8f, ts * 0.2f))
            drawRect(ink, Offset(tx - ts * 0.72f, ty - ts * 1.3f), Size(ts * 1.44f, ts * 0.14f))
            drawRect(ink, Offset(tx - ts * 0.62f, ty - ts * 1.5f), Size(ts * 0.16f, ts * 1.5f))
            drawRect(ink, Offset(tx + ts * 0.46f, ty - ts * 1.5f), Size(ts * 0.16f, ts * 1.5f))
            for (i in 0 until 3) {
                val y = h * (0.24f + i * 0.2f)
                val x0 = -w * 0.2f + frac(t * 0.28f + i * 0.34f) * w * 1.3f
                val pth = Path()
                pth.moveTo(x0, y)
                pth.cubicTo(x0 + 40f * u, y - 14f * u, x0 + 70f * u, y + 16f * u, x0 + 120f * u, y - 4f * u)
                drawPath(pth, white.copy(alpha = 0.16f), style = Stroke(2.2f * u, cap = StrokeCap.Round))
            }
            for (i in 0 until 40) {
                val speed = 0.12f + 0.14f * hash01(i + 5)
                val life = frac(t * speed + hash01(i + 23))
                val x = w * hash01(i + 37) + sf(life * TAU * 2f + i) * 20f * u + life * 14f * u
                val y = -8f * u + life * (h + 16f * u)
                val sz = (2.2f + 2f * hash01(i + 11)) * u
                drawPetal(x, y, sz, life * 280f + i * 53f, Color(0xFFFF9FBD).copy(alpha = 0.58f))
            }
            bokeh(10, Color(0xFFFFD0E0), 41, 0.12f)
        }

        OrbKeyboardTheme.OCEAN -> {
            // Moonlit surface swells, reflection shimmer and rising bubbles
            // (the jellyfish and hero fish stay in the mic box).
            glowBlob(w * 0.5f, -h * 0.1f, h * 0.85f, Color(0xFF58D6FF), 0.16f)
            drawStars(t, Color(0xFFDDF5FF), 34, u, h * 0.4f)
            val waveColors = listOf(
                Color(0xFF0B3556), Color(0xFF0D466A), Color(0xFF115A7E),
                Color(0xFF1B7596), Color(0xFF2A92AD), Color(0xFF3FAEC0),
            )
            for (i in 0 until 6) {
                val baseY = h * (0.34f + i * 0.11f)
                val pth = Path()
                pth.moveTo(0f, baseY)
                var x = 0f
                while (x <= w) {
                    val q = x / w
                    pth.lineTo(x, baseY + sf(q * TAU * 1.6f + t * TAU * 0.5f + i * 0.9f) * (4f + i * 1.2f) * u)
                    x += 8f * u
                }
                pth.lineTo(w, h); pth.lineTo(0f, h); pth.close()
                drawPath(pth, waveColors[i].copy(alpha = 0.22f + i * 0.03f))
                drawPath(pth, Color(0xFF9FE8FF).copy(alpha = 0.16f), style = Stroke((1.2f + i * 0.1f) * u))
            }
            for (i in 0 until 18) {
                val y = h * (0.38f + i * 0.032f)
                val width = (10f + 26f * hash01(i + 3)) * u
                val x = w * 0.5f + sf(t * TAU * 0.7f + i) * 16f * u
                drawLine(
                    Color(0xFFE6FAFF).copy(alpha = 0.10f + 0.16f * (0.5f + 0.5f * sf(t * TAU + i))),
                    Offset(x - width / 2f, y), Offset(x + width / 2f, y),
                    strokeWidth = 1.4f * u, cap = StrokeCap.Round,
                )
            }
            for (i in 0 until 14) {
                val life = frac(t * (0.12f + 0.1f * hash01(i + 13)) + hash01(i + 31))
                val bx = w * hash01(i + 53) + sf(life * TAU + i) * 5f * u
                val by = h * (1.02f - life * 0.95f)
                val fade = ((1f - life) * 8f).coerceIn(0f, 1f)
                drawBubble(bx, by, (1.2f + 1.8f * hash01(i + 3)) * u, 0.4f * fade)
            }
            bokeh(10, Color(0xFF7DF9FF), 91, 0.10f)
        }

        OrbKeyboardTheme.GALAXY -> {
            glowBlob(w * 0.25f, h * 0.3f, h * 0.7f, Color(0xFF7C4DFF), 0.22f)
            glowBlob(w * 0.78f, h * 0.65f, h * 0.65f, Color(0xFF4DE1D0), 0.14f)
            glowBlob(w * 0.5f, h * 0.45f, h * 0.42f, Color(0xFFFFB86B), 0.10f)
            drawStars(t, white, 86, u)
            // spiral galaxy swirl
            rotate(t * 14f, Offset(w * 0.68f, h * 0.38f)) {
                for (arm in 0 until 3) {
                    val pth = Path()
                    for (s in 0..34) {
                        val q = s / 34f
                        val ang = arm * TAU / 3f + q * 4.2f
                        val rad = (4f + q * 34f) * u
                        val px = w * 0.68f + cf(ang) * rad
                        val py = h * 0.38f + sf(ang) * rad * 0.7f
                        if (s == 0) pth.moveTo(px, py) else pth.lineTo(px, py)
                    }
                    drawPath(pth, Color(0xFFE9D5FF).copy(alpha = 0.18f), style = Stroke(2.2f * u, cap = StrokeCap.Round))
                }
            }
            // orbiting star flecks dusted around the galaxy core
            for (i in 0 until 12) {
                val a = t * TAU * 0.5f + i * TAU / 12f
                val rad = (18f + 14f * hash01(i + 5)) * u
                val sx = w * 0.68f + cf(a) * rad
                val sy = h * 0.38f + sf(a) * rad * 0.65f
                val tw = 0.4f + 0.6f * (0.5f + 0.5f * sf(t * TAU * 1.4f + i))
                drawCircle(Color(0xFFFFE8A8).copy(alpha = 0.25f + 0.45f * tw), (0.9f + 0.8f * hash01(i + 3)) * u, Offset(sx, sy))
            }
        }

        OrbKeyboardTheme.AURORA -> {
            // Tall aurora shafts over a pine treeline and dark lake glints
            // (the wide ribbons and mountains stay in the mic box).
            drawStars(t, white, 56, u, h * 0.8f)
            for (i in 0 until 5) {
                val baseX = w * (0.02f + i * 0.21f)
                val pth = Path()
                pth.moveTo(baseX, 0f)
                for (seg in 1..14) {
                    val q = seg / 14f
                    pth.lineTo(baseX + q * w * 0.12f + sf(t * TAU * 0.4f + i + q * 3.5f) * 18f * u, q * h * 0.72f)
                }
                val c = listOf(Color(0xFF6BFFB8), Color(0xFF4DE1D0), Color(0xFF7C5CFF), Color(0xFFB8FF6B), Color(0xFF38BDF8))[i]
                drawPath(pth, c.copy(alpha = 0.10f), style = Stroke(20f * u, cap = StrokeCap.Round))
                drawPath(pth, c.copy(alpha = 0.34f), style = Stroke(2f * u, cap = StrokeCap.Round))
            }
            drawPine(w * 0.07f, h, h * 0.42f, 34f * u, Color(0xFF07151B).copy(alpha = 0.75f))
            drawPine(w * 0.16f, h, h * 0.34f, 28f * u, Color(0xFF091A20).copy(alpha = 0.68f))
            drawPine(w * 0.88f, h, h * 0.38f, 32f * u, Color(0xFF08181E).copy(alpha = 0.72f))
            drawPine(w * 0.96f, h, h * 0.45f, 36f * u, Color(0xFF07151B).copy(alpha = 0.78f))
            for (i in 0 until 9) {
                val y = h * (0.78f + i * 0.024f)
                val w2 = (12f + 30f * hash01(i + 3)) * u
                val x = w * (0.45f + 0.1f * sf(i * 1.3f)) + sf(t * TAU * 0.4f + i) * 12f * u
                drawLine(Color(0xFF6BFFB8).copy(alpha = 0.10f), Offset(x - w2, y), Offset(x + w2, y), strokeWidth = 1.3f * u, cap = StrokeCap.Round)
            }
            for (i in 0 until 16) {
                val x = w * hash01(i + 31)
                val y = h * (0.2f + 0.65f * hash01(i + 57))
                drawCircle(white.copy(alpha = 0.12f), 1.2f * u, Offset(x, y))
            }
        }

        OrbKeyboardTheme.FIREFLIES -> {
            // Night meadow with foreground grass silhouettes and drifting fireflies
            // (the tall pines and hero fireflies stay in the mic box).
            softGlow(Offset(w * 0.72f, h * 0.18f), h * 0.65f, Color(0xFFB9FF7A), 0.12f)
            drawHills(Color(0xFF07160F).copy(alpha = 0.7f), h * 0.82f, h * 0.03f, t * 0.25f, u, 0.4f)
            for (i in 0 until 60) {
                val gx = w * hash01(i + 7)
                val gh = (14f + 18f * hash01(i + 19)) * u
                val sway = sf(t * TAU * 1.1f + i * 0.5f) * 4f * u
                drawLine(Color(0xFF0B2A1C).copy(alpha = 0.85f), Offset(gx, ground), Offset(gx + sway, ground - gh), strokeWidth = (1.6f + 1f * hash01(i + 3)) * u, cap = StrokeCap.Round)
            }
            for (i in 0 until 42) {
                val px = w * hash01(i + 31) + sf(t * TAU * (0.35f + 0.25f * hash01(i + 3)) + i) * 28f * u
                val py = h * (0.12f + 0.78f * hash01(i + 57)) + cf(t * TAU * 0.45f + i * 1.7f) * 20f * u
                val pulse = 0.5f + 0.5f * sf(t * TAU * (1.1f + hash01(i + 13)) + i)
                val r = (1.1f + 1.3f * hash01(i + 9)) * u
                softGlow(Offset(px, py), r * 6f, Color(0xFFE7FF7A), 0.22f * pulse)
                drawCircle(Color(0xFFF5FF9A).copy(alpha = 0.45f + 0.5f * pulse), r, Offset(px, py))
            }
        }

        OrbKeyboardTheme.SNOW -> {
            // Snowdrifts, ice-crystal bokeh and falling snow
            // (the cozy cabin and pines stay in the mic box).
            drawHills(Color.White.copy(alpha = 0.32f), h * 0.82f, h * 0.03f, 0.3f, u, 0.3f)
            drawHills(Color(0xFFDDEEF8).copy(alpha = 0.42f), h * 0.91f, h * 0.02f, 0.8f, u, 1.2f)
            for (i in 0 until 12) {
                val cx = w * hash01(i + 21)
                val cy = h * hash01(i + 47)
                val cr = (7f + 12f * hash01(i + 5)) * u
                val a = 0.07f + 0.06f * (0.5f + 0.5f * sf(t * TAU * 0.8f + i))
                drawSnowflake(cx, cy, cr, a)
            }
            for (i in 0 until 64) {
                val speed = 0.08f + 0.13f * hash01(i + 5)
                val life = frac(t * speed + hash01(i + 17))
                val x = w * hash01(i + 31) + sf(life * TAU * 1.8f + i) * 14f * u
                val y = -8f * u + life * (h + 16f * u)
                val sz = (1.1f + 2f * hash01(i + 7)) * u
                if (i % 6 == 0) drawSnowflake(x, y, sz * 1.6f, 0.45f) else drawCircle(white.copy(alpha = 0.35f + 0.35f * hash01(i + 3)), sz, Offset(x, y))
            }
            bokeh(10, white, 53, 0.12f)
        }

        OrbKeyboardTheme.ZEN -> {
            // Dry rock garden with raked rings and drifting maple leaves
            // (the koi pond and bamboo stay in the mic box).
            glowBlob(w * 0.75f, h * 0.2f, h * 0.6f, Color(0xFFE7D7B0), 0.14f)
            for (i in 0 until 12) {
                val y = h * (0.12f + i * 0.08f)
                val pth = Path()
                pth.moveTo(0f, y)
                var x = 0f
                while (x <= w) {
                    pth.lineTo(x, y + sf(x / w * TAU * 2.4f + i * 0.8f + t * 0.2f) * 2.5f * u)
                    x += 8f * u
                }
                drawPath(pth, Color(0xFFB9A77F).copy(alpha = 0.16f), style = Stroke(1.1f * u))
            }
            val stones = listOf(
                Offset(w * 0.26f, h * 0.64f) to 1f,
                Offset(w * 0.66f, h * 0.44f) to 0.78f,
                Offset(w * 0.82f, h * 0.78f) to 0.62f,
            )
            stones.forEachIndexed { _, (pos, sc) ->
                val rx = 26f * sc * u
                val ry = 13f * sc * u
                for (ring in 1..4) {
                    val k = 1f + ring * 0.55f
                    drawOval(
                        Color(0xFFB9A77F).copy(alpha = 0.18f - ring * 0.025f),
                        Offset(pos.x - rx * k, pos.y - ry * k),
                        Size(rx * 2f * k, ry * 2f * k),
                        style = Stroke(1.1f * u),
                    )
                }
                drawOval(Color(0xFF6D6457).copy(alpha = 0.78f), Offset(pos.x - rx, pos.y - ry), Size(rx * 2f, ry * 2f))
                drawOval(Color(0xFF958B7A).copy(alpha = 0.45f), Offset(pos.x - rx * 0.72f, pos.y - ry * 0.8f), Size(rx * 1.1f, ry * 0.8f))
            }
            for (i in 0 until 8) {
                val life = frac(t * (0.14f + 0.06f * hash01(i + 3)) + hash01(i + 17))
                val fade = sf(life * PI_F).coerceIn(0f, 1f)
                val lx = w * hash01(i + 29) + sf(life * TAU + i) * 18f * u + life * 20f * u
                val ly = h * (0.15f + life * 0.72f)
                drawLeaf(lx, ly, 4f * u, life * 240f + i * 40f, Color(0xFFC85A2A).copy(alpha = 0.5f * fade), Color(0xFF8A3A1A).copy(alpha = fade))
            }
            drawHills(Color(0xFF8F826A).copy(alpha = 0.14f), h * 0.94f, h * 0.02f, t * 0.2f, u, 0.4f)
        }

        OrbKeyboardTheme.BEACH -> {
            glowBlob(w * 0.85f, h * 0.1f, h * 0.55f, Color(0xFFFFF0A8), 0.22f)
            drawWaveBand(h * 0.45f, 6f * u, t * TAU * 0.85f, Color(0xFF3FA8B8).copy(alpha = 0.2f))
            drawWaveBand(h * 0.58f, 6f * u, t * TAU * 1.0f + 1.2f, Color(0xFF2A8FA3).copy(alpha = 0.28f))
            drawWaveBand(h * 0.72f, 5f * u, t * TAU * 1.15f + 2.1f, Color(0xFF67C8D1).copy(alpha = 0.34f))
            drawRect(Color(0xFFF4D8A6).copy(alpha = 0.36f), Offset(0f, h * 0.88f), Size(w, h * 0.12f))
            for (i in 0 until 5) {
                val life = frac(t * 0.42f + i * 0.22f)
                val wy = h * (0.64f + i * 0.05f)
                val x = w * (0.06f + i * 0.2f) + life * 24f * u
                drawLine(white.copy(alpha = 0.25f * (1f - life * 0.3f)), Offset(x, wy), Offset(x + 36f * u, wy), strokeWidth = 1.6f * u, cap = StrokeCap.Round)
            }
            for (i in 0 until 5) {
                val bx = w * (0.12f + i * 0.19f) + sf(t * TAU * 0.3f + i) * 24f * u
                val by = h * (0.15f + 0.08f * (i % 2))
                drawBird(bx, by, 5.5f * u, 0.5f + 0.5f * sf(t * TAU * 1.4f + i), Color(0xFF17384A).copy(alpha = 0.45f))
            }
        }

        OrbKeyboardTheme.COFFEE -> {
            glowBlob(w * 0.75f, h * 0.35f, h * 0.65f, Color(0xFFE7A55C), 0.16f)
            bokeh(14, Color(0xFFFFD9A0), 31, 0.12f)
            for (i in 0 until 16) {
                val bx = w * hash01(i + 41) + sf(t * TAU * 0.16f + i) * 14f * u
                val by = frac(-t * (0.03f + 0.015f * hash01(i + 3)) + hash01(i + 13)) * (h + 20f * u) - 10f * u
                drawOval(Color(0xFF6B4226).copy(alpha = 0.38f), Offset(bx - 2.4f * u, by - 1.5f * u), Size(4.8f * u, 3f * u))
                drawLine(Color(0xFF3D2415).copy(alpha = 0.4f), Offset(bx - 2f * u, by), Offset(bx + 2f * u, by), strokeWidth = 0.8f * u)
            }
            for (i in 0 until 5) {
                val pth = Path()
                val sx = w * (0.1f + i * 0.2f)
                pth.moveTo(sx, h * 0.85f)
                for (st in 1..7) {
                    val q = st / 7f
                    pth.lineTo(sx + sf(t * TAU * 0.35f + i + q * 4f) * 9f * u, h * (0.85f - q * 0.6f))
                }
                drawPath(pth, white.copy(alpha = 0.08f), style = Stroke(1.8f * u, cap = StrokeCap.Round))
            }
        }

        OrbKeyboardTheme.NEON -> {
            // Neon light bars, rain streaks, scanlines and glitch blocks
            // (the synthwave sun and perspective grid stay in the mic box).
            glowBlob(w * 0.2f, h * 0.25f, h * 0.5f, Color(0xFF38F2FF), 0.14f)
            glowBlob(w * 0.82f, h * 0.75f, h * 0.55f, Color(0xFFFF3FD8), 0.16f)
            for (i in 0 until 7) {
                val y = h * (0.14f + i * 0.12f)
                val x = w * (0.5f + 0.38f * sf(t * TAU * (0.22f + 0.04f * (i % 3)) + i * 1.3f))
                val len = (40f + 50f * hash01(i + 5)) * u
                val col = if (i % 2 == 0) Color(0xFFFF3FD8) else Color(0xFF38F2FF)
                drawLine(col.copy(alpha = 0.24f), Offset(x - len / 2f, y), Offset(x + len / 2f, y), strokeWidth = 2.2f * u, cap = StrokeCap.Round)
                softGlow(Offset(x, y), 22f * u, col, 0.12f)
            }
            for (i in 0 until 46) {
                val x = w * hash01(i + 13)
                val life = frac(t * (0.7f + 0.4f * hash01(i + 3)) + hash01(i + 17))
                val col = if (i % 2 == 0) Color(0xFF7DF9FF) else Color(0xFFFF6FE0)
                drawLine(col.copy(alpha = 0.12f), Offset(x, life * h), Offset(x - 3f * u, life * h + 16f * u), strokeWidth = 0.8f * u)
            }
            for (i in 0 until 12) {
                val y = h * i / 12f
                drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(w, y), strokeWidth = 1f * u)
            }
            for (i in 0 until 5) {
                val gx = frac(t * 0.15f + hash01(i + 5)) * w
                val gy = h * hash01(i + 71)
                val gw = (26f + 34f * hash01(i + 3)) * u
                val col = if (i % 2 == 0) Color(0xFFFF3FD8) else Color(0xFF38F2FF)
                drawRect(col.copy(alpha = 0.10f), Offset(gx, gy), Size(gw, (3f + 2f * hash01(i + 7)) * u))
            }
        }

        OrbKeyboardTheme.CANDY -> {
            // Pastel confetti sprinkles and soft bokeh
            // (the clouds, rainbow arc and hearts stay in the mic box).
            glowBlob(w * 0.2f, h * 0.25f, h * 0.6f, Color(0xFFFFD1EA), 0.30f)
            glowBlob(w * 0.85f, h * 0.7f, h * 0.55f, Color(0xFFB8E8FF), 0.22f)
            bokeh(20, Color(0xFFFFD1EA), 57, 0.14f)
            val sprinkleColors = listOf(
                Color(0xFFFF8FB1), Color(0xFFFFC857), Color(0xFF9BE7C4), Color(0xFF9BC4FF), Color(0xFFFFB08A),
            )
            for (i in 0 until 46) {
                val life = frac(-t * (0.05f + 0.05f * hash01(i + 3)) + hash01(i + 41))
                val px = w * hash01(i + 17) + sf(t * TAU * 0.35f + i) * 8f * u
                val py = life * (h + 20f * u) - 10f * u
                val sz = (2.4f + 2.2f * hash01(i + 9)) * u
                val rot = life * 360f + i * 37f
                rotate(rot, Offset(px, py)) {
                    drawRoundRect(
                        sprinkleColors[i % sprinkleColors.size].copy(alpha = 0.45f),
                        Offset(px - sz * 0.5f, py - sz * 1.1f),
                        Size(sz, sz * 2.2f),
                        CornerRadius(sz * 0.5f),
                    )
                }
            }
        }

        OrbKeyboardTheme.JUNGLE -> {
            // Canopy sun shafts, layered giant leaves and drifting mist
            // (the waterfall, bird and hero fireflies stay in the mic box).
            glowBlob(w * 0.35f, h * 0.1f, h * 0.8f, Color(0xFFE6FF9A), 0.16f)
            for (i in 0 until 4) {
                val x = w * (0.12f + i * 0.22f)
                val pth = Path()
                pth.moveTo(x, 0f); pth.lineTo(x + (18f + 8f * (i % 2)) * u, 0f)
                pth.lineTo(x + 110f * u, h); pth.lineTo(x + 40f * u, h); pth.close()
                drawPath(pth, Color(0xFFD7FF9A).copy(alpha = 0.055f))
            }
            val leafColors = listOf(Color(0xFF1E7A4C), Color(0xFF2E9C64), Color(0xFF55C285))
            for (i in 0 until 6) {
                val left = i % 2 == 0
                val x = if (left) 8f * u else w - 8f * u
                val y = h * (0.18f + i * 0.15f)
                val rot = (if (left) 28f else 152f) + sf(t * TAU * 0.4f + i) * 8f
                drawLeaf(x, y, (34f + (i % 3) * 6f) * u, rot, leafColors[i % leafColors.size].copy(alpha = 0.36f), Color(0xFF0E3D27).copy(alpha = 0.45f))
            }
            for (i in 0 until 14) {
                val mx = frac(t * (0.04f + 0.03f * hash01(i + 3)) + hash01(i + 17)) * (w + 40f * u) - 20f * u
                val my = h * (0.25f + 0.6f * hash01(i + 29))
                val mr = (12f + 8f * hash01(i + 7)) * u
                val a = 0.08f + 0.04f * (0.5f + 0.5f * sf(t * TAU * 0.6f + i))
                softGlow(Offset(mx, my), mr * 2f, Color(0xFFBFF7D2), a)
            }
            bokeh(10, Color(0xFF9BFFB8), 51, 0.10f)
        }

        OrbKeyboardTheme.LAVA -> {
            glowBlob(w * 0.5f, h, h * 0.65f, Color(0xFFFF5A2A), 0.24f)
            // glowing cracks across the dark ground
            for (i in 0 until 5) {
                val pth = Path()
                val y0 = h * (0.34f + i * 0.13f)
                pth.moveTo(-w * 0.05f, y0)
                var x = 0f
                var seg = 0
                while (x < w * 1.05f) {
                    x += (30f + 24f * hash01(i * 7 + seg)) * u
                    val ny = y0 + (hash01(i * 13 + seg + 3) - 0.5f) * 26f * u
                    pth.lineTo(x, ny)
                    seg++
                }
                drawPath(pth, Color(0xFFFF5A2A).copy(alpha = 0.25f + 0.12f * sf(t * TAU * 0.4f + i)), style = Stroke(2.2f * u, cap = StrokeCap.Round))
                drawPath(pth, Color(0xFFFFD166).copy(alpha = 0.35f), style = Stroke(0.8f * u, cap = StrokeCap.Round))
            }
            for (i in 0 until 36) {
                val life = frac(t * (0.22f + 0.18f * hash01(i + 5)) + hash01(i + 7))
                val ex = w * hash01(i + 11) + sf(t * TAU * 1.2f + i) * 6f * u
                val ey = h - life * h * 0.85f
                drawEmber(ex, ey, (1f + 1.4f * hash01(i + 3)) * u, Color(0xFFFFB347).copy(alpha = (1f - life) * 0.8f))
            }
            for (i in 0 until 5) {
                val life = frac(t * 0.6f + i * 0.22f)
                drawCircle(Color(0xFF6E4034).copy(alpha = 0.12f * (1f - life)), (8f + life * 12f) * u, Offset(w * (0.1f + i * 0.2f), h * 0.9f - life * h * 0.3f))
            }
        }

        OrbKeyboardTheme.CIRCUIT -> {
            val c1 = Color(0xFF38F2FF)
            for (i in 0 until 10) {
                val y = h * (0.08f + i * 0.095f)
                val x0 = (hash01(i + 3) * 60f + 10f) * u
                val pth = Path()
                pth.moveTo(-10f * u, y); pth.lineTo(x0, y)
                pth.lineTo(x0 + 14f * u, y + 14f * u)
                pth.lineTo(x0 + (110f + 28f * i) * u, y + 14f * u)
                drawPath(pth, c1.copy(alpha = 0.16f), style = Stroke(1.3f * u, cap = StrokeCap.Round))
                val pulseLife = frac(t * (0.22f + 0.05f * i) + hash01(i + 19))
                val px = x0 + 30f * u + pulseLife * (80f + 14f * i) * u
                softGlow(Offset(px, y + 14f * u), 6f * u, c1, 0.32f)
                drawCircle(c1.copy(alpha = 0.85f), 1.6f * u, Offset(px, y + 14f * u).let { Offset((it.x).coerceAtMost((x0 + (110f + 28f * i) * u)), it.y) })
                drawCircle(c1.copy(alpha = 0.4f), 2.4f * u, Offset(x0, y), style = Stroke(1.1f * u))
            }
            for (i in 0 until 6) {
                val x = w * (0.12f + i * 0.15f)
                drawLine(c1.copy(alpha = 0.12f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.1f * u)
                val y = frac(t * (0.2f + i * 0.04f) + i * 0.23f) * h
                softGlow(Offset(x, y), 7f * u, c1, 0.3f)
                drawCircle(Color(0xFF9FFFFF), 1.8f * u, Offset(x, y))
            }
        }

        OrbKeyboardTheme.LANTERNS -> {
            // Hanging lantern garlands and warm bokeh
            // (the floating sky lanterns and mountain stay in the mic box).
            drawStars(t, Color(0xFFFFF2D8), 34, u, h * 0.7f)
            val lanternColors = listOf(Color(0xFFFFB65C), Color(0xFFFF8A3D), Color(0xFFFFD166))
            for (i in 0 until 3) {
                val yBase = h * (0.16f + i * 0.16f)
                val pth = Path()
                pth.moveTo(-w * 0.02f, yBase + 8f * u)
                pth.quadraticTo(w * 0.5f, yBase + (22f + i * 4f) * u, w * 1.02f, yBase + 4f * u)
                drawPath(pth, Color(0xFFFFD9A0).copy(alpha = 0.16f), style = Stroke(1.2f * u))
                val count = 7 + i * 2
                for (k in 0 until count) {
                    val q = k / (count - 1f)
                    val x = w * q
                    val y = (1 - q) * (1 - q) * (yBase + 8f * u) + 2 * (1 - q) * q * (yBase + (22f + i * 4f) * u) + q * q * (yBase + 4f * u)
                    val sway = sf(t * TAU * 0.7f + i + k * 0.5f) * 4f * u
                    val lx = x + sway
                    val ly = y + 8f * u
                    softGlow(Offset(lx, ly), 18f * u, Color(0xFFFFB65C), 0.22f)
                    drawLine(Color(0xFFFFE0B0).copy(alpha = 0.4f), Offset(lx, y), Offset(lx, ly), strokeWidth = 0.9f * u)
                    drawCircle(lanternColors[k % lanternColors.size].copy(alpha = 0.75f), (3f + 1.5f * (k % 2)) * u, Offset(lx, ly))
                }
            }
            bokeh(14, Color(0xFFFFB65C), 41, 0.12f)
        }

        OrbKeyboardTheme.MANDALA -> {
            // Radiating lotus rays, scattered star sparkles and soft corner arcs
            // (the rotating central mandala stays in the mic box).
            glowBlob(w * 0.5f, h * 0.1f, h * 0.65f, p.accent, 0.10f)
            val origin = Offset(w * 0.5f, h * 1.15f)
            for (i in 0 until 27) {
                val a = -PI_F / 2f + (i - 13f) * 0.07f + sf(t * TAU * 0.25f + i * 0.4f) * 0.01f
                val len = h * (0.65f + 0.3f * hash01(i + 5)) + sf(t * TAU * 0.5f + i) * 8f * u
                drawLine(
                    p.accent.copy(alpha = 0.08f + 0.05f * (i % 2)),
                    origin, Offset(origin.x + cf(a) * len * 1.4f, origin.y + sf(a) * len * 1.4f),
                    strokeWidth = (1.5f + (i % 3)) * u, cap = StrokeCap.Round,
                )
            }
            for (i in 0 until 16) {
                val sx = w * hash01(i * 7 + 3)
                val sy = h * (0.12f + 0.72f * hash01(i * 11 + 5))
                val tw = 0.4f + 0.6f * (0.5f + 0.5f * sf(t * TAU * 1.1f + i))
                val r = (2.2f + 2f * hash01(i + 9)) * u
                val col = p.accent.copy(alpha = 0.14f + 0.3f * tw)
                rotate(t * 18f + i * 23f, Offset(sx, sy)) {
                    drawLine(col, Offset(sx - r, sy), Offset(sx + r, sy), strokeWidth = 0.9f * u, cap = StrokeCap.Round)
                    drawLine(col, Offset(sx, sy - r), Offset(sx, sy + r), strokeWidth = 0.9f * u, cap = StrokeCap.Round)
                }
                drawCircle(p.accent.copy(alpha = 0.25f + 0.3f * tw), 1.2f * u, Offset(sx, sy))
            }
            for (cx in listOf(0f, w)) {
                for (cy in listOf(0f, h)) {
                    for (ring in 1..3) {
                        drawCircle(p.accent.copy(alpha = 0.10f), (18f + ring * 16f) * u, Offset(cx, cy), style = Stroke(1.1f * u))
                    }
                }
            }
        }

        OrbKeyboardTheme.BIRDS -> {
            // Dawn horizon glow, cloud wisps and a drifting V-formation
            // (the big sun disc and low hills stay in the mic box).
            glowBlob(w * 0.5f, h * 1.05f, h * 0.8f, Color(0xFFFFD166), 0.22f)
            for (i in 0 until 6) {
                val y = h * (0.14f + i * 0.11f)
                val x = -w * 0.2f + frac(t * 0.04f + i * 0.23f) * w * 1.4f
                drawCloud(x, y, (26f + 8f * (i % 3)) * u, Color(0xFFFFE8D0), 0.22f)
            }
            val progress = frac(t * 0.055f + 0.08f)
            for (k in 0 until 16) {
                val side = if (k % 2 == 0) 1f else -1f
                val rank = (k / 2 + 1)
                val baseX = -80f * u + progress * (w + 160f * u)
                val bx = baseX + side * rank * 11f * u
                val by = h * (0.34f + rank * 0.032f) + sf(t * TAU * 0.4f + k) * 3f * u
                drawBird(bx, by, (4.5f + 1.8f * (k % 3)) * u, 0.5f + 0.5f * sf(t * TAU * 2.2f + k), Color(0xFF1E1838).copy(alpha = 0.42f))
            }
        }
    }
}

// small helper used above to keep SAND clean
private fun s(v: Float): Float = sf(v)
