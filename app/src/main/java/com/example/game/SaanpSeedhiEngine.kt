package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CardPurpleLight
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellowDark
import com.example.ui.theme.SpinAmberDark

data class LadderLink(val start: Int, val end: Int)

data class SnakeLink(
    val head: Int,
    val tail: Int,
    val bodyColor: Color,
    val stripeColor: Color
)

data class SaanpPlayerState(
    val config: PlayerSlotConfig,
    /** 0 = off-board start, 1..100 = tile number */
    val tile: Int = 0
)

object SaanpSeedhiEngine {

    const val GOAL_TILE = 100

    val ladders: List<LadderLink> = listOf(
        LadderLink(4, 25),
        LadderLink(13, 46),
        LadderLink(33, 49),
        LadderLink(42, 63),
        LadderLink(50, 69),
        LadderLink(62, 81),
        LadderLink(74, 92)
    )

    val snakes: List<SnakeLink> = listOf(
        SnakeLink(27, 5, LudoRed, LudoYellowDark),
        SnakeLink(40, 3, CardPurpleLight, Color(0xFFFDE047)),
        SnakeLink(43, 18, LudoGreen, Color(0xFFDCFCE7)),
        SnakeLink(54, 31, LudoBlue, Color(0xFFBAE6FD)),
        SnakeLink(66, 45, SpinAmberDark, Color(0xFFFEF08A)),
        SnakeLink(89, 53, Color(0xFFEC4899), Color(0xFFFCE7F3)),
        SnakeLink(97, 78, Color(0xFFEF4444), Color(0xFFFEF08A))
    )

    val ladderMap: Map<Int, Int> = ladders.associate { it.start to it.end }
    val snakeMap: Map<Int, Int> = snakes.associate { it.head to it.tail }

    /**
     * Converts tile number 1..100 into (row, col) on a 10x10 serpentine grid.
     * Tile 1 = (row 9, col 0), Tile 10 = (row 9, col 9), Tile 11 = (row 8, col 9), ..., Tile 100 = (row 0, col 0).
     */
    fun tileToRowCol(tile: Int): BoardCoord {
        val clamped = tile.coerceIn(1, 100)
        val zeroBased = clamped - 1
        val rowFromBottom = zeroBased / 10
        val colInRow = zeroBased % 10
        val row = 9 - rowFromBottom
        val col = if (rowFromBottom % 2 == 0) colInRow else 9 - colInRow
        return BoardCoord(row, col)
    }

    /** Returns fractional (rowCenter, colCenter) in 0f..10f coordinates */
    fun tileCenter(tile: Int): Pair<Float, Float> {
        val (row, col) = tileToRowCol(tile)
        return (row + 0.5f) to (col + 0.5f)
    }

    /** Inverse lookup for drawing board cells */
    fun rowColToTile(row: Int, col: Int): Int {
        val rowFromBottom = 9 - row
        val offset = if (rowFromBottom % 2 == 0) col else (9 - col)
        return rowFromBottom * 10 + offset + 1
    }
}
