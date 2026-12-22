package com.touchlock.demo

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

class MainActivity : FragmentActivity() {

    private lateinit var overlay: FrameLayout
    private lateinit var statusText: TextView
    private lateinit var infoText: TextView
    private var promptShowing = false

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)

        // ---- Normal screen ----
        val main = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }
        val title = TextView(this).apply {
            text = "Touch Lock"
            textSize = 30f
            gravity = Gravity.CENTER
        }
        infoText = TextView(this).apply {
            text = "Tap Lock. Then only the owner's fingerprint can unlock the screen."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(24))
        }
        val lockButton = Button(this).apply {
            text = "Lock"
            setOnClickListener { lockNow() }
        }
        main.addView(title)
        main.addView(infoText)
        main.addView(lockButton)

        // ---- Lock overlay: covers everything, swallows every touch ----
        overlay = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#F2000000"))
            isClickable = true
            isFocusable = true
            visibility = View.GONE
            setOnClickListener { showFingerprintPrompt() }
        }
        statusText = TextView(this).apply {
            textSize = 24f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }
        overlay.addView(
            statusText,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        root.addView(main, FrameLayout.LayoutParams(-1, -1))
        root.addView(overlay, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)

        // Back button does nothing while locked
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (overlay.visibility != View.VISIBLE) {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
    }

    private fun lockNow() {
        val can = BiometricManager.from(this)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        if (can != BiometricManager.BIOMETRIC_SUCCESS) {
            infoText.text = "Please set up a fingerprint in phone Settings first."
            return
        }
        statusText.text = "\uD83D\uDD12 Touch Lock ON\n\nTouch the screen to verify"
        overlay.visibility = View.VISIBLE
    }

    private fun showFingerprintPrompt() {
        if (promptShowing) return
        promptShowing = true

        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    promptShowing = false
                    overlay.visibility = View.GONE
                    infoText.text = "\u2705 Unlocked. Owner verified."
                }

                override fun onAuthenticationFailed() {
                    statusText.text = "\u274C Finger not match"
                }

                override fun onAuthenticationError(code: Int, msg: CharSequence) {
                    promptShowing = false
                    statusText.text = "\uD83D\uDD12 Still locked\n\n$msg\n\nTouch to try again"
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Touch Lock")
            .setSubtitle("Verify your fingerprint to unlock")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .setNegativeButtonText("Cancel")
            .build()

        prompt.authenticate(info)
    }
}
