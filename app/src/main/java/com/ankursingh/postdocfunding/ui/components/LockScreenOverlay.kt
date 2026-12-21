package com.ankursingh.postdocfunding.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankursingh.postdocfunding.R
import com.ankursingh.postdocfunding.data.AppVersion
import com.ankursingh.postdocfunding.data.BiometricCapability
import com.ankursingh.postdocfunding.data.BiometricStatus
import com.ankursingh.postdocfunding.data.ProfileAuthConfig
import com.ankursingh.postdocfunding.data.UserProfile
import com.ankursingh.postdocfunding.ui.theme.ScientificColors
import kotlinx.coroutines.delay

/**
 * Full-screen opaque biometric & PIN lock overlay.
 * Completely conceals personal fellowship data, notes, and CVs behind authentication.
 * Also allows seamless switching between users directly from the lock screen!
 */
@Composable
fun LockScreenOverlay(
    targetProfile: UserProfile,
    targetAuth: ProfileAuthConfig,
    allProfiles: List<UserProfile>,
    authConfigs: Map<String, ProfileAuthConfig>,
    biometricStatus: BiometricStatus,
    isSwitchingMode: Boolean,
    errorMessage: String?,
    onTriggerBiometric: () -> Unit,
    onSubmitPin: (String) -> Unit,
    onSelectOtherProfile: (String) -> Unit,
    onCancelSwitch: (() -> Unit)?,
) {
    var pinInput by remember(targetProfile.id) { mutableStateOf("") }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lockedOut = targetAuth.isLockedOut(nowMs)
    val remainingSec = targetAuth.remainingLockoutSec(nowMs)

    LaunchedEffect(targetAuth.lockoutUntilEpochMs) {
        while (targetAuth.isLockedOut(System.currentTimeMillis())) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
        nowMs = System.currentTimeMillis()
    }

    val canUseBio = biometricStatus.capability == BiometricCapability.READY_STRONG ||
        biometricStatus.capability == BiometricCapability.READY_DEVICE_CREDENTIAL

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ScientificColors.BgObsidian)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ScientificColors.BgElevated)
                .border(1.dp, ScientificColors.BorderBright, RoundedCornerShape(20.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // FellowLift Logo Badge
            Image(
                painter = painterResource(id = R.drawable.fellowlift_logo),
                contentDescription = "FellowLift Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.5.dp, ScientificColors.Amber.copy(alpha = 0.75f), RoundedCornerShape(18.dp)),
            )

            Text(
                if (isSwitchingMode) "Switch to ${targetProfile.name}" else "FellowLift Locked",
                color = ScientificColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                "Verify identity for ${targetProfile.name} • ${biometricStatus.label}",
                color = ScientificColors.TextSecondary,
                fontSize = 11.5.sp,
                textAlign = TextAlign.Center,
            )

            // Biometric Unlock Button
            if (canUseBio) {
                Button(
                    onClick = onTriggerBiometric,
                    colors = ButtonDefaults.buttonColors(containerColor = ScientificColors.Cyan, contentColor = ScientificColors.BgObsidian),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        if (targetAuth.biometricBound) "Unlock with Biometric (AES-GCM)" else "Unlock with Biometric / Device Lock",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Per-User Salted PBKDF2 PIN Fallback
            if (targetAuth.hasPin()) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                    label = { Text("App PIN (${targetAuth.pinLength} digits • PBKDF2-SHA256)", fontSize = 10.sp) },
                    leadingIcon = { Icon(Icons.Default.Pin, contentDescription = null, tint = ScientificColors.Amber, modifier = Modifier.size(18.dp)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    enabled = !lockedOut,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (lockedOut) {
                    Text(
                        "Too many failed attempts. Retry in ${remainingSec}s.",
                        color = ScientificColors.Coral,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    OutlinedButton(
                        onClick = {
                            if (pinInput.length >= 4) {
                                onSubmitPin(pinInput)
                                pinInput = ""
                            }
                        },
                        enabled = pinInput.length >= 4,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = ScientificColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Verify PIN", color = ScientificColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (!canUseBio) {
                Text(
                    "No biometric enrolled and no app PIN set for this user yet. Enroll biometrics in Android Settings or set a PIN in Security.",
                    color = ScientificColors.Amber,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center,
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    errorMessage,
                    color = ScientificColors.Coral,
                    fontSize = 10.5.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // Seamless Multi-User Switcher right on Lock Screen!
            if (allProfiles.size > 1) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "OR SWITCH USER ON THIS DEVICE",
                    color = ScientificColors.TextMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allProfiles.forEach { p ->
                        val prot = authConfigs[p.id]?.isProtected == true
                        val sel = p.id == targetProfile.id
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) ScientificColors.CyanDim else ScientificColors.BgCard)
                                .border(1.dp, if (sel) ScientificColors.Cyan else ScientificColors.Border, RoundedCornerShape(8.dp))
                                .clickable { onSelectOtherProfile(p.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                "${if (prot) "🔒 " else "👤 "}${p.name.substringBefore(" ")}",
                                color = if (sel) ScientificColors.Cyan else ScientificColors.TextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            if (isSwitchingMode && onCancelSwitch != null) {
                OutlinedButton(onClick = onCancelSwitch, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel Switch", fontSize = 11.sp)
                }
            }
            Text(
                "FellowLift ${AppVersion.DISPLAY_BADGE}",
                color = ScientificColors.TextMuted,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}
