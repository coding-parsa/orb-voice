package io.github.codingparsa.orb.ui.ime

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.codingparsa.orb.ime.ImeController
import io.github.codingparsa.orb.keyboard.BidiText
import io.github.codingparsa.orb.keyboard.Quote
import io.github.codingparsa.orb.keyboard.QuoteCatalog
import io.github.codingparsa.orb.keyboard.QuoteEffect
import io.github.codingparsa.orb.keyboard.QuoteTransitionRules
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private sealed interface QuoteSlide {
    val key: Int
    val effect: QuoteEffect

    data class QuoteItem(val quote: Quote, override val effect: QuoteEffect, override val key: Int) : QuoteSlide
    data class Support(override val effect: QuoteEffect, override val key: Int) : QuoteSlide
}

/** Shared transition-effect state so the effect can cover the whole voice bar behind the mic. */
@Stable
internal class QuoteOverlayState {
    var effect by mutableStateOf<QuoteEffect?>(null)
        private set
    var key by mutableIntStateOf(0)
        private set
    var active by mutableStateOf(false)
        private set

    fun show(effect: QuoteEffect, key: Int) {
        this.effect = effect
        this.key = key
        active = true
    }

    fun clear() {
        active = false
    }
}

/** Draws the current slide transition across the full voice-bar section (mic stays in front). */
@Composable
internal fun QuoteBarEffectOverlay(
    state: QuoteOverlayState,
    palette: KeyboardPalette,
    modifier: Modifier = Modifier,
) {
    val effect = state.effect ?: return
    if (!state.active) return
    val progress = remember(state.key) { Animatable(0f) }
    LaunchedEffect(state.key) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(QuoteTransitionRules.TRANSITION_MS.toInt(), easing = FastOutSlowInEasing),
        )
    }
    QuoteEffectOverlay(
        effect = effect,
        progress = { progress.value },
        palette = palette,
        modifier = modifier,
    )
}

/**
 * Idle quote slideshow for the voice bar: original-language quotes rotate slowly with varied
 * minimal transitions and show a support message after every 50 quotes.
 */
@Composable
internal fun IdleQuoteSlideshow(
    controller: ImeController,
    catalog: QuoteCatalog,
    languageCode: String,
    palette: KeyboardPalette,
    supportText: String,
    supportCta: String,
    onSupportTap: () -> Unit,
    overlayState: QuoteOverlayState,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val deck = remember(languageCode, catalog) { catalog.quotesFor(languageCode) }
    val rtl = remember(languageCode, catalog) { catalog.isRtl(languageCode) }
    DisposableEffect(overlayState) {
        onDispose { overlayState.clear() }
    }
    if (deck.isEmpty()) return
    var slide by remember(languageCode, deck) { mutableStateOf<QuoteSlide?>(null) }

    LaunchedEffect(languageCode, deck) {
        overlayState.clear()
        var index = controller.quoteShownCount() % deck.size
        var previousEffect: QuoteEffect? = null
        while (isActive) {
            val quote = deck[index]
            val count = controller.recordQuoteShown()
            val effect = QuoteTransitionRules.nextEffect(previousEffect, count * 131 + quote.id.hashCode())
            previousEffect = effect
            slide = QuoteSlide.QuoteItem(quote, effect, key = count)
            overlayState.show(effect, count)
            delay(QuoteTransitionRules.quoteDurationMs(quote.text.length))
            if (QuoteTransitionRules.isSupportAfter(count)) {
                val supportEffect = QuoteTransitionRules.nextEffect(previousEffect, count * 17 + 3)
                previousEffect = supportEffect
                val supportKey = count + 10_000_000
                slide = QuoteSlide.Support(supportEffect, key = supportKey)
                overlayState.show(supportEffect, supportKey)
                delay(QuoteTransitionRules.SUPPORT_INTERVAL_MS)
            }
            index = (index + 1) % deck.size
        }
    }

    val current = slide ?: return
    AnimatedContent(
        targetState = current,
        transitionSpec = {
            fadeIn(tween(260)) + scaleIn(initialScale = 0.985f) togetherWith fadeOut(tween(160))
        },
        label = "quoteSlide",
        modifier = modifier,
    ) { item ->
        QuoteSlideContent(
            slide = item,
            palette = palette,
            rtl = rtl,
            supportText = supportText,
            supportCta = supportCta,
            onSupportTap = onSupportTap,
            expanded = expanded,
        )
    }
}

