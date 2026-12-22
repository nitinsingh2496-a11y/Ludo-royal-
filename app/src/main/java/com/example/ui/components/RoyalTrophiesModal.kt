package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.RoyalProgressState
import com.example.data.RoyalTrophiesEvaluator
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun RoyalTrophiesModal(
    profile: PlayerProfile,
    progress: RoyalProgressState,
    onDismiss: () -> Unit
) {
    val trophies = RoyalTrophiesEvaluator.evaluate(profile, progress)
    val unlockedCount = trophies.count { it.isUnlocked }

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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.royal_trophies_title),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = GoldBright
                        )
                        Text(
                            text = "$unlockedCount / ${trophies.size} Trophies Unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_trophies_modal")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextWhite
                        )
                    }
                }

                // Quick Stats Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalSurfaceElevated)
                        .border(1.dp, RoyalBorderLight, RoundedCornerShape(14.dp))
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    MiniStat("🏆 Cups", "${progress.cupWins}")
                    MiniStat("🃏 Cards", "${progress.powerUpsUsedTotal}")
                    MiniStat("🤝 2v2 Wins", "${progress.teamWins}")
                }

                trophies.forEach { item ->
                    val shape = RoundedCornerShape(16.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(
                                if (item.isUnlocked) GoldMid.copy(alpha = 0.14f)
                                else RoyalSurfaceElevated.copy(alpha = 0.78f)
                            )
                            .border(
                                width = if (item.isUnlocked) 1.5.dp else 1.dp,
                                color = if (item.isUnlocked) GoldBright else RoyalBorderLight,
                                shape = shape
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (item.isUnlocked) Brush.linearGradient(listOf(GoldBright, GoldDeep))
                                    else Brush.linearGradient(listOf(RoyalBgEdge, RoyalSurfaceElevated))
                                )
                                .border(
                                    1.5.dp,
                                    if (item.isUnlocked) Color.White else RoyalBorderLight,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = item.type.emoji, fontSize = 22.sp)
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.type.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (item.isUnlocked) GoldBright else TextWhite
                                )
                                Text(
                                    text = if (item.isUnlocked) "UNLOCKED"
                                    else "${item.current.coerceAtMost(item.type.target)} / ${item.type.target}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (item.isUnlocked) LudoGreen else TextMuted
                                )
                            }
                            Text(
                                text = item.type.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                            LinearProgressIndicator(
                                progress = { item.fraction },
                                color = if (item.isUnlocked) LudoGreen else GoldMid,
                                trackColor = RoyalBgEdge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = GoldBright
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
    }
}
