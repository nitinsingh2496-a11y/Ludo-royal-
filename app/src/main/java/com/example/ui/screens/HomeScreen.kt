package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfile
import com.example.game.GameModeType
import com.example.ui.components.FloatingRoyalCrown
import com.example.ui.components.GlassPanel
import com.example.ui.components.Royal3DButton
import com.example.ui.components.RoyalBackground
import com.example.ui.components.formatCoins
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.CardPurpleDark
import com.example.ui.theme.CardPurpleLedge
import com.example.ui.theme.CardPurpleLight
import com.example.ui.theme.CyanTint
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.GoldShadow
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLedge
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLedge
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLedge
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.SpinAmberDark
import com.example.ui.theme.SpinAmberLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.viewmodel.AuthUiState

@OptIn(ExperimentalTextApi::class)
@Composable
fun HomeScreen(
    profile: PlayerProfile,
    authState: AuthUiState,
    currentEpochDay: Long,
    claimableQuestsCount: Int,
    cupCurrentRound: Int = 1,
    unlockedTrophiesCount: Int = 0,
    totalTrophiesCount: Int = 7,
    snackbarMessage: String?,
    isAdLoading: Boolean,
    onClearSnackbar: () -> Unit,
    onSelectMode: (GameModeType) -> Unit,
    onOpenDailySpin: () -> Unit,
    onOpenQuests: () -> Unit,
    onOpenCup: () -> Unit = {},
    onOpenTrophies: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenShop: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onWatchAdForCoins: () -> Unit
) {
    val isSignedIn = authState.isSignedIn
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        if (snackbarMessage != null) {
            snackbarHostState.showSnackbar(snackbarMessage)
            onClearSnackbar()
        }
    }

    val spinsLeft = profile.effectiveSpinsLeft(currentEpochDay)

    RoyalBackground(showFloatingPawns = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .widthIn(max = 540.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // ==================== TOP HEADER BAR ====================
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Profile Pill
                    GlassPanel(
                        cornerRadius = 50.dp,
                        modifier = Modifier
                            .testTag("profile_header_pill")
                            .clickable(onClick = onOpenSettings)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 5.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(40.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(GoldMid, GoldDeep)))
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = profile.avatar, fontSize = 18.sp)
                                }
                                Text(
                                    text = "Lvl ${profile.level}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(LudoGreen)
                                        .border(1.dp, Color.White, CircleShape)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 88.dp)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = if (isSignedIn) "☁️ ${profile.rankTitle}" else profile.rankTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldBright
                                    )
                                }
                            }
                        }
                    }

                    // Coins + Shop + Spin + Settings
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Coins Counter (opens Royal Shop)
                        GlassPanel(
                            cornerRadius = 50.dp,
                            modifier = Modifier
                                .testTag("coins_pill_button")
                                .clickable(onClick = onOpenShop)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(GoldMid)
                                        .border(1.dp, GoldBright, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("🪙", fontSize = 10.sp)
                                }
                                Text(
                                    text = formatCoins(profile.coins),
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                    color = GoldBright,
                                    maxLines = 1
                                )
                            }
                        }

                        // Royal Shop Quick Button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(GoldBright, GoldDeep)))
                                .border(1.5.dp, Color.White, CircleShape)
                                .testTag("shop_header_button")
                                .clickable(onClick = onOpenShop),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = stringResource(R.string.cd_royal_shop),
                                tint = RoyalBgEdge,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Daily Spin Button
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(SpinAmberLight, SpinAmberDark)))
                                .border(1.5.dp, GoldBorder, CircleShape)
                                .testTag("daily_spin_header_button")
                                .clickable(onClick = onOpenDailySpin),
                            contentAlignment = Alignment.Center
                        ) {
                            SpinningStarsIcon()
                        }

                        // Settings Button
                        GlassPanel(
                            cornerRadius = 50.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("settings_header_button")
                                .clickable(onClick = onOpenSettings)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = TextWhite,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(20.dp)
                            )
                        }
                    }
                }

                // ==================== SCROLLABLE HERO & MODE CARDS ====================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Hero Crown + 3D Title
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        FloatingRoyalCrown(modifier = Modifier.size(62.dp))

                        Box(contentAlignment = Alignment.Center) {
                            // 3D Extruded Shadow Layer
                            Text(
                                text = stringResource(R.string.hero_title),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    color = GoldShadow
                                ),
                                modifier = Modifier.offset(y = 4.dp)
                            )
                            // Golden Gradient Top Layer
                            Text(
                                text = stringResource(R.string.hero_title),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(GoldBright, GoldMid, GoldDeep)
                                    )
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.11f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "✨ ${stringResource(R.string.hero_subtitle).uppercase()} ✨",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.4.sp,
                                    brush = Brush.verticalGradient(listOf(Color.White, CyanTint))
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // ==================== 4 GLOSSY 3D GAME MODE CARDS ====================
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Mode 1: Pass & Play (Red)
                        GameModeCard(
                            title = stringResource(R.string.mode_pass_and_play),
                            subtitle = stringResource(R.string.mode_pass_and_play_desc),
                            rightBadge = stringResource(R.string.badge_2_4p),
                            gradientColors = listOf(LudoRedLight, LudoRedDark),
                            ledgeColor = LudoRedLedge,
                            testTag = "mode_pass_and_play",
                            iconContent = { Text("🎲", fontSize = 26.sp) },
                            onClick = { onSelectMode(GameModeType.PASS_AND_PLAY) }
                        )

                        // Mode 2: Saanp Seedhi (Purple)
                        GameModeCard(
                            title = stringResource(R.string.mode_saanp_seedhi),
                            subtitle = stringResource(R.string.mode_saanp_seedhi_desc),
                            pillTag = stringResource(R.string.badge_new),
                            rightBadge = stringResource(R.string.badge_2_4p),
                            gradientColors = listOf(CardPurpleLight, CardPurpleDark),
                            ledgeColor = CardPurpleLedge,
                            testTag = "mode_saanp_seedhi",
                            iconContent = { Text("🐍🪜", fontSize = 22.sp) },
                            onClick = { onSelectMode(GameModeType.SAANP_SEEDHI) }
                        )

                        // Mode 3: vs Computer (Green)
                        GameModeCard(
                            title = stringResource(R.string.mode_vs_computer),
                            subtitle = stringResource(R.string.mode_vs_computer_desc),
                            rightBadge = stringResource(R.string.badge_solo),
                            gradientColors = listOf(LudoGreenLight, LudoGreenDark),
                            ledgeColor = LudoGreenLedge,
                            testTag = "mode_vs_computer",
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Rounded.SmartToy,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            onClick = { onSelectMode(GameModeType.VS_COMPUTER) }
                        )

                        // Mode 4: Royal Arena Quick Blitz (Blue)
                        GameModeCard(
                            title = stringResource(R.string.mode_royal_arena),
                            subtitle = stringResource(R.string.mode_royal_arena_desc),
                            pillTag = stringResource(R.string.badge_blitz),
                            pulsePill = true,
                            rightBadge = "2x-4x 🪙",
                            gradientColors = listOf(LudoBlueLight, LudoBlueDark),
                            ledgeColor = LudoBlueLedge,
                            testTag = "mode_royal_arena",
                            iconContent = {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            onClick = { onSelectMode(GameModeType.ROYAL_ARENA) }
                        )

                        // Mode 5: Royal Cup 3-Round Tournament (Gold)
                        GameModeCard(
                            title = stringResource(R.string.mode_royal_cup),
                            subtitle = stringResource(R.string.mode_royal_cup_desc),
                            pillTag = stringResource(R.string.badge_cup),
                            pulsePill = true,
                            rightBadge = "R$cupCurrentRound/3",
                            gradientColors = listOf(SpinAmberLight, GoldDeep),
                            ledgeColor = GoldShadow,
                            testTag = "mode_royal_cup",
                            iconContent = { Text("🏆", fontSize = 26.sp) },
                            onClick = onOpenCup
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Trophies & Badges Room Card
                    GlassPanel(
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("home_open_royal_trophies")
                            .clickable(onClick = onOpenTrophies)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(GoldBright, GoldDeep)))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.EmojiEvents,
                                        contentDescription = stringResource(R.string.cd_royal_trophies),
                                        tint = RoyalBgEdge,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.royal_trophies_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = GoldBright
                                    )
                                    Text(
                                        text = stringResource(R.string.royal_trophies_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "$unlockedTrophiesCount/$totalTrophiesCount ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = RoyalBgEdge,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(GoldBright, GoldMid)))
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Daily Quests & 7-Day Royal Streak Card
                    GlassPanel(
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("home_open_royal_quests")
                            .clickable(onClick = onOpenQuests)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(SpinAmberLight, SpinAmberDark)))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = stringResource(R.string.cd_royal_quests),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.royal_quests_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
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

                            Text(
                                text = if (claimableQuestsCount > 0) "$claimableQuestsCount CLAIM!" else "GO ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (claimableQuestsCount > 0) Color.White else RoyalBgEdge,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (claimableQuestsCount > 0) {
                                            Brush.horizontalGradient(listOf(LudoGreenLight, LudoGreenDark))
                                        } else {
                                            Brush.horizontalGradient(listOf(GoldBright, GoldMid))
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Royal Shop Card — Spend Collected Coins on Dice, Boards, Pawns & Avatars
                    GlassPanel(
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("home_open_royal_shop")
                            .clickable(onClick = onOpenShop)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(GoldBright, GoldDeep)))
                                        .border(1.5.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = stringResource(R.string.cd_royal_shop),
                                        tint = RoyalBgEdge,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = stringResource(R.string.royal_shop_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = GoldBright
                                    )
                                    Text(
                                        text = stringResource(R.string.royal_shop_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "SHOP ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = RoyalBgEdge,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(GoldBright, GoldMid)))
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // Watch Ad to Collect Free Coins
                    GlassPanel(
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = "Free Coin Collection",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                        color = GoldBright
                                    )
                                    Text(
                                        text = "Watch a short ad & collect +500 Coins",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Button(
                                onClick = onWatchAdForCoins,
                                enabled = !isAdLoading,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SpinAmberDark,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_watch_ad_coins_button")
                            ) {
                                if (isAdLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.watch_ad_loading),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                } else {
                                    Text(
                                        text = "+500 🪙",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            }
                        }
                    }

                    // Direct Start Menu Login / Cloud Account Option
                    GlassPanel(
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = if (isSignedIn) LudoGreen else GoldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = if (isSignedIn) "Cloud Synced" else "Save Progress & Ranks",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                        color = if (isSignedIn) LudoGreen else TextWhite
                                    )
                                    Text(
                                        text = if (isSignedIn) {
                                            authState.email ?: authState.displayName ?: "Google Account Connected"
                                        } else {
                                            "Play offline or login anytime"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!isSignedIn) {
                                Button(
                                    onClick = onSignInWithGoogle,
                                    enabled = !authState.isSigningIn,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LudoBlueDark,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("start_menu_login_button")
                                ) {
                                    if (authState.isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Signing in...",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    } else {
                                        Text(
                                            text = "Login",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "SYNCED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(LudoGreen)
                                        .clickable(onClick = onOpenSettings)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Bottom Career & Cloud Leaderboard Quick Strip
                    GlassPanel(
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .testTag("open_leaderboard_strip")
                            .clickable(onClick = onOpenLeaderboard)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FooterStat("🏆 Wins", "${profile.totalWins}")
                            FooterStat("⚔️ Captures", "${profile.tokensCaptured}")
                            FooterStat("🎡 Spins", "$spinsLeft / 3")
                            Text(
                                text = "RANKS ›",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = RoyalBgEdge,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(GoldMid)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Powered by Preeti subtle signature
                    Text(
                        text = "✨ ${stringResource(R.string.powered_by_preeti)} ✨",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = GoldBright.copy(alpha = 0.78f),
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun GameModeCard(
    title: String,
    subtitle: String,
    rightBadge: String,
    gradientColors: List<Color>,
    ledgeColor: Color,
    testTag: String,
    iconContent: @Composable () -> Unit,
    pillTag: String? = null,
    pulsePill: Boolean = false,
    onClick: () -> Unit
) {
    Royal3DButton(
        onClick = onClick,
        gradientColors = gradientColors,
        ledgeColor = ledgeColor,
        cornerRadius = 20.dp,
        ledgeDepth = 6.dp,
        testTag = testTag,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                iconContent()
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pillTag != null) {
                        ModeBadgePill(text = pillTag, pulse = pulsePill)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = rightBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.26f))
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun SpinningStarsIcon() {
    val infinite = rememberInfiniteTransition(label = "wheel_icon_anim")
    val spinDeg = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "wheel_icon_spin"
    )
    Icon(
        imageVector = Icons.Rounded.Stars,
        contentDescription = stringResource(R.string.cd_daily_spin),
        tint = GoldBright,
        modifier = Modifier
            .size(22.dp)
            .graphicsLayer { rotationZ = spinDeg.value }
    )
}

@Composable
private fun ModeBadgePill(text: String, pulse: Boolean) {
    val pillModifier = if (pulse) {
        val infinite = rememberInfiniteTransition(label = "badge_pulse_anim")
        val animAlpha = infinite.animateFloat(
            initialValue = 0.72f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
            label = "badge_pulse"
        )
        Modifier.graphicsLayer { alpha = animAlpha.value }
    } else {
        Modifier
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
        color = RoyalBgEdge,
        modifier = pillModifier
            .clip(CircleShape)
            .background(GoldBorder)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun FooterStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = GoldBright
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
    }
}
