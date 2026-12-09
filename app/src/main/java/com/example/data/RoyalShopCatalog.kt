package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BoardFrameWood
import com.example.ui.theme.BoardGridStroke
import com.example.ui.theme.BoardIvory
import com.example.ui.theme.BoardSafeStarBg
import com.example.ui.theme.BoardSafeStarIcon
import com.example.ui.theme.GoldBorder
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldMid
import com.example.ui.theme.LudoRed
import com.example.ui.theme.SnakeTileAccent
import com.example.ui.theme.SnakeTileEven
import com.example.ui.theme.SnakeTileGold
import com.example.ui.theme.SnakeTileOdd
import com.example.ui.theme.TextDark

enum class ShopCategory(val label: String, val icon: String) {
    DICE("Dice", "🎲"),
    BOARD("Boards", "🏁"),
    PAWN("Pawns", "♟️"),
    AVATAR("Avatars", "👑")
}

enum class DiceSkin(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int,
    val faceColors: List<Color>,
    val pipColor: Color,
    val sixPipColor: Color,
    val borderColor: Color
) {
    CLASSIC_IVORY(
        id = "dice_classic",
        title = "Classic Ivory",
        subtitle = "Timeless royal ivory die",
        priceCoins = 0,
        faceColors = listOf(Color.White, BoardIvory, Color(0xFFE2E8F0)),
        pipColor = TextDark,
        sixPipColor = LudoRed,
        borderColor = GoldMid
    ),
    ROYAL_GOLD(
        id = "dice_royal_gold",
        title = "24K Royal Gold",
        subtitle = "Pure gold metallic finish",
        priceCoins = 1_500,
        faceColors = listOf(Color(0xFFFFF7C2), GoldMid, Color(0xFFB45309)),
        pipColor = Color(0xFF1F1205),
        sixPipColor = Color(0xFF991B1B),
        borderColor = GoldBright
    ),
    NEON_CYBER(
        id = "dice_neon_cyber",
        title = "Cyber Neon",
        subtitle = "Glowing electric cyan pips",
        priceCoins = 2_500,
        faceColors = listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF020617)),
        pipColor = Color(0xFF22D3EE),
        sixPipColor = Color(0xFFF43F5E),
        borderColor = Color(0xFF38BDF8)
    ),
    RUBY_CRYSTAL(
        id = "dice_ruby_crystal",
        title = "Ruby Crystal",
        subtitle = "Imperial crimson & gold",
        priceCoins = 3_500,
        faceColors = listOf(Color(0xFFFB7185), Color(0xFFE11D48), Color(0xFF881337)),
        pipColor = Color(0xFFFFFBEB),
        sixPipColor = GoldBright,
        borderColor = GoldBorder
    ),
    EMERALD_JADE(
        id = "dice_emerald_jade",
        title = "Emerald Jade",
        subtitle = "Polished jade gemstone",
        priceCoins = 4_500,
        faceColors = listOf(Color(0xFF34D399), Color(0xFF059669), Color(0xFF064E3B)),
        pipColor = Color(0xFFFEFCE8),
        sixPipColor = GoldBright,
        borderColor = Color(0xFF6EE7B7)
    );

    companion object {
        fun fromId(id: String?): DiceSkin = entries.firstOrNull { it.id == id } ?: CLASSIC_IVORY
    }
}

