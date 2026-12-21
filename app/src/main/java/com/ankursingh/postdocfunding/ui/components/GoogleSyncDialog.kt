package com.ankursingh.postdocfunding.ui.components

import android.accounts.AccountManager
import android.app.Activity
import android.content.Context
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ankursingh.postdocfunding.data.GoogleSyncConfig
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import com.ankursingh.postdocfunding.util.Formatters
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Simple, game-style Account Login / Sign Up dialog:
 * - One-tap "Continue with Google" using Android's native Google Account picker
 * - Clean Email + Password Sign In / Create Account tabs (salted PBKDF2-HMAC-SHA256 120k iter;
 *   never stores plaintext passwords!)
 * - Optional collapsed "Manual Backup File" section using date+time filenames
 */
@Composable
fun GoogleSyncDialog(
    config: GoogleSyncConfig,
    onSaveConfig: (GoogleSyncConfig) -> Unit,
    onExportSyncBundle: (android.net.Uri) -> Unit,
    onImportSyncBundle: (android.net.Uri) -> Unit,
    onShareSyncBundle: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var authTab by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Create Account
    var name by remember { mutableStateOf(config.displayName) }
    var email by remember { mutableStateOf(config.signedInEmail) }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showManualFile by remember { mutableStateOf(false) }

    val authPrefs = remember(context) {
        context.getSharedPreferences("postdoc_fundiq_security_v1", Context.MODE_PRIVATE)
    }

    // Native Android Google Account Picker (zero OAuth Client ID setup!)
    val googlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val picked = res.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME).orEmpty()
            if (picked.isNotBlank()) {
                val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                onSaveConfig(
                    config.copy(
                        signedInEmail = picked,
                        displayName = picked.substringBefore("@").replaceFirstChar { it.uppercase() },
                        lastSyncedTimestamp = nowStr,
                        lastSyncSummary = "Signed in with Google ($picked)",
                    ),
                )
                errorMsg = null
            }
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExportSyncBundle(uri)
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportSyncBundle(uri)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ScientificColors.Cyan.copy(alpha = 0.6f), RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = ScientificColors.BgElevated,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null, tint = if (config.isConnected) ScientificColors.Emerald else ScientificColors.Cyan, modifier = Modifier.size(26.dp))
                        Column {
                            Text(
                                if (config.isConnected) "Account Connected" else "Sign In to FellowLift",
                                color = ScientificColors.TextPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (config.isConnected) config.signedInEmail else "Quick Google or Email login",
                                color = if (config.isConnected) ScientificColors.Emerald else ScientificColors.TextMuted,
                                fontSize = 10.sp,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = ScientificColors.TextSecondary)
                    }
                }

                if (config.isConnected) {
                    // Clean Signed-In Account Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ScientificColors.EmeraldDim.copy(alpha = 0.45f))
                            .border(1.dp, ScientificColors.Emerald.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).background(ScientificColors.Emerald),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    (config.displayName.firstOrNull() ?: config.signedInEmail.firstOrNull() ?: 'U').uppercase(),
                                    color = ScientificColors.BgObsidian,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(config.displayName.ifBlank { "FellowLift User" }, color = ScientificColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                Text(config.signedInEmail, color = ScientificColors.Emerald, fontSize = 10.sp)
                                Text("Last sync: ${config.lastSyncedTimestamp}", color = ScientificColors.TextSecondary, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    saveLauncher.launch("FellowLift_Backup_${Formatters.backupFileTimestamp()}.json")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Emerald, contentColor = ScientificColors.BgObsidian),
                                modifier = Modifier.weight(1f),
                            ) { Text("Sync & Save", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = {
                                    onSaveConfig(config.copy(signedInEmail = "", displayName = "", lastSyncSummary = "Signed out"))
                                    password = ""
                                },
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sign Out", fontSize = 10.5.sp)
                            }
                        }
                    }
                } else {
                    // 1-Tap "Continue with Google" Button (native device account chooser!)
                    Button(
                        onClick = {
                            runCatching {
                                val intent = AccountManager.newChooseAccountIntent(
                                    null, null, arrayOf("com.google"), null, null, null, null,
                                )
                                googlePicker.launch(intent)
                            }.onFailure {
                                errorMsg = "No Google account found on device — use Email & Password below."
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.TextPrimary, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth().height(42.dp),
                    ) {
                        Text("G   Continue with Google", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = ScientificColors.Border)
                        Text("  OR  ", color = ScientificColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        HorizontalDivider(modifier = Modifier.weight(1f), color = ScientificColors.Border)
                    }

                    // Simple Sign In / Create Account Tabs
                    PrimaryTabRow(
                        selectedTabIndex = authTab,
                        containerColor = ScientificColors.BgCard,
                        contentColor = ScientificColors.Cyan,
                    ) {
                        Tab(selected = authTab == 0, onClick = { authTab = 0; errorMsg = null }, text = { Text("Sign In", fontSize = 11.sp, fontWeight = FontWeight.Bold) })
                        Tab(selected = authTab == 1, onClick = { authTab = 1; errorMsg = null }, text = { Text("Create Account", fontSize = 11.sp, fontWeight = FontWeight.Bold) })
                    }

                    if (authTab == 1) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full Name", fontSize = 10.5.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMsg = null },
                        label = { Text("Google / Email ID", fontSize = 10.5.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMsg = null },
                        label = { Text("Password", fontSize = 10.5.sp) },
                        singleLine = true,
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPw = !showPw }) {
                                Icon(if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = "Toggle password", modifier = Modifier.size(18.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    if (errorMsg != null) {
                        Text(errorMsg!!, color = ScientificColors.Coral, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            val cleanEmail = email.trim().lowercase()
                            if (!cleanEmail.contains("@") || cleanEmail.length < 5) {
                                errorMsg = "Enter a valid email address."
                                return@Button
                            }
                            if (password.length < 6) {
                                errorMsg = "Password must be at least 6 characters."
                                return@Button
                            }
                            val saltKey = "acct_salt_$cleanEmail"
                            val hashKey = "acct_hash_$cleanEmail"
                            val nameKey = "acct_name_$cleanEmail"
                            val nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

                            if (authTab == 1) {
                                val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
                                val hash = pbkdf2Hash(password, salt)
                                val chosenName = name.trim().ifBlank { cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() } }
                                authPrefs.edit()
                                    .putString(saltKey, Base64.encodeToString(salt, Base64.NO_WRAP))
                                    .putString(hashKey, Base64.encodeToString(hash, Base64.NO_WRAP))
                                    .putString(nameKey, chosenName)
                                    .apply()
                                onSaveConfig(config.copy(signedInEmail = cleanEmail, displayName = chosenName, lastSyncedTimestamp = nowStr, lastSyncSummary = "Account created"))
                            } else {
                                val storedSalt = authPrefs.getString(saltKey, null)
                                val storedHash = authPrefs.getString(hashKey, null)
                                if (storedSalt == null || storedHash == null) {
                                    errorMsg = "No account found for this email. Switch to 'Create Account'."
                                    return@Button
                                }
                                val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
                                val expected = Base64.decode(storedHash, Base64.NO_WRAP)
                                val actual = pbkdf2Hash(password, salt)
                                if (!MessageDigest.isEqual(expected, actual)) {
                                    errorMsg = "Incorrect password. Please try again."
                                    return@Button
                                }
                                val savedName = authPrefs.getString(nameKey, "") ?: ""
                                onSaveConfig(config.copy(signedInEmail = cleanEmail, displayName = savedName, lastSyncedTimestamp = nowStr, lastSyncSummary = "Signed in"))
                            }
                            password = ""
                            errorMsg = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                        modifier = Modifier.fillMaxWidth().height(40.dp),
                    ) {
                        Text(if (authTab == 1) "Create Account & Sign In" else "Sign In", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Collapsed Advanced Manual Backup File section (keeps main login UI super simple!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScientificColors.BgCard)
                        .clickable { showManualFile = !showManualFile }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Backup & Restore Options (Date + Time Files)", color = ScientificColors.TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    Icon(if (showManualFile) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = ScientificColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
                AnimatedVisibility(visible = showManualFile) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { saveLauncher.launch("FellowLift_Backup_${Formatters.backupFileTimestamp()}.json") },
                                modifier = Modifier.weight(1f).height(34.dp),
                            ) { Text("Save Backup", fontSize = 9.5.sp) }
                            OutlinedButton(
                                onClick = { openLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).height(34.dp),
                            ) { Text("Restore File", fontSize = 9.5.sp) }
                        }
                        OutlinedButton(onClick = onShareSyncBundle, modifier = Modifier.fillMaxWidth().height(32.dp)) {
                            Text("Share Timestamped Backup to Drive / Mail", fontSize = 9.5.sp)
                        }
                    }
                }

                Text(
                    "Note: Passwords are stored locally with salted PBKDF2-HMAC-SHA256 (120k rounds) — never plaintext. Cross-device remote cloud sync requires a Firebase/OAuth backend.",
                    color = ScientificColors.TextMuted,
                    fontSize = 8.sp,
                    lineHeight = 11.5.sp,
                )
            }
        }
    }
}

private fun pbkdf2Hash(password: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
    return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
}
