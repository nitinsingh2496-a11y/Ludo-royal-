package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiceSkin
import com.example.data.PawnStyle
import com.example.ui.theme.BoardIvory
import com.example.ui.theme.GoldBand
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBgMid
import com.example.ui.theme.RoyalBlueGlow
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalGridLine
import com.example.ui.theme.RoyalPurpleGlow
import com.example.ui.theme.RoyalSurfaceGlass
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextWhite
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun RoyalBackground(
    modifier: Modifier = Modifier,
    showFloatingPawns: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(RoyalBgCenter, RoyalBgMid, RoyalBgEdge),
                    radius = 1200f
                )
            )
            .drawWithCache {
                val step = 40.dp.toPx()
                val strokeW = 1.dp.toPx()
                val purpleCenter = Offset(size.width * 0.22f, size.height * 0.25f)
                val purpleRadius = (size.width * 0.55f).coerceAtLeast(1f)
                val purpleBrush = Brush.radialGradient(
                    colors = listOf(RoyalPurpleGlow, Color.Transparent),
                    center = purpleCenter,
                    radius = purpleRadius
                )
                val blueCenter = Offset(size.width * 0.80f, size.height * 0.78f)
                val blueRadius = (size.width * 0.6f).coerceAtLeast(1f)
                val blueBrush = Brush.radialGradient(
                    colors = listOf(RoyalBlueGlow, Color.Transparent),
                    center = blueCenter,
                    radius = blueRadius
                )
                onDrawBehind {
                    var x = 0f
                    while (x < size.width) {
                        drawLine(RoyalGridLine, Offset(x, 0f), Offset(x, size.height), strokeWidth = strokeW)
                        x += step
                    }
                    var y = 0f
                    while (y < size.height) {
                        drawLine(RoyalGridLine, Offset(0f, y), Offset(size.width, y), strokeWidth = strokeW)
                        y += step
                    }
                    drawCircle(brush = purpleBrush, center = purpleCenter, radius = purpleRadius)
                    drawCircle(brush = blueBrush, center = blueCenter, radius = blueRadius)
                }
            }
    ) {
        if (showFloatingPawns) {
            FloatingBackgroundPawns()
        }
        content()
    }
}

@Composable
private fun BoxScope.FloatingBackgroundPawns() {
    val infinite = rememberInfiniteTransition(label = "bg_float")
    val float1 = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(6000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "f1"
    )
    val float2 = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(7000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "f2"
    )

    // Top-left Red Pawn
    LudoPawnCanvas(
        color = LudoRed,
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(top = 104.dp, start = 18.dp)
            .graphicsLayer {
                translationY = (-20f * float1.value).dp.toPx()
                rotationZ = 10f * float1.value
                alpha = 0.78f
            }
            .size(48.dp, 60.dp)
    )
    // Top-right Green Pawn
    LudoPawnCanvas(
        color = LudoGreen,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 136.dp, end = 18.dp)
            .graphicsLayer {
                translationY = (20f * float2.value).dp.toPx()
                rotationZ = -12f * float2.value
                alpha = 0.75f
            }
            .size(44.dp, 56.dp)
    )
    // Bottom-left Yellow Pawn
    LudoPawnCanvas(
        color = LudoYellow,
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(bottom = 86.dp, start = 20.dp)
            .graphicsLayer {
                translationY = (-18f * float2.value).dp.toPx()
                rotationZ = 9f * float2.value
                alpha = 0.72f
            }
            .size(44.dp, 55.dp)
    )
    // Bottom-right Blue Pawn
    LudoPawnCanvas(
        color = LudoBlue,
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(bottom = 100.dp, end = 22.dp)
            .graphicsLayer {
                translationY = (20f * float1.value).dp.toPx()
                rotationZ = -11f * float1.value
                alpha = 0.75f
            }
            .size(48.dp, 60.dp)
    )
}

@Composable
fun LudoPawnCanvas(
    color: Color,
    modifier: Modifier = Modifier,
    highlightRing: Boolean = false,
    pawnStyle: PawnStyle = PawnStyle.CLASSIC_PEG
) {
    Canvas(modifier = modifier) {
        drawLudoPawn(
            center = Offset(size.width / 2f, size.height * 0.56f),
            radius = minOf(size.width, size.height) * 0.42f,
            fillColor = color,
            highlightRing = highlightRing,
            pawnStyle = pawnStyle
        )
    }
}

