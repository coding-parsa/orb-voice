package io.github.codingparsa.orb.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.codingparsa.orb.AppGraph
import io.github.codingparsa.orb.data.AppSettings
import io.github.codingparsa.orb.data.DownloadMessages
import io.github.codingparsa.orb.data.InstallState
import io.github.codingparsa.orb.data.CatalogLanguage
import io.github.codingparsa.orb.data.CatalogPack
import io.github.codingparsa.orb.data.SettingsRules
import io.github.codingparsa.orb.ui.CompactButtonPadding
import io.github.codingparsa.orb.ui.LanguageBadge
import io.github.codingparsa.orb.ui.OrbCard
import io.github.codingparsa.orb.ui.OrbGradientButton
import io.github.codingparsa.orb.ui.OrbIcons
import io.github.codingparsa.orb.ui.OrbPill
import io.github.codingparsa.orb.ui.OrbThinProgress
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ModelsScreen(graph: AppGraph) {
    val colors = MaterialTheme.colorScheme
    val catalog = graph.catalog
    val states by graph.models.states.collectAsState()
    val installed by graph.models.installedPackIds.collectAsState()
    val vadState by graph.models.vadState.collectAsState()
    val storage by graph.models.storageBytes.collectAsState()
    val settings by graph.settings.settings.collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var detailPackId by rememberSaveable { mutableStateOf<String?>(null) }
    var removePackId by rememberSaveable { mutableStateOf<String?>(null) }

    val packs = catalog.packs
    val filtered = remember(query, packs) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            packs
        } else {
            packs.filter { pack -> pack.matches(q) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            ScreenHeader(
                eyebrow = "Model library",
                title = "Models",
                subtitle = "${packs.size} official TinyASR packs, downloaded on demand and verified on your device. No model is bundled in the app.",
            )
        }
        item(key = "stats") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatCard(
                    title = "Installed",
                    value = "${installed.size} of ${packs.size}",
                    icon = OrbIcons.Layers,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    title = "On-device storage",
                    value = DownloadMessages.formatBytes(storage),
                    icon = OrbIcons.Shield,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Search packs, languages or codes", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(OrbIcons.Search, contentDescription = null, tint = colors.onSurfaceVariant) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(OrbIcons.Close, contentDescription = "Clear search", tint = colors.onSurfaceVariant)
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outlineVariant,
                    focusedContainerColor = colors.surfaceContainerLow,
                    unfocusedContainerColor = colors.surfaceContainerLow,
                ),
            )
        }
        item(key = "vad") {
            VadStatusCard(
                vadState = vadState,
                sizeLabel = DownloadMessages.formatBytes(catalog.vad.gzBytes),
                onDownload = { graph.models.ensureVad() },
            )
        }
        if (filtered.isEmpty()) {
            item(key = "empty") {
                EmptySearch(query) { query = "" }
            }
        } else {
            items(filtered, key = { it.id }) { pack ->
                CatalogPackCard(
                    pack = pack,
                    state = states[pack.id] ?: InstallState.NotInstalled,
                    onOpenDetails = { detailPackId = pack.id },
                    onDownload = { graph.models.install(pack.id) },
                    onCancel = { graph.models.cancel(pack.id) },
                    onRemove = { removePackId = pack.id },
                )
            }
        }
        item(key = "footer") {
            Text(
                text = if (query.isBlank()) {
                    "All packs come from the pinned TinyASR commit and are checked against catalog SHA-256 before use."
                } else {
                    "${filtered.size} of ${packs.size} packs match “${query.trim()}”."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 28.dp),
            )
        }
    }

    // Remove confirmation
    val removePack = removePackId?.let { catalog.packsById[it] }
    if (removePack != null) {
        RemoveModelDialog(
            packName = removePack.name,
            onConfirm = {
                graph.models.remove(removePack.id)
                removePackId = null
            },
            onDismiss = { removePackId = null },
        )
    }

    // Detail bottom sheet
    val detailPack = detailPackId?.let { catalog.packsById[it] }
    if (detailPack != null) {
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
            onDismissRequest = { detailPackId = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.surface,
            contentColor = colors.onSurface,
        ) {
            PackDetailSheet(
                pack = detailPack,
                state = states[detailPack.id] ?: InstallState.NotInstalled,
                settings = settings,
                onDismiss = { detailPackId = null },
                onDownload = { graph.models.install(detailPack.id) },
                onCancel = { graph.models.cancel(detailPack.id) },
                onRemove = {
                    detailPackId = null
                    removePackId = detailPack.id
                },
                onPin = { code -> graph.settings.pinLanguage(code) },
                onUnpin = { code -> graph.settings.unpinLanguage(code) },
            )
        }
    }
}

