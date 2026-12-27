package io.github.codingparsa.orb.ui.ime

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import io.github.codingparsa.orb.data.AppSettings
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.data.KeyboardBackgroundMode
import io.github.codingparsa.orb.data.OrbAppPalette
import io.github.codingparsa.orb.data.OrbKeyboardAccent
import io.github.codingparsa.orb.data.OrbKeyboardFont
import io.github.codingparsa.orb.data.OrbKeyboardHeight
import io.github.codingparsa.orb.data.OrbKeyboardTheme
import io.github.codingparsa.orb.data.KeyboardVoiceMode
import io.github.codingparsa.orb.data.OrbKeyboardVoiceSide
import io.github.codingparsa.orb.ime.CardAction
import io.github.codingparsa.orb.ime.DictationPhase
import io.github.codingparsa.orb.ime.ImeCard
import io.github.codingparsa.orb.ime.ImeController
import io.github.codingparsa.orb.ime.ImeUiState
import io.github.codingparsa.orb.keyboard.BackspaceRepeat
import io.github.codingparsa.orb.keyboard.BidiText
import io.github.codingparsa.orb.keyboard.HitBox
import io.github.codingparsa.orb.keyboard.Emoji
import io.github.codingparsa.orb.keyboard.EmojiCategory
import io.github.codingparsa.orb.keyboard.EnterAction
import io.github.codingparsa.orb.keyboard.EnterKeyGlyph
import io.github.codingparsa.orb.keyboard.EnterKeyVisual
import io.github.codingparsa.orb.keyboard.EnterKeyVisuals
import io.github.codingparsa.orb.keyboard.KeyAction
import io.github.codingparsa.orb.keyboard.KeyGridGeometry
import io.github.codingparsa.orb.keyboard.KeyGridMetrics
import io.github.codingparsa.orb.keyboard.KeyGridRect
import io.github.codingparsa.orb.keyboard.KeyGridRow
import io.github.codingparsa.orb.keyboard.KeySpec
import io.github.codingparsa.orb.keyboard.KeyboardController
import io.github.codingparsa.orb.keyboard.KeyboardLayout
import io.github.codingparsa.orb.keyboard.KeyboardLayouts
import io.github.codingparsa.orb.keyboard.KeyboardPanel
import io.github.codingparsa.orb.keyboard.KeyboardUiState
import io.github.codingparsa.orb.keyboard.QuoteCatalog
import io.github.codingparsa.orb.keyboard.VoiceHintCatalog
import io.github.codingparsa.orb.keyboard.ShiftMode
import io.github.codingparsa.orb.keyboard.SwipePoint
import io.github.codingparsa.orb.keyboard.TouchGestureRules
import io.github.codingparsa.orb.keyboard.nearestHitBoxIndex
import io.github.codingparsa.orb.ime.SatelliteLayout
import io.github.codingparsa.orb.ime.SatellitePosition
import io.github.codingparsa.orb.ui.KeyboardColors
import io.github.codingparsa.orb.ui.OrbIcons
import io.github.codingparsa.orb.ui.theme.LocalOrbDark
import io.github.codingparsa.orb.ui.theme.OrbFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot

@Immutable
internal data class KeyboardPalette(
    val sheetTop: Color,
    val sheetBottom: Color,
    val key: Color,
    val keyText: Color,
    val special: Color,
    val specialText: Color,
    val hint: Color,
    val border: Color,
    val accent: Color,
    val onAccent: Color,
)

private fun buildPalette(settings: AppSettings, dark: Boolean): KeyboardPalette =
    KeyboardThemeSpecs.palette(settings.keyboardTheme, KeyboardColors.accent(settings.keyboardAccent), dark, settings.appPalette)

private fun keyFont(font: OrbKeyboardFont): FontFamily = when (font) {
    OrbKeyboardFont.ROUNDED -> OrbFontFamily
    OrbKeyboardFont.SYSTEM -> FontFamily.Default
    OrbKeyboardFont.MONO -> FontFamily.Monospace
}

private fun gridMetricsFor(height: OrbKeyboardHeight): KeyGridMetrics = when (height) {
    OrbKeyboardHeight.COMPACT -> KeyGridMetrics.Compact
    OrbKeyboardHeight.STANDARD -> KeyGridMetrics.Standard
    OrbKeyboardHeight.TALL -> KeyGridMetrics.Tall
}

