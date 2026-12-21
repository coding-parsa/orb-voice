package io.github.codingparsa.orb.ui.ime

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.codingparsa.orb.ime.CardAction
import io.github.codingparsa.orb.ime.DictationPhase
import io.github.codingparsa.orb.ime.ImeCard
import io.github.codingparsa.orb.ime.ImeController
import io.github.codingparsa.orb.ime.ImeUiState
import io.github.codingparsa.orb.ime.SatelliteLayout
import io.github.codingparsa.orb.ime.SatellitePosition
import io.github.codingparsa.orb.ui.OrbIcons
import io.github.codingparsa.orb.ui.OrbMicButton
import io.github.codingparsa.orb.ui.theme.LocalOrbDark
import io.github.codingparsa.orb.ui.theme.OrbCoral
import io.github.codingparsa.orb.ui.theme.OrbMagenta

private val OrbDiameter = 84.dp
private val OrbTouchDiameter = OrbDiameter + 36.dp
private val SatelliteDiameter = SatelliteLayout.DIAMETER_DP.dp
private const val StageHeightDp = 236f
private const val OrbBottomGapDp = 4f

private fun diag(message: String) {
    Log.i("OrbImeDiag", message)
}

/**
 * The entire Orb keyboard surface: an arc stage with the round microphone orb, its optional
 * fan of pinned language circles plus settings circle, the language chip, live transcript pill,
 * and inline guidance/error cards. Stateless: every action is forwarded to [controller].
 */
