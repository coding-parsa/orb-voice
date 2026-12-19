package io.github.codingparsa.orb.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.codingparsa.orb.ime.DictationPhase
import io.github.codingparsa.orb.ui.theme.LocalOrbDark
import io.github.codingparsa.orb.ui.theme.OrbAccentBrush
import io.github.codingparsa.orb.ui.theme.OrbCoral
import io.github.codingparsa.orb.ui.theme.OrbMagenta
import io.github.codingparsa.orb.ui.theme.OrbPeach
import io.github.codingparsa.orb.ui.theme.OrbViolet
import io.github.codingparsa.orb.ui.theme.OrbWarmBrush

/** The Orb brand mark: a coral-to-violet sphere with a white microphone glyph and voice arc. */
@Composable
fun OrbMark(modifier: Modifier = Modifier, size: Dp = 40.dp, withGlow: Boolean = true) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = center
        if (withGlow) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OrbMagenta.copy(alpha = 0.35f), Color.Transparent),
                    center = c,
                    radius = r * 1.28f,
                ),
                radius = r,
                center = c,
            )
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(OrbPeach, OrbCoral, OrbMagenta, OrbViolet),
                center = Offset(c.x - r * 0.34f, c.y - r * 0.4f),
                radius = r * 1.85f,
            ),
            radius = r,
            center = c,
        )
        // soft top highlight
        drawCircle(
            color = Color.White.copy(alpha = 0.22f),
            radius = r * 0.3f,
            center = Offset(c.x - r * 0.32f, c.y - r * 0.4f),
        )
        // rim light
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.55f), Color.Transparent, Color.Black.copy(alpha = 0.18f)),
                start = Offset(c.x - r, c.y - r),
                end = Offset(c.x + r, c.y + r),
            ),
            radius = r,
            center = c,
            style = Stroke(width = r * 0.05f),
        )
        // microphone glyph
        val micW = r * 0.36f
        val micH = r * 0.56f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.96f),
            topLeft = Offset(c.x - micW / 2f, c.y - r * 0.46f),
            size = Size(micW, micH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(micW / 2f, micW / 2f),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.96f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(c.x - r * 0.34f, c.y - r * 0.26f),
            size = Size(r * 0.68f, r * 0.68f),
            style = Stroke(width = r * 0.09f, cap = StrokeCap.Round),
        )
        drawLine(
            color = Color.White.copy(alpha = 0.96f),
            start = Offset(c.x, c.y + r * 0.42f),
            end = Offset(c.x, c.y + r * 0.6f),
            strokeWidth = r * 0.09f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * The big round microphone orb on the keyboard. Idle breathes gently, recording glows with the
 * microphone level, and loading/finishing show a rotating arc around the sphere.
 */
@Composable
fun OrbMicButton(
    phase: DictationPhase,
    level: Float,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diameter: Dp = 88.dp,
) {
    val dark = LocalOrbDark.current
    val transition = rememberInfiniteTransition(label = "orb-motion")
    val breathe by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1050, easing = LinearEasing)),
        label = "spin",
    )
    val smoothLevel by animateFloatAsState(
        targetValue = level.coerceIn(0f, 1f),
        animationSpec = tween(90),
        label = "level",
    )
    val recording = phase is DictationPhase.Recording
    val loading = phase is DictationPhase.Loading || phase is DictationPhase.Finishing
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(diameter + 36.dp)) {
            val c = center
            val baseR = diameter.toPx() / 2f
            val pulse = if (recording) 1f + 0.035f * smoothLevel else breathe
            val radius = baseR * (if (enabled) 1f else 0.9f) * (if (loading) 0.98f else pulse)

            if (enabled && (recording || loading)) {
                // halo glow
                val haloAlpha = if (recording) 0.26f + 0.34f * smoothLevel else 0.22f
                val haloR = baseR * (if (recording) 1.36f + 0.34f * smoothLevel else 1.24f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(OrbMagenta.copy(alpha = haloAlpha), OrbMagenta.copy(alpha = 0f)),
                        center = c,
                        radius = haloR,
                    ),
                    radius = haloR,
                    center = c,
                )
            }

            // drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = if (dark) 0.5f else 0.16f),
                radius = radius,
                center = Offset(c.x, c.y + baseR * 0.1f),
            )

            // sphere
            val sphereBrush = if (enabled) {
                Brush.radialGradient(
                    colors = listOf(OrbPeach, OrbCoral, OrbMagenta, OrbViolet),
                    center = Offset(c.x - radius * 0.34f, c.y - radius * 0.4f),
                    radius = radius * 1.9f,
                )
            } else {
                Brush.radialGradient(
                    colors = listOf(Color(0xFF6B6474), Color(0xFF3E3848)),
                    center = Offset(c.x - radius * 0.3f, c.y - radius * 0.35f),
                    radius = radius * 1.7f,
                )
            }
            drawCircle(brush = sphereBrush, radius = radius, center = c)

            // gloss and rim
            drawCircle(
                color = Color.White.copy(alpha = if (enabled) 0.24f else 0.08f),
                radius = radius * 0.3f,
                center = Offset(c.x - radius * 0.34f, c.y - radius * 0.4f),
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.5f), Color.Transparent, Color.Black.copy(alpha = 0.2f)),
                    start = Offset(c.x - radius, c.y - radius),
                    end = Offset(c.x + radius, c.y + radius),
                ),
                radius = radius,
                center = c,
                style = Stroke(width = baseR * 0.035f),
            )

            if (loading) {
                val ringR = radius + 7.dp.toPx()
                drawArc(
                    color = Color.White.copy(alpha = 0.9f),
                    startAngle = spin,
                    sweepAngle = 108f,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR, c.y - ringR),
                    size = Size(ringR * 2f, ringR * 2f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            if (recording) {
                // level-reactive voice arcs on both sides
                val arcR = radius + 8.dp.toPx()
                val sweep = 34f + 34f * smoothLevel
                val alpha = 0.35f + 0.55f * smoothLevel
                for (centerAngle in listOf(180f, 0f)) {
                    drawArc(
                        color = OrbCoral.copy(alpha = alpha),
                        startAngle = centerAngle - sweep / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(c.x - arcR, c.y - arcR),
                        size = Size(arcR * 2f, arcR * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }

        if (recording) {
            // stop glyph
            Canvas(Modifier.size(diameter * 0.3f)) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.96f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.24f),
                )
            }
        } else {
            ValGlyph(modifier = Modifier.size(diameter * 0.42f), tint = Color.White.copy(alpha = if (enabled) 0.96f else 0.72f))
        }
    }
}

