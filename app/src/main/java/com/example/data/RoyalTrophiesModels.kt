package com.example.data

import com.example.game.AiDifficulty

data class RoyalProgressState(
    val cupCurrentRound: Int = 1,
    val cupWins: Int = 0,
    val powerUpsUsedTotal: Int = 0,
    val teamWins: Int = 0
)

data class CupRoundInfo(
    val round: Int,
    val title: String,
    val subtitle: String,
    val difficulty: AiDifficulty,
    val prizeCoins: Int,
    val tokensToWin: Int,
    val playerCount: Int
)

object RoyalCupCatalog {
    const val TOTAL_ROUNDS = 3

    val rounds: List<CupRoundInfo> = listOf(
        CupRoundInfo(
            round = 1,
            title = "Quarterfinal",
            subtitle = "2-Pawn Blitz vs 1 Royal AI • Power Cards ON",
            difficulty = AiDifficulty.CASUAL,
            prizeCoins = 600,
            tokensToWin = 2,
            playerCount = 2
        ),
        CupRoundInfo(
            round = 2,
            title = "Semifinal",
            subtitle = "3-Pawn Clash vs 2 Royal AI • Power Cards ON",
            difficulty = AiDifficulty.ROYAL,
            prizeCoins = 1_200,
            tokensToWin = 3,
            playerCount = 3
        ),
        CupRoundInfo(
            round = 3,
            title = "Grand Final",
            subtitle = "Full 4-Player Championship • Jackpot Trophy",
            difficulty = AiDifficulty.MASTER,
            prizeCoins = 2_500,
            tokensToWin = 4,
            playerCount = 4
        )
    )

    fun roundInfo(round: Int): CupRoundInfo {
        val clamped = round.coerceIn(1, TOTAL_ROUNDS)
        return rounds.first { it.round == clamped }
    }
}

enum class RoyalTrophyType(
    val id: String,
    val title: String,
    val description: String,
    val emoji: String,
    val target: Int
) {
    FIRST_WIN(
        id = "first_win",
        title = "First Crown",
        description = "Win any Ludo or Saanp Seedhi match",
        emoji = "👑",
        target = 1
    ),
    CAPTURE_KING(
        id = "capture_king",
        title = "Capture King",
        description = "Capture 10 opponent pawns",
        emoji = "⚔️",
        target = 10
    ),
    POWER_MASTER(
        id = "power_master",
        title = "Card Strategist",
        description = "Use 5 Power-Up Cards in matches",
        emoji = "🃏",
        target = 5
    ),
    CUP_CHAMPION(
        id = "cup_champion",
        title = "Cup Champion",
        description = "Win the 3-round Royal Cup",
        emoji = "🏆",
        target = 1
    ),
    TEAM_PLAYER(
        id = "team_player",
        title = "Team Captain",
        description = "Win 2 matches in 2v2 Team Battle",
        emoji = "🤝",
        target = 2
    ),
    SAANP_MASTER(
        id = "saanp_master",
        title = "Ladder Legend",
        description = "Win 3 Saanp Seedhi matches",
        emoji = "🐍",
        target = 3
    ),
    ROYAL_VETERAN(
        id = "royal_veteran",
        title = "Board Veteran",
        description = "Play 15 total matches",
        emoji = "🌟",
        target = 15
    )
}

data class RoyalTrophyProgress(
    val type: RoyalTrophyType,
    val current: Int
) {
    val isUnlocked: Boolean get() = current >= type.target
    val fraction: Float get() = (current.toFloat() / type.target.toFloat()).coerceIn(0f, 1f)
}

object RoyalTrophiesEvaluator {
    fun evaluate(profile: PlayerProfile, progress: RoyalProgressState): List<RoyalTrophyProgress> = listOf(
        RoyalTrophyProgress(RoyalTrophyType.FIRST_WIN, profile.totalWins),
        RoyalTrophyProgress(RoyalTrophyType.CAPTURE_KING, profile.tokensCaptured),
        RoyalTrophyProgress(RoyalTrophyType.POWER_MASTER, progress.powerUpsUsedTotal),
        RoyalTrophyProgress(RoyalTrophyType.CUP_CHAMPION, progress.cupWins),
        RoyalTrophyProgress(RoyalTrophyType.TEAM_PLAYER, progress.teamWins),
        RoyalTrophyProgress(RoyalTrophyType.SAANP_MASTER, profile.saanpWins),
        RoyalTrophyProgress(RoyalTrophyType.ROYAL_VETERAN, profile.gamesPlayed)
    )
}
