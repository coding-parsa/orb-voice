package io.github.codingparsa.orb.ui.app

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.codingparsa.orb.AppGraph
import io.github.codingparsa.orb.BuildConfig
import io.github.codingparsa.orb.R
import io.github.codingparsa.orb.data.AppSettings
import io.github.codingparsa.orb.data.DownloadMessages
import io.github.codingparsa.orb.data.InstallState
import io.github.codingparsa.orb.data.KeyboardBackgroundMode
import io.github.codingparsa.orb.data.KeyboardVoiceMode
import io.github.codingparsa.orb.data.OrbKeyboardAccent
import io.github.codingparsa.orb.data.OrbKeyboardFont
import io.github.codingparsa.orb.data.OrbKeyboardHeight
import io.github.codingparsa.orb.data.OrbKeyboardTheme
import io.github.codingparsa.orb.data.OrbKeyboardVoiceSide
import io.github.codingparsa.orb.data.OrbAppPalette
import io.github.codingparsa.orb.data.OrbThemeMode
import io.github.codingparsa.orb.data.SettingsRules
import io.github.codingparsa.orb.i18n.AppLocale
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.ui.CompactButtonPadding
import io.github.codingparsa.orb.ui.KeyboardColors
import io.github.codingparsa.orb.ui.LanguageBadge
import io.github.codingparsa.orb.ui.OrbCard
import io.github.codingparsa.orb.ui.OrbCardHeader
import io.github.codingparsa.orb.ui.OrbIcons
import io.github.codingparsa.orb.ui.OrbPill
import io.github.codingparsa.orb.ui.OrbSegmentedChoice
import io.github.codingparsa.orb.ui.ime.KeyboardThemePreview
import io.github.codingparsa.orb.ui.ime.KeyboardThemeSpecs
import io.github.codingparsa.orb.ui.theme.orbBrand

