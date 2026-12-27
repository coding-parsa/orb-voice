package io.github.codingparsa.orb.ime

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import io.github.codingparsa.orb.debug.HostInputActivity
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.regex.Pattern
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real emulator/device UI test of the Orb IME inside an ordinary edit field:
 * keyboard appears, the language arc fans out and collapses, language selection sticks,
 * and a full mic dictation cycle starts and returns to idle without errors.
 *
 * CI seeds the en-ru-uk pack + Silero VAD, installed-pack prefs and pinned languages
 * (en,ru) before running; RECORD_AUDIO is granted by the test via shell.
 */
@RunWith(AndroidJUnit4::class)
class ImeFlowDeviceTest {
    private val tag = "OrbImeDeviceTest"

    private fun shell(device: UiDevice, cmd: String): String {
        val out = device.executeShellCommand(cmd)
        Log.i(tag, "shell: $cmd -> ${out.trim().take(300)}")
        return out
    }

    /**
     * Compose intentionally sends no accessibility events when UIAutomator is the only
     * accessibility client (it is not listed as an enabled accessibility service). The
     * UiAutomator connection therefore keeps cached AccessibilityNodeInfo objects until its
     * interaction cache is cleared; without this, removed/renamed Compose nodes remain
     * visible to searches. Android 14+ exposes UiAutomation.clearCache(); older releases
     * clear the same cache as a side effect of re-applying the current service info.
     */
    private fun clearAccessibilityCache() {
        val ui = InstrumentationRegistry.getInstrumentation().uiAutomation
        if (Build.VERSION.SDK_INT >= 34) {
            ui.clearCache()
        } else {
            @Suppress("DEPRECATION")
            ui.setServiceInfo(ui.serviceInfo)
        }
    }

    private fun findFresh(device: UiDevice, by: BySelector): UiObject2? {
        clearAccessibilityCache()
        return device.findObject(by)
    }

    private fun hasFresh(device: UiDevice, by: BySelector): Boolean {
        clearAccessibilityCache()
        return device.hasObject(by)
    }