fun DrawScope.drawLudoPawn(
    center: Offset,
    radius: Float,
    fillColor: Color,
    highlightRing: Boolean = false,
    pawnStyle: PawnStyle = PawnStyle.CLASSIC_PEG
) {
    val baseY = center.y + radius * 0.72f
    val headCenter = Offset(center.x, center.y - radius * 0.36f)
    val headRadius = radius * 0.54f
    val outlineColor = if (pawnStyle == PawnStyle.GOLDEN_SHIELD) GoldBright else Color.White

    if (highlightRing) {
        drawCircle(
            color = GoldBorder.copy(alpha = 0.35f),
            radius = radius * 1.25f,
            center = Offset(center.x, center.y + radius * 0.1f)
        )
        drawCircle(
            color = GoldBright,
            radius = radius * 1.08f,
            center = Offset(center.x, center.y + radius * 0.1f),
            style = Stroke(width = (radius * 0.16f).coerceAtLeast(2f))
        )
    }

    // Ground drop shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(center.x - radius * 0.76f, baseY - radius * 0.18f),
        size = Size(radius * 1.52f, radius * 0.46f)
    )

    // Tapered Pawn Body
    val bodyPath = Path().apply {
        moveTo(center.x - radius * 0.62f, baseY)
        cubicTo(
            center.x - radius * 0.60f, center.y + radius * 0.05f,
            center.x - radius * 0.26f, center.y - radius * 0.15f,
            center.x, center.y - radius * 0.15f
        )
        cubicTo(
            center.x + radius * 0.26f, center.y - radius * 0.15f,
            center.x + radius * 0.60f, center.y + radius * 0.05f,
            center.x + radius * 0.62f, baseY
        )
        close()
    }
    drawPath(bodyPath, color = fillColor)
    drawPath(
        bodyPath,
        color = outlineColor,
        style = Stroke(width = (radius * 0.13f).coerceAtLeast(1.8f), join = StrokeJoin.Round)
    )

    // Golden collar & royal chest emblem for GOLDEN_SHIELD style
    if (pawnStyle == PawnStyle.GOLDEN_SHIELD) {
        drawOval(
            color = GoldMid,
            topLeft = Offset(center.x - radius * 0.44f, center.y - radius * 0.06f),
            size = Size(radius * 0.88f, radius * 0.24f)
        )
        drawCircle(
            color = GoldBright,
            radius = radius * 0.17f,
            center = Offset(center.x, center.y + radius * 0.36f)
        )
    }

    // Pawn Head Sphere
    drawCircle(color = fillColor, radius = headRadius, center = headCenter)
    drawCircle(
        color = outlineColor,
        radius = headRadius,
        center = headCenter,
        style = Stroke(width = (radius * 0.13f).coerceAtLeast(1.8f))
    )

    // Glossy Specular Highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = headRadius * 0.34f,
        center = Offset(headCenter.x - headRadius * 0.28f, headCenter.y - headRadius * 0.28f)
    )

    // Decorative Top Crests for Premium Pawn Styles
    when (pawnStyle) {
        PawnStyle.CROWNED_KING -> {
            val crownBaseY = headCenter.y - headRadius * 0.62f
            val cw = headRadius * 0.92f
            val ch = headRadius * 0.68f
            val crown = Path().apply {
                moveTo(headCenter.x - cw * 0.55f, crownBaseY)
                lineTo(headCenter.x - cw * 0.68f, crownBaseY - ch * 0.80f)
                lineTo(headCenter.x - cw * 0.24f, crownBaseY - ch * 0.35f)
                lineTo(headCenter.x, crownBaseY - ch)
                lineTo(headCenter.x + cw * 0.24f, crownBaseY - ch * 0.35f)
                lineTo(headCenter.x + cw * 0.68f, crownBaseY - ch * 0.80f)
                lineTo(headCenter.x + cw * 0.55f, crownBaseY)
                close()
            }
            drawPath(crown, color = GoldMid)
            drawPath(
                crown,
                color = GoldBright,
                style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
            )
            drawCircle(
                color = LudoRed,
                radius = (radius * 0.09f).coerceAtLeast(1.5f),
                center = Offset(headCenter.x, crownBaseY - ch * 0.32f)
            )
        }
        PawnStyle.DIAMOND_GEM -> {
            val gemCenter = Offset(headCenter.x, headCenter.y)
            val gr = headRadius * 0.62f
            val gem = Path().apply {
                moveTo(gemCenter.x, gemCenter.y - gr)
                lineTo(gemCenter.x + gr * 0.78f, gemCenter.y)
                lineTo(gemCenter.x, gemCenter.y + gr)
                lineTo(gemCenter.x - gr * 0.78f, gemCenter.y)
                close()
            }
            drawPath(gem, color = Color(0xFF67E8F9))
            drawPath(
                gem,
                color = Color.White,
                style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = gr * 0.22f,
                center = Offset(gemCenter.x - gr * 0.18f, gemCenter.y - gr * 0.22f)
            )
        }
        PawnStyle.CLASSIC_PEG, PawnStyle.GOLDEN_SHIELD -> Unit
    }
}

