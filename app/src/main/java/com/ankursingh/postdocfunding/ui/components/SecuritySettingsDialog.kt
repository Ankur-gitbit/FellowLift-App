package com.ankursingh.postdocfunding.ui.components

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.BiometricCapability
import com.ankursingh.postdocfunding.data.BiometricStatus
import com.ankursingh.postdocfunding.data.ProfileAuthConfig
import com.ankursingh.postdocfunding.data.SecurityAuditEntry
import com.ankursingh.postdocfunding.data.SecuritySettings
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors

@Composable
fun SecuritySettingsDialog(
    securitySettings: SecuritySettings,
    biometricStatus: BiometricStatus,
    profiles: List<UserProfile>,
    authConfigs: Map<String, ProfileAuthConfig>,
    auditLog: List<SecurityAuditEntry>,
    onUpdateSettings: (SecuritySettings) -> Unit,
    onToggleProtectProfile: (profileId: String, protect: Boolean) -> Unit,
    onSetProfilePin: (profileId: String, pin: String) -> Unit,
    onBindBiometricKey: (profileId: String) -> Unit,
    onClearProfileLock: (profileId: String) -> Unit,
    onLockNow: () -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var pinEditorForId by remember { mutableStateOf<String?>(null) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }

    val capColor = when (biometricStatus.capability) {
        BiometricCapability.READY_STRONG -> ScientificColors.Emerald
        BiometricCapability.READY_DEVICE_CREDENTIAL -> ScientificColors.Cyan
        else -> ScientificColors.Amber
    }

    if (pinEditorForId != null) {
        val targetUser = profiles.find { it.id == pinEditorForId }
        Dialog(onDismissRequest = { pinEditorForId = null; newPin = ""; confirmPin = "" }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ScientificColors.BgElevated)
                    .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Set App PIN — ${targetUser?.name ?: "User"}", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Stored as salted PBKDF2WithHmacSHA256 (120,000 iterations) in isolated device preferences. Never exported in plain backups.",
                    color = ScientificColors.TextSecondary,
                    fontSize = 10.sp,
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("New PIN (4–8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pinEditorForId = null; newPin = ""; confirmPin = "" }, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (newPin.length < 4) {
                                onNotify("PIN must be at least 4 digits.")
                            } else if (newPin != confirmPin) {
                                onNotify("PIN entries do not match.")
                            } else {
                                onSetProfilePin(pinEditorForId!!, newPin)
                                pinEditorForId = null
                                newPin = ""
                                confirmPin = ""
                            }
                        },
                        enabled = newPin.length >= 4 && confirmPin.length >= 4,
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.weight(1f),
                    ) { Text("Save PIN", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(16.dp))
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Security, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(20.dp))
                Column {
                    Text("Biometrics & Multi-User Security", color = ScientificColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("KeyStore AES-256-GCM • PBKDF2-SHA256 • Lockout", color = ScientificColors.TextMuted, fontSize = 9.5.sp, fontFamily = FontFamily.Monospace)
                }
            }

            // Hardware Capability Banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(ScientificColors.BgCard)
                    .border(0.75.dp, capColor.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("DEVICE STATUS: ${biometricStatus.label.uppercase()}", color = capColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(biometricStatus.detail, color = ScientificColors.TextSecondary, fontSize = 10.sp)
                if (biometricStatus.capability == BiometricCapability.NOT_ENROLLED || biometricStatus.capability == BiometricCapability.UNAVAILABLE) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Intent(Settings.ACTION_BIOMETRIC_ENROLL)
                                } else {
                                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Android Biometric Settings", fontSize = 10.5.sp)
                    }
                }
            }

            // Global Security Policy Switches
            Text("SECURITY PROTOCOLS", color = ScientificColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            SecSwitchRow("Enable Biometric / Multi-User Lock", securitySettings.biometricLoginEnabled) {
                onUpdateSettings(securitySettings.copy(biometricLoginEnabled = it))
            }
            SecSwitchRow("Require Auth on App Launch", securitySettings.requireAuthOnLaunch) {
                onUpdateSettings(securitySettings.copy(requireAuthOnLaunch = it))
            }
            SecSwitchRow("Auth Required When Switching to Protected User", securitySettings.requireAuthOnSwitch) {
                onUpdateSettings(securitySettings.copy(requireAuthOnSwitch = it))
            }
            SecSwitchRow("Show Quick User Toggle Bar (Header)", securitySettings.allowQuickToggleSwitch) {
                onUpdateSettings(securitySettings.copy(allowQuickToggleSwitch = it))
            }
            SecSwitchRow("Allow Device Lockscreen Fallback (PIN/Pattern)", securitySettings.allowDeviceCredentialFallback) {
                onUpdateSettings(securitySettings.copy(allowDeviceCredentialFallback = it))
            }
            SecSwitchRow("Block Screenshots & Hide in Recents (FLAG_SECURE)", securitySettings.hideInRecentsFlagSecure) {
                onUpdateSettings(securitySettings.copy(hideInRecentsFlagSecure = it))
            }

            // Auto-Lock Timeout
            Text("AUTO-LOCK IN BACKGROUND", color = ScientificColors.Cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(0 to "Immediate", 1 to "1m", 2 to "2m", 5 to "5m", 15 to "15m", -1 to "Never").forEach { (mins, lbl) ->
                    FilterChip(
                        selected = securitySettings.autoLockMinutes == mins,
                        onClick = { onUpdateSettings(securitySettings.copy(autoLockMinutes = mins)) },
                        label = { Text(lbl, fontSize = 9.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ScientificColors.CyanDim,
                            selectedLabelColor = ScientificColors.Cyan,
                        ),
                    )
                }
            }

            // Honest Shared-Device Trust Boundary Note
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ScientificColors.AmberDim.copy(alpha = 0.55f))
                    .padding(9.dp),
            ) {
                Text(
                    "Shared-device note: Android's BiometricPrompt confirms any fingerprint/face enrolled on this OS profile — it cannot distinguish which person owns which finger. For true per-user isolation on a shared phone, assign distinct per-user PBKDF2 PINs below.",
                    color = ScientificColors.Amber,
                    fontSize = 9.5.sp,
                )
            }

            HorizontalDivider(color = ScientificColors.Border)
            // Per-User Protection Controls
            Text("PER-USER PROTECTION (${profiles.size} USERS)", color = ScientificColors.Emerald, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            profiles.forEach { p ->
                val cfg = authConfigs[p.id] ?: ProfileAuthConfig(p.id)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ScientificColors.BgCard)
                        .border(0.75.dp, if (cfg.isProtected) ScientificColors.Emerald.copy(alpha = 0.55f) else ScientificColors.Border, RoundedCornerShape(9.dp))
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${if (cfg.isProtected) "🔒" else "👤"} ${p.name}", color = ScientificColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                buildString {
                                    append(if (cfg.isProtected) "Protected" else "Quick-switch open")
                                    if (cfg.biometricBound) append(" • KeyStore AES-GCM")
                                    if (cfg.hasPin()) append(" • PIN (${cfg.pinLength}d)")
                                    if (cfg.lastAuthAt.isNotBlank()) append(" • Last: ${cfg.lastAuthAt}")
                                },
                                color = if (cfg.isProtected) ScientificColors.Emerald else ScientificColors.TextMuted,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        Switch(
                            checked = cfg.isProtected,
                            onCheckedChange = { onToggleProtectProfile(p.id, it) },
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { pinEditorForId = p.id }) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (cfg.hasPin()) "Change PIN" else "Set PIN", fontSize = 9.5.sp)
                        }
                        if (biometricStatus.capability == BiometricCapability.READY_STRONG) {
                            OutlinedButton(onClick = { onBindBiometricKey(p.id) }) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = ScientificColors.Cyan, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (cfg.biometricBound) "Re-bind Key" else "Bind Bio Key", fontSize = 9.5.sp)
                            }
                        }
                        if (cfg.isProtected || cfg.hasPin() || cfg.biometricBound) {
                            OutlinedButton(onClick = { onClearProfileLock(p.id) }) {
                                Text("Reset Lock", color = ScientificColors.Coral, fontSize = 9.5.sp)
                            }
                        }
                    }
                }
            }

            // Security Audit Log
            if (auditLog.isNotEmpty()) {
                HorizontalDivider(color = ScientificColors.Border)
                Text("SECURITY AUDIT LOG (LATEST ${auditLog.size})", color = ScientificColors.Violet, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                auditLog.take(8).forEach { e ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(ScientificColors.BgCard)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${e.event} • ${e.profileName}", color = ScientificColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(e.method, color = ScientificColors.TextMuted, fontSize = 8.5.sp)
                        }
                        Text(e.timestamp.substringAfter(" "), color = ScientificColors.Cyan, fontSize = 8.5.sp, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onLockNow, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Lock Now", color = ScientificColors.Amber, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.weight(1f),
                ) { Text("Done", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun SecSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = ScientificColors.TextSecondary, fontSize = 10.5.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
