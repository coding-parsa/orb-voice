package io.github.codingparsa.orb.ime

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import io.github.codingparsa.orb.debug.HostInputActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real-device regression test for overlapping two-thumb typing: both keys must register even
 * when the second finger lands before the first lifts.
 */
@RunWith(AndroidJUnit4::class)
class TouchRolloverDeviceTest {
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

    private fun findKey(device: UiDevice, lower: String, upper: String): UiObject2? =
        findFresh(device, By.text(lower)) ?: findFresh(device, By.text(upper))

    private fun waitForKey(device: UiDevice, lower: String, upper: String, timeoutMs: Long): UiObject2 {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            findKey(device, lower, upper)?.let { return it }
            Thread.sleep(150)
        }
        throw AssertionError("Timed out waiting for key '$lower'/'$upper'")
    }

    private fun waitFor(device: UiDevice, by: BySelector, timeoutMs: Long, what: String): UiObject2 {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            findFresh(device, by)?.let { return it }
            Thread.sleep(150)
        }
        throw AssertionError("Timed out waiting for $what ($by)")
    }

    @Test
    fun overlappingTwoFingerTapsRegisterBothKeys() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val context = instrumentation.targetContext
        val pkg = context.packageName
        val imeId = "$pkg/io.github.codingparsa.orb.ime.OrbImeService"
        require(Build.VERSION.SDK_INT >= 26)

        device.executeShellCommand("pm grant $pkg ${Manifest.permission.RECORD_AUDIO}")
        device.executeShellCommand("ime enable $imeId")
        device.executeShellCommand("ime set $imeId")
        device.wakeUp()

        val intent = Intent(context, HostInputActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val host = instrumentation.startActivitySync(intent)
        try {
            val field = waitFor(device, By.clazz("android.widget.EditText"), 10_000, "host EditText")
            field.click()
            device.waitForIdle()
            if (findKey(device, "a", "A") == null) {
                field.click()
                device.waitForIdle()
            }
            val a = waitForKey(device, "a", "A", 25_000)
            val s = waitForKey(device, "s", "S", 5_000)
            val aCenter = a.visibleBounds
            val sCenter = s.visibleBounds
            val ax = aCenter.exactCenterX()
            val ay = aCenter.exactCenterY()
            val sx = sCenter.exactCenterX()
            val sy = sCenter.exactCenterY()

            val downTime = SystemClock.uptimeMillis()
            fun inject(action: Int, ids: IntArray, xs: FloatArray, ys: FloatArray) {
                val props = Array(ids.size) {
                    MotionEvent.PointerProperties().apply {
                        id = ids[it]
                        toolType = MotionEvent.TOOL_TYPE_FINGER
                    }
                }
                val coords = Array(ids.size) {
                    MotionEvent.PointerCoords().apply {
                        x = xs[it]
                        y = ys[it]
                        pressure = 1f
                        size = 1f
                    }
                }
                val ev = MotionEvent.obtain(
                    downTime,
                    SystemClock.uptimeMillis(),
                    action,
                    ids.size,
                    props,
                    coords,
                    0,
                    0,
                    1f,
                    1f,
                    0,
                    0,
                    InputDevice.SOURCE_TOUCHSCREEN,
                    0,
                )
                try {
                    instrumentation.uiAutomation.injectInputEvent(ev, true)
                } finally {
                    ev.recycle()
                }
            }

            // Finger 1 lands on "a", finger 2 lands on "s" before finger 1 lifts, then release in order.
            inject(MotionEvent.ACTION_DOWN, intArrayOf(0), floatArrayOf(ax), floatArrayOf(ay))
            Thread.sleep(45)
            inject(
                MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                intArrayOf(0, 1),
                floatArrayOf(ax, sx),
                floatArrayOf(ay, sy),
            )
            Thread.sleep(45)
            inject(
                MotionEvent.ACTION_POINTER_UP or (0 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT),
                intArrayOf(0, 1),
                floatArrayOf(ax, sx),
                floatArrayOf(ay, sy),
            )
            Thread.sleep(45)
            inject(MotionEvent.ACTION_UP, intArrayOf(1), floatArrayOf(sx), floatArrayOf(sy))
            Thread.sleep(500)

            val typed = field.text.orEmpty()
            assertTrue(
                "expected both overlapping taps to register as 'as' (any case), got '$typed'",
                typed.length == 2 && typed.equals("as", ignoreCase = true),
            )
        } finally {
            instrumentation.runOnMainSync { host.finish() }
        }
    }
}
