package com.example.game

import kotlin.random.Random

data class BoardCoord(val row: Int, val col: Int)

data class LudoToken(
    val color: PlayerColor,
    val tokenIndex: Int,
    /**
     * -1 = in Home Yard
     * 0..50 = on the 52-cell main clockwise track relative to player's start square
     * 51..55 = inside player's colored 5-cell Home Stretch
     * 56 = FINISHED inside center home crown triangle
     */
    val progress: Int = -1
) {
    val isInYard: Boolean get() = progress == -1
    val isFinished: Boolean get() = progress == 56
    val isOnMainTrack: Boolean get() = progress in 0..50
    val isInHomeStretch: Boolean get() = progress in 51..55
}

object LudoEngine {

    const val FINISH_PROGRESS = 56
    const val MAIN_TRACK_LENGTH = 52

    /**
     * 52-cell clockwise outer track on a 15x15 Ludo board (rows 0..14, cols 0..14).
     * RED yard = Top-Left, GREEN yard = Top-Right, YELLOW yard = Bottom-Right, BLUE yard = Bottom-Left.
     */
    val mainTrackCoords: List<BoardCoord> = listOf(
        // 0..4: RED start (6,1) going right
        BoardCoord(6, 1), BoardCoord(6, 2), BoardCoord(6, 3), BoardCoord(6, 4), BoardCoord(6, 5),
        // 5..10: going up left of top arm
        BoardCoord(5, 6), BoardCoord(4, 6), BoardCoord(3, 6), BoardCoord(2, 6), BoardCoord(1, 6), BoardCoord(0, 6),
        // 11..12: top center & top-right corner
        BoardCoord(0, 7), BoardCoord(0, 8),
        // 13..17: GREEN start (1,8) going down
        BoardCoord(1, 8), BoardCoord(2, 8), BoardCoord(3, 8), BoardCoord(4, 8), BoardCoord(5, 8),
        // 18..23: going right along top of right arm
        BoardCoord(6, 9), BoardCoord(6, 10), BoardCoord(6, 11), BoardCoord(6, 12), BoardCoord(6, 13), BoardCoord(6, 14),
        // 24..25: right center & bottom-right corner
        BoardCoord(7, 14), BoardCoord(8, 14),
        // 26..30: YELLOW start (8,13) going left
        BoardCoord(8, 13), BoardCoord(8, 12), BoardCoord(8, 11), BoardCoord(8, 10), BoardCoord(8, 9),
        // 31..36: going down right of bottom arm
        BoardCoord(9, 8), BoardCoord(10, 8), BoardCoord(11, 8), BoardCoord(12, 8), BoardCoord(13, 8), BoardCoord(14, 8),
        // 37..38: bottom center & bottom-left corner
        BoardCoord(14, 7), BoardCoord(14, 6),
        // 39..43: BLUE start (13,6) going up
        BoardCoord(13, 6), BoardCoord(12, 6), BoardCoord(11, 6), BoardCoord(10, 6), BoardCoord(9, 6),
        // 44..49: going left along bottom of left arm
        BoardCoord(8, 5), BoardCoord(8, 4), BoardCoord(8, 3), BoardCoord(8, 2), BoardCoord(8, 1), BoardCoord(8, 0),
        // 50..51: left center & top-left turn
        BoardCoord(7, 0), BoardCoord(6, 0)
    )

    val startTrackIndex: Map<PlayerColor, Int> = mapOf(
        PlayerColor.RED to 0,
        PlayerColor.GREEN to 13,
        PlayerColor.YELLOW to 26,
        PlayerColor.BLUE to 39
    )

