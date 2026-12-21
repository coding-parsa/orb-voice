package io.github.codingparsa.orb.ui.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.codingparsa.orb.AppGraph
import io.github.codingparsa.orb.data.DownloadMessages
import io.github.codingparsa.orb.data.InstallState
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.ui.CompactButtonPadding
import io.github.codingparsa.orb.ui.GradientEyebrow
import io.github.codingparsa.orb.ui.LanguageBadge
import io.github.codingparsa.orb.ui.OrbCard
import io.github.codingparsa.orb.ui.OrbCardHeader
import io.github.codingparsa.orb.ui.OrbGradientButton
import io.github.codingparsa.orb.ui.OrbIcons
import io.github.codingparsa.orb.ui.OrbMark
import io.github.codingparsa.orb.ui.OrbPill
import io.github.codingparsa.orb.ui.OrbThinProgress
import io.github.codingparsa.orb.ui.theme.OrbInk
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    graph: AppGraph,
    micGranted: Boolean,
    keyboardEnabled: Boolean,
    keyboardSelected: Boolean,
    onRequestMic: () -> Unit,
    onEnableKeyboard: () -> Unit,
    onSwitchKeyboard: () -> Unit,
    onOpenModels: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalOrbStrings.current
    val settings by graph.settings.settings.collectAsState()
    val states by graph.models.states.collectAsState()
    val installed by graph.models.installedPackIds.collectAsState()
    val catalog = graph.catalog
    val packs = catalog.packs
    val installedCount = installed.size
    val pinnedCodes = settings.pinnedLanguages
    val activeCode = settings.activeLanguage?.takeIf { it in pinnedCodes } ?: pinnedCodes.firstOrNull()
    val activeLanguage = activeCode?.let { catalog.languagesByCode[it] }
    var practice by rememberSaveable { mutableStateOf("") }

    val stepsDone = listOf(micGranted, keyboardEnabled, keyboardSelected, installedCount > 0).count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
    ) {
        // Brand header
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbMark(size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Orb", style = MaterialTheme.typography.titleLarge, color = colors.onBackground, fontWeight = FontWeight.Bold)
                Text(strings["Voice keyboard"], style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
            OrbPill(
                text = strings["On-device"],
                icon = OrbIcons.Shield,
                container = colors.secondaryContainer,
                content = colors.onSecondaryContainer,
            )
        }

        Spacer(Modifier.height(22.dp))
        GradientEyebrow(strings["Private voice typing"])
        Spacer(Modifier.height(8.dp))
        Text(
            text = strings["Speak.\nIt types."],
            style = MaterialTheme.typography.displaySmall,
            color = colors.onBackground,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            strings["A tiny voice-first keyboard that types with your voice or your fingers inside any app, fully on your device. No account, no cloud, no tracking."],
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(18.dp))
        EngineBanner()

        // Setup checklist
        Spacer(Modifier.height(18.dp))
        OrbCard {
            OrbCardHeader(
                title = strings["Set up Orb"],
                subtitle = strings.f("%d of 4 ready", stepsDone),
                icon = OrbIcons.Check,
            )
            Spacer(Modifier.height(8.dp))
            SetupStep(
                number = 1,
                title = strings["Microphone permission"],
                subtitle = if (micGranted) strings["Allowed. Audio is processed in memory and never saved."] else strings["Needed to hear your voice while you dictate."],
                done = micGranted,
                actionLabel = if (micGranted) null else strings["Grant"],
                onAction = onRequestMic,
            )
            SetupStep(
                number = 2,
                title = strings["Enable Orb keyboard"],
                subtitle = if (keyboardEnabled) strings["Orb Voice is enabled in system settings."] else strings["Turn on Orb Voice in the system Input method screen."],
                done = keyboardEnabled,
                actionLabel = if (keyboardEnabled) null else strings["Enable"],
                onAction = onEnableKeyboard,
            )
            SetupStep(
                number = 3,
                title = strings["Switch to Orb keyboard"],
                subtitle = when {
                    keyboardSelected -> strings["Orb Voice is your current keyboard."]
                    keyboardEnabled -> strings["Pick Orb Voice from the keyboard switcher."]
                    else -> strings["Enable Orb Voice first."]
                },
                done = keyboardSelected,
                actionLabel = if (keyboardSelected) null else strings["Switch"],
                actionEnabled = keyboardEnabled,
                onAction = onSwitchKeyboard,
            )
            SetupStep(
                number = 4,
                title = strings["Get a voice model"],
                subtitle = if (installedCount > 0) strings.f("Model packs installed: %d", installedCount) else strings["Download an official TinyASR pack from Models."],
                done = installedCount > 0,
                actionLabel = if (installedCount > 0) null else strings["Models"],
                onAction = onOpenModels,
                showDivider = false,
            )
        }

        // Start-with-English card when no language is pinned yet.
        if (pinnedCodes.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            val pack = catalog.packsById["en-ru-uk"]
            if (pack != null) {
                val state = states[pack.id] ?: InstallState.NotInstalled
                StartWithEnglishCard(
                    graph = graph,
                    state = state,
                    sizeLabel = DownloadMessages.formatBytes(pack.gzBytes),
                    onChooseAnother = onOpenModels,
                )
            }
        }

        // Practice field
        Spacer(Modifier.height(16.dp))
        OrbCard {
            OrbCardHeader(
                title = strings["Practice field"],
                subtitle = strings["Open any text field, switch to Orb Voice, hold the bubble to speak — or just type."],
                icon = OrbIcons.Keyboard,
                trailing = {
                    if (activeLanguage != null) {
                        OrbPill(
                            text = activeLanguage.short,
                            container = colors.primaryContainer,
                            content = colors.onPrimaryContainer,
                            icon = OrbIcons.Mic,
                        )
                    } else {
                        OrbPill(strings["No active language"])
                    }
                },
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = practice,
                onValueChange = { practice = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        strings["Tap here, switch to Orb Voice, then hold the bubble to speak — or type and add emoji…"],
                        style = MaterialTheme.typography.bodyMedium,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedContainerColor = colors.surfaceContainerLow,
                    unfocusedContainerColor = colors.surfaceContainerLow,
                ),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (activeLanguage != null) {
                    strings.f(
                        "Active voice language: %s (%s) · auto-stops after %d s · touch typing works offline too",
                        activeLanguage.name,
                        activeLanguage.short,
                        settings.maxRecordingSeconds,
                    )
                } else {
                    strings["Touch typing works now. Pin a language in Models or start with English to add voice."]
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        // Privacy + footer
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surfaceContainerLow)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(OrbIcons.Shield, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(strings["Your voice stays yours"], style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    strings["Orb listens only while you dictate. Audio is processed in memory by TinyASR and is never stored or uploaded. The only network requests are official model downloads, verified by SHA-256."],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings["Open source · GPL-3.0"], style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Spacer(Modifier.width(10.dp))
            LinkText(strings["Source on GitHub"], OrbLinks.REPO)
        }
    }
}

@Composable
private fun EngineBanner() {
    val strings = LocalOrbStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = OrbInk,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                OrbMark(size = 52.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "Powered by TinyASR",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    strings["Streaming speech recognition from a ~33 MB pack, plus offline touch typing, emoji and 90+ languages on your phone's CPU."],
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    subtitle: String,
    done: Boolean,
    actionLabel: String?,
    onAction: () -> Unit,
    actionEnabled: Boolean = true,
    showDivider: Boolean = true,
) {
    val strings = LocalOrbStrings.current
    val colors = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (done) colors.primaryContainer else colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (done) {
                    Icon(OrbIcons.Check, contentDescription = strings["Done"], tint = colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
                } else {
                    Text(
                        "$number",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (done) colors.onSurfaceVariant else colors.onSurface,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (actionLabel != null) {
                Button(
                    onClick = onAction,
                    enabled = actionEnabled,
                    shape = RoundedCornerShape(50),
                    contentPadding = CompactButtonPadding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Text(actionLabel, style = MaterialTheme.typography.labelMedium)
                }
            } else {
                Text(
                    strings["Ready"],
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (showDivider) {
            androidx.compose.material3.HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
        }
    }
}

@Composable
private fun StartWithEnglishCard(
    graph: AppGraph,
    state: InstallState,
    sizeLabel: String,
    onChooseAnother: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalOrbStrings.current
    val id = "en-ru-uk"
    OrbCard {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LanguageBadge("EN", highlighted = true)
            Column(Modifier.weight(1f)) {
                Text(strings["Start with English"], style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(
                    strings["One shared pack recognizes English, Russian and Ukrainian. The 1.9 MB voice activity detector downloads automatically with it."],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        when (state) {
            is InstallState.NotInstalled -> {
                OrbGradientButton(
                    text = strings.f("Start with English · %s", sizeLabel),
                    onClick = { graph.models.installAndPin(id, "en") },
                    modifier = Modifier.fillMaxWidth(),
                    icon = OrbIcons.Download,
                )
            }
            is InstallState.Downloading -> {
                val total = state.totalBytes
                val progress = state.progress
                val headline = if (progress != null) {
                    strings.f("Downloading English model… %d%%", (progress * 100).roundToInt())
                } else {
                    strings["Starting download…"]
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(headline, style = MaterialTheme.typography.labelMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
                    TextButton(onClick = { graph.models.cancel(id) }, contentPadding = CompactButtonPadding) {
                        Text(strings["Cancel"], style = MaterialTheme.typography.labelMedium, color = colors.error)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OrbThinProgress(progress, Modifier.fillMaxWidth())
                if (total > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        strings.f("%s of %s", DownloadMessages.formatBytes(state.downloadedBytes), DownloadMessages.formatBytes(total)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            is InstallState.Verifying -> {
                OrbThinProgress(null, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(strings["Verifying checksum and unpacking…"], style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            is InstallState.Failed -> {
                Surface(shape = RoundedCornerShape(14.dp), color = colors.errorContainer) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(OrbIcons.Warning, contentDescription = null, tint = colors.onErrorContainer, modifier = Modifier.size(18.dp))
                        Text(state.reason, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                    }
                }
                Spacer(Modifier.height(10.dp))
                OrbGradientButton(
                    text = strings["Retry download"],
                    onClick = { graph.models.installAndPin(id, "en") },
                    modifier = Modifier.fillMaxWidth(),
                    icon = OrbIcons.Refresh,
                )
            }
            is InstallState.Installed -> {
                OrbGradientButton(
                    text = strings["Use English"],
                    onClick = { graph.settings.pinLanguage("en") },
                    modifier = Modifier.fillMaxWidth(),
                    icon = OrbIcons.Check,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        TextButton(
            onClick = onChooseAnother,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(strings["Choose another language"], style = MaterialTheme.typography.labelMedium, color = colors.primary)
        }
    }
}

