package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.PlayerColor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

private val Context.userProfileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ludo_royal_profile"
)

data class PlayerProfile(
    val name: String = "RoyalPlayer",
    val avatar: String = "👑",
    val preferredColor: PlayerColor = PlayerColor.RED,
    val coins: Int = 12_500,
    val xp: Int = 2_400,
    val gamesPlayed: Int = 0,
    val ludoWins: Int = 0,
    val saanpWins: Int = 0,
    val tokensCaptured: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val dailySpinsLeft: Int = 3,
    val lastSpinDay: Long = 0L,
    val lastChestClaimDay: Long = 0L
) {
    val level: Int get() = (xp / 200).coerceAtLeast(1)
    val totalWins: Int get() = ludoWins + saanpWins
    val xpIntoCurrentLevel: Int get() = xp % 200
    val winRatePercent: Int
        get() = if (gamesPlayed == 0) 0 else ((totalWins * 100) / gamesPlayed).coerceIn(0, 100)

    val rankTitle: String
        get() = when {
            level >= 30 -> "Royal Emperor"
            level >= 22 -> "Grandmaster"
            level >= 12 -> "Master"
            level >= 8 -> "Duke"
            level >= 5 -> "Baron"
            level >= 3 -> "Knight"
            else -> "Novice"
        }

    fun isChestClaimedToday(currentDay: Long): Boolean = lastChestClaimDay == currentDay
    fun effectiveSpinsLeft(currentDay: Long): Int =
        if (lastSpinDay != currentDay) 3 else dailySpinsLeft.coerceIn(0, 3)
}

class UserProfileRepository(private val context: Context) {

    private object Keys {
        val NAME = stringPreferencesKey("player_name")
        val AVATAR = stringPreferencesKey("player_avatar")
        val PREFERRED_COLOR = stringPreferencesKey("preferred_color")
        val COINS = intPreferencesKey("coins")
        val XP = intPreferencesKey("xp")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val LUDO_WINS = intPreferencesKey("ludo_wins")
        val SAANP_WINS = intPreferencesKey("saanp_wins")
        val TOKENS_CAPTURED = intPreferencesKey("tokens_captured")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DAILY_SPINS_LEFT = intPreferencesKey("daily_spins_left")
        val LAST_SPIN_DAY = longPreferencesKey("last_spin_day")
        val LAST_CHEST_CLAIM_DAY = longPreferencesKey("last_chest_claim_day")
        val OWNED_SHOP_IDS = stringSetPreferencesKey("owned_shop_ids")
        val EQUIPPED_DICE_SKIN = stringPreferencesKey("equipped_dice_skin")
        val EQUIPPED_BOARD_THEME = stringPreferencesKey("equipped_board_theme")
        val EQUIPPED_PAWN_STYLE = stringPreferencesKey("equipped_pawn_style")
    }