    /** 4 start squares + 4 classic star safe squares */
    val safeTrackIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47)
    val starTrackIndices: Set<Int> = setOf(8, 21, 34, 47)

    val homeStretchCoords: Map<PlayerColor, List<BoardCoord>> = mapOf(
        PlayerColor.RED to listOf(
            BoardCoord(7, 1), BoardCoord(7, 2), BoardCoord(7, 3), BoardCoord(7, 4), BoardCoord(7, 5)
        ),
        PlayerColor.GREEN to listOf(
            BoardCoord(1, 7), BoardCoord(2, 7), BoardCoord(3, 7), BoardCoord(4, 7), BoardCoord(5, 7)
        ),
        PlayerColor.YELLOW to listOf(
            BoardCoord(7, 13), BoardCoord(7, 12), BoardCoord(7, 11), BoardCoord(7, 10), BoardCoord(7, 9)
        ),
        PlayerColor.BLUE to listOf(
            BoardCoord(13, 7), BoardCoord(12, 7), BoardCoord(11, 7), BoardCoord(10, 7), BoardCoord(9, 7)
        )
    )

    /** Fractional coordinates (rowF, colF in 0..15 space) for the 4 yard slots per color */
    fun yardSlotCenter(color: PlayerColor, tokenIndex: Int): Pair<Float, Float> {
        val baseRow = if (color == PlayerColor.RED || color == PlayerColor.GREEN) 0f else 9f
        val baseCol = if (color == PlayerColor.RED || color == PlayerColor.BLUE) 0f else 9f
        val localOffsets = listOf(
            2.05f to 2.05f,
            2.05f to 3.95f,
            3.95f to 2.05f,
            3.95f to 3.95f
        )
        val (dr, dc) = localOffsets[tokenIndex.coerceIn(0, 3)]
        return (baseRow + dr) to (baseCol + dc)
    }

    /** Fractional center inside the 3x3 home triangle (rows 6..8, cols 6..8) */
    fun finishSlotCenter(color: PlayerColor, tokenIndex: Int): Pair<Float, Float> {
        val spread = (tokenIndex - 1.5f) * 0.34f
        return when (color) {
            PlayerColor.RED -> (7.5f + spread) to 6.58f
            PlayerColor.GREEN -> 6.58f to (7.5f + spread)
            PlayerColor.YELLOW -> (7.5f + spread) to 8.42f
            PlayerColor.BLUE -> 8.42f to (7.5f + spread)
        }
    }

    fun globalTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in 0..50) return null
        val start = startTrackIndex.getValue(color)
        return (start + progress) % MAIN_TRACK_LENGTH
    }

    /** Returns fractional (rowCenter, colCenter) in 0f..15f board coordinates */
    fun tokenBoardCenter(token: LudoToken): Pair<Float, Float> {
        return when {
            token.isInYard -> yardSlotCenter(token.color, token.tokenIndex)
            token.isFinished -> finishSlotCenter(token.color, token.tokenIndex)
            token.isOnMainTrack -> {
                val idx = globalTrackIndex(token.color, token.progress)!!
                val coord = mainTrackCoords[idx]
                (coord.row + 0.5f) to (coord.col + 0.5f)
            }
            else -> {
                val stretchIdx = (token.progress - 51).coerceIn(0, 4)
                val coord = homeStretchCoords.getValue(token.color)[stretchIdx]
                (coord.row + 0.5f) to (coord.col + 0.5f)
            }
        }
    }

    fun canTokenMove(
        token: LudoToken,
        diceValue: Int,
        openOnOne: Boolean = false,
        boostBonus: Int = 0
    ): Boolean {
        if (token.isFinished) return false
        if (token.isInYard) return diceValue == 6 || (openOnOne && diceValue == 1)
        return token.progress + diceValue + boostBonus <= FINISH_PROGRESS
    }

    fun targetProgress(token: LudoToken, diceValue: Int, boostBonus: Int = 0): Int {
        return if (token.isInYard) boostBonus.coerceIn(0, 2) else token.progress + diceValue + boostBonus
    }

    fun getMovableTokens(
        tokens: List<LudoToken>,
        color: PlayerColor,
        diceValue: Int,
        openOnOne: Boolean = false,
        boostBonus: Int = 0
    ): List<LudoToken> {
        return tokens.filter { it.color == color && canTokenMove(it, diceValue, openOnOne, boostBonus) }
    }

    /** Returns opponent tokens that would be captured if `mover` lands at `newProgress` */
    fun findCaptures(
        allTokens: List<LudoToken>,
        moverColor: PlayerColor,
        newProgress: Int,
        isTeammate: (PlayerColor, PlayerColor) -> Boolean = { a, b -> a == b },
        shieldedColors: Set<PlayerColor> = emptySet()
    ): List<LudoToken> {
        val landingTrack = globalTrackIndex(moverColor, newProgress) ?: return emptyList()
        if (landingTrack in safeTrackIndices) return emptyList()
        return allTokens.filter { other ->
            !isTeammate(other.color, moverColor) &&
                other.color !in shieldedColors &&
                other.isOnMainTrack &&
                globalTrackIndex(other.color, other.progress) == landingTrack
        }
    }

    /**
     * Heuristic AI move selector supporting Casual, Royal AI, Grandmaster, and 2v2 Team Battle.
     */
    fun chooseBestAiMove(
        allTokens: List<LudoToken>,
        aiColor: PlayerColor,
        diceValue: Int,
        difficulty: AiDifficulty,
        openOnOne: Boolean = false,
        controllingColor: PlayerColor = aiColor,
        isTeammate: (PlayerColor, PlayerColor) -> Boolean = { a, b -> a == b },
        shieldedColors: Set<PlayerColor> = emptySet()
    ): LudoToken? {
        val movable = getMovableTokens(allTokens, controllingColor, diceValue, openOnOne)
        if (movable.isEmpty()) return null
        if (movable.size == 1) return movable.first()
        if (difficulty == AiDifficulty.CASUAL && Random.nextFloat() < 0.35f) {
            return movable.random()
        }

        val scored = movable.map { token ->
            val nextProg = targetProgress(token, diceValue)
            var score = 0.0

            // 1. Finishing a token home is huge
            if (nextProg == FINISH_PROGRESS) {
                score += 120.0
            }

            // 2. Capturing an opponent token (respects active Shield power-ups!)
            val captures = findCaptures(allTokens, controllingColor, nextProg, isTeammate, shieldedColors)
            if (captures.isNotEmpty()) {
                val maxVictimProgress = captures.maxOf { it.progress }
                score += 100.0 + maxVictimProgress * 1.2
            }

            // 3. Entering safe home stretch
            if (!token.isInHomeStretch && nextProg in 51..55) {
                score += 65.0
            }

            // 4. Deploying from yard on a 6 (or 1 when openOnOne is active)
            if (token.isInYard && (diceValue == 6 || (openOnOne && diceValue == 1))) {
                score += 55.0
            }

            // 5. Landing on a Safe Star square
            val nextGlobal = globalTrackIndex(controllingColor, nextProg)
            if (nextGlobal != null && nextGlobal in safeTrackIndices) {
                score += 42.0
            }

            // 6. Threat assessment (Royal & Grandmaster)
            if (difficulty != AiDifficulty.CASUAL) {
                val currentThreat = threatScore(allTokens, controllingColor, token.progress, isTeammate)
                val nextThreat = threatScore(allTokens, controllingColor, nextProg, isTeammate)
                // Escaping danger is great; walking into danger is penalized
                score += (currentThreat - nextThreat) * (if (difficulty == AiDifficulty.MASTER) 32.0 else 20.0)
            }

            // 7. General forward progress preference
            score += nextProg * 0.65

            // Small tie-breaker jitter
            score += Random.nextDouble(0.0, 2.5)
            token to score
        }

        return scored.maxByOrNull { it.second }?.first ?: movable.first()
    }

    private fun threatScore(
        allTokens: List<LudoToken>,
        color: PlayerColor,
        progress: Int,
        isTeammate: (PlayerColor, PlayerColor) -> Boolean
    ): Int {
        if (progress !in 0..50) return 0
        val myTrack = globalTrackIndex(color, progress) ?: return 0
        if (myTrack in safeTrackIndices) return 0

        var threats = 0
        for (other in allTokens) {
            if (isTeammate(other.color, color) || !other.isOnMainTrack) continue
            val oppTrack = globalTrackIndex(other.color, other.progress) ?: continue
            val distBehind = (myTrack - oppTrack + MAIN_TRACK_LENGTH) % MAIN_TRACK_LENGTH
            if (distBehind in 1..6) {
                threats++
            }
        }
        return threats
    }
}