@Composable
fun OrbKeyboardScreen(controller: ImeController, state: ImeUiState) {
    val colors = MaterialTheme.colorScheme
    val dark = LocalOrbDark.current
    val phase = state.phase
    val recording = phase is DictationPhase.Recording
    val loading = phase is DictationPhase.Loading
    val finishing = phase is DictationPhase.Finishing
    val canOpenArc = state.pinned.isNotEmpty() &&
        (phase is DictationPhase.Idle || phase is DictationPhase.Error)
    val orbEnabled = recording || loading || finishing || state.active != null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(colors.surfaceContainerLow, colors.surface, colors.surface),
                ),
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val changes = event.changes.joinToString { c ->
                            "(${c.position.x.toInt()},${c.position.y.toInt()}) pressed=${c.pressed} consumed=${c.isConsumed}"
                        }
                        diag("pointer type=${event.type} $changes")
                    }
                }
            }
            .padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(StageHeightDp.dp),
        ) {
            val widthDp = maxWidth.value
            val heightDp = maxHeight.value
            val orbCenterX = widthDp / 2f
            val orbCenterY = heightDp - OrbBottomGapDp - OrbTouchDiameter.value / 2f

            // Warm radial glow under the orb.
            Canvas(Modifier.fillMaxSize()) {
                val c = Offset(orbCenterX.dp.toPx(), orbCenterY.dp.toPx())
                val radius = size.minDimension * 0.66f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            OrbMagenta.copy(alpha = if (dark) 0.22f else 0.15f),
                            OrbCoral.copy(alpha = if (dark) 0.08f else 0.06f),
                            Color.Transparent,
                        ),
                        center = c,
                        radius = radius,
                    ),
                    radius = radius,
                    center = c,
                )
            }

            // Tapping empty space around the orb collapses the language fan.
            if (state.arcExpanded) {
                val scrimInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .zIndex(0.2f)
                        .clickable(
                            interactionSource = scrimInteraction,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "Close language fan",
                            onClick = {
                                diag("scrim/background tap -> collapseArc")
                                controller.collapseArc()
                            },
                        )
                        .semantics { contentDescription = "Close language fan" },
                )
            }

            // Live transcript pill while dictating.
            if (recording || finishing) {
                val blank = state.transcript.isBlank()
                val pillText = when {
                    blank && finishing -> "Finishing…"
                    blank -> "Listening…"
                    else -> state.transcript
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 20.dp, end = 20.dp)
                        .zIndex(0.6f),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.8f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (finishing) colors.onSurfaceVariant else OrbMagenta),
                        )
                        Text(
                            text = pillText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (blank) colors.onSurfaceVariant else colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Fan of pinned language circles plus the settings circle.
            if (state.pinned.isNotEmpty()) {
                val itemCount = state.pinned.size + 1
                val positions = remember(itemCount, widthDp, heightDp) {
                    SatelliteLayout.compute(
                        count = itemCount,
                        orbCenterX = orbCenterX,
                        orbCenterY = orbCenterY,
                        widthDp = widthDp,
                        heightDp = heightDp,
                        diameterDp = SatelliteDiameter.value,
                    )
                }
                for (index in 0 until itemCount) {
                    val pos = positions.getOrNull(index) ?: continue
                    val isSettings = index == state.pinned.size
                    val lang = state.pinned.getOrNull(index)
                    key(index) {
                        val selected = lang != null && state.active?.code == lang.code
                        SatelliteCircle(
                            position = pos,
                            fromX = orbCenterX,
                            fromY = orbCenterY,
                            expanded = state.arcExpanded,
                            container = when {
                                isSettings -> colors.onSurface
                                selected -> colors.primaryContainer
                                else -> colors.surfaceContainerHigh
                            },
                            borderColor = when {
                                isSettings -> colors.onSurface
                                selected -> colors.primary
                                else -> colors.outlineVariant
                            },
                            borderWidth = if (selected) 2.dp else 1.dp,
                            contentDescription = if (isSettings) {
                                "Orb settings"
                            } else {
                                "${lang?.name.orEmpty()} language${if (selected) ", selected" else ""}"
                            },
                            onClick = {
                                diag("satellite tap isSettings=$isSettings lang=${lang?.code} arcExpanded=${state.arcExpanded}")
                                if (isSettings) controller.onSettingsTap()
                                else if (lang != null) controller.onLanguageSelected(lang.code)
                            },
                        ) {
                            if (isSettings) {
                                Icon(
                                    imageVector = OrbIcons.Settings,
                                    contentDescription = null,
                                    tint = colors.surface,
                                    modifier = Modifier.size(22.dp),
                                )
                            } else if (lang != null) {
                                Text(
                                    text = lang.short,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.2.sp,
                                    ),
                                    color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Language chip at the orb's top-right corner.
            val active = state.active
            if (active != null) {
                val chipX = orbCenterX + 22f
                val chipY = orbCenterY - 56f
                Box(
                    modifier = Modifier
                        .offset(x = chipX.dp, y = chipY.dp)
                        .size(38.dp)
                        .zIndex(0.9f)
                        .clip(CircleShape)
                        .background(if (state.arcExpanded) colors.primary else colors.surfaceContainerHigh)
                        .border(
                            width = 1.dp,
                            color = if (state.arcExpanded) colors.primary else colors.outlineVariant,
                            shape = CircleShape,
                        )
                        .clickable(
                            enabled = canOpenArc,
                            role = Role.Button,
                            onClickLabel = if (state.arcExpanded) "Close languages" else "Choose language",
                            onClick = {
                                diag("chip tap arcBefore=${state.arcExpanded}")
                                controller.onChipTap()
                            },
                        )
                        .semantics { contentDescription = "Language: ${active.name}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = active.short,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (state.arcExpanded) colors.onPrimary else colors.onSurface,
                        maxLines = 1,
                    )
                }
            }

            // The orb itself.
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = OrbBottomGapDp.dp)
                    .zIndex(0.5f),
            ) {
                OrbMicButton(
                    phase = phase,
                    level = state.level,
                    enabled = orbEnabled,
                    onClick = {
                        diag("orb tap arcExpanded=${state.arcExpanded} enabled=$orbEnabled phase=$phase")
                        if (state.arcExpanded) controller.collapseArc() else controller.onOrbTap()
                    },
                    diameter = OrbDiameter,
                    modifier = Modifier.semantics {
                        contentDescription = if (recording) "Stop dictation" else "Start dictation"
                    },
                )
            }
        }

        val hint = when {
            recording -> "Listening… Tap to finish"
            loading -> "Getting the engine ready…"
            finishing -> "Finishing…"
            phase is DictationPhase.Error -> "Tap the orb to try again"
            state.active == null -> "Add a voice model to start"
            else -> "Tap to speak · ${state.active.name}"
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.labelMedium,
            color = if (recording) colors.primary else colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 2.dp, bottom = 6.dp),
        )

        val banner = state.banner
        if (banner != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.secondaryContainer,
                modifier = Modifier.padding(bottom = 6.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = OrbIcons.Check,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSecondaryContainer,
                    )
                }
            }
        }

        val card = state.card
        if (card !is ImeCard.None) {
            KeyboardCard(card = card, onAction = { controller.onCardAction() })
        }
    }
}

