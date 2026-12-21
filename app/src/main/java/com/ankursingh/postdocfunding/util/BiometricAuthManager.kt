package com.ankursingh.postdocfunding.util

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import com.ankursingh.postdocfunding.data.BiometricCapability
import com.ankursingh.postdocfunding.data.BiometricStatus
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Hardware-backed Android Biometric & Cryptographic Security Engine (zero external deps!):
 * - Uses native `android.hardware.biometrics.BiometricPrompt` + `BiometricManager` (API 28+/29+).
 * - Binds a per-user AES-256-GCM key in `AndroidKeyStore` with `setUserAuthenticationRequired(true)`
 *   and `setInvalidatedByBiometricEnrollment(true)` so enrolling a rogue finger invalidates the key.
 * - Executes a real `Cipher.doFinal(...)` challenge proof inside `onAuthenticationSucceeded`.
 * - Implements salted PBKDF2WithHmacSHA256 (120,000 iterations) PIN hashing with constant-time compare
 *   and exponential lockout timing helper.
 */
object BiometricAuthManager {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val PBKDF2_ITERATIONS = 120_000
    private const val KEY_BIT_LENGTH = 256
    private const val SALT_BYTES = 16

    fun keyAliasFor(profileId: String): String =
        "fundiq_user_key_${profileId.replace(Regex("[^A-Za-z0-9_]"), "_").take(36)}"

