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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.DailyQuestProgress
import com.example.data.DailyQuestType
import com.example.data.RoyalQuestsState
import com.example.data.RoyalStreakCatalog
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.ActionGreenLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceElevated
import com.example.ui.theme.SpinAmberDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun RoyalQuestsModal(
    questsState: RoyalQuestsState,
    onDismiss: () -> Unit,
    onClaimStreak: () -> Unit,
    onClaimQuest: (DailyQuestType) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(RoyalBgCenter)
                .border(2.dp, GoldMid.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(GoldBright, SpinAmberDark)))
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = RoyalBgEdge,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.royal_quests_title),
                                style = MaterialTheme.typography.headlineSmall,
                                color = GoldBright
                            )
                            Text(
                                text = stringResource(R.string.royal_quests_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_quests_modal")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextWhite
                        )
                    }
                }

                // 7-Day Royal Streak Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(RoyalSurfaceElevated)
                        .border(1.5.dp, GoldMid.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🔥 7-Day Royal Streak",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = GoldBright
                        )
                        Text(
                            text = "Day ${questsState.streakCompletedCount}/7",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (questsState.isStreakClaimedToday) LudoGreen else TextMuted
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..4).forEach { day ->
                            StreakDayTile(
                                day = day,
                                coins = RoyalStreakCatalog.coinsForDay(day),
                                isCompleted = day <= questsState.streakCompletedCount &&
                                    (questsState.isStreakClaimedToday || day < questsState.streakDayToClaim),
                                isClaimableNow = !questsState.isStreakClaimedToday && day == questsState.streakDayToClaim,
                                onClaim = onClaimStreak,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (5..7).forEach { day ->
                            StreakDayTile(
                                day = day,
                                coins = RoyalStreakCatalog.coinsForDay(day),
                                isCompleted = day <= questsState.streakCompletedCount &&
                                    (questsState.isStreakClaimedToday || day < questsState.streakDayToClaim),
                                isClaimableNow = !questsState.isStreakClaimedToday && day == questsState.streakDayToClaim,
                                onClaim = onClaimStreak,
                                modifier = Modifier.weight(if (day == 7) 1.4f else 1f)
                            )
                        }
                    }

                    if (!questsState.isStreakClaimedToday) {
                        val todayReward = RoyalStreakCatalog.coinsForDay(questsState.streakDayToClaim)
                        Button(
                            onClick = onClaimStreak,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ActionGreenDark,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_daily_streak_button")
                        ) {
                            Text(
                                text = "Claim Day ${questsState.streakDayToClaim} Bonus • +${formatCoins(todayReward)} 🪙",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                        }
                    } else {
                        Text(
                            text = "✅ Today's Streak Claimed — Come back tomorrow!",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LudoGreen,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }

                // Daily Quests List
                Text(
                    text = "🎯 Daily Missions",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = TextWhite
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    questsState.quests.forEach { item ->
                        QuestProgressCard(
                            item = item,
                            onClaim = { onClaimQuest(item.quest) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakDayTile(
    day: Int,
    coins: Int,
    isCompleted: Boolean,
    isClaimableNow: Boolean,
    onClaim: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgBrush = when {
        isClaimableNow -> Brush.verticalGradient(listOf(GoldBright, GoldDeep))
        isCompleted -> Brush.verticalGradient(listOf(ActionGreenLight, ActionGreenDark))
        else -> Brush.verticalGradient(listOf(RoyalBgEdge, RoyalBgCenter))
    }
    val borderColor = when {
        isClaimableNow -> Color.White
        isCompleted -> LudoGreen
        else -> RoyalBorderLight
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .border(if (isClaimableNow) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .then(
                if (isClaimableNow) {
                    Modifier.clickable(onClick = onClaim)
                } else {
                    Modifier
                }
            )
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = if (day == 7) "👑 Day 7" else "Day $day",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (isClaimableNow) RoyalBgEdge else TextWhite,
            maxLines = 1
        )
        Text(
            text = if (isCompleted) "✅" else if (day == 7) "💎" else "🪙",
            fontSize = 15.sp
        )
        Text(
            text = "+${formatCoins(coins)}",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = if (isClaimableNow) RoyalBgEdge else GoldBright,
            maxLines = 1
        )
    }
}

@Composable
private fun QuestProgressCard(
    item: DailyQuestProgress,
    onClaim: () -> Unit
) {
    val q = item.quest
    val progressRatio = (item.clampedProgress.toFloat() / q.target.toFloat()).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RoyalSurfaceElevated)
            .border(
                width = if (item.isReadyToClaim) 2.dp else 1.dp,
                color = if (item.isReadyToClaim) GoldBright else RoyalBorderLight,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RoyalBgEdge.copy(alpha = 0.7f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = q.emoji, fontSize = 20.sp)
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
                    text = q.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.clampedProgress}/${q.target}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (item.isCompleted) LudoGreen else GoldBright
                )
            }
            Text(
                text = q.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            LinearProgressIndicator(
                progress = { progressRatio },
                color = if (item.isCompleted) LudoGreen else GoldMid,
                trackColor = RoyalBgEdge,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
            )
        }

        Spacer(modifier = Modifier.width(2.dp))

        when {
            item.isClaimed -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(LudoGreen.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = LudoGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Done",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = LudoGreen
                    )
                }
            }
            item.isReadyToClaim -> {
                Button(
                    onClick = onClaim,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = RoyalBgEdge
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("claim_quest_${q.id}")
                ) {
                    Text(
                        text = "+${q.rewardCoins} 🪙",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
            else -> {
                Text(
                    text = "+${q.rewardCoins} 🪙",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = GoldBright,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(RoyalBgEdge.copy(alpha = 0.7f))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
    }
}
