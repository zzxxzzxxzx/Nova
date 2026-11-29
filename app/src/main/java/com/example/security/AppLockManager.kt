package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.MessageDigest

enum class DeviceAuthCapability(val label: String) {
    AVAILABLE("Biometric & Device Lock Ready"),
    DEVICE_CREDENTIAL_ONLY("Device PIN / Pattern / Password Ready"),
    NOT_ENROLLED("No Device Screen Lock Configured"),
    UNAVAILABLE("Biometric Hardware Unavailable")
}

object AppLockManager {

    private const val SALT = "nova_browser_lock_v1_"

    fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest((SALT + pin).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return hashPin(pin) == storedHash
    }

    fun canUseBiometrics(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun checkDeviceAuthCapability(context: Context): DeviceAuthCapability {
        val manager = BiometricManager.from(context)
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = runCatching { km?.isDeviceSecure ?: false }.getOrDefault(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val combined = manager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            return when (combined) {
                BiometricManager.BIOMETRIC_SUCCESS -> {
                    if (canUseBiometrics(context)) DeviceAuthCapability.AVAILABLE
                    else DeviceAuthCapability.DEVICE_CREDENTIAL_ONLY
                }
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                    if (isDeviceSecure) DeviceAuthCapability.DEVICE_CREDENTIAL_ONLY
                    else DeviceAuthCapability.NOT_ENROLLED
                }
                else -> if (isDeviceSecure) DeviceAuthCapability.DEVICE_CREDENTIAL_ONLY else DeviceAuthCapability.UNAVAILABLE
            }
        } else {
            if (canUseBiometrics(context)) return DeviceAuthCapability.AVAILABLE
            return if (isDeviceSecure) DeviceAuthCapability.DEVICE_CREDENTIAL_ONLY else DeviceAuthCapability.NOT_ENROLLED
        }
    }

    fun canAuthenticatePrivateTabs(context: Context, hasConfiguredPin: Boolean = false): Boolean {
        if (hasConfiguredPin) return true
        val cap = checkDeviceAuthCapability(context)
        return cap == DeviceAuthCapability.AVAILABLE || cap == DeviceAuthCapability.DEVICE_CREDENTIAL_ONLY
    }

    fun authenticateBiometric(
        activity: FragmentActivity,
        title: String = "Unlock NOVA Browser",
        subtitle: String = "Confirm your identity to continue",
        negativeText: String = "Use PIN",
        onSuccess: () -> Unit,
        onFallbackToPin: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onFallbackToPin()
                    } else {
                        onError(errString.toString())
                    }
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        prompt.authenticate(promptInfo)
    }

    fun authenticatePrivateTabs(
        activity: FragmentActivity,
        title: String = "Private Tabs Locked",
        subtitle: String = "Authenticate with biometrics or your device screen lock",
        onAuthStarted: () -> Unit = {},
        onSuccess: () -> Unit,
        onCancelled: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!canAuthenticatePrivateTabs(activity)) {
            onError("Set a device screen lock or configure a NOVA PIN first.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    ) {
                        onCancelled()
                    } else {
                        onError(errString.toString())
                    }
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        onAuthStarted()
        runCatching {
            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onError(err.localizedMessage ?: "Authentication unavailable on this device.")
        }
    }
}
