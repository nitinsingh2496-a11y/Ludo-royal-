package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoBlueLight
import com.example.ui.theme.LudoBlueSoft
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoGreenLight
import com.example.ui.theme.LudoGreenSoft
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.LudoRedLight
import com.example.ui.theme.LudoRedSoft
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.LudoYellowLight
import com.example.ui.theme.LudoYellowSoft

enum class PlayerColor(
    val label: String,
    val primary: Color,
    val light: Color,
    val dark: Color,
    val softBg: Color
) {
    RED("Red", LudoRed, LudoRedLight, LudoRedDark, LudoRedSoft),
    GREEN("Green", LudoGreen, LudoGreenLight, LudoGreenDark, LudoGreenSoft),
    YELLOW("Yellow", LudoYellow, LudoYellowLight, LudoYellowDark, LudoYellowSoft),
    BLUE("Blue", LudoBlue, LudoBlueLight, LudoBlueDark, LudoBlueSoft)
}

enum class GameModeType(
    val title: String,
    val subtitle: String,
    val isSaanpSeedhi: Boolean = false,
    val isQuickBlitz: Boolean = false,
    val defaultVsAi: Boolean = false
) {
    PASS_AND_PLAY(
        title = "Pass & Play",
        subtitle = "Local Multiplayer on 1 Device"
    ),
    SAANP_SEEDHI(
        title = "Saanp Seedhi",
        subtitle = "Climb Ladders & Dodge Snakes!",
        isSaanpSeedhi = true
    ),
    VS_COMPUTER(
        title = "vs Computer",
        subtitle = "Challenge Smart Royal AI Bots",
        defaultVsAi = true
    ),
    ROYAL_ARENA(
        title = "Royal Arena",
        subtitle = "Fast 2-Token Blitz for Coin Pots",
        isQuickBlitz = true,
        defaultVsAi = true
    ),
    ROYAL_CUP(
        title = "Royal Cup",
        subtitle = "3-Round Knockout + Power Cards",
        isQuickBlitz = true,
        defaultVsAi = true
    )
}

enum class PowerUpType(
    val label: String,
    val icon: String,
    val description: String
) {
    SHIELD("Shield", "🛡️", "Protect pawns from capture for 1 round"),
    BOOST("Boost +2", "🚀", "Add +2 bonus steps to your next roll"),
    SWAP("Swap", "🔄", "Swap your pawn with an enemy on track")
}

enum class AiDifficulty(val label: String) {
    CASUAL("Casual"),
    ROYAL("Royal AI"),
    MASTER("Grandmaster")
}

data class PlayerSlotConfig(
    val color: PlayerColor,
    val name: String,
    val avatar: String,
    val isAi: Boolean
)

data class MatchConfig(
    val mode: GameModeType,
    val players: List<PlayerSlotConfig>,
    val aiDifficulty: AiDifficulty = AiDifficulty.ROYAL,
    val entryStakeCoins: Int = 0,
    val prizeCoins: Int = 500,
    val tokensToWin: Int = 4,
    val startWithOneOut: Boolean = false,
    val openOnOne: Boolean = false,
    val isTeamMode: Boolean = false,
    val isPowerUpMode: Boolean = false,
    val cupRound: Int = 0
) {
    /** In 2v2 Team Mode (4 players), opposite corners (0 & 2) vs (1 & 3) are teammates. */
    fun areTeammates(a: PlayerColor, b: PlayerColor): Boolean {
        if (!isTeamMode || players.size != 4) return false
        val idxA = players.indexOfFirst { it.color == a }
        val idxB = players.indexOfFirst { it.color == b }
        if (idxA == -1 || idxB == -1) return false
        return (idxA % 2) == (idxB % 2)
    }

    fun partnerColor(color: PlayerColor): PlayerColor? {
        if (!isTeamMode || players.size != 4) return null
        val idx = players.indexOfFirst { it.color == color }
        if (idx == -1) return null
        return players[(idx + 2) % 4].color
    }

    fun teamIndex(color: PlayerColor): Int {
        val idx = players.indexOfFirst { it.color == color }
        return if (idx == -1) 0 else idx % 2
    }
}

data class ReactionEvent(
    val id: Long,
    val playerColor: PlayerColor,
    val emoji: String
)

sealed interface ScreenDestination {
    data object Home : ScreenDestination
    data class LudoGame(val config: MatchConfig, val matchId: Long = System.nanoTime()) : ScreenDestination
    data class SaanpSeedhiGame(val config: MatchConfig, val matchId: Long = System.nanoTime()) : ScreenDestination
}
