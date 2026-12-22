package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.BoardTheme
import com.example.data.PawnStyle
import com.example.data.ShopInventory
import com.example.game.LudoEngine
import com.example.game.LudoToken
import com.example.game.PlayerColor
import com.example.game.PlayerSlotConfig
import com.example.game.PowerUpType
import com.example.game.ReactionEvent
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.GlassPanel
import com.example.ui.components.QuickReactionBar
import com.example.ui.components.Royal3DButton
import com.example.ui.components.Royal3DDice
import com.example.ui.components.RoyalBackground
import com.example.ui.components.drawLudoPawn
import com.example.ui.components.formatCoins
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.ActionGreenLedge
import com.example.ui.theme.ActionGreenLight
import com.example.ui.theme.BoardFrameWood
import com.example.ui.theme.BoardGridStroke
import com.example.ui.theme.BoardIvory
import com.example.ui.theme.BoardSafeStarBg
import com.example.ui.theme.BoardSafeStarIcon
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLedge
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceGlass
import com.example.ui.theme.SpinAmberDark
import com.example.ui.theme.SpinAmberLedge
import com.example.ui.theme.SpinAmberLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.LudoUiState
import com.example.viewmodel.LudoViewModel
import com.example.viewmodel.TurnPhase
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun LudoGameScreen(
    viewModel: LudoViewModel,
    soundEnabled: Boolean,
    isAdLoading: Boolean,
    shopInventory: ShopInventory = ShopInventory(),
    onToggleSound: () -> Unit,
    onExitToHome: () -> Unit,
    onMatchWinShowAd: () -> Unit,
    onWatchAdBonusCoins: () -> Unit,
    onNextCupRound: (() -> Unit)? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showExitDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.winner) {
        if (state.winner != null) {
            delay(1_100L)
            onMatchWinShowAd()
        }
    }

    BackHandler {
        if (state.phase == TurnPhase.GAME_OVER) onExitToHome() else showExitDialog = true
    }

    RoyalBackground(showFloatingPawns = false) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ==================== TOP GAME BAR ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (state.phase == TurnPhase.GAME_OVER) onExitToHome() else showExitDialog = true
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ludo_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = TextWhite
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.config.mode.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldMid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val baseRule = when {
                        state.config.openOnOne -> "1 & 6 Open"
                        state.config.startWithOneOut -> "1 Piece Open"
                        state.config.tokensToWin == 2 -> "Quick Blitz"
                        else -> "Classic Ludo"
                    }
                    val ruleLabel = buildString {
                        if (state.config.cupRound in 1..3) append("Cup R${state.config.cupRound}")
                        else if (state.config.isTeamMode) append("2v2 Team")
                        else append(baseRule)
                        if (state.config.isPowerUpMode && state.config.cupRound == 0) append(" • Cards")
                    }
                    Text(
                        text = "$ruleLabel • Prize 🪙 ${formatCoins(state.config.prizeCoins)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row {
                    IconButton(
                        onClick = { viewModel.toggleFastMode() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ludo_turbo_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = stringResource(R.string.cd_turbo_mode),
                            tint = if (state.isFastMode) GoldBright else TextWhite.copy(alpha = 0.6f)
                        )
                    }
                    IconButton(onClick = onToggleSound, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = stringResource(R.string.cd_sound_toggle),
                            tint = TextWhite
                        )
                    }
                    IconButton(onClick = { viewModel.restartMatch() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Restart Match",
                            tint = GoldBright
                        )
                    }
                }
            }

            // ==================== TOP PLAYER HUD ROW (RED & GREEN) ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PlayerCornerBadge(
                    slot = state.config.players.firstOrNull { it.color == PlayerColor.RED },
                    state = state,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                PlayerCornerBadge(
                    slot = state.config.players.firstOrNull { it.color == PlayerColor.GREEN },
                    state = state,
                    modifier = Modifier.weight(1f)
                )
            }

            // ==================== 15x15 INTERACTIVE LUDO BOARD ====================
            LudoBoardCanvas(
                state = state,
                boardTheme = shopInventory.equippedBoardTheme,
                pawnStyle = shopInventory.equippedPawnStyle,
                onTokenTap = { color, index -> viewModel.onTokenTapped(color, index) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(1f)
                    .padding(vertical = 6.dp)
            )

            // ==================== BOTTOM PLAYER HUD ROW (BLUE & YELLOW) ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PlayerCornerBadge(
                    slot = state.config.players.firstOrNull { it.color == PlayerColor.BLUE },
                    state = state,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(10.dp))
                PlayerCornerBadge(
                    slot = state.config.players.firstOrNull { it.color == PlayerColor.YELLOW },
                    state = state,
                    modifier = Modifier.weight(1f)
                )
            }

            // ==================== STATUS BANNER + DICE DOCK ====================
            GlassPanel(
                cornerRadius = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(state.activePlayer.color.primary)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                                Text(
                                    text = state.activePlayer.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = state.statusBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextWhite,
                                maxLines = 2
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        val canHumanRoll = state.phase == TurnPhase.WAITING_FOR_ROLL && !state.activePlayer.isAi
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Royal3DDice(
                                value = state.diceValue,
                                isRolling = state.phase == TurnPhase.ROLLING,
                                canRoll = canHumanRoll,
                                accentColor = state.activePlayer.color.primary,
                                diceSkin = shopInventory.equippedDiceSkin,
                                onRoll = { viewModel.onDiceTapped() }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    state.phase == TurnPhase.SELECTING_TOKEN && !state.activePlayer.isAi ->
                                        stringResource(R.string.choose_token)
                                    canHumanRoll -> stringResource(R.string.roll_dice)
                                    state.activePlayer.isAi -> "AI TURN"
                                    else -> "MOVING..."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canHumanRoll) GoldBright else TextMuted
                            )
                        }
                    }

                    if (state.config.isPowerUpMode && !state.activePlayer.isAi) {
                        val canUseCard = state.phase == TurnPhase.WAITING_FOR_ROLL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PowerUpType.entries.forEach { card ->
                                val count = state.powerUpCount(state.activePlayer.color, card)
                                val isPrimed = card == PowerUpType.BOOST && state.boostActiveForTurn
                                val isEnabled = canUseCard && count > 0 && !isPrimed
                                val shape = RoundedCornerShape(14.dp)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(shape)
                                        .background(
                                            when {
                                                isPrimed -> SpinAmberDark.copy(alpha = 0.85f)
                                                isEnabled -> RoyalBgCenter
                                                else -> RoyalSurfaceGlass.copy(alpha = 0.5f)
                                            }
                                        )
                                        .border(
                                            width = if (isPrimed) 2.dp else 1.dp,
                                            color = when {
                                                isPrimed -> GoldBright
                                                isEnabled -> GoldMid.copy(alpha = 0.75f)
                                                else -> RoyalBorderLight.copy(alpha = 0.4f)
                                            },
                                            shape = shape
                                        )
                                        .testTag("powerup_${card.name.lowercase()}")
                                        .clickable(enabled = isEnabled) {
                                            viewModel.usePowerUp(card)
                                        }
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(text = card.icon, fontSize = 15.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isPrimed) "READY" else "${card.label.substringBefore(" ")} ($count)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp
                                        ),
                                        color = if (isEnabled || isPrimed) GoldBright else TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    QuickReactionBar(onReact = { viewModel.sendReaction(it) })
                }
            }
        }

        // ==================== VICTORY OVERLAY ====================
        AnimatedVisibility(
            visible = state.winner != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            modifier = Modifier.fillMaxSize()
        ) {
            state.winner?.let { champion ->
                val isTeam = state.config.isTeamMode && state.config.players.size == 4
                val partnerColor = state.config.partnerColor(champion.color)
                val partner = partnerColor?.let { pc -> state.config.players.firstOrNull { it.color == pc } }
                val championTitle = if (isTeam && partner != null) {
                    val teamNum = state.config.teamIndex(champion.color) + 1
                    "Team $teamNum (${champion.name} & ${partner.name})"
                } else {
                    champion.name
                }
                val wonCoins = if (state.humanTeamWon || !champion.isAi) state.config.prizeCoins else 0
                val canAdvanceCup = state.config.cupRound in 1..2 && state.humanTeamWon && onNextCupRound != null
                VictoryOverlay(
                    championName = championTitle,
                    championAvatar = champion.avatar,
                    accentColor = champion.color.primary,
                    prizeCoins = wonCoins,
                    subtitle = state.winnerSubtitle ?: if (!champion.isAi) "You conquered the Royal Ludo Board!"
                    else "${champion.name} claimed the crown this round.",
                    isAdLoading = isAdLoading,
                    primaryButtonLabel = if (canAdvanceCup) "NEXT ROUND (R${state.config.cupRound + 1}) ›" else null,
                    onWatchAdBonusCoins = onWatchAdBonusCoins,
                    onPlayAgain = if (canAdvanceCup) ({ onNextCupRound?.invoke() }) else ({ viewModel.restartMatch() }),
                    onBackToMenu = onExitToHome
                )
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = RoyalBgCenter,
            title = { Text(stringResource(R.string.exit_match_title), color = GoldMid) },
            text = { Text(stringResource(R.string.exit_match_message), color = TextWhite) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onExitToHome()
                }) {
                    Text(stringResource(R.string.leave), color = Color(0xFFFF5E57), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.stay), color = GoldBright, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun PlayerCornerBadge(
    slot: PlayerSlotConfig?,
    state: LudoUiState,
    modifier: Modifier = Modifier
) {
    if (slot == null) {
        Spacer(modifier = modifier.height(44.dp))
        return
    }
    val isActive = state.activePlayer.color == slot.color
    val finished = state.finishedCount(slot.color)
    val latestReaction: ReactionEvent? = state.reactions.lastOrNull { it.playerColor == slot.color }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isActive) slot.color.primary.copy(alpha = 0.30f) else RoyalSurfaceGlass)
                .border(
                    width = if (isActive) 2.dp else 1.dp,
                    color = if (isActive) GoldMid else slot.color.primary.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(slot.color.primary)
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = slot.avatar, fontSize = 14.sp)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.isShielded(slot.color)) "🛡️ ${slot.name}" else slot.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = if (state.isShielded(slot.color)) GoldBright else TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(state.config.tokensToWin) { i ->
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < finished) GoldMid else Color.White.copy(alpha = 0.25f)
                                )
                        )
                    }
                    if (state.config.isTeamMode && state.config.players.size == 4) {
                        val teamLabel = if (state.config.teamIndex(slot.color) == 0) "TEAM A" else "TEAM B"
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = teamLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = GoldBright
                        )
                    }
                }
            }
        }

        if (latestReaction != null) {
            Text(
                text = latestReaction.emoji,
                fontSize = 24.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 8.dp)
            )
        }
    }
}