private suspend fun loadBackgroundImage(context: Context, uriString: String): ImageBitmap? = withContext(Dispatchers.IO) {
    try {
        val uri = Uri.parse(uriString)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > 1600) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

/**
 * The complete Orb keyboard: compact voice bubble bar, suggestions/candidates, full touch keys,
 * emoji picker, inline compact cards and app-configured themes/backgrounds/fonts/heights.
 */
@Composable
fun OrbKeyboardScreen(
    controller: ImeController,
    emojiCatalog: io.github.codingparsa.orb.keyboard.EmojiCatalog,
    quoteCatalog: QuoteCatalog,
    voiceHintCatalog: VoiceHintCatalog,
    state: ImeUiState,
    keyboardState: KeyboardUiState,
    settings: AppSettings,
) {
    val dark = LocalOrbDark.current
    val palette = remember(settings.keyboardTheme, settings.keyboardAccent, settings.appPalette, dark) { buildPalette(settings, dark) }
    val themeTime = rememberThemeTime()
    val sceneTranslucent = settings.keyboardTheme != OrbKeyboardTheme.HIGH_CONTRAST
    val translucentKeys = settings.keyboardBackgroundMode != KeyboardBackgroundMode.THEME || sceneTranslucent
    val context = LocalContext.current
    val gridMetrics = gridMetricsFor(settings.keyboardHeight)
    val font = keyFont(settings.keyboardFont)
    val suggestionsActive = settings.suggestionsEnabled && !keyboardState.passwordField
    val hasSuggestionContent = keyboardState.spellHint != null ||
        keyboardState.candidates.isNotEmpty() ||
        (suggestionsActive && keyboardState.suggestions.isNotEmpty()) ||
        keyboardState.composing.isNotEmpty()
    // Reserve the strip's constant height when suggestions/autocorrect are enabled so the mic
    // box and keys never move while typing; the strip itself always sits ABOVE the mic box.
    val reserveSuggestionStrip = keyboardState.panel != KeyboardPanel.EMOJI && (
        suggestionsActive || settings.autocorrectEnabled || hasSuggestionContent
        )
    val showSuggestionStrip = reserveSuggestionStrip && hasSuggestionContent
    // The microphone box keeps the same size for touch typing; only the emoji panel uses the compact bar.
    val voiceBarHeightDp = if (keyboardState.panel == KeyboardPanel.EMOJI) 58f else 92f

    var background by remember(settings.keyboardBackgroundUri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(settings.keyboardBackgroundMode, settings.keyboardBackgroundUri) {
        background = if (settings.keyboardBackgroundMode == KeyboardBackgroundMode.IMAGE && !settings.keyboardBackgroundUri.isNullOrBlank()) {
            loadBackgroundImage(context, settings.keyboardBackgroundUri!!)
        } else null
    }

    val touchRows = remember(
        keyboardState.panel,
        keyboardState.layout,
        keyboardState.secondaryPage,
        keyboardState.symbolsPage,
        keyboardState.languageCode,
        settings.persianDigits,
    ) {
        val rows: List<KeyGridRow> = if (keyboardState.panel == KeyboardPanel.SYMBOLS) {
            KeyboardLayouts.symbolsRows(
                keyboardState.symbolsPage,
                keyboardState.languageCode,
                settings.persianDigits,
            ).map { KeyGridRow(it, columns = 10) } +
                listOf(
                    KeyGridRow(
                        KeyboardLayouts.symbolsBottomRow(
                            keyboardState.symbolsPage,
                            keyboardState.languageCode,
                            settings.persianDigits,
                        ),
                        columns = 10,
                    ),
                )
        } else {
            val letterRows = if (keyboardState.secondaryPage && keyboardState.layout.secondaryRows != null) {
                keyboardState.layout.secondaryRows!!
            } else {
                keyboardState.layout.primaryRows
            }
            val columns = keyboardState.layout.gridColumns
            letterRows.map { KeyGridRow(it, columns = columns) } +
                listOf(KeyGridRow(keyboardState.layout.bottomRow, columns = 10))
        }
        KeyGridRows(rows)
    }
    val touchCallbacks = remember(controller) {
        KeyCallbacks(
            onKey = { key -> controller.onTypingFeedback(); controller.onKey(key) },
            onPopupChar = { ch -> controller.onTypingFeedback(); controller.onCharInput(ch) },
            onSwipe = { points, centers ->
                val decoded = controller.decodeSwipe(points, centers)
                val word = decoded.firstOrNull()
                if (word != null) {
                    controller.onTypingFeedback()
                    controller.onSwipeDecoded(word)
                }
            },
            onLongPress = { key ->
                if (key.action == KeyAction.LanguageSwitch) controller.onLanguageFanTap()
            },
        )
    }
    val blurAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val themeBrush = Brush.verticalGradient(listOf(palette.sheetTop, palette.sheetBottom))
    val backgroundBrush = when {
        settings.keyboardBackgroundMode == KeyboardBackgroundMode.IMAGE && background != null -> null
        settings.keyboardBackgroundMode == KeyboardBackgroundMode.GRADIENT ->
            Brush.linearGradient(KeyboardColors.gradientPreset(settings.keyboardBackgroundPreset))
        else -> themeBrush
    }

    Box(Modifier.fillMaxWidth().then(if (backgroundBrush != null) Modifier.background(backgroundBrush) else Modifier)) {
        if (background != null && settings.keyboardBackgroundMode == KeyboardBackgroundMode.IMAGE) {
            Image(
                bitmap = background!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().then(
                    if (blurAvailable) Modifier.blur(18.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle) else Modifier,
                ),
            )
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = if (dark) 0.30f else 0.14f)))
        }
        KeyboardThemeBackdrop(
            theme = settings.keyboardTheme,
            palette = palette,
            time = { themeTime.value },
            appPalette = settings.appPalette,
            modifier = Modifier.matchParentSize().graphicsLayer(
                alpha = if (settings.keyboardBackgroundMode == KeyboardBackgroundMode.THEME) 1f else 0.66f,
            ).then(
                if (blurAvailable) Modifier.blur(8.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle) else Modifier,
            ),
        )
        // Frosted scrim behind the glass keys: keeps foreground text readable on busy scenes/images.
        val themeMode = settings.keyboardBackgroundMode == KeyboardBackgroundMode.THEME
        val highContrast = settings.keyboardTheme == OrbKeyboardTheme.HIGH_CONTRAST
        val scrimTop = when {
            highContrast -> 0.10f
            themeMode && blurAvailable -> 0.20f
            themeMode -> 0.36f
            blurAvailable -> 0.16f
            else -> 0.34f
        }
        val scrimBottom = when {
            highContrast -> 0.14f
            themeMode && blurAvailable -> 0.28f
            themeMode -> 0.46f
            blurAvailable -> 0.22f
            else -> 0.42f
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    listOf(palette.sheetTop.copy(alpha = scrimTop), palette.sheetBottom.copy(alpha = scrimBottom)),
                ),
            ),
        )
        // Android 15+ enforces edge-to-edge drawing for the IME window, so the keyboard
        // content can overlap the gesture/navigation bar. Pad it above that inset on API 35+;
        // older releases already fit the IME window to the navigation bar.
        val navBarPadding = if (Build.VERSION.SDK_INT >= 35) Modifier.navigationBarsPadding() else Modifier
        Column(Modifier.fillMaxWidth().then(navBarPadding)) {
            if (reserveSuggestionStrip) {
                if (showSuggestionStrip) {
                    SuggestionStrip(
                        controller = controller,
                        keyboard = keyboardState,
                        settings = settings,
                        palette = palette,
                    )
                } else {
                    Spacer(Modifier.height(34.dp))
                }
            }
            AnimatedVisibility(
                visible = state.arcExpanded,
                enter = fadeIn(tween(150)) + expandVertically(tween(170), expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(110)) + shrinkVertically(tween(150), shrinkTowards = Alignment.Bottom),
            ) {
                FanStage(
                    controller = controller,
                    state = state,
                    palette = palette,
                    heightDp = 116f,
                    voiceOnRight = settings.keyboardVoiceSide == OrbKeyboardVoiceSide.RIGHT,
                )
            }
            VoiceBar(
                controller = controller,
                state = state,
                voiceOnRight = settings.keyboardVoiceSide == OrbKeyboardVoiceSide.RIGHT,
                voiceMode = settings.keyboardVoiceMode,
                palette = palette,
                quoteCatalog = quoteCatalog,
                voiceHintCatalog = voiceHintCatalog,
                quotesEnabled = settings.quotesEnabled,
                quoteLanguage = keyboardState.languageCode,
                barHeightDp = voiceBarHeightDp,
                theme = settings.keyboardTheme,
                time = { themeTime.value },
                appPalette = settings.appPalette,
            )
            if (state.card !is ImeCard.None) {
                CompactCardBanner(card = state.card, controller = controller, palette = palette)
            }
            when (keyboardState.panel) {
                KeyboardPanel.EMOJI -> {
                    EmojiPanel(
                        controller = controller,
                        emojiCatalog = emojiCatalog,
                        keyboard = keyboardState,
                        settings = settings,
                        palette = palette,
                        font = font,
                        gridMetrics = gridMetrics,
                    )
                }
                KeyboardPanel.SYMBOLS, KeyboardPanel.KEYS -> {
                    if (keyboardState.panel == KeyboardPanel.SYMBOLS && keyboardState.symbolsPage == 2) {
                        NumericKeypad(
                            languageCode = keyboardState.languageCode,
                            localDigits = settings.persianDigits,
                            layout = keyboardState.layout,
                            enterAction = keyboardState.enterAction,
                            palette = palette,
                            font = font,
                            metrics = gridMetrics,
                            translucentKeys = translucentKeys,
                            onKey = touchCallbacks.onKey,
                        )
                    } else {
                        TouchKeys(
                            rows = touchRows,
                            layout = keyboardState.layout,
                            uppercase = keyboardState.uppercase,
                            shift = keyboardState.shift,
                            enterAction = keyboardState.enterAction,
                            secondaryPage = keyboardState.secondaryPage,
                            spaceLabel = keyboardState.languageLabel,
                            palette = palette,
                            font = font,
                            metrics = gridMetrics,
                            translucentKeys = translucentKeys,
                            swipeEnabled = settings.swipeEnabled && keyboardState.panel == KeyboardPanel.KEYS && keyboardState.layout.composition == io.github.codingparsa.orb.keyboard.CompositionMode.NONE,
                            callbacks = touchCallbacks,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.2.dp))
        }
        if (state.banner != null) {
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
                shape = RoundedCornerShape(50),
                color = palette.accent,
            ) {
                Text(
                    text = state.banner ?: "",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    color = palette.onAccent,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

// ---- Voice bar ----

@Composable
private fun FanStage(
    controller: ImeController,
    state: ImeUiState,
    palette: KeyboardPalette,
    heightDp: Float,
    voiceOnRight: Boolean,
) {
    val strings = LocalOrbStrings.current
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().height(heightDp.dp),
    ) {
        val widthDp = maxWidth.value
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = strings["Close language fan"],
                    onClick = { controller.collapseArc() },
                )
                .semantics { contentDescription = strings["Close language fan"] },
        )
        if (state.pinned.isNotEmpty()) {
            val itemCount = state.pinned.size + 1
            val positions = remember(itemCount, widthDp, heightDp, voiceOnRight) {
                SatelliteLayout.computeSideFan(
                    count = itemCount,
                    widthDp = widthDp,
                    heightDp = heightDp,
                    anchorOnRight = voiceOnRight,
                    diameterDp = SatelliteLayout.DIAMETER_DP,
                )
            }
            for (index in 0 until itemCount) {
                val pos = positions.getOrNull(index) ?: continue
                val isSettings = index == state.pinned.size
                val lang = state.pinned.getOrNull(index)
                val selected = lang != null && state.active?.code == lang.code
                val desc = if (isSettings) strings["Orb settings"] else strings.f("%s language%s", lang?.name.orEmpty(), if (selected) strings[", selected"] else "")
                FanSatellite(
                    position = pos,
                    container = if (isSettings) Color(0xFF161120) else if (selected) palette.primaryContainerColor() else palette.key,
                    border = if (selected) palette.accent else palette.border,
                    borderWidth = if (selected) 2.dp else 1.dp,
                    contentDescription = desc,
                    palette = palette,
                    onClick = {
                        if (isSettings) controller.onSettingsTap()
                        else if (lang != null) controller.onLanguageSelected(lang.code)
                    },
                ) {
                    if (isSettings) {
                        Icon(OrbIcons.Settings, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    } else if (lang != null) {
                        Text(
                            text = lang.short,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) palette.onAccent else palette.keyText,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun KeyboardPalette.primaryContainerColor(): Color = accent.copy(alpha = 0.28f)

@Composable
private fun FanSatellite(
    position: SatellitePosition,
    container: Color,
    border: Color,
    borderWidth: Dp,
    contentDescription: String,
    palette: KeyboardPalette,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val diameter = SatelliteLayout.DIAMETER_DP.dp
    val radius = SatelliteLayout.DIAMETER_DP / 2f
    Box(
        modifier = Modifier
            .offset(x = (position.xDp - radius).dp, y = (position.yDp - radius).dp)
            .size(diameter)
            .clip(CircleShape)
            .background(container)
            .border(borderWidth, border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun VoiceBar(
    controller: ImeController,
    state: ImeUiState,
    voiceOnRight: Boolean,
    voiceMode: KeyboardVoiceMode,
    palette: KeyboardPalette,
    quoteCatalog: QuoteCatalog,
    voiceHintCatalog: VoiceHintCatalog,
    quotesEnabled: Boolean,
    quoteLanguage: String,
    barHeightDp: Float,
    theme: OrbKeyboardTheme,
    time: () -> Float,
    appPalette: OrbAppPalette = OrbAppPalette.AURORA,
) {
    val strings = LocalOrbStrings.current
    val phase = state.phase
    val recording = phase is DictationPhase.Recording
    val loading = phase is DictationPhase.Loading
    val finishing = phase is DictationPhase.Finishing
    val active = state.active
    val keyboardHint = voiceHintCatalog.hintFor(quoteLanguage)
    val keyboardRtl = quoteCatalog.isRtl(quoteLanguage)
    val keyboardDirection = if (keyboardRtl) TextDirection.Rtl else TextDirection.Ltr
    val overlayState = remember { QuoteOverlayState() }
    val enabled = recording || loading || finishing || state.active != null
    var pressed by remember { mutableStateOf(false) }
    val textBlock: @Composable RowScope.() -> Unit = {
        val idleHint = phase is DictationPhase.Idle && active != null
        val helperAllowed = remember { controller.helperHintAllowed() }
        var idleHintVisible by remember { mutableStateOf(helperAllowed) }
        LaunchedEffect(active?.code, quoteLanguage, helperAllowed) {
            if (active != null) {
                if (helperAllowed) {
                    idleHintVisible = true
                    delay(3200)
                    idleHintVisible = false
                } else {
                    idleHintVisible = false
                }
            }
        }
        fun hintOr(value: String?, fallback: String): String = value?.takeIf { it.isNotBlank() } ?: fallback
        val holdText = BidiText.forRtl(
            keyboardHint?.hold?.replace("%s", active?.nativeName.orEmpty())
                ?: strings.f(
                    "Hold to speak · %s",
                    if (strings.locale == io.github.codingparsa.orb.i18n.AppLocale.ENGLISH) active?.name.orEmpty() else active?.nativeName.orEmpty(),
                ),
            keyboardRtl,
        )
        val tapText = BidiText.forRtl(
            hintOr(keyboardHint?.tap, strings["Tap for hands-free · release to stop"]),
            keyboardRtl,
        )
        val supportText = hintOr(keyboardHint?.support, strings["Orb is free and private. If it helps you, buy me a coffee ☕"])
        val supportCta = hintOr(keyboardHint?.supportCta, strings["Tap to support Orb"])
        Column(Modifier.weight(1f)) {
            if (idleHint) {
                Box(
                    modifier = Modifier.fillMaxWidth().height((barHeightDp - 8f).dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (idleHintVisible) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = holdText,
                                style = MaterialTheme.typography.labelMedium.copy(textDirection = keyboardDirection),
                                color = palette.keyText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = tapText,
                                style = MaterialTheme.typography.bodySmall.copy(textDirection = keyboardDirection),
                                color = palette.hint,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    if (quotesEnabled && !idleHintVisible) {
                        IdleQuoteSlideshow(
                            controller = controller,
                            catalog = quoteCatalog,
                            languageCode = quoteLanguage,
                            palette = palette,
                            supportText = supportText,
                            supportCta = supportCta,
                            onSupportTap = { controller.onSupportTap() },
                            overlayState = overlayState,
                            expanded = barHeightDp > 60f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            } else {
                val listening = hintOr(keyboardHint?.listening, strings["Listening…"])
                val speakNow = hintOr(keyboardHint?.speakNow, strings["Speak now · tap or release to finish"])
                val finishingText = hintOr(keyboardHint?.finishing, strings["Finishing…"])
                val composingText = hintOr(keyboardHint?.composing, strings["Composing your words"])
                val loadingEngine = hintOr(keyboardHint?.loadingEngine, strings["Getting the engine ready…"])
                val loadingModel = hintOr(keyboardHint?.loadingModel, strings["On-device model loading"])
                val problemText = hintOr(keyboardHint?.problem, strings["Dictation problem"])
                val retryText = hintOr(keyboardHint?.retry, strings["Tap here to try again"])
                val touchReady = hintOr(keyboardHint?.touchReady, strings["Touch typing ready"])
                val addModel = hintOr(keyboardHint?.addModel, strings["Add a voice model to dictate"])
                val (headline, sub) = when {
                    recording -> listening to (if (state.transcript.isBlank()) speakNow else state.transcript)
                    finishing -> finishingText to composingText
                    loading -> loadingEngine to loadingModel
                    phase is DictationPhase.Error -> problemText to retryText
                    state.active == null -> touchReady to addModel
                    else -> holdText to tapText
                }
                val transcriptShown = recording && state.transcript.isNotBlank()
                val subRtl = if (transcriptShown) BidiText.containsRtl(sub) else keyboardRtl
                val subDirection = if (subRtl) TextDirection.Rtl else TextDirection.Ltr
                Text(
                    text = BidiText.forRtl(headline, keyboardRtl),
                    style = MaterialTheme.typography.labelMedium.copy(textDirection = keyboardDirection),
                    color = palette.keyText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = BidiText.forRtl(sub, subRtl),
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = subDirection),
                    color = if (recording) palette.accent else palette.hint,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    val quickVoiceBubbles: @Composable RowScope.() -> Unit = {
        if (voiceMode == KeyboardVoiceMode.SEPARATE && state.pinned.isNotEmpty()) {
            val quickColors = listOf(
                Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFF59E0B),
                Color(0xFFEC4899), Color(0xFF8B5CF6),
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                state.pinned.forEachIndexed { index, lang ->
                    val selected = state.active?.code == lang.code
                    val bg = if (selected) palette.accent else quickColors[index % quickColors.size].copy(alpha = 0.9f)
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(bg)
                            .border(if (selected) 2.dp else 1.dp, if (selected) palette.keyText else Color.White.copy(alpha = 0.35f), CircleShape)
                            .clickable(role = Role.Button) { controller.onVoiceLanguageQuickSelect(lang.code) }
                            .semantics { contentDescription = strings.f("Voice language: %s", lang.name) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = lang.short,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = if (lang.short.length > 2) 7.sp else 8.5.sp),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
    val barShape = RoundedCornerShape(18.dp)
    val stateTint = when {
        recording -> palette.accent.copy(alpha = (0.10f + 0.16f * state.level.coerceIn(0f, 1f)))
        loading || finishing -> palette.accent.copy(alpha = 0.09f)
        pressed -> palette.accent.copy(alpha = 0.15f)
        else -> Color.Transparent
    }
    val barBorder = if (recording || loading || finishing || pressed) {
        Brush.verticalGradient(listOf(palette.accent.copy(alpha = 0.95f), palette.accent.copy(alpha = 0.65f)))
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.44f),
                palette.border.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.16f),
            ),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeightDp.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .clip(barShape)
            .border(1.1.dp, barBorder, barShape)
            .pointerInput(enabled) {
                awaitEachGesture {
                    // Unconsumed only: tappable children (support slide, quick language bubbles)
                    // keep their own clicks while the rest of the bar is a big mic button.
                    val down = awaitFirstDown()
                    val before = controller.state.value
                    val wasRecording = before.phase is DictationPhase.Recording
                    pressed = true
                    var collapsedFan = false
                    if (before.arcExpanded) {
                        controller.collapseArc()
                        collapsedFan = true
                    } else if (!wasRecording && (before.phase is DictationPhase.Idle || before.phase is DictationPhase.Error) && enabled) {
                        controller.onOrbTap()
                    }
                    val start = SystemClock.elapsedRealtime()
                    var released = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            released = true
                            break
                        }
                    }
                    pressed = false
                    if (released && !collapsedFan) controller.onBubbleRelease(wasRecording, SystemClock.elapsedRealtime() - start)
                }
            }
            .semantics {
                contentDescription = if (recording) strings["Stop dictation"] else strings["Start dictation"]
            },
    ) {
        MicBoxThemeScene(
            theme = theme,
            palette = palette,
            time = time,
            appPalette = appPalette,
            modifier = Modifier.matchParentSize(),
        )
        if (stateTint.alpha > 0f) {
            Box(Modifier.matchParentSize().background(stateTint))
        }
        QuoteBarEffectOverlay(
            state = overlayState,
            palette = palette,
            modifier = Modifier.matchParentSize(),
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (voiceOnRight) {
                textBlock()
                quickVoiceBubbles()
            } else {
                quickVoiceBubbles()
                textBlock()
            }
        }
    }
}

// ---- Compact card / suggestions ----

@Composable
private fun CompactCardBanner(
    card: ImeCard,
    controller: ImeController,
    palette: KeyboardPalette,
) {
    val strings = LocalOrbStrings.current
    val (message, actionLabel) = when (card) {
        ImeCard.NoModel -> strings["No voice model yet · touch typing still works"] to strings["Open Models"]
        ImeCard.MicrophonePermission -> strings["Microphone permission needed for voice"] to strings["Grant mic"]
        is ImeCard.Error -> card.message to when (card.action) {
            CardAction.RETRY -> strings["Retry"]
            CardAction.OPEN_MODELS -> strings["Open Models"]
            CardAction.GRANT_MIC -> strings["Grant mic"]
        }
        ImeCard.None -> return
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 1.dp),
        shape = RoundedCornerShape(12.dp),
        color = palette.special,
        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(OrbIcons.Warning, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = palette.keyText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { controller.onCardAction() }) {
                Text(actionLabel, color = palette.accent, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SuggestionStrip(
    controller: ImeController,
    keyboard: KeyboardUiState,
    settings: AppSettings,
    palette: KeyboardPalette,
) {
    val strings = LocalOrbStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(palette.sheetBottom.copy(alpha = 0.52f))
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (keyboard.spellHint != null) {
            val hint = keyboard.spellHint
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.accent.copy(alpha = 0.16f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { controller.onSpellFixApply() },
                ) {
                    Text(
                        text = strings.f("Maybe: %s", hint.suggestion),
                        color = palette.accent,
                        fontSize = 14.sp,
                        fontFamily = keyFont(settings.keyboardFont),
                        textDecoration = TextDecoration.Underline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        } else if (keyboard.candidates.isNotEmpty()) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                keyboard.candidates.forEachIndexed { index, candidate ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) {
                                controller.onTypingFeedback()
                                controller.onCandidateSelected(index)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = candidate,
                            color = palette.keyText,
                            fontSize = 16.sp,
                            fontFamily = keyFont(settings.keyboardFont),
                            maxLines = 1,
                        )
                    }
                }
            }
        } else if (settings.suggestionsEnabled && keyboard.suggestions.isNotEmpty() && !keyboard.passwordField) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                keyboard.suggestions.forEach { suggestion ->
                    Text(
                        text = suggestion,
                        color = palette.keyText,
                        fontSize = 15.sp,
                        fontFamily = keyFont(settings.keyboardFont),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) {
                                controller.onTypingFeedback()
                                controller.onSuggestionSelected(suggestion)
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                    )
                }
            }
        } else {
            if (keyboard.composing.isNotEmpty()) {
                Text(
                    text = keyboard.composing,
                    color = palette.hint,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).padding(start = 6.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun IconAction(
    icon: ImageVector,
    description: String,
    palette: KeyboardPalette,
    tint: Color = palette.hint,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
    }
}

// ---- Touch key grid with swipe, long-press popups, backspace repeat ----

private data class KeyPopupState(val chars: List<String>)

@Immutable
private data class KeyGridRows(val rows: List<KeyGridRow>)

@Immutable
private class KeyCallbacks(
    val onKey: (KeySpec) -> Unit,
    val onPopupChar: (String) -> Unit,
    val onSwipe: (List<SwipePoint>, Map<Char, SwipePoint>) -> Unit,
    val onLongPress: (KeySpec) -> Unit = {},
)

private class TouchPointer(val id: PointerId, val rect: KeyGridRect, val downPos: Offset) {
    var job: Job? = null
    var swiping: Boolean = false
    var longPressFired: Boolean = false
    var repeating: Boolean = false
    var handledOnDown: Boolean = false
    var dragLeftDp: Float = 0f
    var travelDp: Float = 0f
    var lastPos: Offset = downPos
    val path: ArrayList<Offset> = ArrayList()
}

@Composable
private fun TouchKeys(
    rows: KeyGridRows,
    layout: KeyboardLayout,
    uppercase: Boolean,
    shift: ShiftMode,
    enterAction: EnterAction,
    secondaryPage: Boolean,
    spaceLabel: String,
    palette: KeyboardPalette,
    font: FontFamily,
    metrics: KeyGridMetrics,
    translucentKeys: Boolean = false,
    swipeEnabled: Boolean,
    callbacks: KeyCallbacks,
) {
    val strings = LocalOrbStrings.current
    val flowOnKey by rememberUpdatedState(callbacks.onKey)
    val flowOnPopup by rememberUpdatedState(callbacks.onPopupChar)
    val flowOnSwipe by rememberUpdatedState(callbacks.onSwipe)
    val flowOnLongPress by rememberUpdatedState(callbacks.onLongPress)
    val scope = rememberCoroutineScope()
    val pressedRects = remember { mutableStateOf<Set<Int>>(emptySet()) }
    val swipeTrail = remember { mutableStateOf<List<Offset>>(emptyList()) }
    var backspaceBoost by remember { mutableStateOf<Float?>(null) }
    var popup by remember { mutableStateOf<KeyPopupState?>(null) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value
        val gridLayout = remember(rows, widthDp, metrics) {
            KeyGridGeometry.layout(rows.rows, widthDp, metrics)
        }
        val rects = gridLayout.rects
        val totalHeightDp = gridLayout.heightDp
        val maxKeysInRow = remember(rows) { rows.rows.maxOfOrNull { it.keys.size } ?: 10 }
        val hitBoxes = remember(rects) { rects.map { HitBox(it.x, it.y, it.x + it.w, it.y + it.h) } }
        val swipeCenters = remember(rects, widthDp, totalHeightDp) {
            val centers = HashMap<Char, SwipePoint>()
            for (rect in rects) {
                val action = rect.key.action as? KeyAction.Char ?: continue
                if (action.text.isEmpty()) continue
                val ch = action.text.lowercase().first()
                centers[ch] = SwipePoint(
                    ((rect.x + rect.w / 2f) / widthDp).coerceIn(0f, 1f),
                    ((rect.y + rect.h / 2f) / totalHeightDp).coerceIn(0f, 1f),
                )
            }
            centers
        }
        val charFontSize = when {
            maxKeysInRow >= 13 -> 14.sp
            maxKeysInRow >= 11 -> 16.sp
            else -> 20.sp
        }
        val heightDp = totalHeightDp.coerceAtLeast(1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heightDp.dp)
                .pointerInput(rects, swipeEnabled, layout.composition) {
                    val densityValue = density
                    val gridWidthPx = size.width.toFloat().coerceAtLeast(1f)
                    val gridHeightPx = size.height.toFloat().coerceAtLeast(1f)
                    fun hit(position: Offset): KeyGridRect? {
                        val x = position.x / densityValue
                        val y = position.y / densityValue
                        val index = nearestHitBoxIndex(x, y, hitBoxes)
                        return if (index in rects.indices) rects[index] else null
                    }
                    awaitPointerEventScope {
                        // Track every pointer independently: two thumbs may overlap while typing fast.
                        val active = HashMap<PointerId, TouchPointer>()
                        while (true) {
                            val event = awaitPointerEvent()
                            for (change in event.changes) {
                                val id = change.id
                                val state = active[id]
                                if (state == null) {
                                    if (!change.changedToDown() || popup != null) continue
                                    val rect = hit(change.position) ?: continue
                                    val pointer = TouchPointer(id, rect, change.position)
                                    active[id] = pointer
                                    pressedRects.value = active.values.map { it.rect.index }.toSet()
                                    val key = rect.key
                                    val swipeCandidate = swipeEnabled && key.isCharacter &&
                                        layout.composition == io.github.codingparsa.orb.keyboard.CompositionMode.NONE
                                    val canEmitOnDown = key.action != KeyAction.Backspace &&
                                        key.action != KeyAction.LanguageSwitch &&
                                        key.popups.isEmpty() && !swipeCandidate
                                    if (key.action == KeyAction.Backspace) {
                                        // Immediate first deletion, then hold-to-repeat with drag acceleration.
                                        pointer.handledOnDown = true
                                        backspaceBoost = 0f
                                        flowOnKey(key)
                                        pointer.job = scope.launch {
                                            delay(BackspaceRepeat.LONG_PRESS_DELAY_MS)
                                            if (active[id] === pointer && !pointer.swiping) {
                                                pointer.repeating = true
                                                while (isActive) {
                                                    if (active[id] !== pointer) break
                                                    delay(BackspaceRepeat.intervalMs(pointer.dragLeftDp))
                                                    if (active[id] !== pointer) break
                                                    flowOnKey(key)
                                                }
                                            }
                                        }
                                    } else {
                                        if (canEmitOnDown) {
                                            pointer.handledOnDown = true
                                            flowOnKey(key)
                                        }
                                        if (key.popups.isNotEmpty()) {
                                            pointer.job = scope.launch {
                                                delay(420)
                                                if (active[id] === pointer && !pointer.swiping && !pointer.handledOnDown) {
                                                    pointer.longPressFired = true
                                                    popup = KeyPopupState(key.popups)
                                                }
                                            }
                                        } else if (key.action == KeyAction.LanguageSwitch) {
                                            // Short tap cycles languages on release; long press opens the language fan.
                                            pointer.job = scope.launch {
                                                delay(420)
                                                if (active[id] === pointer && !pointer.swiping && !pointer.handledOnDown) {
                                                    pointer.longPressFired = true
                                                    flowOnLongPress(key)
                                                }
                                            }
                                        }
                                    }
                                } else if (change.pressed) {
                                    val key = state.rect.key
                                    val dx = change.position.x - state.downPos.x
                                    val dy = change.position.y - state.downPos.y
                                    if (key.action == KeyAction.Backspace) {
                                        // Slide left while holding backspace to delete faster; the bar fills with the boost.
                                        state.dragLeftDp = (-dx / densityValue).coerceAtLeast(0f)
                                        backspaceBoost = BackspaceRepeat.boostProgress(state.dragLeftDp)
                                    } else if (!state.swiping && swipeEnabled && key.isCharacter &&
                                        layout.composition == io.github.codingparsa.orb.keyboard.CompositionMode.NONE &&
                                        TouchGestureRules.shouldStartSwipe(
                                            hypot(dx.toDouble(), dy.toDouble()).toFloat() / densityValue,
                                        )
                                    ) {
                                        state.swiping = true
                                        state.longPressFired = false
                                        state.job?.cancel()
                                        state.path.add(state.downPos)
                                        state.path.add(change.position)
                                        state.travelDp = hypot(dx.toDouble(), dy.toDouble()).toFloat() / densityValue
                                        state.lastPos = change.position
                                        swipeTrail.value = state.path.toList()
                                        change.consume()
                                    } else if (state.swiping) {
                                        val segment = hypot(
                                            (change.position.x - state.lastPos.x).toDouble(),
                                            (change.position.y - state.lastPos.y).toDouble(),
                                        ).toFloat() / densityValue
                                        state.travelDp += segment
                                        state.lastPos = change.position
                                        state.path.add(change.position)
                                        swipeTrail.value = state.path.toList()
                                        change.consume()
                                    }
                                } else {
                                    state.job?.cancel()
                                    active.remove(id)
                                    pressedRects.value = active.values.map { it.rect.index }.toSet()
                                    val key = state.rect.key
                                    if (key.action == KeyAction.Backspace && active.values.none { it.rect.key.action == KeyAction.Backspace }) {
                                        backspaceBoost = null
                                    }
                                    if (state.swiping) {
                                        if (TouchGestureRules.isCompleteSwipe(state.travelDp, state.path.size)) {
                                            val path = state.path
                                            val points = path.map {
                                                SwipePoint((it.x / gridWidthPx).coerceIn(0f, 1f), (it.y / gridHeightPx).coerceIn(0f, 1f))
                                            }
                                            if (active.values.none { it.swiping }) swipeTrail.value = emptyList()
                                            flowOnSwipe(points, swipeCenters)
                                        } else {
                                            // Jitter crossed the start slop but was not a deliberate swipe: treat as tap.
                                            if (active.values.none { it.swiping }) swipeTrail.value = emptyList()
                                            if (!state.handledOnDown && popup == null && !state.longPressFired && !state.repeating) {
                                                flowOnKey(key)
                                            }
                                        }
                                    } else {
                                        if (active.values.none { it.swiping }) swipeTrail.value = emptyList()
                                        if (!state.handledOnDown && popup == null && !state.longPressFired && !state.repeating) {
                                            flowOnKey(key)
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            val enterKey = EnterKeyVisuals.forAction(enterAction)
            for (rect in rects) {
                val key = rect.key
                val isModifier = key.modifier || !key.isCharacter
                val isActiveModifier = when (key.action) {
                    KeyAction.Shift -> (layout.hasCase && (shift == ShiftMode.SHIFTED || shift == ShiftMode.CAPS_LOCK)) ||
                        (layout.hasSecondaryPage && secondaryPage)
                    else -> false
                }
                val bg = when {
                    isActiveModifier -> palette.accent
                    isModifier -> palette.special.copy(alpha = if (translucentKeys) 0.78f else 1f)
                    else -> palette.key.copy(alpha = if (translucentKeys) 0.72f else 0.96f)
                }
                val contentColor = when {
                    isActiveModifier -> palette.onAccent
                    isModifier -> palette.specialText
                    else -> palette.keyText
                }
                val keyShape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .offset(x = rect.x.dp, y = rect.y.dp)
                        .size(width = rect.w.dp, height = rect.h.dp)
                        .clip(keyShape)
                        .background(bg)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (translucentKeys) 0.16f else 0.07f),
                                    Color.White.copy(alpha = 0.02f),
                                    Color.Black.copy(alpha = if (translucentKeys) 0.10f else 0.04f),
                                ),
                            ),
                        )
                        .border(
                            width = if (translucentKeys) 1.1.dp else 1.dp,
                            color = if (translucentKeys) {
                                Color.White.copy(alpha = 0.28f)
                            } else {
                                palette.border.copy(alpha = 0.55f)
                            },
                            shape = keyShape,
                        )
                        .semantics {
                            val desc = keyContentDescription(key, layout, strings, enterKey)
                            if (desc != null) contentDescription = desc
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    KeyFace(
                        key = key,
                        layout = layout,
                        uppercase = uppercase,
                        spaceLabel = spaceLabel,
                        palette = palette,
                        color = contentColor,
                        font = font,
                        fontSize = charFontSize,
                        enterKey = enterKey,
                    )
                }
            }
            // Pressed highlight and swipe trail are drawn here without recomposing the key grid.
            Canvas(Modifier.matchParentSize()) {
                val pressed = pressedRects.value
                if (pressed.isNotEmpty()) {
                    val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    for (rect in rects) {
                        if (rect.index in pressed) {
                            drawRoundRect(
                                color = palette.accent.copy(alpha = 0.38f),
                                topLeft = Offset(rect.x.dp.toPx(), rect.y.dp.toPx()),
                                size = Size(rect.w.dp.toPx(), rect.h.dp.toPx()),
                                cornerRadius = corner,
                            )
                        }
                    }
                }
                val boost = backspaceBoost
                if (boost != null) {
                    val backRect = rects.firstOrNull { it.key.action == KeyAction.Backspace }
                    if (backRect != null) {
                        val barHeight = 4.dp.toPx()
                        val inset = 7.dp.toPx()
                        val left = backRect.x.dp.toPx() + inset
                        val top = (backRect.y + backRect.h).dp.toPx() - barHeight - 5.dp.toPx()
                        val width = (backRect.w.dp.toPx() - inset * 2f).coerceAtLeast(barHeight)
                        val barCorner = CornerRadius(barHeight / 2f, barHeight / 2f)
                        drawRoundRect(
                            color = palette.keyText.copy(alpha = 0.22f),
                            topLeft = Offset(left, top),
                            size = Size(width, barHeight),
                            cornerRadius = barCorner,
                        )
                        if (boost > 0f) {
                            drawRoundRect(
                                color = palette.accent,
                                topLeft = Offset(left, top),
                                size = Size(width * boost, barHeight),
                                cornerRadius = barCorner,
                            )
                        }
                    }
                }
                val trail = swipeTrail.value
                if (trail.isNotEmpty()) {
                    val path = Path()
                    path.moveTo(trail.first().x, trail.first().y)
                    for (i in 1 until trail.size) path.lineTo(trail[i].x, trail[i].y)
                    drawPath(path, color = palette.accent.copy(alpha = 0.85f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
            }
            val popupState = popup
            if (popupState != null) {
                val scrimInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.18f))
                        .clickable(interactionSource = scrimInteraction, indication = null) { popup = null }
                        .semantics { contentDescription = strings["Close alternate characters"] },
                )
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = palette.special,
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        popupState.chars.forEach { ch ->
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) {
                                        popup = null
                                        flowOnPopup(ch)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (uppercase) ch.uppercase() else ch,
                                    color = palette.keyText,
                                    fontSize = 19.sp,
                                    fontFamily = font,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericKeypad(
    languageCode: String,
    localDigits: Boolean,
    layout: KeyboardLayout,
    enterAction: EnterAction,
    palette: KeyboardPalette,
    font: FontFamily,
    metrics: KeyGridMetrics,
    translucentKeys: Boolean,
    onKey: (KeySpec) -> Unit,
) {
    val strings = LocalOrbStrings.current
    val flowOnKey by rememberUpdatedState(onKey)
    val page = remember(languageCode, localDigits) { KeyboardLayouts.numericPage(languageCode, localDigits) }
    val enterKey = EnterKeyVisuals.forAction(enterAction)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val widthDp = maxWidth.value
        val grid = remember(page, widthDp, metrics) {
            val dummy = KeySpec("", KeyAction.Char(""), weight = 1.5f)
            val rows = page.rows.map { row -> KeyGridRow(listOf(dummy) + row, columns = 10) } +
                listOf(KeyGridRow(page.bottomRow, columns = 10))
            KeyGridGeometry.layout(rows, widthDp, metrics)
        }
        val rects = grid.rects
        val operatorRect = if (rects.size >= 15) {
            KeyGridRect(
                index = -1,
                key = KeySpec("", KeyAction.Char(""), modifier = true),
                x = rects[0].x,
                y = rects[0].y,
                w = rects[0].w,
                h = rects[10].y + rects[10].h - rects[0].y,
            )
        } else null
        val keyRects = rects.filterIndexed { index, _ -> !(index < 15 && index % 5 == 0) }
        Box(Modifier.fillMaxWidth().height(grid.heightDp.dp)) {
            val op = operatorRect
            if (op != null) {
                val shape = RoundedCornerShape(9.dp)
                val bg = palette.special.copy(alpha = if (translucentKeys) 0.78f else 1f)
                Box(
                    modifier = Modifier
                        .offset(x = op.x.dp, y = op.y.dp)
                        .size(width = op.w.dp, height = op.h.dp)
                        .clip(shape)
                        .background(bg)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (translucentKeys) 0.16f else 0.07f),
                                    Color.White.copy(alpha = 0.02f),
                                    Color.Black.copy(alpha = if (translucentKeys) 0.10f else 0.04f),
                                ),
                            ),
                        )
                        .border(
                            width = if (translucentKeys) 1.1.dp else 1.dp,
                            color = if (translucentKeys) Color.White.copy(alpha = 0.28f) else palette.border.copy(alpha = 0.55f),
                            shape = shape,
                        )
                        .pointerInput(page.operators) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                val index = ((down.position.y / size.height) * page.operators.size)
                                    .toInt().coerceIn(0, page.operators.lastIndex)
                                val symbol = page.operators[index]
                                flowOnKey(KeySpec(symbol, KeyAction.Char(symbol)))
                            }
                        }
                        .semantics { contentDescription = page.operators.joinToString(" ") },
                ) {
                    Column(Modifier.fillMaxSize()) {
                        page.operators.forEach { symbol ->
                            Box(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = symbol,
                                    color = palette.specialText,
                                    fontSize = 19.sp,
                                    fontFamily = font,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
            for (rect in keyRects) {
                val key = rect.key
                val isModifier = key.modifier || !key.isCharacter
                val bg = when {
                    isModifier -> palette.special.copy(alpha = if (translucentKeys) 0.78f else 1f)
                    else -> palette.key.copy(alpha = if (translucentKeys) 0.72f else 0.96f)
                }
                val contentColor = if (isModifier) palette.specialText else palette.keyText
                val shape = RoundedCornerShape(9.dp)
                Box(
                    modifier = Modifier
                        .offset(x = rect.x.dp, y = rect.y.dp)
                        .size(width = rect.w.dp, height = rect.h.dp)
                        .clip(shape)
                        .background(bg)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (translucentKeys) 0.16f else 0.07f),
                                    Color.White.copy(alpha = 0.02f),
                                    Color.Black.copy(alpha = if (translucentKeys) 0.10f else 0.04f),
                                ),
                            ),
                        )
                        .border(
                            width = if (translucentKeys) 1.1.dp else 1.dp,
                            color = if (translucentKeys) Color.White.copy(alpha = 0.28f) else palette.border.copy(alpha = 0.55f),
                            shape = shape,
                        )
                        .pointerInput(key) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                down.consume()
                                flowOnKey(key)
                            }
                        }
                        .semantics {
                            val desc = keyContentDescription(key, layout, strings, enterKey)
                            if (desc != null) contentDescription = desc
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    KeyFace(
                        key = key,
                        layout = layout,
                        uppercase = false,
                        spaceLabel = "␣",
                        palette = palette,
                        color = contentColor,
                        font = font,
                        fontSize = 20.sp,
                        enterKey = enterKey,
                    )
                }
            }
        }
    }
}

private fun keyContentDescription(
    key: KeySpec,
    layout: KeyboardLayout,
    strings: io.github.codingparsa.orb.i18n.OrbStrings,
    enterKey: EnterKeyVisual,
): String? = when (key.action) {
    KeyAction.Shift -> if (layout.hasCase) strings["Shift"] else strings["More characters"]
    KeyAction.Backspace -> strings["Backspace"]
    KeyAction.Symbols -> strings["Numbers and symbols"]
    KeyAction.SymbolsPage -> strings["More symbols"]
    KeyAction.NumberPad -> strings["Numbers"]
    KeyAction.Letters -> strings["Letters"]
    KeyAction.Space -> strings["Space"]
    KeyAction.Enter -> strings[enterKey.labelKey]
    KeyAction.Emoji -> strings["Emoji"]
    KeyAction.LanguageSwitch -> strings["Switch language"]
    is KeyAction.Char -> null
}

@Composable
private fun KeyFace(
    key: KeySpec,
    layout: KeyboardLayout,
    uppercase: Boolean,
    spaceLabel: String,
    palette: KeyboardPalette,
    color: Color,
    font: FontFamily,
    fontSize: androidx.compose.ui.unit.TextUnit,
    enterKey: EnterKeyVisual,
) {
    when (val action = key.action) {
        is KeyAction.Char -> {
            val text = if (uppercase && layout.hasCase) {
                applyKeyboardCase(action.text, layout)
            } else {
                action.text
            }
            Text(
                text = text,
                color = color,
                fontSize = if (action.text.length > 1) (fontSize.value * 0.75f).sp else fontSize,
                fontFamily = font,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
        KeyAction.Shift -> Icon(OrbIcons.Shift, contentDescription = null, tint = color, modifier = Modifier.size(19.dp))
        KeyAction.Backspace -> Icon(OrbIcons.Backspace, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        KeyAction.Enter -> {
            val icon = when (enterKey.glyph) {
                EnterKeyGlyph.RETURN -> OrbIcons.Enter
                EnterKeyGlyph.SEARCH -> OrbIcons.Search
                EnterKeyGlyph.SEND -> OrbIcons.Send
                EnterKeyGlyph.GO -> OrbIcons.ArrowForward
                EnterKeyGlyph.DONE -> OrbIcons.Check
                EnterKeyGlyph.NEXT -> OrbIcons.Next
            }
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        }
        KeyAction.Symbols, KeyAction.SymbolsPage, KeyAction.NumberPad, KeyAction.Letters -> Text(
            text = key.label,
            color = color,
            fontSize = 13.sp,
            lineHeight = 12.sp,
            fontFamily = font,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        KeyAction.Space -> Text(
            text = spaceLabel,
            color = color.copy(alpha = 0.85f),
            fontSize = 11.sp,
            fontFamily = font,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        KeyAction.Emoji -> Text("☺", color = color, fontSize = 19.sp, fontFamily = font)
        KeyAction.LanguageSwitch -> Text("🌐", color = color, fontSize = 16.sp, fontFamily = font)
    }
}

private fun applyKeyboardCase(text: String, layout: KeyboardLayout): String {
    // Persian/Arabic/Indic layouts have no case; only Latin/Cyrillic/Greek/etc. reach here.
    return text.uppercase()
}

// ---- Emoji panel ----

@Composable
private fun EmojiPanel(
    controller: ImeController,
    emojiCatalog: io.github.codingparsa.orb.keyboard.EmojiCatalog,
    keyboard: KeyboardUiState,
    settings: AppSettings,
    palette: KeyboardPalette,
    font: FontFamily,
    gridMetrics: KeyGridMetrics,
) {
    val strings = LocalOrbStrings.current
    val rowHeightDp = gridMetrics.rowPitchDp
    val categories = remember(emojiCatalog) {
        listOf(EmojiCategory(KeyboardController.CATEGORY_RECENT, "Recent", "اخیر")) + emojiCatalog.categories
    }
    var searchMode by remember { mutableStateOf(false) }
    var tonePopup by remember { mutableStateOf<Pair<Emoji, List<String>>?>(null) }
    val gridHeight = (rowHeightDp * 3.8f).coerceIn(150f, 230f)

    Column(Modifier.fillMaxWidth()) {
        if (!searchMode) {
            Row(
                modifier = Modifier.fillMaxWidth().height(38.dp).padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (cat in categories) {
                        val selected = keyboard.emojiQuery.isBlank() && keyboard.emojiCategory == cat.id
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) palette.accent else Color.Transparent)
                                .clickable(role = Role.Tab) { controller.onEmojiCategorySelected(cat.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (cat.id == KeyboardController.CATEGORY_RECENT) strings["Recent"] else strings[cat.name],
                                color = if (selected) palette.onAccent else palette.keyText,
                                fontSize = 12.sp,
                                fontFamily = font,
                                maxLines = 1,
                            )
                        }
                    }
                }
                IconAction(OrbIcons.Search, strings["Search emoji"], palette) { searchMode = true }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 42.dp),
                modifier = Modifier.fillMaxWidth().height(gridHeight.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(keyboard.emojiResults, key = { it.emoji }) { emoji ->
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .pointerInput(emoji.emoji, emoji.tones) {
                                detectTapGestures(
                                    onTap = {
                                        controller.onTypingFeedback()
                                        controller.onEmojiSelected(emoji.emoji)
                                    },
                                    onLongPress = {
                                        if (emoji.tones.isNotEmpty()) tonePopup = emoji to (listOf(emoji.emoji) + emoji.tones)
                                    },
                                )
                            }
                            .semantics { contentDescription = emoji.name },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(emoji.emoji, fontSize = 24.sp)
                    }
                }
            }
            EmojiBottomBar(
                controller = controller,
                keyboard = keyboard,
                palette = palette,
                font = font,
                gridMetrics = gridMetrics,
                translucentKeys = settings.keyboardBackgroundMode != KeyboardBackgroundMode.THEME || settings.keyboardTheme != OrbKeyboardTheme.HIGH_CONTRAST,
                onSearch = { searchMode = true },
            )
        } else {
            // Emoji keyword search: header + results + current layout's letter keys.
            Row(
                modifier = Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(OrbIcons.Search, contentDescription = null, tint = palette.hint, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = keyboard.emojiQuery.ifEmpty { strings["Type to search emoji (English or Persian)"] },
                    color = if (keyboard.emojiQuery.isEmpty()) palette.hint else palette.keyText,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconAction(OrbIcons.Close, strings["Close emoji search"], palette) {
                    controller.onEmojiQueryChanged("")
                    searchMode = false
                }
            }
            val results = keyboard.emojiResults
            if (results.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 42.dp),
                    modifier = Modifier.fillMaxWidth().height((rowHeightDp * 1.6f).coerceAtLeast(70f).dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(results, key = { it.emoji }) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    controller.onTypingFeedback()
                                    controller.onEmojiSelected(emoji.emoji)
                                }
                                .semantics { contentDescription = emoji.name },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji.emoji, fontSize = 23.sp)
                        }
                    }
                }
            } else if (keyboard.emojiQuery.isNotEmpty()) {
                Text(
                    text = strings.f("No emoji matches “%s”", keyboard.emojiQuery),
                    color = palette.hint,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            } else {
                Spacer(Modifier.height(70.dp))
            }
            val searchRows = remember(keyboard.layout) {
                val columns = keyboard.layout.gridColumns
                KeyGridRows(
                    keyboard.layout.primaryRows.map { KeyGridRow(it, columns = columns) } +
                        listOf(KeyGridRow(keyboard.layout.bottomRow, columns = 10)),
                )
            }
            TouchKeys(
                rows = searchRows,
                layout = keyboard.layout,
                uppercase = false,
                shift = ShiftMode.OFF,
                // Enter closes emoji search here instead of performing the editor's IME action.
                enterAction = EnterAction.NEWLINE,
                secondaryPage = false,
                spaceLabel = strings["space"],
                palette = palette,
                font = font,
                metrics = gridMetrics,
                translucentKeys = settings.keyboardBackgroundMode != KeyboardBackgroundMode.THEME || settings.keyboardTheme != OrbKeyboardTheme.HIGH_CONTRAST,
                swipeEnabled = false,
                callbacks = KeyCallbacks(
                    onKey = { key ->
                        controller.onTypingFeedback()
                        val current = controller.keyboard.state.value.emojiQuery
                        when (val action = key.action) {
                            is KeyAction.Char -> controller.onEmojiQueryChanged(current + action.text)
                            KeyAction.Backspace -> controller.onEmojiQueryChanged(KeyboardController.dropLastGrapheme(current))
                            KeyAction.Space -> controller.onEmojiQueryChanged(current + " ")
                            KeyAction.LanguageSwitch -> controller.onKeyboardLanguageCycle()
                            KeyAction.Letters -> {
                                searchMode = false
                                controller.keyboard.onKey(key)
                            }
                            KeyAction.Enter, KeyAction.Emoji -> searchMode = false
                            KeyAction.Symbols, KeyAction.SymbolsPage, KeyAction.NumberPad, KeyAction.Shift -> Unit
                        }
                    },
                    onPopupChar = { ch ->
                        val current = controller.keyboard.state.value.emojiQuery
                        controller.onEmojiQueryChanged(current + ch)
                    },
                    onSwipe = { _, _ -> },
                ),
            )
        }
        val tones = tonePopup
        if (tones != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = palette.special,
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
            ) {
                Row(
                    modifier = Modifier.padding(6.dp).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tones.second.forEach { variant ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    tonePopup = null
                                    searchMode = false
                                    controller.onTypingFeedback()
                                    controller.onEmojiSelected(variant)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(variant, fontSize = 22.sp)
                        }
                    }
                    IconAction(OrbIcons.Close, strings["Close skin tones"], palette) { tonePopup = null }
                }
            }
        }
    }
}

@Composable
private fun EmojiBottomBar(
    controller: ImeController,
    keyboard: KeyboardUiState,
    palette: KeyboardPalette,
    font: FontFamily,
    gridMetrics: KeyGridMetrics,
    translucentKeys: Boolean,
    onSearch: () -> Unit,
) {
    val strings = LocalOrbStrings.current
    val abc = KeySpec("ABC", KeyAction.Letters, weight = 4.5f, modifier = true)
    val globe = KeySpec("🌐", KeyAction.LanguageSwitch, weight = 2.3f, modifier = true)
    val back = KeySpec("⌫", KeyAction.Backspace, weight = 3.2f, modifier = true)
    TouchKeys(
        rows = KeyGridRows(listOf(KeyGridRow(listOf(abc, globe, back), columns = 10))),
        layout = keyboard.layout,
        uppercase = false,
        shift = ShiftMode.OFF,
        enterAction = keyboard.enterAction,
        secondaryPage = false,
        spaceLabel = strings["space"],
        palette = palette,
        font = font,
        metrics = gridMetrics,
        translucentKeys = translucentKeys,
        swipeEnabled = false,
        callbacks = KeyCallbacks(
            onKey = { key ->
                controller.onTypingFeedback()
                when (key.action) {
                    KeyAction.Backspace -> controller.onKey(key)
                    else -> controller.keyboard.onKey(key)
                }
            },
            onPopupChar = { },
            onSwipe = { _, _ -> },
        ),
    )
}

