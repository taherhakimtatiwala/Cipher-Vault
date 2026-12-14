package com.example.biometric

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricStatus {
    BIOMETRIC_READY,
    DEVICE_CREDENTIAL_READY,
    NONE_ENROLLED,
    UNAVAILABLE
}

object BiometricHelper {

    private const val BIOMETRIC_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun getBiometricStatus(context: Context): BiometricStatus {
        return try {
            val biometricManager = BiometricManager.from(context)
            val bioResult = biometricManager.canAuthenticate(BIOMETRIC_AUTHENTICATORS)
            if (bioResult == BiometricManager.BIOMETRIC_SUCCESS) {
                return BiometricStatus.BIOMETRIC_READY
            }

            // Check if device screen lock / credential is available as fallback
            val deviceCredAvailable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                biometricManager.canAuthenticate(
                    BIOMETRIC_AUTHENTICATORS or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                ) == BiometricManager.BIOMETRIC_SUCCESS
            } else {
                val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                km?.isDeviceSecure == true
            }

            if (deviceCredAvailable) {
                return BiometricStatus.DEVICE_CREDENTIAL_READY
            }

            when (bioResult) {
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
                else -> BiometricStatus.UNAVAILABLE
            }
        } catch (_: Throwable) {
            BiometricStatus.UNAVAILABLE
        }
    }

    fun isBiometricAvailable(context: Context): Boolean {
        val status = getBiometricStatus(context)
        return status == BiometricStatus.BIOMETRIC_READY ||
            status == BiometricStatus.DEVICE_CREDENTIAL_READY ||
            status == BiometricStatus.NONE_ENROLLED
    }

    fun openBiometricEnrollmentSettings(context: Context): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                    putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, BIOMETRIC_AUTHENTICATORS)
                }
            } else {
                Intent(Settings.ACTION_SECURITY_SETTINGS)
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Throwable) {
            try {
                val fallback = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    fun promptBiometric(
        activity: FragmentActivity,
        title: String = "Biometric Vault Access",
        subtitle: String = "Authenticate to unlock Default Vault directly",
        negativeButtonText: String = "Use Security Credential",
        onSuccess: () -> Unit,
        onCancel: () -> Unit = {},
        onError: (String) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onCancel()
            return
        }

        val status = getBiometricStatus(activity)
        when (status) {
            BiometricStatus.UNAVAILABLE -> {
                onError("Biometric authentication hardware is unavailable on this device.")
                return
            }
            BiometricStatus.NONE_ENROLLED -> {
                onError("No fingerprint or screen lock is set up yet. Add one in Android Settings or unlock with your vault credential.")
                return
            }
            BiometricStatus.BIOMETRIC_READY,
            BiometricStatus.DEVICE_CREDENTIAL_READY -> {
                // Proceed to prompt
            }
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                val isCancel = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                if (isCancel) {
                    onCancel()
                } else {
                    val cleanMsg = errString.toString().ifBlank { "Biometric authentication could not complete." }
                    onError(cleanMsg)
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                // Do NOT call onError here: the system dialog stays open and prompts the user to retry.
            }
        }

        executor.execute {
            if (activity.isFinishing || activity.isDestroyed) {
                onCancel()
                return@execute
            }
            try {
                val prompt = BiometricPrompt(activity, executor, callback)
                val builder = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setConfirmationRequired(false)

                if (status == BiometricStatus.BIOMETRIC_READY) {
                    builder
                        .setAllowedAuthenticators(BIOMETRIC_AUTHENTICATORS)
                        .setNegativeButtonText(negativeButtonText)
                } else {
                    // DEVICE_CREDENTIAL_READY: do not setNegativeButtonText when DEVICE_CREDENTIAL is allowed
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        builder.setAllowedAuthenticators(
                            BIOMETRIC_AUTHENTICATORS or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        builder.setDeviceCredentialAllowed(true)
                    }
                }

                prompt.authenticate(builder.build())
            } catch (e: Throwable) {
                android.util.Log.e("BiometricHelper", "Biometric prompt failed: ${e.message}", e)
                onError(e.localizedMessage ?: "Biometric prompt could not be opened.")
            }
        }
    }
}