@Composable
private fun SatelliteCircle(
    position: SatellitePosition,
    fromX: Float,
    fromY: Float,
    expanded: Boolean,
    container: Color,
    borderColor: Color,
    borderWidth: Dp,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val progress = remember { Animatable(if (expanded) 1f else 0f) }
    LaunchedEffect(expanded) {
        val target = if (expanded) 1f else 0f
        diag("satellite anim start desc=$contentDescription expanded=$expanded from=${progress.value} target=$target")
        progress.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
        val after = progress.value
        if (after != target) {
            diag("satellite anim snapped desc=$contentDescription after=$after target=$target")
            progress.snapTo(target)
        }
        diag("satellite anim done desc=$contentDescription p=${progress.value} expanded=$expanded")
    }
    val p = progress.value
    if (p <= 0.001f) return
    val radius = SatelliteDiameter.value / 2f
    val toX = position.xDp - radius
    val toY = position.yDp - radius
    val startX = fromX - radius
    val startY = fromY - radius
    val x = startX + (toX - startX) * p
    val y = startY + (toY - startY) * p
    Box(
        modifier = Modifier
            .offset(x = x.dp, y = y.dp)
            .size(SatelliteDiameter)
            .zIndex(1f)
            .graphicsLayer {
                alpha = p.coerceIn(0f, 1f)
                scaleX = 0.5f + 0.5f * p
                scaleY = 0.5f + 0.5f * p
            }
            .clip(CircleShape)
            .background(container)
            .border(borderWidth, borderColor, CircleShape)
            .clickable(
                enabled = expanded && p > 0.7f,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

private data class CardCopy(
    val title: String,
    val message: String,
    val actionLabel: String,
    val icon: ImageVector,
)

@Composable
private fun KeyboardCard(card: ImeCard, onAction: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val copy = when (card) {
        ImeCard.NoModel -> CardCopy(
            title = "No voice model yet",
            message = "Download an official TinyASR pack in Orb to start dictating on this device.",
            actionLabel = "Open Models",
            icon = OrbIcons.Download,
        )
        ImeCard.MicrophonePermission -> CardCopy(
            title = "Microphone permission needed",
            message = "Orb needs the microphone to hear you. Audio stays on this device and is never saved.",
            actionLabel = "Grant microphone",
            icon = OrbIcons.Mic,
        )
        is ImeCard.Error -> {
            val heading = when (card.action) {
                CardAction.RETRY -> "Dictation problem"
                CardAction.OPEN_MODELS -> "Voice model unavailable"
                CardAction.GRANT_MIC -> "Microphone permission needed"
            }
            val label = when (card.action) {
                CardAction.RETRY -> "Retry"
                CardAction.OPEN_MODELS -> "Open Models"
                CardAction.GRANT_MIC -> "Grant microphone"
            }
            CardCopy(heading, card.message, label, OrbIcons.Warning)
        }
        ImeCard.None -> return
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 2.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.8f)),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = copy.icon,
                        contentDescription = null,
                        tint = colors.onErrorContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(copy.title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = copy.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Text(
                        text = copy.actionLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