    private fun waitFor(device: UiDevice, by: BySelector, timeoutMs: Long, what: String): UiObject2 {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            findFresh(device, by)?.let { return it }
            Thread.sleep(150)
        }
        throw AssertionError("Timed out waiting for $what ($by)")
    }

    /**
     * Satellites enter the tree as soon as they start springing out from the orb; wait until
     * their arc animation has settled (so they are enabled and at their final bounds) before
     * tapping the node's center.
     */
    private fun tapSatellite(device: UiDevice, by: BySelector, what: String) {
        waitFor(device, by, 5_000, what)
        Thread.sleep(800)
        waitFor(device, by, 5_000, what).click()
    }

    /** Returns the milliseconds until the node disappeared, or -1 if it is still present. */
    private fun waitGone(device: UiDevice, by: BySelector, timeoutMs: Long): Long {
        val start = SystemClock.uptimeMillis()
        val deadline = start + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            if (!hasFresh(device, by)) return SystemClock.uptimeMillis() - start
            Thread.sleep(150)
        }
        return -1L
    }

    /**
     * Captures the live IME window hierarchy (to logcat in chunks) and a screenshot (to app
     * internal storage) before the host activity is closed, so failure artifacts show the
     * actual keyboard state instead of the launcher after teardown.
     */
    private fun dumpFailureState(device: UiDevice) {
        try {
            clearAccessibilityCache()
            val out = ByteArrayOutputStream()
            device.dumpWindowHierarchy(out)
            val xml = out.toString("UTF-8")
            Log.i(tag, "UIDUMP on failure: ${xml.length} chars")
            val dumpFile = File(
                InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
                "fail-dump.xml",
            )
            dumpFile.writeText(xml)
            Log.i(tag, "UIDUMP saved: ${dumpFile.absolutePath} bytes=${dumpFile.length()}")
        } catch (t: Throwable) {
            Log.e(tag, "UIDUMP failed", t)
        }
        try {
            val file = File(
                InstrumentationRegistry.getInstrumentation().targetContext.filesDir,
                "fail-failure.png",
            )
            val ok = device.takeScreenshot(file)
            Log.i(tag, "screenshot saved=$ok path=${file.absolutePath} bytes=${file.length()}")
        } catch (t: Throwable) {
            Log.e(tag, "screenshot failed", t)
        }
    }

    @Test
    fun keyboardRendersFanSwitchesLanguageAndDictates() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        val pkg = context.packageName
        val imeId = "$pkg/io.github.codingparsa.orb.ime.OrbImeService"
        val pageSize = Os.sysconf(OsConstants._SC_PAGESIZE)
        Log.i(
            tag,
            "pkg=$pkg sdk=${Build.VERSION.SDK_INT} pageSize=$pageSize is64Bit=${android.os.Process.is64Bit()} " +
                "nativeLibraryDir=${context.applicationInfo.nativeLibraryDir}",
        )
        require(Build.VERSION.SDK_INT >= 26)

        shell(device, "pm grant $pkg ${Manifest.permission.RECORD_AUDIO}")
        shell(device, "ime enable $imeId")
        shell(device, "ime set $imeId")
        val defaultIme = shell(device, "settings get secure default_input_method").trim()
        assertTrue("Orb IME was not selected, default is $defaultIme", defaultIme == imeId)

        device.wakeUp()
        val intent = Intent(context, HostInputActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val host = instrumentation.startActivitySync(intent)
        try {
            val field = waitFor(device, By.clazz("android.widget.EditText"), 10_000, "host EditText")
            field.click()
            device.waitForIdle()

            if (findFresh(device, By.desc("Start dictation")) == null) {
                // Focus can land before the IME service is bound; tap the field again.
                field.click()
                device.waitForIdle()
            }
            try {
                waitFor(device, By.desc("Start dictation"), 25_000, "Orb start button")
            } catch (t: AssertionError) {
                throw AssertionError(
                    "${t.message}; defaultIme=${shell(device, "settings get secure default_input_method")} " +
                        "logcat=${shell(device, "logcat -d -t 300 | grep -E 'Orb|orb|FATAL EXCEPTION|AndroidRuntime' | tail -30")}",
                    t,
                )
            }
            // Current Orb UI: the globe key opens the language fan on long press and the
            // spacebar carries the active keyboard-language label (no language chip since v0.3.0).
            fun longPressGlobe() {
                val globe = waitFor(device, By.desc("Switch language"), 5_000, "switch-language key")
                val b = globe.visibleBounds
                shell(device, "input swipe ${b.centerX()} ${b.centerY()} ${b.centerX()} ${b.centerY()} 1000")
                device.waitForIdle()
            }
            fun letterKey(letter: String): BySelector = By.text(Pattern.compile("(?i)^$letter$"))

            waitFor(device, By.text("English"), 5_000, "English spacebar label")
            assertFalse("language fan should start collapsed", hasFresh(device, By.desc("Orb settings")))

            // Open the fan with a long press on the globe, verify pinned languages + settings,
            // then collapse by tapping the voice bar.
            longPressGlobe()
            val enSat = waitFor(device, By.desc("English language, selected"), 5_000, "English satellite")
            val ruSat = waitFor(device, By.desc("Russian language"), 5_000, "Russian satellite")
            val settingsSat = waitFor(device, By.desc("Orb settings"), 5_000, "settings satellite")
            Thread.sleep(1_000)
            val orbDuringFan = waitFor(device, By.desc("Start dictation"), 5_000, "orb during fan")
            Log.i(
                tag,
                "fan layout: en=${enSat.visibleBounds} ru=${ruSat.visibleBounds} " +
                    "settings=${settingsSat.visibleBounds} orb=${orbDuringFan.visibleBounds}",
            )
            orbDuringFan.click()
            val goneAfterMs = waitGone(device, By.desc("Orb settings"), 5_000)
            Log.i(tag, "settings satellite gone=${goneAfterMs >= 0} ms=$goneAfterMs")
            assertTrue("tapping the orb while the fan is open must only collapse the fan", goneAfterMs >= 0)
            waitFor(device, By.text("English"), 5_000, "English spacebar label after collapsing fan")
            assertFalse("fan collapse must not start recording", hasFresh(device, By.text("Listening…")))

            // Switch language via the fan and back.
            longPressGlobe()
            tapSatellite(device, By.desc("Russian language"), "Russian satellite again")
            waitFor(device, By.text("Русский"), 5_000, "Russian spacebar label")
            waitFor(device, By.desc("Switch language"), 5_000, "globe key in Russian layout")
            longPressGlobe()
            waitFor(device, By.desc("Russian language, selected"), 5_000, "Russian satellite selected")
            tapSatellite(device, By.desc("English language"), "English satellite after switch")
            waitFor(device, By.text("English"), 5_000, "English spacebar label restored")

            // Touch typing, emoji and symbols leave the host EditText usable even without a recording.
            waitFor(device, By.clazz("android.widget.EditText"), 5_000, "host EditText")
            waitFor(device, letterKey("h"), 5_000, "h key").click()
            waitFor(device, letterKey("i"), 5_000, "i key").click()
            waitFor(device, By.desc("Space"), 5_000, "space key").click()
            waitFor(device, By.desc("Numbers and symbols"), 5_000, "symbols key").click()
            waitFor(device, By.text("1"), 5_000, "digit 1 key").click()
            waitFor(device, By.desc("Letters"), 5_000, "ABC key").click()
            waitFor(device, By.desc("Emoji"), 5_000, "emoji key").click()
            waitFor(device, By.desc("grinning face"), 5_000, "emoji 😀").click()
            waitFor(device, By.desc("Letters"), 5_000, "ABC key from emoji").click()
            waitFor(device, By.desc("Backspace"), 5_000, "backspace key").click()
            val typed = waitFor(device, By.clazz("android.widget.EditText"), 5_000, "host EditText after typing").text.orEmpty()
            assertTrue("expected typed text to reach the host field, got '$typed'", typed.lowercase().contains("hi 1"))
            assertTrue("expected emoji to be deleted by backspace, got '$typed'", !typed.contains("😀"))
            shell(device, "input keyevent KEYCODE_MOVE_END")

            // Start a real dictation: loads the packaged native engine + model and captures audio.
            waitFor(device, By.desc("Start dictation"), 5_000, "orb before recording").click()
            try {
                waitFor(device, By.desc("Stop dictation"), 30_000, "recording stop button")
            } catch (t: AssertionError) {
                val recordingLog = shell(
                    device,
                    "logcat -d -t 600 | grep -E 'Orb|orb|FATAL EXCEPTION|AndroidRuntime|UnsatisfiedLinkError' | tail -60",
                )
                throw AssertionError("Dictation did not start; logcat=\n$recordingLog", t)
            }
            waitFor(device, By.text("Listening…"), 5_000, "recording hint")
            Thread.sleep(1_500)

            waitFor(device, By.desc("Stop dictation"), 5_000, "stop button").click()
            waitFor(device, By.desc("Start dictation"), 30_000, "orb after stopping")

            assertFalse("unexpected error card after dictation", hasFresh(device, By.text("Dictation problem")))
            assertFalse("unexpected model card after dictation", hasFresh(device, By.text("Voice model unavailable")))
            assertFalse("unexpected mic card after dictation", hasFresh(device, By.text("Microphone permission needed")))
            Log.i(tag, "IME flow completed on ${Build.SUPPORTED_ABIS.joinToString()} pageSize=$pageSize")
        } catch (t: Throwable) {
            dumpFailureState(device)
            throw t
        } finally {
            instrumentation.runOnMainSync { host.finish() }
        }
    }
}
