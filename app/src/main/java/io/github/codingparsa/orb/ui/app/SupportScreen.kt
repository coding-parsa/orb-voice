package io.github.codingparsa.orb.ui.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.codingparsa.orb.data.SupportInfo
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.ui.CompactButtonPadding
import io.github.codingparsa.orb.ui.OrbCard
import io.github.codingparsa.orb.ui.OrbCardHeader
import io.github.codingparsa.orb.ui.OrbIcons
import kotlinx.coroutines.delay

@Composable
fun SupportScreen(onBack: () -> Unit) {
    val strings = LocalOrbStrings.current
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var copiedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1600)
            copiedId = null
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                modifier = Modifier.clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = onBack),
                shape = RoundedCornerShape(50),
                color = colors.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(OrbIcons.ArrowBack, contentDescription = strings["Back"], tint = colors.onSurface, modifier = Modifier.size(17.dp))
                    Text(strings["Back"], style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                }
            }
        }
        ScreenHeaderSupport(
            eyebrow = strings["Support Orb"],
            title = strings["Buy me a coffee ☕"],
            subtitle = strings["Orb stays free, offline and without ads. Your support keeps the project alive."],
        )
        OrbCard {
            OrbCardHeader(
                title = strings["Support Orb"],
                subtitle = strings["Orb is free and private. If it helps your day, buy me a coffee to keep the project alive."],
                icon = OrbIcons.Coffee,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                strings["Crypto donations are optional and never required to use Orb."],
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                strings["Send only on the matching network"],
                style = MaterialTheme.typography.labelMedium,
                color = colors.error,
                fontWeight = FontWeight.SemiBold,
            )
        }
        SupportInfo.addresses.forEach { entry ->
            val isCopied = copiedId == entry.id
            OrbCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings[entry.titleKey],
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onSurface,
                        )
                        Text(
                            entry.network,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primary,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, entry.address)
                            copiedId = entry.id
                        },
                        shape = RoundedCornerShape(50),
                        contentPadding = CompactButtonPadding,
                    ) {
                        Text(
                            if (isCopied) strings["Copied"] else strings["Copy address"],
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)),
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceContainerHigh,
                ) {
                    Text(
                        text = entry.address,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                    )
                }
            }
        }
        TextButton(
            onClick = onBack,
            modifier = Modifier.navigationBarsPadding(),
        ) {
            Text(strings["Back"], style = MaterialTheme.typography.labelLarge, color = colors.primary)
        }
    }
}

@Composable
private fun ScreenHeaderSupport(eyebrow: String, title: String, subtitle: String) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = colors.primary)
        Text(title, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

private fun copyToClipboard(context: Context, text: String) {
    try {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        manager.setPrimaryClip(ClipData.newPlainText("Orb support", text))
    } catch (_: Throwable) {
        // Clipboard is best-effort; the address remains selectable/visible on screen.
    }
}
