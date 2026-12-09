package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BoardTheme
import com.example.data.DiceSkin
import com.example.data.PawnStyle
import com.example.data.PlayerProfile
import com.example.data.RoyalAvatarItem
import com.example.data.RoyalShopCatalog
import com.example.data.ShopCategory
import com.example.data.ShopInventory
import com.example.ui.theme.ActionGreenDark
import com.example.ui.theme.ActionGreenLedge
import com.example.ui.theme.ActionGreenLight
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLedge
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.RoyalBgCenter
import com.example.ui.theme.RoyalBgEdge
import com.example.ui.theme.RoyalBorderLight
import com.example.ui.theme.RoyalSurfaceGlass
import com.example.ui.theme.SpinAmberDark
import com.example.ui.theme.SpinAmberLedge
import com.example.ui.theme.SpinAmberLight
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite

@Composable
fun RoyalShopModal(
    profile: PlayerProfile,
    inventory: ShopInventory,
    isAdLoading: Boolean,
    onDismiss: () -> Unit,
    onSelectDice: (DiceSkin) -> Unit,
    onSelectBoard: (BoardTheme) -> Unit,
    onSelectPawn: (PawnStyle) -> Unit,
    onSelectAvatar: (RoyalAvatarItem) -> Unit,
    onWatchAdForCoins: () -> Unit
) {
    var selectedCategory by rememberSaveable { mutableStateOf(ShopCategory.DICE) }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(listOf(RoyalBgCenter, RoyalBgEdge))
                )
                .border(2.dp, GoldMid.copy(alpha = 0.75f), RoundedCornerShape(28.dp))
                .padding(16.dp)
        ) {
            // ==================== TOP HEADER ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(GoldBright, GoldDeep)))
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = RoyalBgEdge,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.royal_shop_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldBright
                        )
                        Text(
                            text = "Customize your Royal look",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Live Coin Balance Pill
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(RoyalSurfaceGlass)
                            .border(1.5.dp, GoldMid, CircleShape)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("🪙", fontSize = 14.sp)
                        Text(
                            text = formatCoins(profile.coins),
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("shop_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextWhite
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==================== QUICK FREE COINS BAR ====================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(RoyalSurfaceGlass)
                    .border(1.dp, GoldMid.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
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
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Need more coins? Watch a short ad!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onWatchAdForCoins,
                    enabled = !isAdLoading,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SpinAmberDark,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(38.dp)
                        .testTag("shop_watch_ad_button")
                ) {
                    if (isAdLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "+500 🪙",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ==================== CATEGORY TABS ====================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ShopCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) Brush.verticalGradient(listOf(GoldBright, GoldDeep))
                                else Brush.verticalGradient(listOf(RoyalSurfaceGlass, RoyalSurfaceGlass))
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) Color.White else RoyalBorderLight,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("shop_tab_${category.name.lowercase()}")
                            .clickable { selectedCategory = category },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = category.icon, fontSize = 15.sp)
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = if (isSelected) RoyalBgEdge else TextWhite,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ==================== ITEM GRID ====================
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                when (selectedCategory) {
                    ShopCategory.DICE -> {
                        items(DiceSkin.entries, key = { it.id }) { skin ->
                            val owned = inventory.isOwned(skin.id, skin.priceCoins)
                            val equipped = inventory.equippedDiceSkin == skin
                            ShopItemCard(
                                title = skin.title,
                                subtitle = skin.subtitle,
                                priceCoins = skin.priceCoins,
                                isOwned = owned,
                                isEquipped = equipped,
                                canAfford = profile.coins >= skin.priceCoins,
                                testTag = "shop_item_${skin.id}",
                                onAction = { onSelectDice(skin) },
                                preview = {
                                    DiceSkinPreview(skin = skin)
                                }
                            )
                        }
                    }

                    ShopCategory.BOARD -> {
                        items(BoardTheme.entries, key = { it.id }) { theme ->
                            val owned = inventory.isOwned(theme.id, theme.priceCoins)
                            val equipped = inventory.equippedBoardTheme == theme
                            ShopItemCard(
                                title = theme.title,
                                subtitle = theme.subtitle,
                                priceCoins = theme.priceCoins,
                                isOwned = owned,
                                isEquipped = equipped,
                                canAfford = profile.coins >= theme.priceCoins,
                                testTag = "shop_item_${theme.id}",
                                onAction = { onSelectBoard(theme) },
                                preview = {
                                    BoardThemePreview(theme = theme)
                                }
                            )
                        }
                    }

                    ShopCategory.PAWN -> {
                        items(PawnStyle.entries, key = { it.id }) { style ->
                            val owned = inventory.isOwned(style.id, style.priceCoins)
                            val equipped = inventory.equippedPawnStyle == style
                            ShopItemCard(
                                title = style.title,
                                subtitle = style.subtitle,
                                priceCoins = style.priceCoins,
                                isOwned = owned,
                                isEquipped = equipped,
                                canAfford = profile.coins >= style.priceCoins,
                                testTag = "shop_item_${style.id}",
                                onAction = { onSelectPawn(style) },
                                preview = {
                                    LudoPawnCanvas(
                                        color = profile.preferredColor.primary,
                                        pawnStyle = style,
                                        modifier = Modifier.size(58.dp, 68.dp)
                                    )
                                }
                            )
                        }
                    }

                    ShopCategory.AVATAR -> {
                        items(RoyalShopCatalog.avatars, key = { it.id }) { item ->
                            val owned = inventory.isOwned(item.id, item.priceCoins)
                            val equipped = profile.avatar == item.emoji
                            ShopItemCard(
                                title = item.title,
                                subtitle = item.subtitle,
                                priceCoins = item.priceCoins,
                                isOwned = owned,
                                isEquipped = equipped,
                                canAfford = profile.coins >= item.priceCoins,
                                testTag = "shop_item_${item.id}",
                                onAction = { onSelectAvatar(item) },
                                preview = {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(GoldBright, GoldMid, GoldDeep)
                                                )
                                            )
                                            .border(2.5.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = item.emoji, fontSize = 32.sp)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    title: String,
    subtitle: String,
    priceCoins: Int,
    isOwned: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    testTag: String,
    onAction: () -> Unit,
    preview: @Composable () -> Unit
) {
    val cardBorder = when {
        isEquipped -> LudoGreen
        isOwned -> GoldMid.copy(alpha = 0.65f)
        else -> RoyalBorderLight
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RoyalSurfaceGlass)
            .border(if (isEquipped) 2.dp else 1.2.dp, cardBorder, RoundedCornerShape(20.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Preview Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center
        ) {
            preview()

            if (isEquipped) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Equipped",
                    tint = LudoGreen,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                )
            } else if (!isOwned) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Locked",
                    tint = GoldBright.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = TextWhite,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        when {
            isEquipped -> {
                Royal3DButton(
                    onClick = {},
                    enabled = false,
                    gradientColors = listOf(ActionGreenLight, ActionGreenDark),
                    ledgeColor = ActionGreenLedge,
                    cornerRadius = 12.dp,
                    ledgeDepth = 3.dp,
                    testTag = testTag,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "✓ EQUIPPED",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 8.dp)
                    )
                }
            }

            isOwned -> {
                Royal3DButton(
                    onClick = onAction,
                    gradientColors = listOf(LudoBlueLight, LudoBlueDark),
                    ledgeColor = LudoBlueLedge,
                    cornerRadius = 12.dp,
                    ledgeDepth = 4.dp,
                    testTag = testTag,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "EQUIP",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 8.dp)
                    )
                }
            }

            else -> {
                Royal3DButton(
                    onClick = onAction,
                    gradientColors = if (canAfford) listOf(SpinAmberLight, SpinAmberDark)
                    else listOf(Color(0xFF475569), Color(0xFF334155)),
                    ledgeColor = if (canAfford) SpinAmberLedge else Color(0xFF1E293B),
                    cornerRadius = 12.dp,
                    ledgeDepth = 4.dp,
                    testTag = testTag,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🪙 ${formatCoins(priceCoins)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (canAfford) Color.White else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiceSkinPreview(skin: DiceSkin) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .shadow(8.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(skin.faceColors))
            .border(2.5.dp, skin.borderColor, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val w = size.width
            val h = size.height
            val r = w * 0.125f
            val pips = listOf(
                Offset(w * 0.2f, h * 0.2f),
                Offset(w * 0.8f, h * 0.2f),
                Offset(w * 0.2f, h * 0.5f),
                Offset(w * 0.8f, h * 0.5f),
                Offset(w * 0.2f, h * 0.8f),
                Offset(w * 0.8f, h * 0.8f)
            )
            pips.forEach { pt ->
                drawCircle(color = skin.sixPipColor, radius = r, center = pt)
            }
        }
    }
}

@Composable
private fun BoardThemePreview(theme: BoardTheme) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(theme.frameColor)
            .border(2.dp, theme.borderColor, RoundedCornerShape(10.dp))
            .padding(4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(theme.trackBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val yard = w * 0.38f
            // 4 miniature corner yards
            drawRect(LudoRed, Offset(0f, 0f), Size(yard, yard))
            drawRect(LudoGreen, Offset(w - yard, 0f), Size(yard, yard))
            drawRect(LudoBlue, Offset(0f, h - yard), Size(yard, yard))
            drawRect(LudoYellow, Offset(w - yard, h - yard), Size(yard, yard))
            // Inner courtyard squares
            val pad = yard * 0.24f
            val inner = yard - pad * 2f
            drawRect(theme.yardInnerBg, Offset(pad, pad), Size(inner, inner))
            drawRect(theme.yardInnerBg, Offset(w - yard + pad, pad), Size(inner, inner))
            drawRect(theme.yardInnerBg, Offset(pad, h - yard + pad), Size(inner, inner))
            drawRect(theme.yardInnerBg, Offset(w - yard + pad, h - yard + pad), Size(inner, inner))
            // Grid lines & center gold crown square
            drawRect(
                color = theme.gridStroke,
                topLeft = Offset(yard, 0f),
                size = Size(w - yard * 2f, h),
                style = Stroke(width = 1.dp.toPx())
            )
            drawRect(
                color = theme.gridStroke,
                topLeft = Offset(0f, yard),
                size = Size(w, h - yard * 2f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = GoldMid,
                radius = w * 0.12f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
        }
    }
}
