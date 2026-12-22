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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.codingparsa.orb.ime.ImeController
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
    var key by mutableStateOf(0)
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
    expanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val deck = remember(languageCode, catalog) { catalog.quotesFor(languageCode) }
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
            supportText = supportText,
            supportCta = supportCta,
            onSupportTap = onSupportTap,
            expanded = expanded,
        )
    }
}

@Composable
private fun QuoteSlideContent(
    slide: QuoteSlide,
    palette: KeyboardPalette,
    supportText: String,
    supportCta: String,
    onSupportTap: () -> Unit,
    expanded: Boolean,
) {
    val quoteLength = (slide as? QuoteSlide.QuoteItem)?.quote?.text?.length ?: 0
    val quoteFontSize = if (expanded) {
        when {
            quoteLength > 140 -> 12.5.sp
            quoteLength > 90 -> 13.5.sp
            else -> 14.5.sp
        }
    } else {
        when {
            quoteLength > 140 -> 10.sp
            quoteLength > 90 -> 11.sp
            quoteLength > 60 -> 12.sp
            else -> 13.sp
        }
    }
    val quoteLineHeight = if (expanded) {
        (quoteFontSize.value * 1.22f).sp
    } else {
        when {
            quoteLength > 140 -> 11.sp
            quoteLength > 90 -> 12.2.sp
            quoteLength > 60 -> 14.sp
            else -> 15.sp
        }
    }
    val quoteMaxLines = if (expanded) {
        if (quoteLength > 90) 4 else 3
    } else {
        if (quoteLength > 90) 3 else 2
    }
    val authorFontSize = if (expanded) 11.sp else 10.sp
    val authorLineHeight = if (expanded) 12.5.sp else 11.sp
    val contentModifier = if (slide is QuoteSlide.Support) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onSupportTap)
            .padding(horizontal = 2.dp)
    } else {
        Modifier.fillMaxWidth()
    }
    Box(
        modifier = Modifier.fillMaxWidth().height(if (expanded) 84.dp else 50.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = contentModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (slide) {
                is QuoteSlide.QuoteItem -> {
                    Text(
                        text = slide.quote.text,
                        color = palette.keyText,
                        fontSize = quoteFontSize,
                        lineHeight = quoteLineHeight,
                        fontWeight = FontWeight.Medium,
                        maxLines = quoteMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = slide.quote.author,
                        color = palette.accent,
                        fontSize = authorFontSize,
                        lineHeight = authorLineHeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is QuoteSlide.Support -> {
                    Text(
                        text = supportText,
                        color = palette.accent,
                        fontSize = 12.sp,
                        lineHeight = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = supportCta,
                        color = palette.hint,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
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
