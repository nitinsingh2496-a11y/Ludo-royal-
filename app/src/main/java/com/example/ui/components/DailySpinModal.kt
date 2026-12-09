package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.PlayerProfile
import com.example.data.SoundEffectsManager
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.ActionGreenLedge
import com.example.ui.theme.ActionGreenLight
import com.example.ui.theme.CardPurpleDark
import com.example.ui.theme.CardPurpleLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.SpinAmberDark
import com.example.ui.theme.SpinAmberLedge
import com.example.ui.theme.SpinAmberLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class WheelSlice(val coins: Int, val label: String, val color: Color)

@Composable
fun DailySpinModal(
    profile: PlayerProfile,
    currentDay: Long,
    soundManager: SoundEffectsManager,
    isAdLoading: Boolean,
    onDismiss: () -> Unit,
    onSpinReward: (Int) -> Unit,
    onClaimChest: () -> Unit,
    onWatchAdForCoins: () -> Unit
) {
    val slices = remember {
        listOf(
            WheelSlice(250, "250", LudoRed),
            WheelSlice(500, "500", LudoBlue),
            WheelSlice(1000, "1K", CardPurpleLight),
            WheelSlice(150, "150", LudoGreen),
            WheelSlice(2500, "2.5K", GoldDeep),
            WheelSlice(300, "300", LudoYellowDark),
            WheelSlice(750, "750", CardPurpleDark),
            WheelSlice(5000, "5K!", Color(0xFFE11D48))
        )
    }

    val spinsLeft = profile.effectiveSpinsLeft(currentDay)
    val chestClaimed = profile.isChestClaimedToday(currentDay)
    val wheelRotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWonCoins by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    Dialog(
        onDismissRequest = { if (!isSpinning) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(RoyalBgCenter)
                .border(2.dp, GoldMid.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
        ) {
            if (lastWonCoins > 0) {
                ConfettiOverlay(modifier = Modifier.matchParentSize())
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.daily_spin_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = GoldMid
                        )
                        Text(
                            text = "$spinsLeft of 3 free spins left today",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = { if (!isSpinning) onDismiss() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextWhite
                        )
                    }
                }

                // Spin Wheel with Golden Pointer
                Box(
                    modifier = Modifier.size(246.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Rotating Wheel
                    Canvas(
                        modifier = Modifier
                            .size(230.dp)
                            .rotate(wheelRotation.value)
                    ) {
                        val sweep = 360f / slices.size
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        slices.forEachIndexed { idx, slice ->
                            val startAngle = -90f + idx * sweep - sweep / 2f
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height)
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.35f),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = true,
                                style = Stroke(width = 2.dp.toPx())
                            )

                            // Slice Text Label
                            val midRad = ((startAngle + sweep / 2f) * PI / 180.0).toFloat()
                            val tx = center.x + cos(midRad) * radius * 0.65f
                            val ty = center.y + sin(midRad) * radius * 0.65f
                            drawContext.canvas.nativeCanvas.apply {
                                val paint = android.graphics.Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textSize = 14.sp.toPx()
                                    isFakeBoldText = true
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
                                }
                                drawText(slice.label, tx, ty + 5.dp.toPx(), paint)
                            }
                        }

                        // Outer Gold Rim + Studs
                        drawCircle(
                            color = GoldMid,
                            radius = radius - 3.dp.toPx(),
                            style = Stroke(width = 7.dp.toPx())
                        )
                        repeat(16) { i ->
                            val angle = (i * 22.5f * PI / 180.0).toFloat()
                            val sx = center.x + cos(angle) * (radius - 3.dp.toPx())
                            val sy = center.y + sin(angle) * (radius - 3.dp.toPx())
                            drawCircle(
                                color = if (i % 2 == 0) GoldBright else Color.White,
                                radius = 3.dp.toPx(),
                                center = Offset(sx, sy)
                            )
                        }
                    }

                    // Center Golden Hub
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldMid)
                            .border(3.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "👑", fontSize = 22.sp)
                    }

                    // Top Pointer Triangle
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(28.dp)
                    ) {
                        val p = Path().apply {
                            moveTo(size.width / 2f, size.height)
                            lineTo(0f, 2.dp.toPx())
                            lineTo(size.width, 2.dp.toPx())
                            close()
                        }
                        drawPath(p, color = GoldBright)
                        drawPath(p, color = RoyalBgEdge, style = Stroke(width = 2.dp.toPx()))
                    }
                }

                if (lastWonCoins > 0) {
                    Text(
                        text = "🎉 You won +${formatCoins(lastWonCoins)} Coins!",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright,
                        textAlign = TextAlign.Center
                    )
                }

                // Spin Button
                Royal3DButton(
                    onClick = {
                        if (isSpinning || spinsLeft <= 0) return@Royal3DButton
                        isSpinning = true
                        lastWonCoins = 0
                        val winnerIdx = Random.nextInt(slices.size)
                        val sweep = 360f / slices.size
                        // Compute target angle so winnerIdx lands directly under top pointer (0 deg)
                        val currentMod = ((wheelRotation.value % 360f) + 360f) % 360f
                        val desiredMod = ((360f - winnerIdx * sweep) % 360f + 360f) % 360f
                        val deltaToDesired = (desiredMod - currentMod + 360f) % 360f
                        val targetAngle = wheelRotation.value + 360f * 5f + deltaToDesired

                        scope.launch {
                            soundManager.playWheelTick()
                            wheelRotation.animateTo(
                                targetValue = targetAngle,
                                animationSpec = tween(
                                    durationMillis = 3600,
                                    easing = CubicBezierEasing(0.17f, 0.67f, 0.12f, 0.99f)
                                )
                            )
                            val prize = slices[winnerIdx].coins
                            lastWonCoins = prize
                            isSpinning = false
                            onSpinReward(prize)
                        }
                    },
                    gradientColors = listOf(SpinAmberLight, SpinAmberDark),
                    ledgeColor = SpinAmberLedge,
                    enabled = !isSpinning && spinsLeft > 0,
                    testTag = "spin_wheel_action_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSpinning) "SPINNING..." else if (spinsLeft > 0) stringResource(R.string.spin_now) else "COME BACK TOMORROW",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 14.dp)
                    )
                }

                // Watch Ad to Collect +500 Coins Anytime
                Royal3DButton(
                    onClick = onWatchAdForCoins,
                    gradientColors = listOf(Color(0xFF7C3AED), Color(0xFF5B21B6)),
                    ledgeColor = Color(0xFF3B0764),
                    enabled = !isSpinning && !isAdLoading,
                    testTag = "modal_watch_ad_coins_button",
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
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (isAdLoading) stringResource(R.string.watch_ad_loading)
                            else stringResource(R.string.watch_ad_collect_coins),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }

                // Daily Free Bonus Chest Button (Watch Ad & Claim)
                Royal3DButton(
                    onClick = onClaimChest,
                    gradientColors = listOf(ActionGreenLight, ActionGreenDark),
                    ledgeColor = ActionGreenLedge,
                    enabled = !chestClaimed && !isSpinning && !isAdLoading,
                    testTag = "claim_daily_chest_button",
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
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (chestClaimed) stringResource(R.string.claimed_today)
                            else "Watch Ad • ${stringResource(R.string.claim_daily_chest)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