private fun CatalogPack.matches(q: String): Boolean {
    if (id.lowercase(Locale.ROOT).contains(q)) return true
    if (name.lowercase(Locale.ROOT).contains(q)) return true
    if (summary?.lowercase(Locale.ROOT)?.contains(q) == true) return true
    return languages.any { lang ->
        lang.code.lowercase(Locale.ROOT) == q ||
            lang.code.lowercase(Locale.ROOT).startsWith("$q-") ||
            lang.name.lowercase(Locale.ROOT).contains(q) ||
            lang.nativeName.lowercase(Locale.ROOT).contains(q) ||
            lang.short.lowercase(Locale.ROOT) == q
    }
}

@Composable
private fun StatCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(15.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = colors.onSurface, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VadStatusCard(vadState: InstallState, sizeLabel: String, onDownload: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OrbCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.tertiaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(OrbIcons.Timer, contentDescription = null, tint = colors.onTertiaryContainer, modifier = Modifier.size(19.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("Silero voice activity detector · $sizeLabel", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                Spacer(Modifier.height(2.dp))
                when (vadState) {
                    is InstallState.Installed -> Text("Ready for offline dictation.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    is InstallState.NotInstalled -> Text("Auto-downloads with your first model.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    is InstallState.Downloading -> {
                        val p = vadState.progress
                        Text(
                            if (p != null) "Downloading… ${(p * 100).roundToInt()}% · ${DownloadMessages.formatBytes(vadState.downloadedBytes)}" else "Starting download…",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    is InstallState.Verifying -> Text("Verifying checksum and unpacking…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    is InstallState.Failed -> Text("Download failed: ${vadState.reason}", style = MaterialTheme.typography.bodySmall, color = colors.error, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (vadState is InstallState.Downloading) {
                    Spacer(Modifier.height(6.dp))
                    OrbThinProgress(vadState.progress, Modifier.fillMaxWidth())
                }
            }
            when (vadState) {
                is InstallState.Installed -> Icon(OrbIcons.Check, contentDescription = "Installed", tint = colors.primary, modifier = Modifier.size(20.dp))
                is InstallState.Downloading, is InstallState.Verifying -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.primary,
                )
                is InstallState.NotInstalled, is InstallState.Failed -> TextButton(
                    onClick = onDownload,
                    contentPadding = CompactButtonPadding,
                ) {
                    Text(if (vadState is InstallState.Failed) "Retry" else "Download", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun EmptySearch(query: String, onClear: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    OrbCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(OrbIcons.Search, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(30.dp))
            Text("No models match “${query.trim()}”", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text("Try a language name, a code like “uk”, or a pack name.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            TextButton(onClick = onClear) { Text("Clear search") }
        }
    }
}

@Composable
private fun CatalogPackCard(
    pack: CatalogPack,
    state: InstallState,
    onOpenDetails: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    OrbCard(onClick = onOpenDetails) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        pack.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pack.legacy) {
                        OrbPill("Legacy", container = colors.tertiaryContainer, content = colors.onTertiaryContainer)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    pack.languages.take(5).forEach { lang ->
                        LanguageBadge(lang.short)
                    }
                    if (pack.languages.size > 5) {
                        Text("+${pack.languages.size - 5}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    pack.languages.joinToString(", ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!pack.summary.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        pack.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    DownloadMessages.formatBytes(pack.gzBytes),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                Text("download", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }

        Spacer(Modifier.height(12.dp))
        when (state) {
            is InstallState.NotInstalled -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Not installed", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Button(
                        onClick = onDownload,
                        shape = RoundedCornerShape(50),
                        contentPadding = CompactButtonPadding,
                    ) {
                        Icon(OrbIcons.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            is InstallState.Downloading -> {
                val total = state.totalBytes
                val progress = state.progress
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            total <= 0L -> "Preparing download…"
                            progress != null -> "${(progress * 100).roundToInt()}% · ${DownloadMessages.formatBytes(state.downloadedBytes)} of ${DownloadMessages.formatBytes(total)}"
                            else -> DownloadMessages.formatBytes(state.downloadedBytes)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = onCancel, contentPadding = CompactButtonPadding) {
                        Text("Cancel", style = MaterialTheme.typography.labelMedium, color = colors.error)
                    }
                }
                Spacer(Modifier.height(4.dp))
                OrbThinProgress(if (total > 0L) progress else null, Modifier.fillMaxWidth())
            }
            is InstallState.Verifying -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OrbThinProgress(null, Modifier.weight(1f))
                    Text("Verifying & unpacking…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
            }
            is InstallState.Installed -> {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(OrbIcons.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(17.dp))
                        Text("Installed", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }
                    TextButton(onClick = onRemove, contentPadding = CompactButtonPadding) {
                        Text("Remove", style = MaterialTheme.typography.labelMedium, color = colors.error)
                    }
                }
            }
            is InstallState.Failed -> {
                Surface(shape = RoundedCornerShape(14.dp), color = colors.errorContainer) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(OrbIcons.Warning, contentDescription = null, tint = colors.onErrorContainer, modifier = Modifier.size(17.dp))
                        Text(
                            state.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onDownload,
                        shape = RoundedCornerShape(50),
                        contentPadding = CompactButtonPadding,
                    ) {
                        Icon(OrbIcons.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoveModelDialog(packName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Remove $packName?", style = MaterialTheme.typography.titleLarge) },
        text = {
            Text(
                "This deletes the downloaded model file and unpins its languages. You can download it again from Models at any time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Remove", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun PackDetailSheet(
    pack: CatalogPack,
    state: InstallState,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
    onPin: (String) -> Unit,
    onUnpin: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val installed = state is InstallState.Installed
    val pinnedCodes = settings.pinnedLanguages
    val activeCode = settings.activeLanguage?.takeIf { it in pinnedCodes } ?: pinnedCodes.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .navigationBarsPadding()
            .padding(bottom = 24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LanguageBadge(pack.languages.first().short, highlighted = true, modifier = Modifier.size(42.dp))
            Column(Modifier.weight(1f)) {
                Text(pack.name, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
                Text(
                    "${DownloadMessages.formatBytes(pack.gzBytes)} download · ${pack.languages.size} language${if (pack.languages.size == 1) "" else "s"} in one shared model",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        if (!pack.summary.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(pack.summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        if (pack.legacy) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Legacy pack, kept for compatibility with older TinyASR setups.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(16.dp))
        Text("Languages", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
        Spacer(Modifier.height(2.dp))
        Text(
            if (installed) "Pin up to ${SettingsRules.MAX_PINNED} languages to show them in the fan around the orb." else "Download this pack to pin its languages for the keyboard fan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        pack.languages.forEachIndexed { index, lang ->
            DetailLanguageRow(
                lang = lang,
                installed = installed,
                pinned = lang.code in pinnedCodes,
                active = lang.code == activeCode,
                canPin = SettingsRules.canPin(settings, lang.code),
                onPin = { onPin(lang.code) },
                onUnpin = { onUnpin(lang.code) },
            )
            if (index != pack.languages.lastIndex) {
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
            }
        }
        if (installed && pinnedCodes.size >= SettingsRules.MAX_PINNED) {
            Spacer(Modifier.height(6.dp))
            Text(
                "${SettingsRules.MAX_PINNED} languages are pinned. Unpin one in Settings before adding another.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(14.dp))
        when (state) {
            is InstallState.NotInstalled -> {
                OrbGradientButton(
                    text = "Download · ${DownloadMessages.formatBytes(pack.gzBytes)}",
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth(),
                    icon = OrbIcons.Download,
                )
            }
            is InstallState.Downloading -> {
                val progress = state.progress
                val total = state.totalBytes
                Text(
                    if (total > 0 && progress != null) {
                        "Downloading… ${(progress * 100).roundToInt()}% · ${DownloadMessages.formatBytes(state.downloadedBytes)} of ${DownloadMessages.formatBytes(total)}"
                    } else {
                        "Starting download…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OrbThinProgress(if (total > 0) progress else null, Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50)) {
                    Text("Cancel download")
                }
            }
            is InstallState.Verifying -> {
                OrbThinProgress(null, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Verifying checksum and unpacking…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            is InstallState.Installed -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(OrbIcons.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Text("Installed and ready offline", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }
                    TextButton(onClick = onRemove) {
                        Text("Remove model", color = colors.error, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            is InstallState.Failed -> {
                Surface(shape = RoundedCornerShape(14.dp), color = colors.errorContainer) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(OrbIcons.Warning, contentDescription = null, tint = colors.onErrorContainer, modifier = Modifier.size(18.dp))
                        Text(state.reason, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
                    }
                }
                Spacer(Modifier.height(12.dp))
                OrbGradientButton(
                    text = "Retry download",
                    onClick = onDownload,
                    modifier = Modifier.fillMaxWidth(),
                    icon = OrbIcons.Refresh,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text("Close", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailLanguageRow(
    lang: CatalogLanguage,
    installed: Boolean,
    pinned: Boolean,
    active: Boolean,
    canPin: Boolean,
    onPin: () -> Unit,
    onUnpin: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LanguageBadge(lang.short, highlighted = active)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(lang.name, style = MaterialTheme.typography.titleSmall, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (active) {
                    OrbPill("Active", container = colors.primaryContainer, content = colors.onPrimaryContainer)
                } else if (pinned) {
                    OrbPill("Pinned", container = colors.secondaryContainer, content = colors.onSecondaryContainer)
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
        if (installed) {
            if (pinned) {
                OutlinedButton(
                    onClick = onUnpin,
                    shape = RoundedCornerShape(50),
                    contentPadding = CompactButtonPadding,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Text("Unpin", style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                }
            } else {
                Button(
                    onClick = onPin,
                    enabled = canPin,
                    shape = RoundedCornerShape(50),
                    contentPadding = CompactButtonPadding,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
                ) {
                    Text("Pin", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

