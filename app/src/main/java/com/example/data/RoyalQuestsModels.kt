package com.example.data

enum class DailyQuestType(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardXp: Int
) {
    PLAY_MATCHES(
        id = "quest_play_2",
        title = "Warm Up Match",
        subtitle = "Complete 2 matches in any mode",
        emoji = "🎲",
        target = 2,
        rewardCoins = 250,
        rewardXp = 30
    ),
    WIN_MATCH(
        id = "quest_win_1",
        title = "Royal Victory",
        subtitle = "Win 1 match in Ludo or Saanp Seedhi",
        emoji = "🏆",
        target = 1,
        rewardCoins = 400,
        rewardXp = 50
    ),
    CAPTURE_PAWNS(
        id = "quest_capture_3",
        title = "Board Hunter",
        subtitle = "Capture 3 opponent pawns in Ludo",
        emoji = "⚔️",
        target = 3,
        rewardCoins = 350,
        rewardXp = 40
    ),
    DAILY_SPIN(
        id = "quest_spin_1",
        title = "Fortune Seeker",
        subtitle = "Spin the Daily Fortune Wheel once",
        emoji = "🎡",
        target = 1,
        rewardCoins = 150,
        rewardXp = 20
    )
}

data class DailyQuestProgress(
    val quest: DailyQuestType,
    val current: Int,
    val isClaimed: Boolean
) {
    val isCompleted: Boolean get() = current >= quest.target
    val isReadyToClaim: Boolean get() = isCompleted && !isClaimed
    val clampedProgress: Int get() = current.coerceIn(0, quest.target)
}

data class RoyalQuestsState(
    val streakDayToClaim: Int = 1, // 1..7
    val isStreakClaimedToday: Boolean = false,
    val streakCompletedCount: Int = 0, // 0..7
    val quests: List<DailyQuestProgress> = DailyQuestType.entries.map {
        DailyQuestProgress(quest = it, current = 0, isClaimed = false)
    }
) {
    val claimableCount: Int
        get() = (if (!isStreakClaimedToday) 1 else 0) + quests.count { it.isReadyToClaim }
}

object RoyalStreakCatalog {
    val dayRewardsCoins: List<Int> = listOf(150, 250, 350, 500, 700, 1000, 1500)

    fun coinsForDay(dayOneBased: Int): Int =
        dayRewardsCoins[(dayOneBased - 1).coerceIn(0, dayRewardsCoins.lastIndex)]
}
