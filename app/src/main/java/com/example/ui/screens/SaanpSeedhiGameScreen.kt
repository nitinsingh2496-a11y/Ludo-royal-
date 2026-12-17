package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.BoardTheme
import com.example.data.PawnStyle
import com.example.data.ShopInventory
import com.example.game.LadderLink
import com.example.game.SaanpPlayerState
import com.example.game.SaanpSeedhiEngine
import com.example.game.SnakeLink
import com.example.ui.components.GlassPanel
import com.example.ui.components.QuickReactionBar
import com.example.ui.components.Royal3DDice
import com.example.ui.components.RoyalBackground
import com.example.ui.components.drawLudoPawn
import com.example.ui.theme.BoardFrameWood
import com.example.ui.theme.BoardGridStroke
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LadderWoodHighlight
import com.example.ui.theme.LadderWoodMain
import com.example.ui.theme.LadderWoodShadow
import com.example.ui.theme.LudoRed
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalSurfaceGlass
import com.example.ui.theme.SnakeTileAccent
import com.example.ui.theme.SnakeTileEven
import com.example.ui.theme.SnakeTileGold
import com.example.ui.theme.SnakeTileOdd
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.SaanpPhase
import com.example.viewmodel.SaanpSeedhiViewModel
import com.example.viewmodel.SaanpUiState
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun SaanpSeedhiGameScreen(
    viewModel: SaanpSeedhiViewModel,
    soundEnabled: Boolean,
    isAdLoading: Boolean,
    shopInventory: ShopInventory = ShopInventory(),
    onToggleSound: () -> Unit,
    onExitToHome: () -> Unit,
    onMatchWinShowAd: () -> Unit,
    onWatchAdBonusCoins: () -> Unit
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
        if (state.phase == SaanpPhase.GAME_OVER) onExitToHome() else showExitDialog = true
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
            // ==================== TOP BAR ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (state.phase == SaanpPhase.GAME_OVER) onExitToHome() else showExitDialog = true
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("saanp_back_button")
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
                        text = stringResource(R.string.mode_saanp_seedhi),
                        style = MaterialTheme.typography.titleLarge,
                        color = GoldMid,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "🐍 Dodge Snakes • 🪜 Climb to 100",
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
                            .testTag("saanp_turbo_toggle")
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

            // ==================== LIVE PLAYER STANDINGS ROW ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.players.forEachIndexed { idx, p ->
                    val isActive = idx == state.currentTurnIndex
                    val reaction = state.reactions.lastOrNull { it.playerColor == p.config.color }
                    Box(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isActive) p.config.color.primary.copy(alpha = 0.30f) else RoyalSurfaceGlass)
                                .border(
                                    width = if (isActive) 2.dp else 1.dp,
                                    color = if (isActive) GoldMid else p.config.color.primary.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(p.config.color.primary)
                                        .border(1.dp, Color.White, CircleShape)
                                )
                                Text(
                                    text = p.config.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (p.tile == 0) "Start" else "#${p.tile}",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright
                            )
                        }
                        if (reaction != null) {
                            Text(
                                text = reaction.emoji,
                                fontSize = 20.sp,
                                modifier = Modifier.align(Alignment.TopEnd)
                            )
                        }
                    }
                }
            }

            // ==================== 10x10 SNAKES & LADDERS BOARD ====================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(1f)
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                SaanpSeedhiBoardCanvas(
                    players = state.players,
                    boardTheme = shopInventory.equippedBoardTheme,
                    pawnStyle = shopInventory.equippedPawnStyle,
                    modifier = Modifier.fillMaxSize()
                )

                state.eventCallout?.let { callout ->
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clip(CircleShape)
                            .background(RoyalBgCenter.copy(alpha = 0.92f))
                            .border(2.dp, GoldMid, CircleShape)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = callout,
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldBright
                        )
                    }
                }
            }

            // ==================== BOTTOM DICE & REACTION DOCK ====================
            GlassPanel(
                cornerRadius = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp)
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
                                Text(text = state.activePlayer.config.avatar, fontSize = 18.sp)
                                Text(
                                    text = state.activePlayer.config.name,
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

                        val canRoll = state.phase == SaanpPhase.WAITING_FOR_ROLL && !state.activePlayer.config.isAi
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Royal3DDice(
                                value = state.diceValue,
                                isRolling = state.phase == SaanpPhase.ROLLING,
                                canRoll = canRoll,
                                accentColor = state.activePlayer.config.color.primary,
                                diceSkin = shopInventory.equippedDiceSkin,
                                onRoll = { viewModel.onDiceTapped() }
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (canRoll) stringResource(R.string.roll_dice)
                                else if (state.activePlayer.config.isAi) "AI TURN" else "MOVING...",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canRoll) GoldBright else TextMuted
                            )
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
                VictoryOverlay(
                    championName = champion.name,
                    championAvatar = champion.avatar,
                    accentColor = champion.color.primary,
                    prizeCoins = if (!champion.isAi) state.config.prizeCoins else 0,
                    subtitle = if (!champion.isAi) "You reached Square 100 first!"
                    else "${champion.name} reached Square 100 first.",
                    isAdLoading = isAdLoading,
                    onWatchAdBonusCoins = onWatchAdBonusCoins,
                    onPlayAgain = { viewModel.restartMatch() },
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
private fun SaanpSeedhiBoardCanvas(
    players: List<SaanpPlayerState>,
    boardTheme: BoardTheme,
    pawnStyle: PawnStyle,
    modifier: Modifier = Modifier
) {
    val animatedPlayerCoords = players.mapIndexed { idx, p ->
        val (targetR, targetC) = if (p.tile <= 0) {
            9.65f to (0.35f + idx * 0.25f)
        } else {
            val (baseR, baseC) = SaanpSeedhiEngine.tileCenter(p.tile)
            val sameTilePeers = players.filter { it.tile == p.tile }
            if (sameTilePeers.size <= 1) {
                baseR to baseC
            } else {
                val peerIdx = sameTilePeers.indexOfFirst { it.config.color == p.config.color }
                val angle = (2f * PI.toFloat() * peerIdx) / sameTilePeers.size
                (baseR + sin(angle) * 0.22f) to (baseC + cos(angle) * 0.22f)
            }
        }
        val animR by animateFloatAsState(
            targetValue = targetR,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 260f),
            label = "saanp_r_${p.config.color}"
        )
        val animC by animateFloatAsState(
            targetValue = targetC,
            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 260f),
            label = "saanp_c_${p.config.color}"
        )
        Triple(p, animR, animC)
    }

    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(boardTheme.frameColor)
            .border(3.dp, boardTheme.borderColor.copy(alpha = 0.88f), RoundedCornerShape(18.dp))
            .padding(5.dp)
            .clip(RoundedCornerShape(13.dp))
            .testTag("saanp_board_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cell = size.width / 10f

            // 1. Draw 10x10 Serpentine Numbered Tiles
            for (r in 0 until 10) {
                for (c in 0 until 10) {
                    val tileNum = SaanpSeedhiEngine.rowColToTile(r, c)
                    val tileColor = when {
                        tileNum == 100 -> boardTheme.snakeGold
                        tileNum == 1 -> boardTheme.safeStarBg
                        (r + c) % 3 == 0 -> boardTheme.snakeEven
                        (r + c) % 3 == 1 -> boardTheme.snakeOdd
                        else -> boardTheme.snakeAccent
                    }
                    val left = c * cell
                    val top = r * cell
                    drawRect(tileColor, Offset(left, top), Size(cell, cell))
                    drawRect(
                        boardTheme.gridStroke,
                        Offset(left, top),
                        Size(cell, cell),
                        style = Stroke(width = 0.8.dp.toPx())
                    )

                    drawContext.canvas.nativeCanvas.apply {
                        val paint = android.graphics.Paint().apply {
                            color = if (tileNum == 100) android.graphics.Color.rgb(146, 64, 14)
                            else boardTheme.snakeTextArgb
                            textSize = (cell * 0.27f).coerceAtLeast(18f)
                            isFakeBoldText = tileNum == 100 || tileNum == 1
                            textAlign = android.graphics.Paint.Align.LEFT
                        }
                        val label = if (tileNum == 100) "👑100" else "$tileNum"
                        drawText(label, left + cell * 0.1f, top + cell * 0.34f, paint)
                    }
                }
            }

            // 2. Draw 7 Wooden 3D Ladders
            SaanpSeedhiEngine.ladders.forEach { ladder ->
                drawWoodenLadder(ladder, cell)
            }

            // 3. Draw 7 Curved Royal Snakes
            SaanpSeedhiEngine.snakes.forEach { snake ->
                drawCurvedSnake(snake, cell)
            }

            // 4. Draw Animated 3D Pawns
            animatedPlayerCoords.forEach { (player, r, c) ->
                drawLudoPawn(
                    center = Offset(c * cell, r * cell),
                    radius = cell * 0.35f,
                    fillColor = player.config.color.primary,
                    highlightRing = false,
                    pawnStyle = pawnStyle
                )
            }
        }
    }
}

