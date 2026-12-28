package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class DeviceAuthCapability(val label: String) {
    AVAILABLE("Biometric & Device Lock Ready"),
    DEVICE_CREDENTIAL_ONLY("Device PIN / Pattern / Password Ready"),
    NOT_ENROLLED("No Device Screen Lock Configured"),
    UNAVAILABLE("Biometric Hardware Unavailable")
}

object AppLockManager {

    private const val LEGACY_SALT = "nova_browser_lock_v1_"
    private const val PBKDF2_PREFIX = "pbkdf2_sha256"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val PBKDF2_KEY_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()
    val pinAttemptLimiter = PinAttemptLimiter()

    /**
     * Thread-safe exponential backoff limiter for PIN verification attempts.
     */
    class PinAttemptLimiter(
        private val maxFreeAttempts: Int = 5,
        private val baseLockoutMs: Long = 30_000L,
        private val maxLockoutMs: Long = 300_000L,
        private val clockMs: () -> Long = System::currentTimeMillis
    ) {
        private var failedAttempts = 0
        private var lockedUntilMs = 0L

        @Synchronized
        fun remainingLockoutMs(): Long {
            val remaining = lockedUntilMs - clockMs()
            return if (remaining > 0L) remaining else 0L
        }

        @Synchronized
        fun isLockedOut(): Boolean = remainingLockoutMs() > 0L

        @Synchronized
        fun recordFailure(): Long {
            failedAttempts += 1
            if (failedAttempts >= maxFreeAttempts) {
                val exponent = (failedAttempts - maxFreeAttempts).coerceAtMost(10)
                val duration = (baseLockoutMs * (1L shl exponent)).coerceAtMost(maxLockoutMs)
                lockedUntilMs = clockMs() + duration
                return duration
            }
            return 0L
        }

        @Synchronized
        fun recordSuccess() {
            failedAttempts = 0
            lockedUntilMs = 0L
        }

        @Synchronized
        fun currentFailedAttempts(): Int = failedAttempts
    }

    fun needsRehash(storedHash: String): Boolean =
        storedHash.isNotBlank() && !storedHash.startsWith("$PBKDF2_PREFIX\$")

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val derived = derivePbkdf2(pin, salt, PBKDF2_ITERATIONS)
        return "$PBKDF2_PREFIX\$$PBKDF2_ITERATIONS\$${salt.toHex()}\$${derived.toHex()}"
    }

    suspend fun verifyPinAsync(pin: String, storedHash: String): Boolean =
        withContext(Dispatchers.Default) { verifyPin(pin, storedHash) }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        if (storedHash.startsWith("$PBKDF2_PREFIX\$")) {
            val parts = storedHash.split('$')
            if (parts.size != 4) return false
            val iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
            val salt = parts[2].hexToBytes() ?: return false
            val expected = parts[3].hexToBytes() ?: return false
            val actual = derivePbkdf2(pin, salt, iterations)
            return MessageDigest.isEqual(actual, expected)
        }
        // Backward-compatible constant-time verification for legacy static-salt SHA-256 PIN hashes
        val expectedLegacy = storedHash.hexToBytes() ?: return false
        val actualLegacy = MessageDigest.getInstance("SHA-256")
            .digest((LEGACY_SALT + pin).toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(actualLegacy, expectedLegacy)
    }

    private fun derivePbkdf2(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, PBKDF2_KEY_BITS)
        return try {
            SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray? {
        if (length % 2 != 0 || isEmpty()) return null
        val out = ByteArray(length / 2)
        for (i in out.indices) {
            val hi = Character.digit(this[i * 2], 16)
            val lo = Character.digit(this[i * 2 + 1], 16)
            if (hi == -1 || lo == -1) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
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
