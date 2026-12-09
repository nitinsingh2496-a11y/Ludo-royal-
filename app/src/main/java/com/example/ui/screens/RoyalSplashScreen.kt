package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.FloatingRoyalCrown
import com.example.ui.components.RoyalBackground
import com.example.ui.theme.CyanTint
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.RoyalSurfaceGlass
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalTextApi::class)
@Composable
fun RoyalSplashScreen(
    onFinished: () -> Unit
) {
    val scale = remember { Animatable(0.75f) }
    val alpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            alpha.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))
        }
        launch {
            progress.animateTo(1f, animationSpec = tween(1850, easing = LinearEasing))
        }
        delay(2000L)
        onFinished()
    }

    RoyalBackground(showFloatingPawns = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("royal_splash_screen")
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onFinished
                )
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            // Center Royal Logo
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        val s = scale.value
                        scaleX = s
                        scaleY = s
                        this.alpha = alpha.value
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                FloatingRoyalCrown(modifier = Modifier.size(92.dp))
                Spacer(modifier = Modifier.height(8.dp))

                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 46.sp,
                            color = GoldShadow
                        ),
                        modifier = Modifier.offset(y = 5.dp)
                    )
                    Text(
                        text = stringResource(R.string.hero_title),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 46.sp,
                            brush = Brush.verticalGradient(listOf(GoldBright, GoldMid, GoldDeep))
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "✨ ${stringResource(R.string.hero_subtitle).uppercase()} ✨",
                        style = MaterialTheme.typography.labelMedium.copy(
                            letterSpacing = 1.5.sp,
                            brush = Brush.verticalGradient(listOf(Color.White, CyanTint))
                        )
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                LinearProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier
                        .width(180.dp)
                        .height(6.dp)
                        .clip(CircleShape),
                    color = GoldMid,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
            }

            // Bottom "Powered by Preeti" Branding Badge
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
                    .graphicsLayer { this.alpha = alpha.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(RoyalSurfaceGlass)
                        .border(1.5.dp, GoldMid.copy(alpha = 0.65f), RoundedCornerShape(50.dp))
                        .padding(horizontal = 22.dp, vertical = 9.dp)
                        .testTag("powered_by_preeti_badge")
                ) {
                    Text(
                        text = "✨ ${stringResource(R.string.powered_by_preeti)} ✨",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            brush = Brush.horizontalGradient(listOf(GoldBright, GoldMid, Color.White))
                        )
                    )
                }
                Text(
                    text = "Tap anywhere to continue",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}
