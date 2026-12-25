package com.example.security

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat

object BiometricHelper {
    fun isBiometricAvailable(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val manager = context.getSystemService(BiometricManager::class.java) ?: return false
            manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            false
        }
    }

    fun authenticate(
        activity: Activity,
        title: String = "Unlock File Vault",
        subtitle: String = "Verify your identity to access encrypted files",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Biometric unlock requires Android 9 or newer")
            return
        }
        val cancellation = CancellationSignal()
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButton("Use Password", executor) { _, _ ->
                onError("Canceled")
            }
            .build()
        prompt.authenticate(
            cancellation,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    onError(errString?.toString() ?: "Biometric authentication failed")
                }

                override fun onAuthenticationFailed() {
                    onError("Not recognized. Try again.")
                }
            }
        )
    }
}
