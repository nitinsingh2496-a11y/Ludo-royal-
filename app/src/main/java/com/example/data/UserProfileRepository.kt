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
        val QUEST_EPOCH_DAY = longPreferencesKey("quest_epoch_day")
        val QUEST_MATCHES_TODAY = intPreferencesKey("quest_matches_today")
        val QUEST_WINS_TODAY = intPreferencesKey("quest_wins_today")
        val QUEST_CAPTURES_TODAY = intPreferencesKey("quest_captures_today")
        val QUEST_SPINS_TODAY = intPreferencesKey("quest_spins_today")
        val QUEST_CLAIMED_IDS = stringSetPreferencesKey("quest_claimed_ids")
        val STREAK_COMPLETED_COUNT = intPreferencesKey("streak_completed_count")
        val STREAK_LAST_CLAIM_DAY = longPreferencesKey("streak_last_claim_day")
        val CUP_CURRENT_ROUND = intPreferencesKey("cup_current_round")
        val CUP_WINS = intPreferencesKey("cup_wins")
        val POWER_UPS_USED_TOTAL = intPreferencesKey("power_ups_used_total")
        val TEAM_WINS = intPreferencesKey("team_wins")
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

    val questsStateFlow: Flow<RoyalQuestsState> = context.userProfileDataStore.data.map { prefs ->
        val today = currentEpochDay()
        val storedDay = prefs[Keys.QUEST_EPOCH_DAY] ?: 0L
        val isSameDay = storedDay == today
        val matches = if (isSameDay) prefs[Keys.QUEST_MATCHES_TODAY] ?: 0 else 0
        val wins = if (isSameDay) prefs[Keys.QUEST_WINS_TODAY] ?: 0 else 0
        val captures = if (isSameDay) prefs[Keys.QUEST_CAPTURES_TODAY] ?: 0 else 0
        val spins = if (isSameDay) prefs[Keys.QUEST_SPINS_TODAY] ?: 0 else 0
        val claimedIds = if (isSameDay) prefs[Keys.QUEST_CLAIMED_IDS] ?: emptySet() else emptySet()

        val lastStreakDay = prefs[Keys.STREAK_LAST_CLAIM_DAY] ?: 0L
        val storedStreak = (prefs[Keys.STREAK_COMPLETED_COUNT] ?: 0).coerceIn(0, 7)
        val claimedToday = lastStreakDay == today
        val isConsecutiveOrSame = lastStreakDay == today || lastStreakDay == today - 1L
        val activeStreak = when {
            claimedToday -> storedStreak
            isConsecutiveOrSame -> if (storedStreak >= 7) 0 else storedStreak
            else -> 0
        }
        val dayToClaim = if (claimedToday) {
            activeStreak.coerceIn(1, 7)
        } else {
            (activeStreak + 1).coerceIn(1, 7)
        }

        val quests = listOf(
            DailyQuestProgress(DailyQuestType.PLAY_MATCHES, matches, DailyQuestType.PLAY_MATCHES.id in claimedIds),
            DailyQuestProgress(DailyQuestType.WIN_MATCH, wins, DailyQuestType.WIN_MATCH.id in claimedIds),
            DailyQuestProgress(DailyQuestType.CAPTURE_PAWNS, captures, DailyQuestType.CAPTURE_PAWNS.id in claimedIds),
            DailyQuestProgress(DailyQuestType.DAILY_SPIN, spins, DailyQuestType.DAILY_SPIN.id in claimedIds)
        )
        RoyalQuestsState(
            streakDayToClaim = dayToClaim,
            isStreakClaimedToday = claimedToday,
            streakCompletedCount = activeStreak,
            quests = quests
        )
    }

    val royalProgressFlow: Flow<RoyalProgressState> = context.userProfileDataStore.data.map { prefs ->
        RoyalProgressState(
            cupCurrentRound = (prefs[Keys.CUP_CURRENT_ROUND] ?: 1).coerceIn(1, RoyalCupCatalog.TOTAL_ROUNDS),
            cupWins = (prefs[Keys.CUP_WINS] ?: 0).coerceAtLeast(0),
            powerUpsUsedTotal = (prefs[Keys.POWER_UPS_USED_TOTAL] ?: 0).coerceAtLeast(0),
            teamWins = (prefs[Keys.TEAM_WINS] ?: 0).coerceAtLeast(0)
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

    suspend fun recordQuestMatchProgress(humanWon: Boolean, capturesMade: Int) {
        val today = currentEpochDay()
        context.userProfileDataStore.edit { prefs ->
            val storedDay = prefs[Keys.QUEST_EPOCH_DAY] ?: 0L
            val sameDay = storedDay == today
            prefs[Keys.QUEST_EPOCH_DAY] = today
            prefs[Keys.QUEST_MATCHES_TODAY] = (if (sameDay) prefs[Keys.QUEST_MATCHES_TODAY] ?: 0 else 0) + 1
            prefs[Keys.QUEST_WINS_TODAY] = (if (sameDay) prefs[Keys.QUEST_WINS_TODAY] ?: 0 else 0) + (if (humanWon) 1 else 0)
            prefs[Keys.QUEST_CAPTURES_TODAY] = (if (sameDay) prefs[Keys.QUEST_CAPTURES_TODAY] ?: 0 else 0) + capturesMade.coerceAtLeast(0)
            if (!sameDay) {
                prefs[Keys.QUEST_SPINS_TODAY] = 0
                prefs[Keys.QUEST_CLAIMED_IDS] = emptySet()
            }
        }
    }

    suspend fun recordQuestSpinProgress() {
        val today = currentEpochDay()
        context.userProfileDataStore.edit { prefs ->
            val storedDay = prefs[Keys.QUEST_EPOCH_DAY] ?: 0L
            val sameDay = storedDay == today
            prefs[Keys.QUEST_EPOCH_DAY] = today
            prefs[Keys.QUEST_SPINS_TODAY] = (if (sameDay) prefs[Keys.QUEST_SPINS_TODAY] ?: 0 else 0) + 1
            if (!sameDay) {
                prefs[Keys.QUEST_MATCHES_TODAY] = 0
                prefs[Keys.QUEST_WINS_TODAY] = 0
                prefs[Keys.QUEST_CAPTURES_TODAY] = 0
                prefs[Keys.QUEST_CLAIMED_IDS] = emptySet()
            }
        }
    }

    suspend fun markQuestClaimed(quest: DailyQuestType): Boolean {
        val today = currentEpochDay()
        var claimedNow = false
        context.userProfileDataStore.edit { prefs ->
            if ((prefs[Keys.QUEST_EPOCH_DAY] ?: 0L) != today) return@edit
            val current = when (quest) {
                DailyQuestType.PLAY_MATCHES -> prefs[Keys.QUEST_MATCHES_TODAY] ?: 0
                DailyQuestType.WIN_MATCH -> prefs[Keys.QUEST_WINS_TODAY] ?: 0
                DailyQuestType.CAPTURE_PAWNS -> prefs[Keys.QUEST_CAPTURES_TODAY] ?: 0
                DailyQuestType.DAILY_SPIN -> prefs[Keys.QUEST_SPINS_TODAY] ?: 0
            }
            val claimedSet = prefs[Keys.QUEST_CLAIMED_IDS] ?: emptySet()
            if (current >= quest.target && quest.id !in claimedSet) {
                prefs[Keys.QUEST_CLAIMED_IDS] = claimedSet + quest.id
                claimedNow = true
            }
        }
        return claimedNow
    }

    /** Returns claimed reward coins (0 if already claimed today). */
    suspend fun claimDailyStreakStep(): Int {
        val today = currentEpochDay()
        var rewardCoins = 0
        context.userProfileDataStore.edit { prefs ->
            val lastDay = prefs[Keys.STREAK_LAST_CLAIM_DAY] ?: 0L
            if (lastDay == today) return@edit
            val storedStreak = (prefs[Keys.STREAK_COMPLETED_COUNT] ?: 0).coerceIn(0, 7)
            val isConsecutive = lastDay == today - 1L
            val nextDay = if (isConsecutive && storedStreak < 7) storedStreak + 1 else 1
            prefs[Keys.STREAK_COMPLETED_COUNT] = nextDay
            prefs[Keys.STREAK_LAST_CLAIM_DAY] = today
            rewardCoins = RoyalStreakCatalog.coinsForDay(nextDay)
        }
        return rewardCoins
    }

    suspend fun recordPowerUpsAndCupProgress(
        cupRound: Int,
        isTeamMode: Boolean,
        humanWon: Boolean,
        powerUpsUsed: Int
    ) {
        context.userProfileDataStore.edit { prefs ->
            if (powerUpsUsed > 0) {
                prefs[Keys.POWER_UPS_USED_TOTAL] =
                    (prefs[Keys.POWER_UPS_USED_TOTAL] ?: 0) + powerUpsUsed
            }
            if (isTeamMode && humanWon) {
                prefs[Keys.TEAM_WINS] = (prefs[Keys.TEAM_WINS] ?: 0) + 1
            }
            if (cupRound in 1..RoyalCupCatalog.TOTAL_ROUNDS && humanWon) {
                if (cupRound >= RoyalCupCatalog.TOTAL_ROUNDS) {
                    prefs[Keys.CUP_WINS] = (prefs[Keys.CUP_WINS] ?: 0) + 1
                    prefs[Keys.CUP_CURRENT_ROUND] = 1
                } else {
                    prefs[Keys.CUP_CURRENT_ROUND] = cupRound + 1
                }
            }
        }
    }

    suspend fun resetCupProgress() {
        context.userProfileDataStore.edit { prefs ->
            prefs[Keys.CUP_CURRENT_ROUND] = 1
        }
    }

    suspend fun clearAllLocalData() {
        context.userProfileDataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