    fun checkCapability(context: Context): BiometricStatus {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val deviceSecure = km?.isDeviceSecure == true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bm = context.getSystemService(BiometricManager::class.java)
            val strong = bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                ?: BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE
            return when (strong) {
                BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus(
                    BiometricCapability.READY_STRONG,
                    "Strong Biometric Ready",
                    "Class 3 hardware-backed fingerprint/face auth available.",
                )
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                    if (deviceSecure) {
                        BiometricStatus(
                            BiometricCapability.READY_DEVICE_CREDENTIAL,
                            "Device Credential Ready",
                            "No biometric enrolled yet — device PIN/pattern/password or app PIN can unlock.",
                        )
                    } else {
                        BiometricStatus(
                            BiometricCapability.NOT_ENROLLED,
                            "No Biometric Enrolled",
                            "Enroll fingerprint/face in Android Security Settings, or protect users with an app PIN.",
                        )
                    }
                }
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                    if (deviceSecure) {
                        BiometricStatus(
                            BiometricCapability.READY_DEVICE_CREDENTIAL,
                            "Device Lock Ready",
                            "No biometric sensor detected — device PIN/pattern or per-user app PIN supported.",
                        )
                    } else {
                        BiometricStatus(
                            BiometricCapability.NO_HARDWARE,
                            "No Biometric Hardware",
                            "Use per-user PBKDF2-protected app PINs on this device.",
                        )
                    }
                }
                else -> BiometricStatus(
                    BiometricCapability.UNAVAILABLE,
                    "Biometric Unavailable",
                    "Sensor temporarily unavailable (status $strong). Use PIN fallback.",
                )
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return if (deviceSecure) {
                BiometricStatus(
                    BiometricCapability.READY_STRONG,
                    "BiometricPrompt Available",
                    "Native Android BiometricPrompt available (API ${Build.VERSION.SDK_INT}).",
                )
            } else {
                BiometricStatus(
                    BiometricCapability.NOT_ENROLLED,
                    "No Screen Lock Set",
                    "Enable a screen lock & biometric in Android Settings, or use per-user app PIN.",
                )
            }
        }
        return BiometricStatus(
            BiometricCapability.NO_HARDWARE,
            "Legacy API ${Build.VERSION.SDK_INT}",
            "Native BiometricPrompt requires Android 9+ (API 28). Per-user PBKDF2 PIN is active.",
        )
    }

    /** Creates or replaces a hardware-backed AES-256-GCM key bound to biometric authentication. */
    fun createOrResetUserKey(profileId: String): Boolean = runCatching {
        val alias = keyAliasFor(profileId)
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (ks.containsAlias(alias)) ks.deleteEntry(alias)

        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        }

        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        kg.init(builder.build())
        kg.generateKey()
        true
    }.getOrDefault(false)

    fun deleteUserKey(profileId: String) {
        runCatching {
            val alias = keyAliasFor(profileId)
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(alias)) ks.deleteEntry(alias)
        }
    }

    private fun prepareEncryptCipher(profileId: String): Pair<Cipher?, Boolean> {
        return try {
            val alias = keyAliasFor(profileId)
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val key = ks.getKey(alias, null) as? SecretKey ?: return null to false
            val cipher = Cipher.getInstance("${KeyProperties.KEY_ALGORITHM_AES}/${KeyProperties.BLOCK_MODE_GCM}/${KeyProperties.ENCRYPTION_PADDING_NONE}")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher to false
        } catch (_: KeyPermanentlyInvalidatedException) {
            null to true
        } catch (_: Exception) {
            null to false
        }
    }

    /**
     * Launches native Android BiometricPrompt with optional CryptoObject challenge proof.
     * Callbacks always run on the main executor.
     */
    fun promptBiometric(
        context: Context,
        profileId: String,
        title: String,
        subtitle: String,
        allowDeviceCredentialFallback: Boolean,
        biometricBound: Boolean,
        onSuccess: (method: String) -> Unit,
        onKeyInvalidated: () -> Unit,
        onFallbackToPin: () -> Unit,
        onError: (String) -> Unit,
    ): CancellationSignal? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onFallbackToPin()
            return null
        }

        val status = checkCapability(context)
        val useCrypto = biometricBound && status.capability == BiometricCapability.READY_STRONG
        val (cipher, invalidated) = if (useCrypto) prepareEncryptCipher(profileId) else (null to false)
        if (invalidated) {
            deleteUserKey(profileId)
            onKeyInvalidated()
            return null
        }

        val builder = BiometricPrompt.Builder(context)
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (cipher == null && allowDeviceCredentialFallback) {
                builder.setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                )
            } else {
                builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
                builder.setNegativeButton("Use App PIN", context.mainExecutor) { _, _ -> onFallbackToPin() }
            }
        } else {
            builder.setNegativeButton("Use App PIN", context.mainExecutor) { _, _ -> onFallbackToPin() }
        }

        val cancelSignal = CancellationSignal()
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                if (cipher != null) {
                    val proven = runCatching {
                        val c = result?.cryptoObject?.cipher ?: cipher
                        c.doFinal("fundiq-auth-challenge:$profileId".toByteArray(Charsets.UTF_8))
                    }.isSuccess
                    if (proven) {
                        onSuccess("Biometric (KeyStore AES-GCM)")
                    } else {
                        onError("Cryptographic biometric proof failed — please use PIN.")
                    }
                } else {
                    val method = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        result?.authenticationType == BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL
                    ) {
                        "Device Credential"
                    } else {
                        "Biometric Prompt"
                    }
                    onSuccess(method)
                }
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED ||
                    errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                ) {
                    onFallbackToPin()
                } else {
                    onError(errString?.toString() ?: "Biometric auth failed (code $errorCode)")
                }
            }

            override fun onAuthenticationFailed() {
                // System prompt keeps listening and shows retry feedback.
            }
        }

        return runCatching {
            val prompt = builder.build()
            if (cipher != null) {
                prompt.authenticate(BiometricPrompt.CryptoObject(cipher), cancelSignal, context.mainExecutor, callback)
            } else {
                prompt.authenticate(cancelSignal, context.mainExecutor, callback)
            }
            cancelSignal
        }.getOrElse { e ->
            onError(e.message ?: "Unable to launch biometric prompt")
            null
        }
    }

    // ---------- Salted PBKDF2-HMAC-SHA256 PIN Hashing ----------

    fun generateSaltAndHash(pin: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(pin, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to
            Base64.encodeToString(hash, Base64.NO_WRAP)
    }

    fun verifyPin(pin: String, saltB64: String, expectedHashB64: String): Boolean = runCatching {
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expected = Base64.decode(expectedHashB64, Base64.NO_WRAP)
        val actual = pbkdf2(pin, salt)
        MessageDigest.isEqual(actual, expected) // constant-time comparison!
    }.getOrDefault(false)

    private fun pbkdf2(pin: String, salt: ByteArray): ByteArray {
        val chars = pin.toCharArray()
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, KEY_BIT_LENGTH)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    /** Exponential backoff after 5 consecutive failed PIN attempts. */
    fun computeLockoutMs(failedAttempts: Int): Long = when {
        failedAttempts < 5 -> 0L
        failedAttempts == 5 -> 30_000L
        failedAttempts == 6 -> 60_000L
        failedAttempts == 7 -> 120_000L
        else -> 300_000L
    }
}
