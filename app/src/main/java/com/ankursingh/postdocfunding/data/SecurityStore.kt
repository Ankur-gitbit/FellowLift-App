package com.ankursingh.postdocfunding.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Isolated SharedPreferences store for authentication metadata, salted PBKDF2 PIN hashes,
 * lockout timers, and audit logs. Intentionally separate from `postdoc_fundiq_prefs_v2`
 * so plain JSON backups never export password hashes or reset rate-limiting lockouts.
 */
class SecurityStore(context: Context) {
    private val prefs = context.getSharedPreferences("postdoc_fundiq_security_v1", Context.MODE_PRIVATE)
    private val tsFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun loadSettings(): SecuritySettings {
        val raw = prefs.getString("security_settings", null) ?: return SecuritySettings()
        return runCatching {
            val o = JSONObject(raw)
            SecuritySettings(
                biometricLoginEnabled = o.optBoolean("biometricLoginEnabled", false),
                requireAuthOnLaunch = o.optBoolean("requireAuthOnLaunch", false),
                requireAuthOnSwitch = o.optBoolean("requireAuthOnSwitch", true),
                allowQuickToggleSwitch = o.optBoolean("allowQuickToggleSwitch", true),
                allowDeviceCredentialFallback = o.optBoolean("allowDeviceCredentialFallback", true),
                hideInRecentsFlagSecure = o.optBoolean("hideInRecentsFlagSecure", false),
                autoLockMinutes = o.optInt("autoLockMinutes", 2),
            )
        }.getOrDefault(SecuritySettings())
    }

    fun saveSettings(s: SecuritySettings) {
        val o = JSONObject().apply {
            put("biometricLoginEnabled", s.biometricLoginEnabled)
            put("requireAuthOnLaunch", s.requireAuthOnLaunch)
            put("requireAuthOnSwitch", s.requireAuthOnSwitch)
            put("allowQuickToggleSwitch", s.allowQuickToggleSwitch)
            put("allowDeviceCredentialFallback", s.allowDeviceCredentialFallback)
            put("hideInRecentsFlagSecure", s.hideInRecentsFlagSecure)
            put("autoLockMinutes", s.autoLockMinutes)
        }
        prefs.edit().putString("security_settings", o.toString()).apply()
    }

    fun loadAllAuthConfigs(): Map<String, ProfileAuthConfig> {
        val raw = prefs.getString("profile_auth_map", "{}") ?: "{}"
        return runCatching {
            val root = JSONObject(raw)
            val map = mutableMapOf<String, ProfileAuthConfig>()
            root.keys().forEach { id ->
                val o = root.getJSONObject(id)
                map[id] = ProfileAuthConfig(
                    profileId = id,
                    isProtected = o.optBoolean("isProtected", false),
                    biometricBound = o.optBoolean("biometricBound", false),
                    pinSaltB64 = o.optString("pinSaltB64", ""),
                    pinHashB64 = o.optString("pinHashB64", ""),
                    pinLength = o.optInt("pinLength", 0),
                    failedAttempts = o.optInt("failedAttempts", 0),
                    lockoutUntilEpochMs = o.optLong("lockoutUntilEpochMs", 0L),
                    lastAuthAt = o.optString("lastAuthAt", ""),
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun saveAuthConfig(cfg: ProfileAuthConfig) {
        val root = runCatching { JSONObject(prefs.getString("profile_auth_map", "{}") ?: "{}") }.getOrDefault(JSONObject())
        root.put(
            cfg.profileId,
            JSONObject().apply {
                put("isProtected", cfg.isProtected)
                put("biometricBound", cfg.biometricBound)
                put("pinSaltB64", cfg.pinSaltB64)
                put("pinHashB64", cfg.pinHashB64)
                put("pinLength", cfg.pinLength)
                put("failedAttempts", cfg.failedAttempts)
                put("lockoutUntilEpochMs", cfg.lockoutUntilEpochMs)
                put("lastAuthAt", cfg.lastAuthAt)
            },
        )
        prefs.edit().putString("profile_auth_map", root.toString()).apply()
    }

    fun removeAuthConfig(profileId: String) {
        val root = runCatching { JSONObject(prefs.getString("profile_auth_map", "{}") ?: "{}") }.getOrDefault(JSONObject())
        root.remove(profileId)
        prefs.edit().putString("profile_auth_map", root.toString()).apply()
    }

    fun loadAuditLog(): List<SecurityAuditEntry> {
        val raw = prefs.getString("audit_log", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SecurityAuditEntry(
                    timestamp = o.optString("timestamp", ""),
                    event = o.optString("event", ""),
                    profileName = o.optString("profileName", ""),
                    method = o.optString("method", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun appendAudit(event: String, profileName: String, method: String): List<SecurityAuditEntry> {
        val entry = SecurityAuditEntry(
            timestamp = LocalDateTime.now().format(tsFmt),
            event = event,
            profileName = profileName,
            method = method,
        )
        val next = (listOf(entry) + loadAuditLog()).take(20)
        val arr = JSONArray()
        next.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("timestamp", e.timestamp)
                    put("event", e.event)
                    put("profileName", e.profileName)
                    put("method", e.method)
                },
            )
        }
        prefs.edit().putString("audit_log", arr.toString()).apply()
        return next
    }

    fun loadLastBackgroundAtMs(): Long = prefs.getLong("last_bg_ms", 0L)

    fun saveLastBackgroundAtMs(ms: Long) {
        prefs.edit().putLong("last_bg_ms", ms).apply()
    }
}