private fun DrawScope.drawWoodenLadder(ladder: LadderLink, cell: Float) {
    val (sr, sc) = SaanpSeedhiEngine.tileCenter(ladder.start)
    val (er, ec) = SaanpSeedhiEngine.tileCenter(ladder.end)
    val startPt = Offset(sc * cell, sr * cell)
    val endPt = Offset(ec * cell, er * cell)

    val dx = endPt.x - startPt.x
    val dy = endPt.y - startPt.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / dist
    val uy = dy / dist
    // Perpendicular vector for rails
    val px = -uy * (cell * 0.17f)
    val py = ux * (cell * 0.17f)

    val leftStart = Offset(startPt.x + px, startPt.y + py)
    val leftEnd = Offset(endPt.x + px, endPt.y + py)
    val rightStart = Offset(startPt.x - px, startPt.y - py)
    val rightEnd = Offset(endPt.x - px, endPt.y - py)

    val railWidth = cell * 0.10f
    val rungCount = (dist / (cell * 0.55f)).toInt().coerceIn(4, 12)

    // Soft Drop Shadow
    val shadowOffset = Offset(2.5.dp.toPx(), 3.dp.toPx())
    drawLine(Color.Black.copy(alpha = 0.22f), leftStart + shadowOffset, leftEnd + shadowOffset, railWidth, StrokeCap.Round)
    drawLine(Color.Black.copy(alpha = 0.22f), rightStart + shadowOffset, rightEnd + shadowOffset, railWidth, StrokeCap.Round)

    // Rungs
    for (i in 1 until rungCount) {
        val t = i.toFloat() / rungCount.toFloat()
        val rLeft = Offset(leftStart.x + dx * t, leftStart.y + dy * t)
        val rRight = Offset(rightStart.x + dx * t, rightStart.y + dy * t)
        drawLine(LadderWoodShadow, rLeft, rRight, strokeWidth = railWidth * 0.9f, cap = StrokeCap.Round)
        drawLine(LadderWoodHighlight, rLeft, rRight, strokeWidth = railWidth * 0.52f, cap = StrokeCap.Round)
    }

    // Main Wooden Side Rails
    drawLine(LadderWoodShadow, leftStart, leftEnd, strokeWidth = railWidth * 1.15f, cap = StrokeCap.Round)
    drawLine(LadderWoodMain, leftStart, leftEnd, strokeWidth = railWidth * 0.8f, cap = StrokeCap.Round)
    drawLine(LadderWoodHighlight, leftStart, leftEnd, strokeWidth = railWidth * 0.28f, cap = StrokeCap.Round)

    drawLine(LadderWoodShadow, rightStart, rightEnd, strokeWidth = railWidth * 1.15f, cap = StrokeCap.Round)
    drawLine(LadderWoodMain, rightStart, rightEnd, strokeWidth = railWidth * 0.8f, cap = StrokeCap.Round)
    drawLine(LadderWoodHighlight, rightStart, rightEnd, strokeWidth = railWidth * 0.28f, cap = StrokeCap.Round)
}

