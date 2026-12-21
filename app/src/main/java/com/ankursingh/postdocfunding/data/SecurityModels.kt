package com.ankursingh.postdocfunding.data

/**
 * Global device-level security & biometric authentication policy.
 */
data class SecuritySettings(
    val biometricLoginEnabled: Boolean = false,
    val requireAuthOnLaunch: Boolean = false,
    val requireAuthOnSwitch: Boolean = true,
    val allowQuickToggleSwitch: Boolean = true,
    val allowDeviceCredentialFallback: Boolean = true,
    val hideInRecentsFlagSecure: Boolean = false,
    val autoLockMinutes: Int = 2, // 0 = immediate on background, -1 = never
)

/**
 * Per-user protection state (stored in isolated `postdoc_fundiq_security_v1` prefs,
 * NEVER exported inside plain JSON backups!).
 */
data class ProfileAuthConfig(
    val profileId: String,
    val isProtected: Boolean = false,
    val biometricBound: Boolean = false,
    val pinSaltB64: String = "",
    val pinHashB64: String = "",
    val pinLength: Int = 0,
    val failedAttempts: Int = 0,
    val lockoutUntilEpochMs: Long = 0L,
    val lastAuthAt: String = "",
) {
    fun hasPin(): Boolean = pinSaltB64.isNotBlank() && pinHashB64.isNotBlank()
    fun isLockedOut(nowMs: Long = System.currentTimeMillis()): Boolean = lockoutUntilEpochMs > nowMs
    fun remainingLockoutSec(nowMs: Long = System.currentTimeMillis()): Long =
        ((lockoutUntilEpochMs - nowMs).coerceAtLeast(0L) + 999L) / 1000L
}

data class SecurityAuditEntry(
    val timestamp: String,
    val event: String,
    val profileName: String,
    val method: String,
)

enum class BiometricCapability {
    READY_STRONG,
    READY_DEVICE_CREDENTIAL,
    NOT_ENROLLED,
    NO_HARDWARE,
    UNAVAILABLE,
}

data class BiometricStatus(
    val capability: BiometricCapability,
    val label: String,
    val detail: String,
)
