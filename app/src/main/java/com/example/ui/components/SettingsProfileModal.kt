package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.PlayerColor
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.ActionGreenLedge
import com.example.ui.theme.ActionGreenLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLedge
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.AuthUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsProfileModal(
    profile: PlayerProfile,
    authState: AuthUiState,
    onDismiss: () -> Unit,
    onSave: (name: String, avatar: String, preferredColor: PlayerColor, sound: Boolean, haptics: Boolean) -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccountData: () -> Unit
) {
    val avatars = remember { listOf("👑", "🦁", "🐯", "🐉", "🦊", "🦄", "🤖", "🧙", "⚔️", "💎") }
    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var avatar by remember(profile.avatar) { mutableStateOf(profile.avatar) }
    var preferredColor by remember(profile.preferredColor) { mutableStateOf(profile.preferredColor) }
    var soundEnabled by remember(profile.soundEnabled) { mutableStateOf(profile.soundEnabled) }
    var hapticsEnabled by remember(profile.hapticsEnabled) { mutableStateOf(profile.hapticsEnabled) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(RoyalBgCenter)
                .border(2.dp, GoldMid.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = GoldMid
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextWhite
                        )
                    }
                }

                // ==================== ROYAL CLOUD ACCOUNT SECTION ====================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RoyalSurfaceElevated)
                        .border(
                            width = 1.5.dp,
                            color = if (authState.isSignedIn) LudoGreen.copy(alpha = 0.65f) else GoldMid.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (authState.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (authState.isSignedIn) LudoGreen else GoldBright,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (authState.isSignedIn) "Cloud Sync Active" else "Guest Mode (Offline)",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (authState.isSignedIn) LudoGreen else GoldBright
                            )
                            Text(
                                text = if (authState.isSignedIn) {
                                    authState.email ?: authState.displayName ?: "Signed in with Google"
                                } else {
                                    "Sign in with Google anytime to sync coins & join Global Ranks"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!authState.isSignedIn) {
                        if (authState.authStatusMessage != null) {
                            Text(
                                text = authState.authStatusMessage,
                                style = MaterialTheme.typography.labelSmall,
                                color = LudoRedLight,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(LudoRedLight.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !authState.isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LudoBlueDark,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("menu_google_sign_in_button")
                        ) {
                            if (authState.isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Signing In...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign in with Google", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                // Career Stats Summary Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(RoyalSurfaceElevated)
                        .border(1.dp, RoyalBorderLight, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Level ${profile.level} • ${profile.rankTitle}",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldMid
                        )
                        Text(
                            text = "${profile.xpIntoCurrentLevel}/200 XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (profile.xpIntoCurrentLevel / 200f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        color = GoldMid,
                        trackColor = RoyalBgEdge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatBadge("Matches", "${profile.gamesPlayed}")
                        StatBadge("Wins", "${profile.totalWins}")
                        StatBadge("Win Rate", "${profile.winRatePercent}%")
                        StatBadge("Captures", "${profile.tokensCaptured}")
                    }
                }

                // Player Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 20) name = it },
                    label = { Text("Royal Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldMid,
                        unfocusedBorderColor = RoyalBorderLight,
                        focusedLabelColor = GoldMid,
                        unfocusedLabelColor = TextMuted,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        cursorColor = GoldMid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input")
                )

                // Preferred Default Pawn Color
                Text(
                    text = "Signature Pawn Color",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlayerColor.entries.forEach { color ->
                        val isSelected = preferredColor == color
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) color.primary.copy(alpha = 0.3f) else RoyalSurfaceElevated)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) GoldBright else color.primary.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { preferredColor = color },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(color.primary)
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = color.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextWhite
                                )
                            }
                        }
                    }
                }

                // Avatar Picker
                Text(
                    text = "Choose Royal Avatar",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    avatars.forEach { emoji ->
                        val isSelected = emoji == avatar
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) GoldMid.copy(alpha = 0.25f) else RoyalSurfaceElevated)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) GoldMid else RoyalBorderLight,
                                    shape = CircleShape
                                )
                                .clickable { avatar = emoji },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }

                // Sound & Haptics Toggles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalSurfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = GoldMid)
                        Text("Sound Effects", style = MaterialTheme.typography.bodyMedium, color = TextWhite)
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { soundEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = LudoGreen)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalSurfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, tint = GoldMid)
                        Text("Haptic Feedback", style = MaterialTheme.typography.bodyMedium, color = TextWhite)
                    }
                    Switch(
                        checked = hapticsEnabled,
                        onCheckedChange = { hapticsEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = LudoGreen)
                    )
                }

                Royal3DButton(
                    onClick = { onSave(name, avatar, preferredColor, soundEnabled, hapticsEnabled) },
                    gradientColors = listOf(ActionGreenLight, ActionGreenDark),
                    ledgeColor = ActionGreenLedge,
                    testTag = "save_profile_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.save_changes),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 13.dp)
                    )
                }

                if (authState.isSignedIn) {
                    Royal3DButton(
                        onClick = onSignOut,
                        gradientColors = listOf(LudoRedLight, LudoRedDark),
                        ledgeColor = LudoRedLedge,
                        testTag = "sign_out_button",
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sign Out",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
                // Play Store Required: Privacy Policy & Data / Account Deletion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_privacy_policy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PrivacyTip,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.privacy_policy_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { showDeleteConfirmDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("settings_delete_data_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = null,
                            tint = LudoRedLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (authState.isSignedIn) stringResource(R.string.delete_account_short)
                            else stringResource(R.string.reset_data_short),
                            style = MaterialTheme.typography.labelMedium,
                            color = LudoRedLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = RoyalBgCenter,
            title = {
                Text(
                    text = stringResource(R.string.privacy_policy_title),
                    color = GoldBright,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextWhite
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", color = GoldBright, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = RoyalBgCenter,
            title = {
                Text(
                    text = if (authState.isSignedIn) stringResource(R.string.delete_account_title)
                    else stringResource(R.string.reset_data_title),
                    color = LudoRedLight,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = if (authState.isSignedIn) stringResource(R.string.delete_account_message)
                    else stringResource(R.string.reset_data_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextWhite
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccountData()
                    }
                ) {
                    Text("Delete", color = LudoRedLight, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Cancel", color = GoldBright, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = TextWhite)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}