@Composable
fun FloatingRoyalCrown(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "crown")
    val phase = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "crown_float"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            translationY = (-7f * phase.value).dp.toPx()
            rotationZ = -4f + 8f * phase.value
        }
    ) {
        val w = size.width
        val h = size.height

        // Soft golden halo glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldMid.copy(alpha = 0.42f), Color.Transparent)
            ),
            radius = w * 0.68f,
            center = Offset(w * 0.5f, h * 0.52f)
        )

        val crownPath = Path().apply {
            moveTo(w * 0.13f, h * 0.72f)
            lineTo(w * 0.07f, h * 0.28f)
            lineTo(w * 0.31f, h * 0.47f)
            lineTo(w * 0.50f, h * 0.16f)
            lineTo(w * 0.69f, h * 0.47f)
            lineTo(w * 0.93f, h * 0.28f)
            lineTo(w * 0.87f, h * 0.72f)
            close()
        }

        drawPath(
            path = crownPath,
            brush = Brush.verticalGradient(listOf(GoldBright, GoldMid, GoldDeep))
        )
        drawPath(
            path = crownPath,
            color = GoldBright,
            style = Stroke(width = w * 0.04f, join = StrokeJoin.Round, cap = StrokeCap.Round)
        )

        // Base band
        drawRoundRect(
            color = GoldBand,
            topLeft = Offset(w * 0.13f, h * 0.75f),
            size = Size(w * 0.74f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )
        drawRoundRect(
            color = GoldBorder,
            topLeft = Offset(w * 0.13f, h * 0.75f),
            size = Size(w * 0.74f, h * 0.11f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
            style = Stroke(width = w * 0.025f)
        )

        // Crown Jewels
        drawCircle(LudoRed, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.13f))
        drawCircle(LudoBlue, radius = w * 0.048f, center = Offset(w * 0.07f, h * 0.25f))
        drawCircle(LudoGreen, radius = w * 0.048f, center = Offset(w * 0.93f, h * 0.25f))
        drawCircle(LudoRed, radius = w * 0.062f, center = Offset(w * 0.50f, h * 0.54f))
        drawCircle(Color.White.copy(alpha = 0.6f), radius = w * 0.02f, center = Offset(w * 0.485f, h * 0.525f))
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(RoyalSurfaceGlass)
            .border(1.5.dp, RoyalBorderLight, shape),
        content = content
    )
}

@Composable
fun Royal3DButton(
    onClick: () -> Unit,
    gradientColors: List<Color>,
    ledgeColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 18.dp,
    ledgeDepth: Dp = 6.dp,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (isPressed && enabled) ledgeDepth - 2.dp else 0.dp,
        animationSpec = spring(stiffness = 600f),
        label = "btn_3d_press"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = if (testTag != null) modifier.testTag(testTag) else modifier

    Box(
        modifier = baseModifier
            .alpha(if (enabled) 1f else 0.55f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(bottom = ledgeDepth)
    ) {
        // Solid 3D bottom ledge
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = ledgeDepth)
                .clip(shape)
                .background(ledgeColor)
        )
        // Main glossy face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.linearGradient(gradientColors))
                .border(1.5.dp, Color.White.copy(alpha = 0.34f), shape)
        ) {
            // Glossy top 45% specular sheen matching .btn-3d::after
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.32f), Color.Transparent)
                        )
                    )
            )
            content()
        }
    }
}

