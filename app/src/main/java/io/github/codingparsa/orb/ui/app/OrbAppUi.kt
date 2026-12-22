package io.github.codingparsa.orb.ui.app

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.codingparsa.orb.AppGraph
import io.github.codingparsa.orb.MainActivity
import io.github.codingparsa.orb.i18n.LocalOrbStrings
import io.github.codingparsa.orb.i18n.OrbStrings
import io.github.codingparsa.orb.ime.OrbImeService
import io.github.codingparsa.orb.ui.GradientEyebrow
import io.github.codingparsa.orb.ui.OrbIcons
import io.github.codingparsa.orb.ui.theme.LocalOrbDark
import io.github.codingparsa.orb.ui.theme.OrbTheme

object OrbLinks {
    const val REPO = "https://github.com/coding-parsa/orb-voice"
    const val UPSTREAM = "https://github.com/dkaraush/tinyasr"
}

/** Root of the companion app: applies theme/system bars and hosts the three tabs. */
@Composable
fun OrbAppRoot(
    graph: AppGraph,
    navRequest: MainActivity.NavRequest?,
    onConsumeNavRequest: () -> Unit,
) {
    val context = LocalContext.current
    val settings by graph.settings.settings.collectAsState()
    var tab by rememberSaveable { mutableStateOf(navRequest?.tab ?: MainActivity.TAB_HOME) }
    var micGranted by remember { mutableStateOf(hasMicPermission(context)) }
    var keyboardEnabled by remember { mutableStateOf(isOrbImeEnabled(context)) }
    var keyboardSelected by remember { mutableStateOf(isOrbImeSelected(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        micGranted = hasMicPermission(context)
    }

    LaunchedEffect(navRequest?.id) {
        val request = navRequest ?: return@LaunchedEffect
        tab = request.tab
        if (request.requestMic && !hasMicPermission(context)) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        onConsumeNavRequest()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                micGranted = hasMicPermission(context)
                keyboardEnabled = isOrbImeEnabled(context)
                keyboardSelected = isOrbImeSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun refreshSystemStatus() {
        micGranted = hasMicPermission(context)
        keyboardEnabled = isOrbImeEnabled(context)
        keyboardSelected = isOrbImeSelected(context)
    }

    val configuration = LocalConfiguration.current
    val deviceLocale = configuration.locales[0]
    val strings = remember(settings.appLanguage, deviceLocale) {
        OrbStrings.forSetting(settings.appLanguage, deviceLocale)
    }
    OrbTheme(settings.theme, settings.appPalette) {
        val dark = LocalOrbDark.current
        SystemBarStyling(dark)
        CompositionLocalProvider(
            LocalOrbStrings provides strings,
            androidx.compose.ui.platform.LocalLayoutDirection provides
                if (strings.locale.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Column(Modifier.fillMaxSize().imePadding()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when (tab) {
                            MainActivity.TAB_MODELS -> ModelsScreen(graph)
                            MainActivity.TAB_SETTINGS -> SettingsScreen(
                                graph = graph,
                                onBrowseModels = { tab = MainActivity.TAB_MODELS },
                                onOpenSupport = { tab = MainActivity.TAB_SUPPORT },
                            )
                            MainActivity.TAB_SUPPORT -> SupportScreen(
                                onBack = { tab = MainActivity.TAB_SETTINGS },
                            )
                            else -> HomeScreen(
                                graph = graph,
                                micGranted = micGranted,
                                keyboardEnabled = keyboardEnabled,
                                keyboardSelected = keyboardSelected,
                                onRequestMic = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                onEnableKeyboard = {
                                    openInputMethodSettings(context)
                                    refreshSystemStatus()
                                },
                                onSwitchKeyboard = {
                                    showKeyboardPicker(context)
                                    refreshSystemStatus()
                                },
                                onOpenModels = { tab = MainActivity.TAB_MODELS },
                            )
                        }
                    }
                    OrbBottomBar(selected = tab, onSelect = { tab = it })
                }
            }
        }
    }
}

@Composable
private fun SystemBarStyling(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}

@Composable
private fun OrbBottomBar(selected: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface),
    ) {
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.65f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val s = LocalOrbStrings.current
            BottomBarItem(s["Home"], OrbIcons.Home, selected == MainActivity.TAB_HOME, Modifier.weight(1f)) {
                onSelect(MainActivity.TAB_HOME)
            }
            BottomBarItem(s["Models"], OrbIcons.Layers, selected == MainActivity.TAB_MODELS, Modifier.weight(1f)) {
                onSelect(MainActivity.TAB_MODELS)
            }
            BottomBarItem(s["Settings"], OrbIcons.Settings, selected == MainActivity.TAB_SETTINGS, Modifier.weight(1f)) {
                onSelect(MainActivity.TAB_SETTINGS)
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/** Shared screen title block used by all three tabs. */
@Composable
fun ScreenHeader(eyebrow: String, title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 14.dp)) {
        GradientEyebrow(eyebrow)
        Spacer(Modifier.size(6.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.size(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Small text link that opens a URL externally without crashing if no browser exists. */
@Composable
fun LinkText(text: String, url: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val context = LocalContext.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) { openWeb(context, url) }
            .padding(vertical = 4.dp),
    )
}

fun openWeb(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Throwable) {
        // No browser installed: ignore the link tap.
    }
}

fun hasMicPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private fun orbImeComponent(context: Context): ComponentName = ComponentName(context, OrbImeService::class.java)

fun isOrbImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    val component = orbImeComponent(context)
    return try {
        imm.enabledInputMethodList.any { it.component == component }
    } catch (_: Throwable) {
        false
    }
}

fun isOrbImeSelected(context: Context): Boolean {
    val selected = try {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    } catch (_: Throwable) {
        null
    } ?: return false
    return ComponentName.unflattenFromString(selected) == orbImeComponent(context)
}

fun openInputMethodSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
    } catch (_: Throwable) {
        try {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (_: Throwable) {
        }
    }
}

fun showKeyboardPicker(context: Context) {
    try {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    } catch (_: Throwable) {
        openInputMethodSettings(context)
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
