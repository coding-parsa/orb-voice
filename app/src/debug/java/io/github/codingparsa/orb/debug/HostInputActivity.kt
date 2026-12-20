package io.github.codingparsa.orb.debug

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout

/**
 * Debug-only plain edit field used by instrumentation tests as a real IME host.
 * Not included in release builds.
 */
class HostInputActivity : Activity() {
    lateinit var editText: EditText
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        val pad = (16 * resources.displayMetrics.density).toInt()
        editText = EditText(this).apply {
            id = android.R.id.edit
            hint = "Orb test field"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            imeOptions = EditorInfo.IME_FLAG_NO_ENTER_ACTION
            gravity = Gravity.TOP or Gravity.START
            setPadding(pad, pad, pad, pad)
            setSingleLine(false)
            setOnFocusChangeListener { view, hasFocus ->
                if (hasFocus) {
                    // Let the window finish becoming the IME target before requesting the
                    // keyboard, matching what happens after a normal user tap in an app.
                    view.postDelayed({
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
                    }, 100)
                }
            }
        }
        val root = FrameLayout(this).apply {
            setPadding(pad, pad, pad, pad)
            addView(
                editText,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT,
                ),
            )
        }
        setContentView(root)
    }
}