@Composable
fun Royal3DDice(
    value: Int,
    isRolling: Boolean,
    canRoll: Boolean,
    accentColor: Color,
    onRoll: () -> Unit,
    modifier: Modifier = Modifier,
    diceSkin: DiceSkin = DiceSkin.CLASSIC_IVORY
) {
    val shakeDeg = if (isRolling) {
        val infinite = rememberInfiniteTransition(label = "dice_shake_anim")
        infinite.animateFloat(
            initialValue = -16f,
            targetValue = 16f,
            animationSpec = infiniteRepeatable(
                tween(110, easing = LinearEasing),
                RepeatMode.Reverse
            ),
            label = "dice_shake"
        ).value
    } else 0f

    val pulseScale = if (!isRolling && canRoll) {
        val infinite = rememberInfiniteTransition(label = "dice_pulse_anim")
        infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                tween(650, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "dice_pulse"
        ).value
    } else if (isRolling) 1.12f else 0.96f

    Box(
        modifier = modifier
            .size(66.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
                rotationZ = shakeDeg
            }
            .shadow(if (canRoll) 14.dp else 6.dp, RoundedCornerShape(16.dp), ambientColor = accentColor, spotColor = accentColor)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.linearGradient(colors = diceSkin.faceColors)
            )
            .border(
                width = if (canRoll) 3.dp else 2.dp,
                color = if (canRoll) diceSkin.borderColor else accentColor.copy(alpha = 0.7f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("royal_dice_button")
            .clickable(enabled = canRoll, role = Role.Button, onClick = onRoll),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
            val w = size.width
            val h = size.height
            val r = w * 0.115f
            val pipColor = if (value == 6) diceSkin.sixPipColor else diceSkin.pipColor

            val tl = Offset(w * 0.2f, h * 0.2f)
            val tr = Offset(w * 0.8f, h * 0.2f)
            val ml = Offset(w * 0.2f, h * 0.5f)
            val mc = Offset(w * 0.5f, h * 0.5f)
            val mr = Offset(w * 0.8f, h * 0.5f)
            val bl = Offset(w * 0.2f, h * 0.8f)
            val br = Offset(w * 0.8f, h * 0.8f)

            val pips = when (value) {
                1 -> listOf(mc)
                2 -> listOf(tl, br)
                3 -> listOf(tl, mc, br)
                4 -> listOf(tl, tr, bl, br)
                5 -> listOf(tl, tr, mc, bl, br)
                else -> listOf(tl, tr, ml, mr, bl, br)
            }
            pips.forEach { pt ->
                drawCircle(color = pipColor, radius = r, center = pt)
            }
        }
    }
}

@Composable
fun QuickReactionBar(
    onReact: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val emojis = remember { listOf("😂", "🔥", "👑", "😎", "👏", "😱") }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(RoyalSurfaceGlass)
            .border(1.dp, RoyalBorderLight, CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.forEach { emoji ->
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .clickable(onClick = { onReact(emoji) }),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier
) {
    data class ConfettiParticle(
        val xFraction: Float,
        val speed: Float,
        val delayPhase: Float,
        val color: Color,
        val sizeDp: Float
    )

    val particles = remember {
        val palette = listOf(GoldMid, LudoRed, LudoGreen, LudoBlue, Color(0xFFD946EF), Color.White)
        List(44) { idx ->
            ConfettiParticle(
                xFraction = Random(idx * 31 + 7).nextFloat(),
                speed = 0.7f + Random(idx * 17).nextFloat() * 0.7f,
                delayPhase = Random(idx * 13).nextFloat(),
                color = palette[idx % palette.size],
                sizeDp = 6f + Random(idx * 19).nextFloat() * 6f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "confetti")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "confetti_fall"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val t = (progress * p.speed + p.delayPhase) % 1f
            val x = p.xFraction * size.width + sin(t * 2f * PI.toFloat() * 3f) * 24f
            val y = t * (size.height + 60f) - 30f
            val sz = p.sizeDp.dp.toPx()
            drawRoundRect(
                color = p.color.copy(alpha = (1f - t * 0.45f).coerceIn(0f, 1f)),
                topLeft = Offset(x, y),
                size = Size(sz, sz * 1.4f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
    }
}

@Composable
fun formatCoins(coins: Int): String {
    return "%,d".format(coins)
}