    fun currentEpochDay(): Long = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis())

    val profileFlow: Flow<PlayerProfile> = context.userProfileDataStore.data.map { prefs ->
        val colorName = prefs[Keys.PREFERRED_COLOR] ?: PlayerColor.RED.name
        val preferredColor = PlayerColor.entries.firstOrNull { it.name == colorName } ?: PlayerColor.RED
        PlayerProfile(
            name = prefs[Keys.NAME] ?: "RoyalPlayer",
            avatar = prefs[Keys.AVATAR] ?: "👑",
            preferredColor = preferredColor,
            coins = prefs[Keys.COINS] ?: 12_500,
            xp = prefs[Keys.XP] ?: 2_400,
            gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
            ludoWins = prefs[Keys.LUDO_WINS] ?: 0,
            saanpWins = prefs[Keys.SAANP_WINS] ?: 0,
            tokensCaptured = prefs[Keys.TOKENS_CAPTURED] ?: 0,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            dailySpinsLeft = prefs[Keys.DAILY_SPINS_LEFT] ?: 3,
            lastSpinDay = prefs[Keys.LAST_SPIN_DAY] ?: 0L,
            lastChestClaimDay = prefs[Keys.LAST_CHEST_CLAIM_DAY] ?: 0L
        )
    }

    val shopInventoryFlow: Flow<ShopInventory> = context.userProfileDataStore.data.map { prefs ->
        val owned = (prefs[Keys.OWNED_SHOP_IDS] ?: emptySet()) + RoyalShopCatalog.defaultOwnedIds
        ShopInventory(
            ownedItemIds = owned,
            equippedDiceSkin = DiceSkin.fromId(prefs[Keys.EQUIPPED_DICE_SKIN]),
            equippedBoardTheme = BoardTheme.fromId(prefs[Keys.EQUIPPED_BOARD_THEME]),
            equippedPawnStyle = PawnStyle.fromId(prefs[Keys.EQUIPPED_PAWN_STYLE])
        )
    }

    suspend fun updateProfile(
        name: String,
        avatar: String,
        preferredColor: PlayerColor,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        val cleanName = name.trim().take(20).ifEmpty { "RoyalPlayer" }
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.NAME] = cleanName
            prefs[Keys.AVATAR] = avatar
            prefs[Keys.PREFERRED_COLOR] = preferredColor.name
            prefs[Keys.SOUND_ENABLED] = soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = hapticsEnabled
        }
    }

    suspend fun toggleSound(enabled: Boolean) {
        context.userProfileDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun spendCoins(amount: Int): Boolean {
        var success = false
        context.userProfileDataStore.edit { prefs ->
            val current = prefs[Keys.COINS] ?: 12_500
            if (current >= amount) {
                prefs[Keys.COINS] = current - amount
                success = true
            }
        }
        return success
    }

    suspend fun recordSpinReward(rewardCoins: Int) {
        val today = currentEpochDay()
        context.userProfileDataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_SPIN_DAY] ?: 0L
            val spinsLeft = if (lastDay != today) 3 else (prefs[Keys.DAILY_SPINS_LEFT] ?: 3)
            if (spinsLeft > 0) {
                prefs[Keys.LAST_SPIN_DAY] = today
                prefs[Keys.DAILY_SPINS_LEFT] = (spinsLeft - 1).coerceAtLeast(0)
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 12_500) + rewardCoins
                prefs[Keys.XP] = (prefs[Keys.XP] ?: 2_400) + 25
            }
        }
    }

    suspend fun claimDailyChest(rewardCoins: Int = 500): Boolean {
        val today = currentEpochDay()
        var claimed = false
        context.userProfileDataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_CHEST_CLAIM_DAY] ?: 0L
            if (lastDay != today) {
                prefs[Keys.LAST_CHEST_CLAIM_DAY] = today
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 12_500) + rewardCoins
                prefs[Keys.XP] = (prefs[Keys.XP] ?: 2_400) + 40
                claimed = true
            }
        }
        return claimed
    }

    suspend fun addBonusCoins(rewardCoins: Int, xpGain: Int = 20) {
        if (rewardCoins <= 0) return
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.COINS] = ((prefs[Keys.COINS] ?: 12_500) + rewardCoins).coerceIn(0, 10_000_000)
            prefs[Keys.XP] = ((prefs[Keys.XP] ?: 2_400) + xpGain).coerceIn(0, 10_000_000)
        }
    }

    suspend fun recordMatchResult(
        isLudo: Boolean,
        humanWon: Boolean,
        coinsWon: Int,
        capturesMade: Int
    ) {
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            if (humanWon) {
                if (isLudo) {
                    prefs[Keys.LUDO_WINS] = (prefs[Keys.LUDO_WINS] ?: 0) + 1
                } else {
                    prefs[Keys.SAANP_WINS] = (prefs[Keys.SAANP_WINS] ?: 0) + 1
                }
            }
            prefs[Keys.TOKENS_CAPTURED] = (prefs[Keys.TOKENS_CAPTURED] ?: 0) + capturesMade
            prefs[Keys.COINS] = ((prefs[Keys.COINS] ?: 12_500) + coinsWon).coerceAtLeast(0)
            val xpGain = if (humanWon) 120 else 35
            prefs[Keys.XP] = (prefs[Keys.XP] ?: 2_400) + xpGain
        }
    }

    suspend fun unlockShopItem(itemId: String) {
        context.userProfileDataStore.edit { prefs ->
            val current = (prefs[Keys.OWNED_SHOP_IDS] ?: emptySet()) + RoyalShopCatalog.defaultOwnedIds
            prefs[Keys.OWNED_SHOP_IDS] = current + itemId
        }
    }

    suspend fun equipDiceSkin(skin: DiceSkin) {
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.EQUIPPED_DICE_SKIN] = skin.id
        }
    }

    suspend fun equipBoardTheme(theme: BoardTheme) {
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.EQUIPPED_BOARD_THEME] = theme.id
        }
    }

    suspend fun equipPawnStyle(style: PawnStyle) {
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.EQUIPPED_PAWN_STYLE] = style.id
        }
    }

    suspend fun equipAvatarEmoji(emoji: String) {
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.AVATAR] = emoji
        }
    }

    suspend fun clearAllLocalData() {
        context.userProfileDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
