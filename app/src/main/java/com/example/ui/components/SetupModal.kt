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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.AiDifficulty
import com.example.game.GameModeType
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerSlotConfig
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.ActionGreenLedge
import com.example.ui.theme.ActionGreenLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

private enum class PawnOpenRule(val label: String) {
    CLASSIC_SIX("6 Only"),
    ONE_PIECE_OPEN("1 Piece Open"),
    ONE_AND_SIX("1 & 6 Open")
}

private fun buildColorOrder(primary: PlayerColor, count: Int, isSaanp: Boolean): List<PlayerColor> {
    val allClockwise = PlayerColor.entries
    val startIdx = allClockwise.indexOf(primary)
    return when (count) {
        2 -> {
            // Diagonal opposite on Ludo (Red<->Yellow, Green<->Blue) for balanced board play
            val oppIdx = if (isSaanp) (startIdx + 1) % 4 else (startIdx + 2) % 4
            listOf(primary, allClockwise[oppIdx])
        }
        3 -> listOf(
            allClockwise[startIdx],
            allClockwise[(startIdx + 1) % 4],
            allClockwise[(startIdx + 2) % 4]
        )
        else -> (0..3).map { allClockwise[(startIdx + it) % 4] }
    }
}

@Composable
fun GameSetupModal(
    mode: GameModeType,
    profile: PlayerProfile,
    onDismiss: () -> Unit,
    onStartMatch: (MatchConfig) -> Unit
) {
    var playerCount by remember(mode) { mutableIntStateOf(if (mode == GameModeType.ROYAL_ARENA) 4 else 2) }
    var isTeamBattle by remember(mode) { mutableStateOf(false) }
    var enablePowerUps by remember(mode) { mutableStateOf(false) }
    var playAgainstAi by remember(mode) { mutableStateOf(mode.defaultVsAi) }
    var difficulty by remember { mutableStateOf(AiDifficulty.ROYAL) }
    var selectedStake by remember(mode) { mutableIntStateOf(if (mode == GameModeType.ROYAL_ARENA) 500 else 0) }
    var pawnOpenRule by remember(mode) {
        mutableStateOf(if (mode.isQuickBlitz) PawnOpenRule.ONE_PIECE_OPEN else PawnOpenRule.CLASSIC_SIX)
    }
    var primaryColor by remember(mode, profile.preferredColor) { mutableStateOf(profile.preferredColor) }
    val customSlotColors = remember(mode, profile.preferredColor) {
        val initialOrder = buildColorOrder(
            primary = profile.preferredColor,
            count = if (mode == GameModeType.ROYAL_ARENA) 4 else 2,
            isSaanp = mode.isSaanpSeedhi
        )
        val remaining = PlayerColor.entries.filterNot { it in initialOrder }
        mutableStateListOf(*(initialOrder + remaining).toTypedArray())
    }

    fun applyPrimaryColor(color: PlayerColor, count: Int) {
        primaryColor = color
        val ordered = buildColorOrder(color, count, mode.isSaanpSeedhi)
        val remaining = PlayerColor.entries.filterNot { it in ordered }
        val full = ordered + remaining
        for (i in 0..3) {
            customSlotColors[i] = full[i]
        }
    }

    fun cycleSlotColor(slotIdx: Int) {
        val current = customSlotColors[slotIdx]
        val next = PlayerColor.entries[(PlayerColor.entries.indexOf(current) + 1) % 4]
        val existingOwner = customSlotColors.indexOf(next)
        if (existingOwner != -1) {
            customSlotColors[existingOwner] = current
        }
        customSlotColors[slotIdx] = next
        if (slotIdx == 0) {
            primaryColor = next
        }
    }

    val botNames = remember { listOf("Royal Bot", "Maharaja AI", "Duchess AI", "Knight AI") }
    val botAvatars = remember { listOf("🤖", "🦁", "🐉", "⚔️") }
    val playerNames = remember(mode, profile.name) {
        mutableStateListOf(
            profile.name,
            "Player 2",
            "Player 3",
            "Player 4"
        )
    }

    val activeColors = customSlotColors.take(playerCount)

    val prizePot = when {
        mode == GameModeType.ROYAL_ARENA -> selectedStake * playerCount
        playAgainstAi -> 350 * (playerCount - 1)
        else -> 250
    }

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
                .border(2.dp, GoldMid.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldMid
                        )
                        Text(
                            text = mode.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_setup_modal")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextWhite
                        )
                    }
                }

                // Choose Your Color Picker
                Text(
                    text = "Choose Your Color",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlayerColor.entries.forEach { color ->
                        val isSelected = primaryColor == color
                        val shape = RoundedCornerShape(16.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .background(
                                    if (isSelected) color.primary.copy(alpha = 0.28f) else RoyalSurfaceElevated
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) GoldBright else color.primary.copy(alpha = 0.5f),
                                    shape = shape
                                )
                                .testTag("pick_color_${color.name.lowercase()}")
                                .clickable { applyPrimaryColor(color, playerCount) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color.primary)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "${color.label} Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = color.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) GoldBright else TextWhite
                            )
                        }
                    }
                }

                // Saanp Seedhi lets you pick Friends vs AI
                if (mode == GameModeType.SAANP_SEEDHI) {
                    Text(
                        text = "Opponent Style",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SetupChip(
                            label = "Pass & Play",
                            selected = !playAgainstAi,
                            onClick = { playAgainstAi = false },
                            modifier = Modifier.weight(1f)
                        )
                        SetupChip(
                            label = "vs Royal AI",
                            selected = playAgainstAi,
                            onClick = { playAgainstAi = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Player Count
                Text(
                    text = "Players",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextWhite
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(2, 3, 4).forEach { count ->
                        SetupChip(
                            label = "${count}P",
                            selected = playerCount == count,
                            onClick = {
                                playerCount = count
                                if (count != 4) isTeamBattle = false
                                applyPrimaryColor(primaryColor, count)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_${count}p")
                        )
                    }
                }

                // 2v2 Team Battle Toggle (4-Player Ludo modes)
                if (!mode.isSaanpSeedhi && playerCount == 4) {
                    Text(
                        text = "Match Format",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SetupChip(
                            label = "Free-for-All",
                            selected = !isTeamBattle,
                            onClick = { isTeamBattle = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_format_ffa")
                        )
                        SetupChip(
                            label = "🤝 2v2 Teams",
                            selected = isTeamBattle,
                            onClick = { isTeamBattle = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_format_team")
                        )
                    }
                }

                // Pawn Open Option (Ludo modes)
                if (!mode.isSaanpSeedhi) {
                    Text(
                        text = "Pawn Open Rule",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PawnOpenRule.entries.forEach { rule ->
                            SetupChip(
                                label = rule.label,
                                selected = pawnOpenRule == rule,
                                onClick = { pawnOpenRule = rule },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("select_rule_${rule.name.lowercase()}")
                            )
                        }
                    }
                }

                // Optional Power-Up Cards Mode Toggle (Ludo modes)
                if (!mode.isSaanpSeedhi) {
                    Text(
                        text = "Power-Up Cards (Optional)",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SetupChip(
                            label = "Classic Rules",
                            selected = !enablePowerUps,
                            onClick = { enablePowerUps = false },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_powerups_off")
                        )
                        SetupChip(
                            label = "🃏 Power Cards",
                            selected = enablePowerUps,
                            onClick = { enablePowerUps = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("select_powerups_on")
                        )
                    }
                    if (enablePowerUps) {
                        Text(
                            text = "Includes 🛡️ Shield, 🚀 Boost +2, and 🔄 Swap cards for every player!",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldBright
                        )
                    }
                }

                // AI Difficulty (for AI modes)
                if (playAgainstAi) {
                    Text(
                        text = "Royal AI Difficulty",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiDifficulty.entries.forEach { diff ->
                            SetupChip(
                                label = diff.label,
                                selected = difficulty == diff,
                                onClick = { difficulty = diff },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Entry Stake for Royal Arena
                if (mode == GameModeType.ROYAL_ARENA) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Arena Entry Stake",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextWhite
                        )
                        Text(
                            text = "Prize: 🪙 ${formatCoins(prizePot)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldMid
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(500, 1000, 2500).forEach { stake ->
                            SetupChip(
                                label = "🪙 ${formatCoins(stake)}",
                                selected = selectedStake == stake,
                                onClick = { selectedStake = stake },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Player Roster Preview / Name & Individual Color Swap
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Lineup",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextWhite
                    )
                    Text(
                        text = "Tap any color dot to swap",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeColors.forEachIndexed { idx, color ->
                        val isBot = playAgainstAi && idx > 0
                        val displayName = if (isBot) botNames[idx] else playerNames[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(RoyalSurfaceElevated)
                                .border(1.dp, color.primary.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color.primary)
                                    .border(2.dp, Color.White, CircleShape)
                                    .testTag("swap_slot_color_$idx")
                                    .clickable { cycleSlotColor(idx) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isBot) Icons.Rounded.SmartToy else Icons.Rounded.Person,
                                    contentDescription = "Change ${displayName}'s color",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            if (!isBot && (mode == GameModeType.PASS_AND_PLAY || mode == GameModeType.SAANP_SEEDHI)) {
                                OutlinedTextField(
                                    value = playerNames[idx],
                                    onValueChange = { if (it.length <= 14) playerNames[idx] = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextWhite),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = color.primary,
                                        unfocusedBorderColor = Color.Transparent,
                                        cursorColor = GoldMid
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            val teamBadge = if (!mode.isSaanpSeedhi && playerCount == 4 && isTeamBattle) {
                                if (idx % 2 == 0) " • TEAM A" else " • TEAM B"
                            } else {
                                ""
                            }
                            Text(
                                text = (if (isBot) "${color.label.uppercase()} AI" else color.label.uppercase()) + teamBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = color.light,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(RoyalBgEdge.copy(alpha = 0.7f))
                                    .clickable { cycleSlotColor(idx) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Start Match Glowing Green 3D Button
                Royal3DButton(
                    onClick = {
                        val slots = activeColors.mapIndexed { idx, color ->
                            val isBot = playAgainstAi && idx > 0
                            PlayerSlotConfig(
                                color = color,
                                name = if (isBot) botNames[idx] else playerNames[idx].ifBlank { "Player ${idx + 1}" },
                                avatar = if (idx == 0) profile.avatar else if (isBot) botAvatars[idx] else "🎲",
                                isAi = isBot
                            )
                        }
                        onStartMatch(
                            MatchConfig(
                                mode = mode,
                                players = slots,
                                aiDifficulty = difficulty,
                                entryStakeCoins = if (mode == GameModeType.ROYAL_ARENA) selectedStake else 0,
                                prizeCoins = prizePot,
                                tokensToWin = if (mode.isQuickBlitz) 2 else 4,
                                startWithOneOut = !mode.isSaanpSeedhi && pawnOpenRule == PawnOpenRule.ONE_PIECE_OPEN,
                                openOnOne = !mode.isSaanpSeedhi && pawnOpenRule == PawnOpenRule.ONE_AND_SIX,
                                isTeamMode = !mode.isSaanpSeedhi && playerCount == 4 && isTeamBattle,
                                isPowerUpMode = !mode.isSaanpSeedhi && enablePowerUps
                            )
                        )
                    },
                    gradientColors = listOf(ActionGreenLight, ActionGreenDark),
                    ledgeColor = ActionGreenLedge,
                    testTag = "start_match_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.start_match),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (selected) GoldMid else RoyalSurfaceElevated)
            .border(
                width = 1.5.dp,
                color = if (selected) Color.White else RoyalBorderLight,
                shape = shape
            )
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