enum class BoardTheme(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int,
    val frameColor: Color,
    val borderColor: Color,
    val trackBg: Color,
    val yardInnerBg: Color,
    val gridStroke: Color,
    val safeStarBg: Color,
    val safeStarIcon: Color,
    val snakeEven: Color,
    val snakeOdd: Color,
    val snakeAccent: Color,
    val snakeGold: Color,
    val snakeTextArgb: Int
) {
    CLASSIC_ROYAL(
        id = "board_classic",
        title = "Royal Palace",
        subtitle = "Classic ivory & walnut wood",
        priceCoins = 0,
        frameColor = BoardFrameWood,
        borderColor = GoldMid,
        trackBg = BoardIvory,
        yardInnerBg = Color.White,
        gridStroke = BoardGridStroke,
        safeStarBg = BoardSafeStarBg,
        safeStarIcon = BoardSafeStarIcon,
        snakeEven = SnakeTileEven,
        snakeOdd = SnakeTileOdd,
        snakeAccent = SnakeTileAccent,
        snakeGold = SnakeTileGold,
        snakeTextArgb = android.graphics.Color.rgb(55, 48, 88)
    ),
    GOLDEN_TAJ(
        id = "board_golden_taj",
        title = "Golden Taj",
        subtitle = "Warm champagne & regal gold",
        priceCoins = 2_000,
        frameColor = Color(0xFF451A03),
        borderColor = GoldBright,
        trackBg = Color(0xFFFFFBEB),
        yardInnerBg = Color(0xFFFEF3C7),
        gridStroke = Color(0xFFD97706),
        safeStarBg = Color(0xFFFDE68A),
        safeStarIcon = Color(0xFF92400E),
        snakeEven = Color(0xFFFFFBEB),
        snakeOdd = Color(0xFFFEF3C7),
        snakeAccent = Color(0xFFFDE68A),
        snakeGold = Color(0xFFFBBF24),
        snakeTextArgb = android.graphics.Color.rgb(120, 53, 15)
    ),
    EMERALD_VELVET(
        id = "board_emerald_velvet",
        title = "Emerald Velvet",
        subtitle = "Luxury royal casino felt",
        priceCoins = 3_000,
        frameColor = Color(0xFF064E3B),
        borderColor = Color(0xFF34D399),
        trackBg = Color(0xFFECFDF5),
        yardInnerBg = Color(0xFFD1FAE5),
        gridStroke = Color(0xFF6EE7B7),
        safeStarBg = Color(0xFFA7F3D0),
        safeStarIcon = Color(0xFF065F46),
        snakeEven = Color(0xFFECFDF5),
        snakeOdd = Color(0xFFD1FAE5),
        snakeAccent = Color(0xFFDCFCE7),
        snakeGold = Color(0xFFFDE047),
        snakeTextArgb = android.graphics.Color.rgb(6, 78, 59)
    ),
    MIDNIGHT_NEON(
        id = "board_midnight_neon",
        title = "Midnight Neon",
        subtitle = "Dark obsidian & cyber glow",
        priceCoins = 4_000,
        frameColor = Color(0xFF090D1F),
        borderColor = Color(0xFF38BDF8),
        trackBg = Color(0xFF1E293B),
        yardInnerBg = Color(0xFF0F172A),
        gridStroke = Color(0xFF475569),
        safeStarBg = Color(0xFF334155),
        safeStarIcon = Color(0xFF38BDF8),
        snakeEven = Color(0xFF1E293B),
        snakeOdd = Color(0xFF0F172A),
        snakeAccent = Color(0xFF1E1B4B),
        snakeGold = Color(0xFF854D0E),
        snakeTextArgb = android.graphics.Color.rgb(226, 232, 240)
    ),
    ROSE_PALACE(
        id = "board_rose_palace",
        title = "Rose Palace",
        subtitle = "Blush pearl & rose gold",
        priceCoins = 5_000,
        frameColor = Color(0xFF4C0519),
        borderColor = Color(0xFFFDA4AF),
        trackBg = Color(0xFFFFF1F2),
        yardInnerBg = Color(0xFFFFE4E6),
        gridStroke = Color(0xFFFBCFE8),
        safeStarBg = Color(0xFFFECDD3),
        safeStarIcon = Color(0xFFBE123C),
        snakeEven = Color(0xFFFFF1F2),
        snakeOdd = Color(0xFFFCE7F3),
        snakeAccent = Color(0xFFF5D0FE),
        snakeGold = Color(0xFFFDE047),
        snakeTextArgb = android.graphics.Color.rgb(136, 19, 55)
    );

    companion object {
        fun fromId(id: String?): BoardTheme = entries.firstOrNull { it.id == id } ?: CLASSIC_ROYAL
    }
}

enum class PawnStyle(
    val id: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int
) {
    CLASSIC_PEG(
        id = "pawn_classic",
        title = "Classic Peg",
        subtitle = "Glossy 3D traditional token",
        priceCoins = 0
    ),
    CROWNED_KING(
        id = "pawn_crowned",
        title = "Crowned King",
        subtitle = "Golden mini crown on every pawn",
        priceCoins = 2_000
    ),
    DIAMOND_GEM(
        id = "pawn_diamond",
        title = "Diamond Gem",
        subtitle = "Faceted crystal jewel crest",
        priceCoins = 3_000
    ),
    GOLDEN_SHIELD(
        id = "pawn_shield",
        title = "Golden Ring",
        subtitle = "Royal gold collar & emblem",
        priceCoins = 4_000
    );

    companion object {
        fun fromId(id: String?): PawnStyle = entries.firstOrNull { it.id == id } ?: CLASSIC_PEG
    }
}

data class RoyalAvatarItem(
    val id: String,
    val emoji: String,
    val title: String,
    val subtitle: String,
    val priceCoins: Int
)

object RoyalShopCatalog {
    val avatars: List<RoyalAvatarItem> = listOf(
        RoyalAvatarItem("avatar_crown", "👑", "Royal Crown", "Classic starter crest", 0),
        RoyalAvatarItem("avatar_lion", "🦁", "Royal Lion", "Brave king of the board", 0),
        RoyalAvatarItem("avatar_dragon", "🐉", "Imperial Dragon", "Mythic fire guardian", 1_000),
        RoyalAvatarItem("avatar_diamond", "💎", "Diamond Monarch", "Pure luxury emblem", 1_800),
        RoyalAvatarItem("avatar_eagle", "🦅", "Golden Eagle", "Sharp strategy master", 2_500),
        RoyalAvatarItem("avatar_wizard", "🧙", "Grand Wizard", "Master of lucky sixes", 3_200),
        RoyalAvatarItem("avatar_trident", "🔱", "Trident Sovereign", "Unstoppable royal force", 4_500),
        RoyalAvatarItem("avatar_trophy", "🏆", "Immortal Champ", "Ultimate Ludo legend", 6_000)
    )

    val defaultOwnedIds: Set<String> = setOf(
        DiceSkin.CLASSIC_IVORY.id,
        BoardTheme.CLASSIC_ROYAL.id,
        PawnStyle.CLASSIC_PEG.id,
        "avatar_crown",
        "avatar_lion"
    )
}

data class ShopInventory(
    val ownedItemIds: Set<String> = RoyalShopCatalog.defaultOwnedIds,
    val equippedDiceSkin: DiceSkin = DiceSkin.CLASSIC_IVORY,
    val equippedBoardTheme: BoardTheme = BoardTheme.CLASSIC_ROYAL,
    val equippedPawnStyle: PawnStyle = PawnStyle.CLASSIC_PEG
) {
    fun isOwned(itemId: String, priceCoins: Int): Boolean =
        priceCoins <= 0 || itemId in ownedItemIds
}