@Composable
private fun ValGlyph(modifier: Modifier, tint: Color) {
    Icon(
        imageVector = OrbIcons.Mic,
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}

/** Primary action button filled with the Orb coral-magenta gradient. */
@Composable
fun OrbGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(50)
    val background = if (enabled) Modifier.background(OrbAccentBrush) else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    Row(
        modifier = modifier
            .clip(shape)
            .then(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val content = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, color = content, fontWeight = FontWeight.SemiBold)
    }
}

/** Small rounded status chip, e.g. "On-device" or "Not installed". */
@Composable
fun OrbPill(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    icon: ImageVector? = null,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(13.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
    }
}

/** A rounded surface card used across the app's three tabs. */
@Composable
fun OrbCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    val colors = MaterialTheme.colorScheme
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = colors.surface,
            contentColor = colors.onSurface,
            tonalElevation = 1.dp,
            shadowElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Column(Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = colors.surface,
            contentColor = colors.onSurface,
            tonalElevation = 1.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
        ) {
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}

/** Card header with an optional icon, title, subtitle and trailing content. */
@Composable
fun OrbCardHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing()
    }
}

/** Simple segmented control made of selectable pills. */
@Composable
fun OrbSegmentedChoice(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.surfaceContainerHigh)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        for ((key, label) in options) {
            val selected = key == selectedKey
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) colors.primary else Color.Transparent)
                    .clickable(role = Role.RadioButton) { onSelect(key) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A tiny colored dot for status lines. */
@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(color))
}

/** Decorative gradient glow behind hero elements. */
@Composable
fun OrbGlowBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        OrbMagenta.copy(alpha = 0.30f),
                        OrbCoral.copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = size.minDimension * 0.7f,
                ),
            )
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content() }
    }
}

/** Small warm gradient strip used as a section eyebrow accent. */
@Composable
fun GradientEyebrow(text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(width = 14.dp, height = 3.dp).clip(RoundedCornerShape(50)).background(OrbWarmBrush))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** A compact chip showing a language short code. */
@Composable
fun LanguageBadge(short: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (highlighted) colors.primaryContainer else colors.surfaceContainerHigh)
            .border(1.dp, if (highlighted) colors.primary.copy(alpha = 0.5f) else colors.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = short,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (short.length > 2) 9.5.sp else 11.sp, letterSpacing = 0.2.sp),
            fontWeight = FontWeight.Bold,
            color = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

/** Centered small progress bar. */
@Composable
fun OrbThinProgress(progress: Float?, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    if (progress == null) {
        androidx.compose.material3.LinearProgressIndicator(
            modifier = modifier,
            color = colors.primary,
            trackColor = colors.surfaceVariant,
        )
    } else {
        androidx.compose.material3.LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = modifier,
            color = colors.primary,
            trackColor = colors.surfaceVariant,
        )
    }
}

/** Padding presets for compact buttons. */
val CompactButtonPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)

