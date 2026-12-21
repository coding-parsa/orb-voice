package io.github.codingparsa.orb.ui.ime

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import io.github.codingparsa.orb.keyboard.QuoteEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun frac(seed: Int): Float {
    val x = (seed * 1103515245 + 12345) and 0x7fffffff
    return (x % 10000) / 10000f
}

private val GOLD = Color(0xFFFFD166)
private val SKY = Color(0xFF9FD8FF)
private val CYAN = Color(0xFF7DF9FF)
private val PINK = Color(0xFFFF6B9A)
private val GREEN = Color(0xFF7BE495)
private val ORANGE = Color(0xFFFF9F43)
private val VIOLET = Color(0xFFB388FF)
private val RED = Color(0xFFFF6B6B)
private val BLUE = Color(0xFF6BCBFF)

/** Minimal procedural Canvas transitions for the idle quote slideshow (no external assets/SDKs). */
@Composable
internal fun QuoteEffectOverlay(
    effect: QuoteEffect,
    progress: () -> Float,
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val t = progress().coerceIn(0f, 1f)
        if (t >= 0.999f) return@Canvas
        drawQuoteEffect(effect, t, palette)
    }
}

private fun DrawScope.drawQuoteEffect(effect: QuoteEffect, t: Float, palette: KeyboardPalette) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val fade = 1f - t
    val accent = palette.accent
    when (effect) {
        QuoteEffect.LIGHTNING -> {
            drawRect(Color.White.copy(alpha = 0.10f * fade))
            val flash = if (t < 0.22f) 1f else fade * 0.8f
            repeat(2) { bolt ->
                val path = Path()
                val startX = w * (0.32f + 0.42f * bolt + 0.08f * frac(bolt + 3))
                path.moveTo(startX, 0f)
                for (seg in 1..5) {
                    val nx = startX + (frac(seg + bolt * 9) - 0.5f) * w * 0.30f
                    val ny = h * seg / 5f
                    path.lineTo(nx.toFloat(), ny)
                }
                drawPath(
                    path,
                    color = if (bolt == 0) Color(0xFFEAF2FF) else accent,
                    alpha = (flash * (if (bolt == 0) 0.95f else 0.55f)).coerceIn(0f, 1f),
                    style = Stroke(width = (if (bolt == 0) 2.2f else 1.2f).dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        QuoteEffect.FIRE -> {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, ORANGE.copy(alpha = 0.18f * fade), Color.Transparent),
                    startY = 0f,
                    endY = h,
                ),
            )
            repeat(12) { i ->
                val local = ((t * 1.15f + frac(i)) % 1f + 1f) % 1f
                val x = w * (0.08f + 0.84f * frac(i + 11)) + sin(local * 8f + i) * w * 0.02f
                val y = h * (1.05f - local * 1.05f)
                val r = (1.2f + 2.6f * (1f - local)) * density
                val color = when (i % 3) {
                    0 -> GOLD
                    1 -> ORANGE
                    else -> RED
                }
                drawCircle(color.copy(alpha = (0.75f * sin(local * PI).toFloat()).coerceIn(0f, 1f)), radius = r, center = Offset(x, y))
            }
        }
        QuoteEffect.WIND -> {
            repeat(6) { i ->
                val path = Path()
                val yBase = h * (0.14f + 0.72f * frac(i + 4))
                val xStart = -w * 0.25f + t * w * 1.45f + (i % 3) * w * 0.12f
                val len = w * (0.35f + 0.28f * frac(i + 9))
                path.moveTo(xStart, yBase)
                path.cubicTo(
                    xStart + len * 0.35f, yBase - h * 0.18f,
                    xStart + len * 0.65f, yBase + h * 0.16f,
                    xStart + len, yBase,
                )
                drawPath(
                    path,
                    color = if (i % 2 == 0) SKY else Color.White,
                    alpha = 0.55f * fade,
                    style = Stroke(width = (1.2f + (i % 3) * 0.35f).dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        QuoteEffect.RAIN -> {
            repeat(16) { i ->
                val local = ((t * 1.05f + frac(i)) % 1f + 1f) % 1f
                val x = w * (frac(i + 20) * 1.15f - 0.08f)
                val y = -h * 0.2f + local * h * 1.4f
                drawLine(
                    color = SKY.copy(alpha = 0.65f * sin(local * PI).toFloat().coerceAtLeast(0.15f)),
                    start = Offset(x, y),
                    end = Offset(x - 4.dp.toPx(), y + (8 + (i % 3) * 3).dp.toPx()),
                    strokeWidth = 1.3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        QuoteEffect.SNOW -> {
            repeat(18) { i ->
                val local = ((t * 0.9f + frac(i + 30)) % 1f + 1f) % 1f
                val x = w * frac(i + 50) + sin(t * 2f * PI.toFloat() + i) * 6.dp.toPx()
                val y = local * (h + 8.dp.toPx()) - 4.dp.toPx()
                val r = (1.1f + 1.5f * frac(i + 3)) * density
                drawCircle(Color.White.copy(alpha = 0.78f * fade), r, Offset(x, y))
            }
        }
        QuoteEffect.RIPPLE -> {
            repeat(4) { i ->
                val radius = (t * (w * 0.72f) + i * 6.dp.toPx())
                val alpha = ((1f - t) * (1f - i * 0.18f)).coerceIn(0f, 1f)
                drawCircle(
                    color = if (i % 2 == 0) accent else Color.White,
                    radius = radius,
                    center = Offset(cx, cy),
                    alpha = alpha * 0.75f,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }
        }
        QuoteEffect.WAVE -> {
            repeat(3) { band ->
                val path = Path()
                val baseY = h * (0.35f + band * 0.18f)
                val phase = t * 2f * PI.toFloat() + band * 0.9f
                var x = -4.dp.toPx()
                path.moveTo(x, baseY + sin(phase) * 3.dp.toPx())
                while (x < w + 8.dp.toPx()) {
                    x += 6.dp.toPx()
                    val y = baseY + sin(phase + x / w * 4.2f) * (4f + band * 1.4f).dp.toPx()
                    path.lineTo(x, y)
                }
                drawPath(
                    path,
                    color = when (band) {
                        0 -> accent
                        1 -> BLUE
                        else -> VIOLET
                    },
                    alpha = 0.62f * fade,
                    style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        QuoteEffect.AURORA -> {
            repeat(5) { i ->
                val x = w * (0.05f + i * 0.21f) + sin(t * PI.toFloat() + i) * 10.dp.toPx()
                val color = when (i % 4) {
                    0 -> accent
                    1 -> VIOLET
                    2 -> CYAN
                    else -> PINK
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, color.copy(alpha = 0.34f * sin(t * PI).toFloat()), Color.Transparent),
                        startY = 0f,
                        endY = h,
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(w * 0.20f, h),
                )
            }
        }
        QuoteEffect.STARDUST -> {
            repeat(16) { i ->
                val x = w * frac(i + 5)
                val y = h * frac(i + 41)
                val twinkle = sin((t * PI + i * 0.7f).toDouble()).toFloat().coerceIn(0f, 1f)
                val r = (0.9f + 1.8f * twinkle) * density
                val color = if (i % 3 == 0) GOLD else Color.White
                drawCircle(color.copy(alpha = (0.35f + 0.55f * twinkle) * fade), r, Offset(x, y))
                drawLine(color.copy(alpha = 0.35f * twinkle * fade), Offset(x - r * 2.2f, y), Offset(x + r * 2.2f, y), 0.8.dp.toPx())
                drawLine(color.copy(alpha = 0.35f * twinkle * fade), Offset(x, y - r * 2.2f), Offset(x, y + r * 2.2f), 0.8.dp.toPx())
            }
        }
        QuoteEffect.PETALS -> {
            repeat(10) { i ->
                val local = ((t + frac(i + 6)) % 1f)
                val x = w * frac(i + 13) + sin(local * 5f + i) * w * 0.08f
                val y = local * (h + 12.dp.toPx()) - 6.dp.toPx()
                val color = when (i % 3) {
                    0 -> PINK
                    1 -> GOLD
                    else -> accent
                }
                rotate(local * 180f + i * 20f, Offset(x, y)) {
                    drawOval(
                        color = color.copy(alpha = 0.72f * fade),
                        topLeft = Offset(x - 3.2.dp.toPx(), y - 1.5.dp.toPx()),
                        size = Size(6.4.dp.toPx(), 3.dp.toPx()),
                    )
                }
            }
        }
        QuoteEffect.PIXELS -> {
            val cols = 12
            val rows = 4
            val cw = w / cols
            val ch = h / rows
            for (r in 0 until rows) for (c in 0 until cols) {
                val idx = r * cols + c
                val threshold = frac(idx + 7) * 0.65f
                val local = ((t - threshold) / 0.35f).coerceIn(0f, 1f)
                if (local <= 0f) continue
                val a = (1f - local) * 0.55f
                val color = if ((r + c) % 3 == 0) accent else if ((r + c) % 2 == 0) SKY else Color.White
                drawRoundRect(
                    color = color.copy(alpha = a),
                    topLeft = Offset(c * cw + cw * 0.15f, r * ch + ch * 0.15f),
                    size = Size(cw * 0.7f, ch * 0.7f),
                    cornerRadius = CornerRadius(1.2.dp.toPx()),
                )
            }
        }
        QuoteEffect.SMOKE -> {
            repeat(8) { i ->
                val local = ((t * 0.9f + frac(i + 28)) % 1f)
                val x = w * (0.1f + 0.8f * frac(i + 32)) + sin(local * 4f + i) * 5.dp.toPx()
                val y = h * (1.05f - local * 0.9f)
                val radius = (5f + local * 12f).dp.toPx()
                drawCircle(
                    color = (if (i % 2 == 0) palette.hint else Color.White).copy(alpha = 0.14f * fade),
                    radius = radius,
                    center = Offset(x, y),
                )
            }
        }
        QuoteEffect.COMET -> {
            val x = -w * 0.1f + t * w * 1.2f
            val y = h * 0.15f + t * h * 0.7f
            repeat(3) { tail ->
                val back = (3f + tail * 3f) * (1f - t * 0.2f)
                drawLine(
                    color = (if (tail == 0) Color.White else accent).copy(alpha = (0.7f - tail * 0.2f) * fade),
                    start = Offset(x - back * 3.dp.toPx(), y - back * 1.6.dp.toPx()),
                    end = Offset(x, y),
                    strokeWidth = (2.2f - tail * 0.5f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(GOLD.copy(alpha = 0.9f * fade), 2.6.dp.toPx(), Offset(x, y))
            drawCircle(Color.White.copy(alpha = 0.8f * fade), 1.2.dp.toPx(), Offset(x, y))
        }
        QuoteEffect.PRISM -> {
            val colors = listOf(RED, ORANGE, GOLD, GREEN, BLUE, VIOLET)
            colors.forEachIndexed { i, color ->
                val path = Path()
                val spread = (0.04f + 0.035f * i) * h
                path.moveTo(cx, cy)
                path.lineTo(w + 12.dp.toPx(), cy - spread + (t - 0.5f) * 8.dp.toPx())
                path.lineTo(w + 12.dp.toPx(), cy + spread + (t - 0.5f) * 8.dp.toPx())
                path.close()
                drawPath(path, color.copy(alpha = 0.22f * fade))
            }
            drawCircle(Color.White.copy(alpha = 0.6f * fade), 2.2.dp.toPx(), Offset(cx, cy))
        }
        QuoteEffect.INK -> {
            val base = (t * 18.dp.toPx()).coerceAtLeast(1f)
            repeat(7) { i ->
                val angle = i * 0.9f
                val dist = base * 0.55f
                val x = cx + cos(angle) * dist
                val y = cy + sin(angle) * dist * 0.75f
                val r = base * (0.45f + 0.18f * frac(i + 3))
                drawCircle(
                    color = (if (i % 2 == 0) accent else VIOLET).copy(alpha = 0.45f * fade),
                    radius = r,
                    center = Offset(x, y),
                )
            }
            repeat(5) { i ->
                val angle = i * 1.3f + 0.6f
                val dist = base * (1.1f + 0.3f * i)
                drawCircle(
                    color = (if (i % 2 == 0) accent else VIOLET).copy(alpha = 0.55f * fade),
                    radius = (1.2f + 0.5f * (i % 3)).dp.toPx(),
                    center = Offset(cx + cos(angle) * dist, cy + sin(angle) * dist * 0.7f),
                )
            }
        }
        QuoteEffect.CONFETTI -> {
            val colors = listOf(accent, GOLD, GREEN, PINK, BLUE, VIOLET)
            repeat(22) { i ->
                val angle = frac(i + 17) * 2f * PI.toFloat()
                val speed = (0.35f + frac(i + 29) * 0.65f) * w * 0.6f
                val x = cx + cos(angle) * speed * t
                val y = cy + sin(angle) * speed * t * 0.8f + t * t * h * 0.22f
                rotate(i * 31f + t * 260f, Offset(x, y)) {
                    drawRect(
                        color = colors[i % colors.size].copy(alpha = 0.82f * fade),
                        topLeft = Offset(x - 2.2.dp.toPx(), y - 1.2.dp.toPx()),
                        size = Size(4.4.dp.toPx(), 2.4.dp.toPx()),
                    )
                }
            }
        }
        QuoteEffect.BUBBLES -> {
            repeat(12) { i ->
                val local = ((t * 1.1f + frac(i + 7)) % 1f)
                val x = w * frac(i + 22) + sin(local * 5f + i) * 4.dp.toPx()
                val y = h * (1.05f - local * 1.05f)
                val r = (1.8f + 3.2f * frac(i + 9)) * density
                drawCircle(
                    color = SKY.copy(alpha = 0.75f * fade),
                    radius = r,
                    center = Offset(x, y),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
            }
        }
        QuoteEffect.FEATHERS -> {
            repeat(6) { i ->
                val local = ((t * 0.95f + frac(i + 8)) % 1f)
                val x = w * (0.05f + local * 0.95f)
                val y = h * (0.12f + 0.72f * frac(i + 19)) + sin(local * 5f + i) * 4.dp.toPx()
                val path = Path()
                path.moveTo(x - 10.dp.toPx(), y + 3.dp.toPx())
                path.quadraticBezierTo(x - 2.dp.toPx(), y - 3.dp.toPx(), x + 8.dp.toPx(), y - 1.dp.toPx())
                drawPath(path, Color.White.copy(alpha = 0.55f * fade), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(accent.copy(alpha = 0.6f * fade), 1.8.dp.toPx(), Offset(x + 8.dp.toPx(), y - 1.dp.toPx()))
            }
        }
        QuoteEffect.CIRCUIT -> {
            repeat(4) { i ->
                val path = Path()
                val y0 = h * (0.2f + i * 0.2f)
                val x0 = -w * 0.1f + t * w * 0.85f
                path.moveTo(x0, y0)
                path.lineTo(x0 + w * 0.25f, y0)
                path.lineTo(x0 + w * 0.35f, y0 + h * 0.16f)
                path.lineTo(x0 + w * 0.58f, y0 + h * 0.16f)
                drawPath(
                    path,
                    color = if (i % 2 == 0) CYAN else accent,
                    alpha = 0.7f * fade,
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(Color.White.copy(alpha = 0.8f * fade), 1.6.dp.toPx(), Offset(x0 + w * 0.58f, y0 + h * 0.16f))
            }
        }
        QuoteEffect.SAND -> {
            repeat(28) { i ->
                val local = ((t + frac(i + 10)) % 1f)
                val x = w * (1.05f - local * 1.1f)
                val y = h * frac(i + 27) + sin(local * 7f + i) * 3.dp.toPx()
                drawCircle(
                    color = (if (i % 3 == 0) GOLD else ORANGE).copy(alpha = 0.65f * fade),
                    radius = (0.7f + 0.8f * frac(i + 2)) * density,
                    center = Offset(x, y),
                )
            }
        }
        QuoteEffect.LEAVES -> {
            repeat(8) { i ->
                val local = ((t * 0.95f + frac(i + 14)) % 1f)
                val x = w * frac(i + 36) + sin(local * 4f + i) * w * 0.1f
                val y = local * (h + 10.dp.toPx()) - 5.dp.toPx()
                val color = when (i % 3) {
                    0 -> GREEN
                    1 -> GOLD
                    else -> ORANGE
                }
                rotate(local * 160f + i * 25f, Offset(x, y)) {
                    drawOval(
                        color = color.copy(alpha = 0.7f * fade),
                        topLeft = Offset(x - 3.6.dp.toPx(), y - 1.8.dp.toPx()),
                        size = Size(7.2.dp.toPx(), 3.6.dp.toPx()),
                    )
                    drawLine(
                        color = palette.keyText.copy(alpha = 0.35f * fade),
                        start = Offset(x - 4.dp.toPx(), y),
                        end = Offset(x + 4.dp.toPx(), y),
                        strokeWidth = 0.7.dp.toPx(),
                    )
                }
            }
        }
        QuoteEffect.BLOOM -> {
            val scale = (0.25f + t * 0.9f)
            repeat(12) { i ->
                val angle = i * (2f * PI.toFloat() / 12f) + t * 0.5f
                val inner = 2.dp.toPx() * scale
                val outer = minOf(w, h) * 0.46f * scale
                val color = when (i % 3) {
                    0 -> accent
                    1 -> PINK
                    else -> GOLD
                }
                drawLine(
                    color = color.copy(alpha = 0.6f * fade),
                    start = Offset(cx + cos(angle) * inner, cy + sin(angle) * inner),
                    end = Offset(cx + cos(angle) * outer, cy + sin(angle) * outer),
                    strokeWidth = 1.8.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            drawCircle(Color.White.copy(alpha = 0.65f * fade), 2.dp.toPx(), Offset(cx, cy))
        }
        QuoteEffect.ORBITS -> {
            repeat(3) { i ->
                val angle = i * (PI.toFloat() / 3f)
                rotate(i * 60f, Offset(cx, cy)) {
                    drawOval(
                        color = (if (i % 2 == 0) accent else SKY).copy(alpha = 0.42f * fade),
                        topLeft = Offset(cx - w * 0.32f, cy - h * 0.20f),
                        size = Size(w * 0.64f, h * 0.40f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                val theta = t * 2f * PI.toFloat() + angle + i * 2f
                val px = cx + cos(theta) * w * 0.32f
                val py = cy + sin(theta) * h * 0.20f
                drawCircle((if (i == 0) GOLD else Color.White).copy(alpha = 0.8f * fade), 2.dp.toPx(), Offset(px, py))
            }
        }
        QuoteEffect.SHIMMER -> {
            val bandX = -w * 0.35f + t * w * 1.45f
            val path = Path()
            val bandW = w * 0.22f
            path.moveTo(bandX, 0f)
            path.lineTo(bandX + bandW, 0f)
            path.lineTo(bandX + bandW - h * 0.7f, h)
            path.lineTo(bandX - h * 0.7f, h)
            path.close()
            drawPath(
                path,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.22f * sin(t * PI).toFloat()), Color.Transparent),
                    startX = bandX,
                    endX = bandX + bandW,
                ),
            )
            repeat(5) { i ->
                val x = w * frac(i + 44)
                val y = h * frac(i + 88)
                drawCircle(GOLD.copy(alpha = 0.35f * fade), 1.1.dp.toPx(), Offset(x, y))
            }
        }
    }
}