@Composable
fun SettingsScreen(
    graph: AppGraph,
    onBrowseModels: () -> Unit,
    onOpenSupport: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalOrbStrings.current
    val catalog = graph.catalog
    val settings by graph.settings.settings.collectAsState()
    val installed by graph.models.installedPackIds.collectAsState()
    val states by graph.models.states.collectAsState()
    val storage by graph.models.storageBytes.collectAsState()
    val vadState by graph.models.vadState.collectAsState()
    var confirmRemoveAll by rememberSaveable { mutableStateOf(false) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    var languagePicker by rememberSaveable { mutableStateOf(false) }
    var appLanguagePicker by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Throwable) {
                // Some pickers grant a non-persistable read permission; the keyboard still uses it
                // while the grant lasts and falls back to the theme if it is revoked.
            }
            graph.settings.setKeyboardBackground(KeyboardBackgroundMode.IMAGE, uri = uri.toString())
        }
    }

    val installedList = catalog.packs.filter { it.id in installed }
    val activeCode = settings.activeLanguage?.takeIf { it in settings.pinnedLanguages }
        ?: settings.pinnedLanguages.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ScreenHeader(
            eyebrow = strings["Preferences"],
            title = strings["Settings"],
            subtitle = strings["Tune how Orb listens, looks and types. Everything is stored only on this device."],
        )

        // App UI language
        OrbCard {
            OrbCardHeader(
                title = strings["App language"],
                subtitle = strings["Choose the language for Orb's interface. System follows your phone."],
                icon = OrbIcons.Info,
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when (val cur = AppLocale.fromKey(settings.appLanguage)) {
                        AppLocale.SYSTEM -> strings["System (follow phone)"]
                        else -> cur.label
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = { appLanguagePicker = true },
                    shape = RoundedCornerShape(50),
                    contentPadding = CompactButtonPadding,
                ) { Text(strings["Change"], style = MaterialTheme.typography.labelMedium) }
            }
        }

        // Pinned languages
        OrbCard {
            OrbCardHeader(
                title = strings["Language fan"],
                subtitle = strings.f("%d pins max · %d pinned", SettingsRules.MAX_PINNED, settings.pinnedLanguages.size),
                icon = OrbIcons.Pin,
                trailing = {
                    TextButton(onClick = onBrowseModels, contentPadding = CompactButtonPadding) {
                        Text(strings["Browse"], style = MaterialTheme.typography.labelMedium, color = colors.primary)
                    }
                },
            )
            Spacer(Modifier.height(8.dp))
            if (installedList.isEmpty()) {
                Text(
                    strings["No models installed yet. Download a pack in Models, then pin its languages here."],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                val pinnedRows = settings.pinnedLanguages.mapNotNull { code ->
                    catalog.languagesByCode[code]?.let { lang -> code to lang }
                }
                if (pinnedRows.isEmpty()) {
                    Text(
                        strings["No languages pinned. Open a language from an installed model below and pin it."],
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    pinnedRows.forEach { (code, lang) ->
                        val isActive = code == activeCode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .selectable(
                                    selected = isActive,
                                    role = Role.RadioButton,
                                    onClick = { graph.settings.setActiveLanguage(code) },
                                )
                                .padding(vertical = 9.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LanguageBadge(lang.short, highlighted = isActive)
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        lang.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isActive) {
                                        OrbPill(strings["Active"], container = colors.primaryContainer, content = colors.onPrimaryContainer)
                                    }
                                }
                                Text(
                                    "${lang.nativeName} · ${lang.code}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TextButton(
                                onClick = { graph.settings.unpinLanguage(code) },
                                contentPadding = CompactButtonPadding,
                            ) {
                                Text(strings["Unpin"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
                Text(
                    strings["Tap a pinned language to make it the active one for the orb. Removing a model unpins its languages automatically."],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                val unpinnedAvailable = installedList.flatMap { it.languages }.distinctBy { it.code }.filter { it.code !in settings.pinnedLanguages }
                if (unpinnedAvailable.isNotEmpty()) {
                    Text(strings["Available from installed packs"], style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                    Spacer(Modifier.height(2.dp))
                    unpinnedAvailable.forEach { lang ->
                        val canPin = SettingsRules.canPin(settings, lang.code)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LanguageBadge(lang.short)
                            Column(Modifier.weight(1f)) {
                                Text(lang.name, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(lang.code, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = { graph.settings.pinLanguage(lang.code) },
                                enabled = canPin,
                                shape = RoundedCornerShape(50),
                                contentPadding = CompactButtonPadding,
                            ) {
                                Text(strings["Pin"], style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    if (settings.pinnedLanguages.size >= SettingsRules.MAX_PINNED) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            strings.f("%d languages are pinned. Unpin one to add another.", SettingsRules.MAX_PINNED),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Recording
        OrbCard {
            OrbCardHeader(
                title = strings["Recording"],
                subtitle = strings["Dictation stops automatically when you reach the limit."],
                icon = OrbIcons.Timer,
            )
            Spacer(Modifier.height(12.dp))
            Text(strings["Auto-stop after"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            OrbSegmentedChoice(
                options = SettingsRules.ALLOWED_MAX_SECONDS.map { it.toString() to strings.f("%d seconds", it) },
                selectedKey = settings.maxRecordingSeconds.toString(),
                onSelect = { key -> key.toIntOrNull()?.let { graph.settings.setMaxRecordingSeconds(it) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))

            Spacer(Modifier.height(6.dp))
            ToggleRow(
                icon = OrbIcons.Vibration,
                title = strings["Haptic feedback"],
                subtitle = strings["A gentle buzz when you start, stop or switch language."],
                checked = settings.hapticsEnabled,
                onCheckedChange = { graph.settings.setHaptics(it) },
            )
        }

        // Appearance
        OrbCard {
            OrbCardHeader(
                title = strings["Appearance"],
                subtitle = strings["Choose the color palette for Orb. It applies across the app and the default Orb keyboard theme."],
                icon = OrbIcons.Palette,
            )
            Spacer(Modifier.height(12.dp))
            Text(strings["Theme"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            OrbSegmentedChoice(
                options = listOf(
                    OrbThemeMode.SYSTEM.key to strings["System"],
                    OrbThemeMode.LIGHT.key to strings["Light"],
                    OrbThemeMode.DARK.key to strings["Dark"],
                ),
                selectedKey = settings.theme.key,
                onSelect = { key -> graph.settings.setTheme(OrbThemeMode.fromKey(key)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            Text(strings["Color palette"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OrbAppPalette.entries.forEach { palette ->
                    val selected = settings.appPalette == palette
                    val brand = orbBrand(palette)
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.RadioButton) {
                            val accentWasPaletteDefault = settings.keyboardAccent.key == settings.appPalette.defaultAccentKey
                            graph.settings.setAppPalette(palette)
                            if (accentWasPaletteDefault) {
                                graph.settings.setKeyboardAccent(OrbKeyboardAccent.fromKey(palette.defaultAccentKey))
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) colors.primary else colors.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(brand.accentBrush),
                            )
                            Text(
                                text = strings[palette.label],
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) colors.onPrimary else colors.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Keyboard appearance & behavior (everything the keyboard itself does not show)
        KeyboardAppearanceCard(
            graph = graph,
            settings = settings,
            onPickPhoto = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        )
        KeyboardTypingCard(
            graph = graph,
            settings = settings,
            installedLanguageLabels = installedList.flatMap { it.languages }.distinctBy { it.code }
                .map { it.code to "${it.name} (${it.short})" },
            onPickLanguage = { languagePicker = true },
        )

        // Storage and models
        OrbCard {
            OrbCardHeader(
                title = strings["On-device models"],
                subtitle = strings.f("%s used · %d of %d packs installed", DownloadMessages.formatBytes(storage), installedList.size, catalog.packs.size),
                icon = OrbIcons.Layers,
            )
            Spacer(Modifier.height(10.dp))
            if (installedList.isEmpty()) {
                Text(
                    strings["No models stored. Only catalog metadata is bundled with the app."],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            } else {
                installedList.forEach { pack ->
                    val downloading = states[pack.id] is InstallState.Downloading
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.size(7.dp).clip(CircleShape).background(if (downloading) colors.tertiary else colors.primary))
                        Text(
                            pack.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            DownloadMessages.formatBytes(pack.gzBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
            val vad = vadState
            Spacer(Modifier.height(8.dp))
            Text(
                when (vad) {
                    is InstallState.Installed -> strings.f("Silero VAD helper installed (%s).", DownloadMessages.formatBytes(catalog.vad.gzBytes))
                    is InstallState.Downloading -> strings["Silero VAD helper downloading…"]
                    is InstallState.Verifying -> strings["Silero VAD helper verifying…"]
                    is InstallState.Failed -> strings.f("Silero VAD helper download failed: %s", vad.reason)
                    is InstallState.NotInstalled -> strings["Silero VAD helper (~2 MB) downloads with your first pack."]
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (vad is InstallState.Failed) colors.error else colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onBrowseModels,
                    shape = RoundedCornerShape(50),
                    contentPadding = CompactButtonPadding,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(OrbIcons.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(strings["Manage models"], style = MaterialTheme.typography.labelMedium)
                }
                if (installedList.isNotEmpty()) {
                    TextButton(
                        onClick = { confirmRemoveAll = true },
                        contentPadding = CompactButtonPadding,
                    ) {
                        Text(strings["Remove all"], style = MaterialTheme.typography.labelMedium, color = colors.error)
                    }
                }
            }
        }

        // Optional support / coffee links
        OrbCard {
            OrbCardHeader(
                title = strings["Support Orb"],
                subtitle = strings["Orb is free and private. If it helps your day, buy me a coffee to keep the project alive."],
                icon = OrbIcons.Coffee,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenSupport,
                shape = RoundedCornerShape(50),
                contentPadding = CompactButtonPadding,
            ) {
                Icon(OrbIcons.Coffee, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings["Support Orb"], style = MaterialTheme.typography.labelMedium)
            }
        }

        // Privacy
        OrbCard {
            OrbCardHeader(
                title = strings["Privacy"],
                subtitle = strings["How Orb handles your voice and data"],
                icon = OrbIcons.Shield,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                strings["Orb records audio only while you are dictating and keeps it in memory. TinyASR runs entirely on your phone, so your speech is never uploaded or saved. The app has no analytics, accounts or ads. The only network traffic is downloading the official model files you choose, verified against SHA-256 checksums bundled in the app."],
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        // Open source and about
        OrbCard {
            OrbCardHeader(
                title = strings["About Orb"],
                subtitle = strings.f("Version %s", BuildConfig.VERSION_NAME),
                icon = OrbIcons.Info,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                strings["Orb Voice is free software released under the GNU GPL v3 or later. The speech engine is TinyASR by dkaraush, pinned at commit fcb04d3b46fde69a6f73461a75567f94d613f0f9. Third-party notices and the full license texts are bundled in the app."],
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                LinkText(strings["Source code"], OrbLinks.REPO)
                LinkText(strings["TinyASR engine"], OrbLinks.UPSTREAM)
            }
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = strings["Licenses & notices"],
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { showLicenses = true }
                        .padding(vertical = 4.dp),
                )
                LinkText("GPL-3.0", "https://www.gnu.org/licenses/gpl-3.0.html")
            }
        }
    }

    if (showLicenses) {
        LicensesDialog(onDismiss = { showLicenses = false })
    }

    if (appLanguagePicker) {
        AlertDialog(
            onDismissRequest = { appLanguagePicker = false },
            containerColor = colors.surface,
            title = { Text(strings["App language"], style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    val current = AppLocale.fromKey(settings.appLanguage)
                    val entries = listOf(AppLocale.SYSTEM to strings["System (follow phone)"]) +
                        AppLocale.selectable.map { it to it.label }
                    entries.forEach { (entry, label) ->
                        val selected = current == entry
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    graph.settings.setAppLanguage(entry.key)
                                    appLanguagePicker = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (selected) {
                                Icon(OrbIcons.Check, contentDescription = strings["Selected"], tint = colors.primary, modifier = Modifier.size(18.dp))
                            } else {
                                Spacer(Modifier.size(18.dp))
                            }
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { appLanguagePicker = false }) { Text(strings["Close"]) }
            },
        )
    }

    if (languagePicker) {
        val options = listOf<Pair<String?, String>>(null to strings["Follow voice language"]) +
            installedList.flatMap { it.languages }.distinctBy { it.code }
                .map { it.code to "${it.name} (${it.short})" }
        AlertDialog(
            onDismissRequest = { languagePicker = false },
            containerColor = colors.surface,
            title = { Text(strings["Typing language"], style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    options.forEach { (code, label) ->
                        val selected = settings.keyboardLanguage == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    graph.settings.setKeyboardLanguage(code)
                                    languagePicker = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (selected) {
                                Icon(OrbIcons.Check, contentDescription = strings["Selected"], tint = colors.primary, modifier = Modifier.size(18.dp))
                            } else {
                                Spacer(Modifier.size(18.dp))
                            }
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { languagePicker = false }) { Text(strings["Close"]) }
            },
        )
    }

    if (confirmRemoveAll) {
        AlertDialog(
            onDismissRequest = { confirmRemoveAll = false },
            containerColor = colors.surface,
            title = { Text(strings["Remove all models?"], style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    strings["This deletes every downloaded model, the voice activity detector and all pinned languages. You can download packs again at any time."],
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    graph.models.removeAll()
                    confirmRemoveAll = false
                }) {
                    Text(strings["Remove all"], color = colors.error, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemoveAll = false }) { Text(strings["Cancel"]) }
            },
        )
    }
}

@Composable
private fun KeyboardAppearanceCard(
    graph: AppGraph,
    settings: AppSettings,
    onPickPhoto: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalOrbStrings.current
    OrbCard {
        OrbCardHeader(
            title = strings["Keyboard appearance"],
            subtitle = strings["All keyboard customization lives here so the keyboard stays minimal."],
            icon = OrbIcons.Keyboard,
        )
        Spacer(Modifier.height(10.dp))

        Text(strings["Theme"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        KeyboardThemePreview(
            theme = settings.keyboardTheme,
            accent = settings.keyboardAccent,
            appPalette = settings.appPalette,
            modifier = Modifier.fillMaxWidth().height(88.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OrbKeyboardTheme.entries.forEach { theme ->
                val selected = settings.keyboardTheme == theme
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.RadioButton) { graph.settings.setKeyboardTheme(theme) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(KeyboardThemeSpecs.previewColors(theme, settings.appPalette))),
                        )
                        Text(
                            text = strings[theme.label],
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onPrimary else colors.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(strings["Accent color"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OrbKeyboardAccent.entries.forEach { accent ->
                val selected = settings.keyboardAccent == accent
                val color = KeyboardColors.accent(accent)
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) colors.onSurface else colors.outlineVariant,
                            shape = CircleShape,
                        )
                        .clickable(role = Role.RadioButton) { graph.settings.setKeyboardAccent(accent) }
                        .semantics { contentDescription = strings.f("%s accent%s", strings[accent.label], if (selected) strings[", selected"] else "") },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(OrbIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(strings["Background"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        OrbSegmentedChoice(
            options = KeyboardBackgroundMode.entries.map { it.key to strings[it.label] },
            selectedKey = settings.keyboardBackgroundMode.key,
            onSelect = { key -> graph.settings.setKeyboardBackground(KeyboardBackgroundMode.fromKey(key)) },
            modifier = Modifier.fillMaxWidth(),
        )
        when (settings.keyboardBackgroundMode) {
            KeyboardBackgroundMode.GRADIENT -> {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    KeyboardColors.gradientPresets.forEach { preset ->
                        val selected = settings.keyboardBackgroundPreset == preset.id
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(width = 64.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(KeyboardColors.gradientPreset(preset.id)))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) colors.primary else colors.outlineVariant,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable(role = Role.RadioButton) {
                                        graph.settings.setKeyboardBackground(KeyboardBackgroundMode.GRADIENT, preset = preset.id)
                                    }
                                    .semantics { contentDescription = strings.f("%s gradient%s", strings[preset.label], if (selected) strings[", selected"] else "") },
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(strings[preset.label], style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
            KeyboardBackgroundMode.IMAGE -> {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (settings.keyboardBackgroundUri == null) strings["No photo selected"] else strings["Custom photo selected"],
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = onPickPhoto,
                        shape = RoundedCornerShape(50),
                        contentPadding = CompactButtonPadding,
                    ) {
                        Icon(OrbIcons.Palette, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (settings.keyboardBackgroundUri == null) strings["Choose photo"] else strings["Change photo"],
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
            KeyboardBackgroundMode.THEME -> Unit
        }

        Spacer(Modifier.height(12.dp))
        Text(strings["Key font"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        OrbSegmentedChoice(
            options = OrbKeyboardFont.entries.map { it.key to strings[it.label] },
            selectedKey = settings.keyboardFont.key,
            onSelect = { key -> graph.settings.setKeyboardFont(OrbKeyboardFont.fromKey(key)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        Text(strings["Keyboard height"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        OrbSegmentedChoice(
            options = OrbKeyboardHeight.entries.map { it.key to strings[it.label] },
            selectedKey = settings.keyboardHeight.key,
            onSelect = { key -> graph.settings.setKeyboardHeight(OrbKeyboardHeight.fromKey(key)) },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        Text(strings["Fan side"], style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        OrbSegmentedChoice(
            options = listOf(
                OrbKeyboardVoiceSide.RIGHT.key to strings["Right"],
                OrbKeyboardVoiceSide.LEFT.key to strings["Left"],
            ),
            selectedKey = settings.keyboardVoiceSide.key,
            onSelect = { key -> graph.settings.setKeyboardVoiceSide(OrbKeyboardVoiceSide.fromKey(key)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            strings["Right opens the language fan on your right thumb side (default)."],
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))
        ToggleRow(
            icon = OrbIcons.Vibration,
            title = strings["Key click sound"],
            subtitle = strings["Play the active theme's key sound while typing (silent mode is respected)."],
            checked = settings.keyClickSound,
            onCheckedChange = { graph.settings.setKeyClickSound(it) },
        )
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { graph.settings.resetKeyboardAppearance() }) {
                Text(strings["Reset keyboard appearance"], style = MaterialTheme.typography.labelMedium, color = colors.error)
            }
        }
    }
}

@Composable
private fun KeyboardTypingCard(
    graph: AppGraph,
    settings: AppSettings,
    installedLanguageLabels: List<Pair<String, String>>,
    onPickLanguage: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalOrbStrings.current
    val currentLanguage = settings.keyboardLanguage
    val languageLabel = if (currentLanguage == null) {
        strings["Follow voice language"]
    } else {
        installedLanguageLabels.firstOrNull { it.first == currentLanguage }?.second ?: currentLanguage
    }
    OrbCard {
        OrbCardHeader(
            title = strings["Keyboard typing"],
            subtitle = strings["Suggestions, swipe and layout language."],
            icon = OrbIcons.Search,
        )
        Spacer(Modifier.height(6.dp))
        ToggleRow(
            icon = OrbIcons.Search,
            title = strings["Word suggestions"],
            subtitle = strings["Show up to three suggestions in a strip above the microphone box."],
            checked = settings.suggestionsEnabled,
            onCheckedChange = { graph.settings.setSuggestions(it) },
        )
        ToggleRow(
            icon = OrbIcons.Check,
            title = strings["Autocorrect"],
            subtitle = strings["Show a tappable “Maybe:” suggestion for a misspelled word. It never changes your text automatically."],
            checked = settings.autocorrectEnabled,
            onCheckedChange = { graph.settings.setAutocorrect(it) },
        )
        ToggleRow(
            icon = OrbIcons.ArrowForward,
            title = strings["Swipe typing"],
            subtitle = strings["Slide across letter keys to type a word."],
            checked = settings.swipeEnabled,
            onCheckedChange = { graph.settings.setSwipe(it) },
        )
        ToggleRow(
            icon = OrbIcons.Keyboard,
            title = strings["Double-space period"],
            subtitle = strings["Tap space twice to insert a period and a space."],
            checked = settings.doubleSpacePeriod,
            onCheckedChange = { graph.settings.setDoubleSpacePeriod(it) },
        )
        ToggleRow(
            icon = OrbIcons.Keyboard,
            title = strings["Persian digits"],
            subtitle = strings["Show ۰۱۲۳۴۵۶۷۸۹ on Persian keyboards. Turn off for English digits."],
            checked = settings.persianDigits,
            onCheckedChange = { graph.settings.setPersianDigits(it) },
        )
        ToggleRow(
            icon = OrbIcons.Coffee,
            title = strings["Quotes & support"],
            subtitle = strings["While idle, show short quotes in your keyboard language and a support message every 50 quotes."],
            checked = settings.quotesEnabled,
            onCheckedChange = { graph.settings.setQuotesEnabled(it) },
        )
        Spacer(Modifier.height(6.dp))
        androidx.compose.material3.HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
        Spacer(Modifier.height(8.dp))
        Text(strings["Voice language"], style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        Text(
            strings["Voice follows the touch keyboard language by default. Separate bubbles let you pick dictation and typing languages independently."],
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        OrbSegmentedChoice(
            options = KeyboardVoiceMode.entries.map { it.key to strings[it.label] },
            selectedKey = settings.keyboardVoiceMode.key,
            onSelect = { key -> graph.settings.setKeyboardVoiceMode(KeyboardVoiceMode.fromKey(key)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(strings["Typing language"], style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Text(languageLabel, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text(
                    strings["The globe key cycles installed/pinned languages; this choice overrides the voice language."],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = onPickLanguage,
                shape = RoundedCornerShape(50),
                contentPadding = CompactButtonPadding,
            ) {
                Text(strings["Change"], style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun LicensesDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val strings = LocalOrbStrings.current
    val notices = remember { readRawText(context, R.raw.notices) }
    val gpl = remember { readRawText(context, R.raw.gpl_3_0) }
    val ofl = remember { readRawText(context, R.raw.ofl_outfit) }
    val bodyStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text(strings["Licenses & notices"], style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(notices, style = bodyStyle, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                Text(strings["GNU General Public License v3.0"], style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(gpl, style = bodyStyle, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
                Text(strings["SIL Open Font License 1.1 — Outfit"], style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(ofl, style = bodyStyle, color = colors.onSurfaceVariant)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings["Close"]) }
        },
    )
}

private fun readRawText(context: Context, resId: Int): String =
    context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
