package com.example

import com.example.game.AiDifficulty
import com.example.game.LudoEngine
import com.example.game.LudoToken
import com.example.game.PlayerColor
import com.example.game.SaanpSeedhiEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun ludoEngine_supportsAllFourPlayerColorsCleanly() {
        PlayerColor.entries.forEach { color ->
            val yardToken = LudoToken(color = color, tokenIndex = 0, progress = -1)
            assertTrue(LudoEngine.canTokenMove(yardToken, 6))
            assertFalse(LudoEngine.canTokenMove(yardToken, 1, openOnOne = false))
            assertTrue(LudoEngine.canTokenMove(yardToken, 1, openOnOne = true))
            assertFalse(LudoEngine.canTokenMove(yardToken, 3, openOnOne = true))
            assertEquals(0, LudoEngine.targetProgress(yardToken, 6))
            assertEquals(0, LudoEngine.targetProgress(yardToken, 1))

            val trackToken = LudoToken(color = color, tokenIndex = 0, progress = 0)
            val (r, c) = LudoEngine.tokenBoardCenter(trackToken)
            assertTrue(r in 0f..15f && c in 0f..15f)

            val aiChoice = LudoEngine.chooseBestAiMove(
                allTokens = listOf(yardToken, trackToken),
                aiColor = color,
                diceValue = 6,
                difficulty = AiDifficulty.ROYAL
            )
            assertNotNull(aiChoice)
        }
    }

    @Test
    fun saanpSeedhiEngine_computesValidTileCentersAndLinks() {
        for (tile in 1..100) {
            val (r, c) = SaanpSeedhiEngine.tileCenter(tile)
            assertTrue(r in 0f..10f && c in 0f..10f)
        }
        assertTrue(SaanpSeedhiEngine.ladders.all { it.end > it.start })
        assertTrue(SaanpSeedhiEngine.snakes.all { it.head > it.tail })
    }
}
