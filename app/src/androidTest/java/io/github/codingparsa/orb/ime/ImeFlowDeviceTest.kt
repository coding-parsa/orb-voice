package io.github.codingparsa.orb.ime

import android.Manifest
import android.content.Intent
import android.os.Build
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import io.github.codingparsa.orb.debug.HostInputActivity
import java.io.ByteArrayOutputStream
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

    private fun waitFor(device: UiDevice, by: BySelector, timeoutMs: Long, what: String) =
        device.wait(Until.findObject(by), timeoutMs)
            ?: throw AssertionError("Timed out waiting for $what ($by)")

    /**
     * Captures the live IME window hierarchy (to logcat in chunks) and a screenshot (to app
     * internal storage) before the host activity is closed, so failure artifacts show the
     * actual keyboard state instead of the launcher after teardown.
     */
    private fun dumpFailureState(device: UiDevice) {
        try {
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

            if (!device.wait(Until.hasObject(By.desc("Start dictation")), 8_000)) {
                // Focus can land before the IME service is bound; tap the field again.
                field.click()
                device.waitForIdle()
            }
            assertNotNull(
                "Orb keyboard did not appear; defaultIme=${shell(device, "settings get secure default_input_method")} " +
                    "logcat=${shell(device, "logcat -d -t 300 | grep -E 'Orb|orb|FATAL EXCEPTION|AndroidRuntime' | tail -30")}",
                waitFor(device, By.desc("Start dictation"), 25_000, "Orb start button"),
            )
            waitFor(device, By.desc("Language: English"), 5_000, "English language chip")
            waitFor(device, By.text("Tap to speak · English"), 5_000, "idle English hint")
            assertFalse("language fan should start collapsed", device.hasObject(By.desc("Orb settings")))

            // Open the fan, verify pinned languages + settings circle, then collapse by tapping the orb.
            waitFor(device, By.desc("Language: English"), 5_000, "language chip").click()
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
            Thread.sleep(1_000)
            Log.i(tag, "after orb click: settingsPresent=${device.hasObject(By.desc("Orb settings"))}")
            val goneStart = android.os.SystemClock.uptimeMillis()
            var goneSeenAt = -1L
            while (android.os.SystemClock.uptimeMillis() - goneStart < 12_000) {
                if (!device.hasObject(By.desc("Orb settings"))) {
                    goneSeenAt = android.os.SystemClock.uptimeMillis() - goneStart
                    break
                }
                Thread.sleep(250)
            }
            Log.i(
                tag,
                "settings node gone=$goneSeenAt ms after wait start " +
                    "(total since orb click ${android.os.SystemClock.uptimeMillis() - goneStart + 1_000} ms)",
            )
            assertTrue(
                "tapping the orb while the fan is open must only collapse the fan",
                goneSeenAt >= 0 || device.wait(Until.gone(By.desc("Orb settings")), 2_000),
            )
            waitFor(device, By.text("Tap to speak · English"), 5_000, "idle hint after collapsing fan")
            assertFalse("fan collapse must not start recording", device.hasObject(By.text("Listening… Tap to finish")))

            // Switch language via the fan and back.
            waitFor(device, By.desc("Language: English"), 5_000, "chip again").click()
            waitFor(device, By.desc("Russian language"), 5_000, "Russian satellite again").click()
            waitFor(device, By.desc("Language: Russian"), 5_000, "Russian chip")
            waitFor(device, By.text("Tap to speak · Russian"), 5_000, "idle Russian hint")

            waitFor(device, By.desc("Language: Russian"), 5_000, "Russian chip").click()
            waitFor(device, By.desc("English language, selected"), 5_000, "English satellite after switch").click()
            waitFor(device, By.desc("Language: English"), 5_000, "English chip restored")
            waitFor(device, By.text("Tap to speak · English"), 5_000, "idle English hint restored")

            // Start a real dictation: loads the packaged native engine + model and captures audio.
            waitFor(device, By.desc("Start dictation"), 5_000, "orb before recording").click()
            val recordingLog = shell(
                device,
                "logcat -d -t 400 | grep -E 'Orb|orb|FATAL EXCEPTION|AndroidRuntime|UnsatisfiedLinkError' | tail -40",
            )
            assertNotNull(
                "Dictation did not start; logcat=\n$recordingLog",
                waitFor(device, By.desc("Stop dictation"), 30_000, "recording stop button"),
            )
            waitFor(device, By.text("Listening… Tap to finish"), 5_000, "recording hint")
            waitFor(device, By.text("Listening…"), 5_000, "live transcript pill")
            Thread.sleep(1_500)

            waitFor(device, By.desc("Stop dictation"), 5_000, "stop button").click()
            waitFor(device, By.text("Tap to speak · English"), 30_000, "idle hint after stopping")
            waitFor(device, By.desc("Start dictation"), 5_000, "orb after stopping")

            assertFalse("unexpected error card after dictation", device.hasObject(By.text("Dictation problem")))
            assertFalse("unexpected model card after dictation", device.hasObject(By.text("Voice model unavailable")))
            assertFalse("unexpected mic card after dictation", device.hasObject(By.text("Microphone permission needed")))
            Log.i(tag, "IME flow completed on ${Build.SUPPORTED_ABIS.joinToString()} pageSize=$pageSize")
        } catch (t: Throwable) {
            dumpFailureState(device)
            throw t
        } finally {
            instrumentation.runOnMainSync { host.finish() }
        }
    }
}