@Composable
private fun LudoBoardCanvas(
    state: LudoUiState,
    boardTheme: BoardTheme,
    pawnStyle: PawnStyle,
    onTokenTap: (PlayerColor, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val hasMovable = state.movableTokenKeys.isNotEmpty()
    val pulseState = if (hasMovable) {
        val infinite = rememberInfiniteTransition(label = "pawn_pulse")
        infinite.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                tween(650, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
    } else {
        null
    }

    // Precompute stacked positions so multiple pawns on the same cell spread neatly
    val groupedPositions = remember(state.tokens) {
        val rawMap = state.tokens.associateWith { LudoEngine.tokenBoardCenter(it) }
        val buckets = state.tokens.groupBy { token ->
            val (r, c) = rawMap.getValue(token)
            "${(r * 10).toInt()}_${(c * 10).toInt()}"
        }
        val result = mutableMapOf<Pair<PlayerColor, Int>, Pair<Float, Float>>()
        buckets.values.forEach { group ->
            group.forEachIndexed { idx, token ->
                val (r, c) = rawMap.getValue(token)
                if (group.size == 1 || token.isInYard) {
                    result[token.color to token.tokenIndex] = r to c
                } else {
                    val angle = (2f * PI.toFloat() * idx) / group.size
                    val spread = 0.22f
                    result[token.color to token.tokenIndex] = (r + sin(angle) * spread) to (c + cos(angle) * spread)
                }
            }
        }
        result
    }

    // Smooth animated coordinates for each token
    val animatedCoords = state.tokens.associate { token ->
        val key = token.color to token.tokenIndex
        val (targetR, targetC) = groupedPositions[key] ?: LudoEngine.tokenBoardCenter(token)
        val animR by animateFloatAsState(
            targetValue = targetR,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
            label = "r_${token.color}_${token.tokenIndex}"
        )
        val animC by animateFloatAsState(
            targetValue = targetC,
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
            label = "c_${token.color}_${token.tokenIndex}"
        )
        key to (animR to animC)
    }

    val currentMovableKeys by rememberUpdatedState(state.movableTokenKeys)
    val currentAnimatedCoords by rememberUpdatedState(animatedCoords)
    val currentOnTokenTap by rememberUpdatedState(onTokenTap)

    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(boardTheme.frameColor)
            .border(3.dp, boardTheme.borderColor.copy(alpha = 0.88f), RoundedCornerShape(18.dp))
            .padding(5.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(boardTheme.trackBg)
            .testTag("ludo_board_canvas")
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val movable = currentMovableKeys
                    if (movable.isEmpty()) return@detectTapGestures
                    val coords = currentAnimatedCoords
                    val cellPx = size.width / 15f
                    val best = movable
                        .mapNotNull { key ->
                            val (r, c) = coords[key] ?: return@mapNotNull null
                            val px = c * cellPx
                            val py = r * cellPx
                            val dist = hypot(tapOffset.x - px, tapOffset.y - py)
                            key to dist
                        }
                        .minByOrNull { it.second }

                    if (best != null && best.second <= cellPx * 1.65f) {
                        currentOnTokenTap(best.first.first, best.first.second)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 15f

            // 1. Draw Themed Track Grid Cells
            drawRect(boardTheme.trackBg, Offset.Zero, size)
            for (r in 0 until 15) {
                for (c in 0 until 15) {
                    val inCornerYard = (r < 6 && c < 6) || (r < 6 && c > 8) ||
                        (r > 8 && c < 6) || (r > 8 && c > 8)
                    val inCenterHome = r in 6..8 && c in 6..8
                    if (!inCornerYard && !inCenterHome) {
                        drawRect(
                            color = boardTheme.gridStroke,
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }
            }

            // 2. Colored Home Stretches (5 squares each)
            LudoEngine.homeStretchCoords.forEach { (color, coords) ->
                coords.forEach { coord ->
                    drawRect(
                        color = color.primary.copy(alpha = 0.82f),
                        topLeft = Offset(coord.col * cell, coord.row * cell),
                        size = Size(cell, cell)
                    )
                    drawRect(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(coord.col * cell, coord.row * cell),
                        size = Size(cell, cell),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }

            // 3. Colored Starting Squares + Safe Stars
            LudoEngine.startTrackIndex.forEach { (color, idx) ->
                val coord = LudoEngine.mainTrackCoords[idx]
                drawRect(
                    color = color.primary,
                    topLeft = Offset(coord.col * cell, coord.row * cell),
                    size = Size(cell, cell)
                )
                drawStarShape(
                    center = Offset((coord.col + 0.5f) * cell, (coord.row + 0.5f) * cell),
                    outerRadius = cell * 0.34f,
                    color = Color.White
                )
            }
            LudoEngine.starTrackIndices.forEach { idx ->
                val coord = LudoEngine.mainTrackCoords[idx]
                drawRect(
                    color = boardTheme.safeStarBg,
                    topLeft = Offset(coord.col * cell, coord.row * cell),
                    size = Size(cell, cell)
                )
                drawRect(
                    color = boardTheme.gridStroke,
                    topLeft = Offset(coord.col * cell, coord.row * cell),
                    size = Size(cell, cell),
                    style = Stroke(width = 1.dp.toPx())
                )
                drawStarShape(
                    center = Offset((coord.col + 0.5f) * cell, (coord.row + 0.5f) * cell),
                    outerRadius = cell * 0.34f,
                    color = boardTheme.safeStarIcon
                )
            }

            // 4. Four Corner Home Yards
            drawHomeYard(PlayerColor.RED, 0, 0, cell, boardTheme.yardInnerBg)
            drawHomeYard(PlayerColor.GREEN, 0, 9, cell, boardTheme.yardInnerBg)
            drawHomeYard(PlayerColor.YELLOW, 9, 9, cell, boardTheme.yardInnerBg)
            drawHomeYard(PlayerColor.BLUE, 9, 0, cell, boardTheme.yardInnerBg)

            // 5. Center 3x3 Multicolored Home Crown Triangles
            val cLeft = 6f * cell
            val cTop = 6f * cell
            val cRight = 9f * cell
            val cBottom = 9f * cell
            val cMid = Offset(7.5f * cell, 7.5f * cell)

            drawHomeTriangle(Offset(cLeft, cTop), Offset(cLeft, cBottom), cMid, PlayerColor.RED.primary)
            drawHomeTriangle(Offset(cLeft, cTop), Offset(cRight, cTop), cMid, PlayerColor.GREEN.primary)
            drawHomeTriangle(Offset(cRight, cTop), Offset(cRight, cBottom), cMid, PlayerColor.YELLOW.primary)
            drawHomeTriangle(Offset(cLeft, cBottom), Offset(cRight, cBottom), cMid, PlayerColor.BLUE.primary)

            drawCircle(
                color = GoldMid,
                radius = cell * 0.52f,
                center = cMid
            )
            drawCircle(
                color = Color.White,
                radius = cell * 0.52f,
                center = cMid,
                style = Stroke(width = 2.dp.toPx())
            )
            drawStarShape(center = cMid, outerRadius = cell * 0.34f, color = Color.White)

            // 6. Draw All Tokens (Non-movable first, then pulsing movable pawns on top!)
            val sortedTokens = state.tokens.sortedBy { t ->
                if ((t.color to t.tokenIndex) in state.movableTokenKeys) 1 else 0
            }
            val pulse = pulseState?.value ?: 1f
            sortedTokens.forEach { token ->
                val key = token.color to token.tokenIndex
                val (r, c) = animatedCoords[key] ?: return@forEach
                val isMovable = key in state.movableTokenKeys
                val baseRadius = when {
                    token.isFinished -> cell * 0.34f
                    token.isInYard -> cell * 0.50f
                    else -> cell * 0.44f
                }
                val finalRadius = if (isMovable) baseRadius * pulse else baseRadius
                drawLudoPawn(
                    center = Offset(c * cell, r * cell),
                    radius = finalRadius,
                    fillColor = token.color.primary,
                    highlightRing = isMovable,
                    pawnStyle = pawnStyle
                )
            }
        }
    }
}

private fun DrawScope.drawHomeYard(
    color: PlayerColor,
    startRow: Int,
    startCol: Int,
    cell: Float,
    innerYardColor: Color
) {
    val left = startCol * cell
    val top = startRow * cell
    val yardSize = 6f * cell

    drawRect(
        color = color.primary,
        topLeft = Offset(left, top),
        size = Size(yardSize, yardSize)
    )
    drawRect(
        color = Color.White.copy(alpha = 0.65f),
        topLeft = Offset(left, top),
        size = Size(yardSize, yardSize),
        style = Stroke(width = 1.5.dp.toPx())
    )

    // Inner Rounded Courtyard
    val pad = cell * 0.92f
    drawRoundRect(
        color = innerYardColor,
        topLeft = Offset(left + pad, top + pad),
        size = Size(yardSize - pad * 2f, yardSize - pad * 2f),
        cornerRadius = CornerRadius(cell * 0.6f, cell * 0.6f)
    )

    // 4 Token Pedestal Circles
    for (idx in 0..3) {
        val (r, c) = LudoEngine.yardSlotCenter(color, idx)
        drawCircle(
            color = color.softBg,
            radius = cell * 0.62f,
            center = Offset(c * cell, r * cell)
        )
        drawCircle(
            color = color.primary.copy(alpha = 0.7f),
            radius = cell * 0.62f,
            center = Offset(c * cell, r * cell),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

private fun DrawScope.drawHomeTriangle(a: Offset, b: Offset, c: Offset, fill: Color) {
    val path = Path().apply {
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        close()
    }
    drawPath(path, color = fill)
    drawPath(path, color = Color.White, style = Stroke(width = 1.5.dp.toPx()))
}

private fun DrawScope.drawStarShape(center: Offset, outerRadius: Float, color: Color) {
    val innerRadius = outerRadius * 0.45f
    val path = Path()
    for (i in 0 until 10) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val x = center.x + (cos(angle) * radius).toFloat()
        val y = center.y + (sin(angle) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

@Composable
fun VictoryOverlay(
    championName: String,
    championAvatar: String,
    accentColor: Color,
    prizeCoins: Int,
    subtitle: String,
    isAdLoading: Boolean = false,
    primaryButtonLabel: String? = null,
    onWatchAdBonusCoins: (() -> Unit)? = null,
    onPlayAgain: () -> Unit,
    onBackToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        ConfettiOverlay(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .widthIn(max = 400.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(RoyalBgCenter)
                .border(2.5.dp, GoldMid, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "👑", fontSize = 48.sp)
            Text(
                text = "ROYAL VICTORY!",
                style = MaterialTheme.typography.headlineLarge,
                color = GoldBright,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .border(3.dp, GoldBright, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(text = championAvatar, fontSize = 30.sp)
            }

            Text(
                text = championName,
                style = MaterialTheme.typography.headlineMedium,
                color = TextWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                textAlign = TextAlign.Center
            )

            if (prizeCoins > 0) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(GoldMid.copy(alpha = 0.2f))
                        .border(1.5.dp, GoldMid, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "+🪙 ${formatCoins(prizeCoins)} Coins Earned!",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (onWatchAdBonusCoins != null) {
                Royal3DButton(
                    onClick = onWatchAdBonusCoins,
                    gradientColors = listOf(SpinAmberLight, SpinAmberDark),
                    ledgeColor = SpinAmberLedge,
                    enabled = !isAdLoading,
                    testTag = "victory_watch_ad_coins",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isAdLoading) stringResource(R.string.watch_ad_loading)
                        else stringResource(R.string.watch_ad_victory_bonus),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 13.dp)
                    )
                }
            }

            Royal3DButton(
                onClick = onPlayAgain,
                gradientColors = listOf(ActionGreenLight, ActionGreenDark),
                ledgeColor = ActionGreenLedge,
                testTag = "victory_play_again",
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = primaryButtonLabel ?: stringResource(R.string.play_again),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 13.dp)
                )
            }

            Royal3DButton(
                onClick = onBackToMenu,
                gradientColors = listOf(LudoBlueLight, LudoBlueDark),
                ledgeColor = LudoBlueLedge,
                testTag = "victory_main_menu",
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.back_to_menu),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(vertical = 12.dp)
                )
            }
        }
    }
}