private fun buildQuoteAnnotated(
    quoteText: String,
    author: String,
    authorColor: androidx.compose.ui.graphics.Color,
    authorSize: androidx.compose.ui.unit.TextUnit,
) = buildAnnotatedString {
    append(quoteText)
    if (author.isNotEmpty()) {
        // Non-breaking space keeps the author on the same line as the quote's last words.
        append('\u00A0')
        withStyle(SpanStyle(color = authorColor, fontSize = authorSize, fontWeight = FontWeight.Normal)) {
            append(author)
        }
    }
}

@Composable
private fun QuoteSlideContent(
    slide: QuoteSlide,
    palette: KeyboardPalette,
    rtl: Boolean,
    supportText: String,
    supportCta: String,
    onSupportTap: () -> Unit,
    expanded: Boolean,
) {
    val direction = if (rtl) TextDirection.Rtl else TextDirection.Ltr
    val slideHeight = if (expanded) 84.dp else 50.dp
    val maxLines = if (expanded) 4 else 3
    when (slide) {
        is QuoteSlide.QuoteItem -> {
            val quote = slide.quote
            val displayQuote = remember(quote.text, rtl) { BidiText.forRtl(quote.text, rtl) }
            val displayAuthor = remember(quote.author, rtl) { BidiText.forRtl(quote.author, rtl) }
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth().height(slideHeight),
                contentAlignment = Alignment.Center,
            ) {
                val density = LocalDensity.current
                val measurer = rememberTextMeasurer()
                val maxWidthPx = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else {
                    with(density) { 280.dp.roundToPx() }
                }
                val preferred = when {
                    quote.text.length > 140 -> if (expanded) 12.5f else 11f
                    quote.text.length > 90 -> if (expanded) 13.5f else 12f
                    else -> if (expanded) 14.5f else 13f
                }
                val maxHeightPx = with(density) { slideHeight.roundToPx() }
                val chosen = remember(displayQuote, displayAuthor, expanded, maxWidthPx, maxHeightPx, density, direction, palette.keyText, palette.accent) {
                    var size = preferred
                    val minSize = 10.5f
                    while (size > minSize) {
                        val lineHeight = size * 1.18f
                        val annotated = buildQuoteAnnotated(
                            displayQuote,
                            displayAuthor,
                            palette.accent,
                            (size * 0.86f).sp,
                        )
                        val style = TextStyle(
                            color = palette.keyText,
                            fontSize = size.sp,
                            lineHeight = lineHeight.sp,
                            fontWeight = FontWeight.Medium,
                            textDirection = direction,
                        )
                        val measured = measurer.measure(
                            text = annotated,
                            style = style,
                            maxLines = maxLines,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = true,
                            constraints = Constraints(maxWidth = maxWidthPx, maxHeight = maxHeightPx),
                        )
                        if (!measured.hasVisualOverflow && measured.lineCount <= maxLines && measured.size.height <= maxHeightPx) break
                        size -= 0.5f
                    }
                    size
                }
                val authorSize = (chosen * 0.86f).sp
                val annotated = remember(displayQuote, displayAuthor, palette.accent, chosen, direction) {
                    buildQuoteAnnotated(displayQuote, displayAuthor, palette.accent, authorSize)
                }
                val quoteStyle = TextStyle(
                    color = palette.keyText,
                    fontSize = chosen.sp,
                    lineHeight = (chosen * 1.18f).sp,
                    fontWeight = FontWeight.Medium,
                    textDirection = direction,
                )
                Text(
                    text = annotated,
                    style = quoteStyle,
                    maxLines = maxLines,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        is QuoteSlide.Support -> {
            val displaySupport = remember(supportText, rtl) { BidiText.forRtl(supportText, rtl) }
            val displayCta = remember(supportCta, rtl) { BidiText.forRtl(supportCta, rtl) }
            Box(
                modifier = Modifier.fillMaxWidth().height(slideHeight),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onSupportTap)
                        .padding(horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = displaySupport,
                        style = TextStyle(
                            color = palette.accent,
                            fontSize = 12.sp,
                            lineHeight = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDirection = direction,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = displayCta,
                        style = TextStyle(
                            color = palette.hint,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            textDirection = direction,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
