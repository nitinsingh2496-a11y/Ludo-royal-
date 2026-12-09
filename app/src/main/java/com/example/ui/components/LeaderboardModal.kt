package com.example.ui.components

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.LeaderboardEntry
import com.example.data.MatchHistoryRecord
import com.example.game.PlayerColor
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.AuthUiState
import com.example.viewmodel.UiState

@Composable
fun LeaderboardModal(
    authState: AuthUiState,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    historyState: UiState<List<MatchHistoryRecord>>,
    onSignInWithGoogle: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val currentUserId = authState.userId ?: ""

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
                .border(2.dp, GoldMid.copy(alpha = 0.6f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🏆 Royal Hall of Fame",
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

                if (!authState.isSignedIn) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(RoyalSurfaceElevated)
                            .border(1.dp, RoyalBorderLight, RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudQueue,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Sign in to Join Global Ranks",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldBright,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "You can play all games offline anytime. Sign in with Google to save your coins to the cloud, track match history, and compete on the Global Leaderboard.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )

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
                                .testTag("leaderboard_google_sign_in_button")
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
                } else {
                    // Tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TabPill(
                            label = "Global Ranks",
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_global_ranks")
                        )
                        TabPill(
                            label = "My Matches",
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tab_match_history")
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 240.dp, max = 380.dp)
                    ) {
                        if (selectedTab == 0) {
                            when (leaderboardState) {
                                UiState.Loading -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = GoldMid)
                                }
                                is UiState.Error -> Text(
                                    text = leaderboardState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LudoRedLight,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                                is UiState.Success -> {
                                    val entries = leaderboardState.data
                                    if (entries.isEmpty()) {
                                        Text(
                                            text = "Play your first match to claim #1!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    } else {
                                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(entries, key = { _, item -> item.userId.ifBlank { item.id } }) { idx, item ->
                                                val isMe = item.userId == currentUserId
                                                val sigColor = PlayerColor.entries.firstOrNull { it.name == item.preferredColor } ?: PlayerColor.RED
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(if (isMe) GoldMid.copy(alpha = 0.2f) else RoyalSurfaceElevated)
                                                        .border(
                                                            1.dp,
                                                            if (isMe) GoldMid else RoyalBorderLight,
                                                            RoundedCornerShape(16.dp)
                                                        )
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Text(
                                                        text = when (idx) {
                                                            0 -> "🥇"
                                                            1 -> "🥈"
                                                            2 -> "🥉"
                                                            else -> "#${idx + 1}"
                                                        },
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = GoldBright,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(36.dp)
                                                            .clip(CircleShape)
                                                            .background(sigColor.primary)
                                                            .border(1.5.dp, Color.White, CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(text = item.avatar.ifBlank { "👑" }, fontSize = 18.sp)
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = if (isMe) "${item.displayName} (You)" else item.displayName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = TextWhite,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "Lvl ${item.level} • ${item.totalWins} Wins",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextMuted
                                                        )
                                                    }
                                                    Text(
                                                        text = "🪙 ${formatCoins(item.coins.toInt())}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = GoldBright
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            when (historyState) {
                                UiState.Loading -> Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = GoldMid)
                                }
                                is UiState.Error -> Text(
                                    text = historyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LudoRedLight,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                                is UiState.Success -> {
                                    val records = historyState.data
                                    if (records.isEmpty()) {
                                        Text(
                                            text = "No completed cloud matches yet. Roll the dice!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextMuted,
                                            modifier = Modifier.align(Alignment.Center)
                                        )
                                    } else {
                                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(records, key = { idx, item -> item.id.ifBlank { "m_$idx" } }) { _, rec ->
                                                val chosenColor = PlayerColor.entries.firstOrNull { it.name == rec.playerColor } ?: PlayerColor.RED
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(RoyalSurfaceElevated)
                                                        .border(1.dp, RoyalBorderLight, RoundedCornerShape(16.dp))
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(chosenColor.primary)
                                                            .border(1.5.dp, Color.White, CircleShape)
                                                    )
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = rec.mode.replace('_', ' '),
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = TextWhite
                                                        )
                                                        Text(
                                                            text = "Winner: ${rec.winnerName} • Captures: ${rec.captures}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextMuted,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(
                                                            text = if (rec.won) "WIN" else "PLAYED",
                                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                            color = if (rec.won) LudoGreen else TextMuted
                                                        )
                                                        if (rec.coinsDelta != 0L) {
                                                            Text(
                                                                text = "${if (rec.coinsDelta > 0) "+" else ""}${rec.coinsDelta} 🪙",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = GoldBright
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(if (selected) GoldMid else RoyalSurfaceElevated)
            .border(1.dp, if (selected) Color.White else RoyalBorderLight, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) RoyalBgEdge else TextWhite
        )
    }
}