private fun DrawScope.drawCurvedSnake(snake: SnakeLink, cell: Float) {
    val (hr, hc) = SaanpSeedhiEngine.tileCenter(snake.head)
    val (tr, tc) = SaanpSeedhiEngine.tileCenter(snake.tail)
    val head = Offset(hc * cell, hr * cell)
    val tail = Offset(tc * cell, tr * cell)

    val dx = tail.x - head.x
    val dy = tail.y - head.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / dist
    val ny = dx / dist
    val waveAmp = cell * 0.42f

    val segments = 24
    val bodyPath = Path()
    val spinePoints = mutableListOf<Offset>()
    for (i in 0..segments) {
        val t = i.toFloat() / segments.toFloat()
        val envelope = sin(t * PI).toFloat()
        val wave = sin(t * PI * 3.0).toFloat() * waveAmp * envelope
        val pt = Offset(
            head.x + dx * t + nx * wave,
            head.y + dy * t + ny * wave
        )
        spinePoints.add(pt)
        if (i == 0) bodyPath.moveTo(pt.x, pt.y) else bodyPath.lineTo(pt.x, pt.y)
    }

    val strokeW = cell * 0.24f
    // Shadow
    drawPath(
        path = bodyPath,
        color = Color.Black.copy(alpha = 0.22f),
        style = Stroke(width = strokeW * 1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Main Serpent Body
    drawPath(
        path = bodyPath,
        color = snake.bodyColor,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Spotted Scale Pattern along Spine
    for (i in 3 until segments - 2 step 3) {
        drawCircle(
            color = snake.stripeColor.copy(alpha = 0.85f),
            radius = strokeW * 0.22f,
            center = spinePoints[i]
        )
    }

    // Forked Red Tongue ahead of head
    val angle = atan2(head.y - spinePoints[1].y, head.x - spinePoints[1].x)
    val tongueTip = Offset(
        head.x + cos(angle) * cell * 0.34f,
        head.y + sin(angle) * cell * 0.34f
    )
    drawLine(LudoRed, head, tongueTip, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

    // Serpent Head + Cute Expressive Eyes
    val headRadius = cell * 0.22f
    drawCircle(snake.bodyColor, radius = headRadius, center = head)
    drawCircle(Color.White.copy(alpha = 0.7f), radius = headRadius, center = head, style = Stroke(1.5.dp.toPx()))

    val eyeOffsetFwd = headRadius * 0.25f
    val eyeOffsetSide = headRadius * 0.48f
    val perpX = -sin(angle)
    val perpY = cos(angle)
    val leftEye = Offset(head.x + cos(angle) * eyeOffsetFwd + perpX * eyeOffsetSide, head.y + sin(angle) * eyeOffsetFwd + perpY * eyeOffsetSide)
    val rightEye = Offset(head.x + cos(angle) * eyeOffsetFwd - perpX * eyeOffsetSide, head.y + sin(angle) * eyeOffsetFwd - perpY * eyeOffsetSide)

    drawCircle(Color.White, radius = headRadius * 0.32f, center = leftEye)
    drawCircle(Color.White, radius = headRadius * 0.32f, center = rightEye)
    drawCircle(Color.Black, radius = headRadius * 0.16f, center = leftEye)
    drawCircle(Color.Black, radius = headRadius * 0.16f, center = rightEye)
}
