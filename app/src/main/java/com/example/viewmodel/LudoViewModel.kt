package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SoundEffectsManager
import com.example.game.LudoEngine
import com.example.game.LudoToken
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerSlotConfig
import com.example.game.PowerUpType
import com.example.game.ReactionEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class TurnPhase {
    WAITING_FOR_ROLL,
    ROLLING,
    SELECTING_TOKEN,
    ANIMATING_MOVE,
    GAME_OVER
}

data class LudoUiState(
    val config: MatchConfig,
    val tokens: List<LudoToken>,
    val currentTurnIndex: Int = 0,
    val diceValue: Int = 6,
    val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val consecutiveSixes: Int = 0,
    val movableTokenKeys: Set<Pair<PlayerColor, Int>> = emptySet(),
    val statusBanner: String = "Roll the Royal Dice!",
    val winner: PlayerSlotConfig? = null,
    val winnerSubtitle: String? = null,
    val humanTeamWon: Boolean = false,
    val totalHumanCaptures: Int = 0,
    val reactions: List<ReactionEvent> = emptyList(),
    val turnCount: Int = 1,
    val isFastMode: Boolean = false,
    val powerUpStocks: Map<PlayerColor, Map<PowerUpType, Int>> = emptyMap(),
    val shieldedTurnsRemaining: Map<PlayerColor, Int> = emptyMap(),
    val boostActiveForTurn: Boolean = false,
    val activeBoostBonus: Int = 0,
    val totalHumanPowerUpsUsed: Int = 0
) {
    val activePlayer: PlayerSlotConfig get() = config.players[currentTurnIndex]
    fun finishedCount(color: PlayerColor): Int = tokens.count { it.color == color && it.isFinished }
    fun isShielded(color: PlayerColor): Boolean = (shieldedTurnsRemaining[color] ?: 0) > 0
    fun powerUpCount(color: PlayerColor, type: PowerUpType): Int =
        powerUpStocks[color]?.get(type) ?: 0

    /** Color actually moving on this turn (in 2v2 Team mode, a finished player helps move their partner!). */
    fun controllingColorFor(color: PlayerColor): PlayerColor {
        if (finishedCount(color) < config.tokensToWin) return color
        val partner = config.partnerColor(color)
        return if (partner != null && finishedCount(partner) < config.tokensToWin) partner else color
    }
}

class LudoViewModel(
    private val initialConfig: MatchConfig,
    private val soundManager: SoundEffectsManager,
    private val onMatchCompleted: (humanWon: Boolean, winnerName: String, coinsWon: Int, captures: Int, powerUpsUsed: Int) -> Unit
) : ViewModel() {

    private val _state = MutableStateFlow(createInitialState(initialConfig))
    val state: StateFlow<LudoUiState> = _state.asStateFlow()

    private var turnJob: Job? = null
    private var rewardRecorded = false

    init {
        maybeTriggerAiTurn()
    }

    private fun pace(normalMs: Long): Long =
        if (_state.value.isFastMode) (normalMs / 2L).coerceAtLeast(25L) else normalMs

    fun toggleFastMode() {
        _state.update { it.copy(isFastMode = !it.isFastMode) }
    }

    private fun createInitialState(config: MatchConfig): LudoUiState {
        val tokens = config.players.flatMap { slot ->
            (0 until config.tokensToWin).map { idx ->
                val startProgress = if (config.startWithOneOut && idx == 0) 0 else -1
                LudoToken(color = slot.color, tokenIndex = idx, progress = startProgress)
            }
        }
        val stocks = if (config.isPowerUpMode) {
            config.players.associate { slot ->
                slot.color to mapOf(
                    PowerUpType.SHIELD to 1,
                    PowerUpType.BOOST to 1,
                    PowerUpType.SWAP to 1
                )
            }
        } else {
            emptyMap()
        }
        val firstName = config.players.first().name
        val modeNote = buildString {
            if (config.cupRound in 1..3) append("Royal Cup R${config.cupRound}! ")
            else if (config.isTeamMode) append("2v2 Team Battle! ")
            if (config.isPowerUpMode && config.cupRound == 0) append("Power Cards ON! ")
        }
        return LudoUiState(
            config = config,
            tokens = tokens,
            powerUpStocks = stocks,
            statusBanner = "${modeNote}$firstName's turn — Tap dice to roll!"
        )
    }

    fun restartMatch() {
        turnJob?.cancel()
        rewardRecorded = false
        val keepFast = _state.value.isFastMode
        _state.value = createInitialState(initialConfig).copy(isFastMode = keepFast)
        maybeTriggerAiTurn()
    }

    fun sendReaction(emoji: String) {
        val humanOrActive = _state.value.config.players.firstOrNull { !it.isAi }
            ?: _state.value.activePlayer
        emitReaction(humanOrActive.color, emoji)
    }

    private fun emitReaction(color: PlayerColor, emoji: String) {
        val event = ReactionEvent(System.nanoTime(), color, emoji)
        _state.update { it.copy(reactions = (it.reactions + event).takeLast(6)) }
        viewModelScope.launch {
            delay(1_700)
            _state.update { st -> st.copy(reactions = st.reactions.filterNot { it.id == event.id }) }
        }
    }

    fun onDiceTapped() {
        val current = _state.value
        if (current.phase != TurnPhase.WAITING_FOR_ROLL || current.activePlayer.isAi) return
        executeRoll()
    }

    fun usePowerUp(type: PowerUpType) {
        val current = _state.value
        val active = current.activePlayer
        if (!current.config.isPowerUpMode || active.isAi || current.phase != TurnPhase.WAITING_FOR_ROLL) return
        val remaining = current.powerUpCount(active.color, type)
        if (remaining <= 0) return

        val moveColor = current.controllingColorFor(active.color)
        when (type) {
            PowerUpType.SHIELD -> {
                val turns = current.config.players.size
                val updatedShields = current.shieldedTurnsRemaining.toMutableMap()
                updatedShields[active.color] = turns
                current.config.partnerColor(active.color)?.let { updatedShields[it] = turns }
                val updatedStocks = consumePowerUp(current.powerUpStocks, active.color, type)
                soundManager.playLadderClimb()
                emitReaction(active.color, "🛡️")
                _state.update {
                    it.copy(
                        powerUpStocks = updatedStocks,
                        shieldedTurnsRemaining = updatedShields,
                        totalHumanPowerUpsUsed = it.totalHumanPowerUpsUsed + 1,
                        statusBanner = "${active.name} raised a Shield! Safe from capture!"
                    )
                }
            }

            PowerUpType.BOOST -> {
                if (current.boostActiveForTurn) {
                    _state.update { it.copy(statusBanner = "Boost +2 is already primed for this roll!") }
                    return
                }
                val updatedStocks = consumePowerUp(current.powerUpStocks, active.color, type)
                soundManager.playPawnStep()
                emitReaction(active.color, "🚀")
                _state.update {
                    it.copy(
                        powerUpStocks = updatedStocks,
                        boostActiveForTurn = true,
                        totalHumanPowerUpsUsed = it.totalHumanPowerUpsUsed + 1,
                        statusBanner = "${active.name} primed Boost +2! Roll now!"
                    )
                }
            }

            PowerUpType.SWAP -> {
                val shieldedSet = current.shieldedTurnsRemaining.filterValues { it > 0 }.keys
                val myCandidates = current.tokens.filter { t ->
                    t.color == moveColor &&
                        t.isOnMainTrack &&
                        LudoEngine.globalTrackIndex(t.color, t.progress) !in LudoEngine.safeTrackIndices
                }
                val oppCandidates = current.tokens.filter { t ->
                    !current.config.areTeammates(t.color, moveColor) &&
                        t.color !in shieldedSet &&
                        t.isOnMainTrack &&
                        LudoEngine.globalTrackIndex(t.color, t.progress) !in LudoEngine.safeTrackIndices
                }
                val myPawn = myCandidates.minByOrNull { it.progress }
                val myGlobal = myPawn?.let { LudoEngine.globalTrackIndex(it.color, it.progress) }
                val oppPawn = oppCandidates
                    .filter { LudoEngine.globalTrackIndex(it.color, it.progress) != myGlobal }
                    .maxByOrNull { it.progress }
                val oppGlobal = oppPawn?.let { LudoEngine.globalTrackIndex(it.color, it.progress) }

                if (myPawn == null || oppPawn == null || myGlobal == null || oppGlobal == null) {
                    _state.update {
                        it.copy(statusBanner = "Need your pawn & an unshielded rival on track to Swap!")
                    }
                    return
                }

                val myStart = LudoEngine.startTrackIndex.getValue(myPawn.color)
                val oppStart = LudoEngine.startTrackIndex.getValue(oppPawn.color)
                val newMyProg = (oppGlobal - myStart + LudoEngine.MAIN_TRACK_LENGTH) % LudoEngine.MAIN_TRACK_LENGTH
                val newOppProg = (myGlobal - oppStart + LudoEngine.MAIN_TRACK_LENGTH) % LudoEngine.MAIN_TRACK_LENGTH
                if (newMyProg !in 0..50 || newOppProg !in 0..50) {
                    _state.update { it.copy(statusBanner = "Cannot swap those pawns right now.") }
                    return
                }

                val updatedTokens = current.tokens.map { t ->
                    when {
                        t.color == myPawn.color && t.tokenIndex == myPawn.tokenIndex -> t.copy(progress = newMyProg)
                        t.color == oppPawn.color && t.tokenIndex == oppPawn.tokenIndex -> t.copy(progress = newOppProg)
                        else -> t
                    }
                }
                val updatedStocks = consumePowerUp(current.powerUpStocks, active.color, type)
                soundManager.playCapture()
                emitReaction(active.color, "🔄")
                emitReaction(oppPawn.color, "😮")
                _state.update {
                    it.copy(
                        tokens = updatedTokens,
                        powerUpStocks = updatedStocks,
                        totalHumanPowerUpsUsed = it.totalHumanPowerUpsUsed + 1,
                        statusBanner = "${active.name} swapped with ${oppPawn.color.label}! Now roll!"
                    )
                }
            }
        }
    }

    private fun consumePowerUp(
        stocks: Map<PlayerColor, Map<PowerUpType, Int>>,
        color: PlayerColor,
        type: PowerUpType
    ): Map<PlayerColor, Map<PowerUpType, Int>> {
        val currentMap = stocks[color].orEmpty().toMutableMap()
        val nextCount = ((currentMap[type] ?: 0) - 1).coerceAtLeast(0)
        currentMap[type] = nextCount
        return stocks.toMutableMap().apply { put(color, currentMap) }
    }

    private fun executeRoll() {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val active = _state.value.activePlayer
            val moveColor = _state.value.controllingColorFor(active.color)
            val helpingPartner = moveColor != active.color
            val boostBonus = if (!active.isAi && _state.value.boostActiveForTurn) 2 else 0

            _state.update {
                it.copy(
                    phase = TurnPhase.ROLLING,
                    movableTokenKeys = emptySet(),
                    boostActiveForTurn = false,
                    activeBoostBonus = boostBonus,
                    statusBanner = if (helpingPartner) {
                        "${active.name} rolling for partner ${moveColor.label}..."
                    } else if (boostBonus > 0) {
                        "${active.name} is rolling with Boost +2..."
                    } else {
                        "${active.name} is rolling..."
                    }
                )
            }
            soundManager.playDiceRoll()

            // Crisp animated tumble through faces
            repeat(if (_state.value.isFastMode) 5 else 7) {
                _state.update { st -> st.copy(diceValue = Random.nextInt(1, 7)) }
                delay(pace(55))
            }

            // Slight helpful bias early when all tokens are stuck in yard so matches feel snappy
            val currentTokens = _state.value.tokens
            val openOnOne = _state.value.config.openOnOne
            val activeTokens = currentTokens.filter { it.color == moveColor }
            val allInYard = activeTokens.all { it.isInYard }
            val rolled = if (allInYard && !openOnOne && Random.nextFloat() < 0.24f) 6 else Random.nextInt(1, 7)
            val rollText = if (boostBonus > 0) "$rolled (+$boostBonus Boost!)" else "$rolled"

            val newSixCount = if (rolled == 6) _state.value.consecutiveSixes + 1 else 0
            if (newSixCount >= 3) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        activeBoostBonus = 0,
                        consecutiveSixes = 0,
                        statusBanner = "${active.name} rolled three 6s! Turn forfeited."
                    )
                }
                emitReaction(active.color, "😱")
                delay(pace(900))
                advanceTurn()
                return@launch
            }

            val movable = LudoEngine.getMovableTokens(currentTokens, moveColor, rolled, openOnOne, boostBonus)
            if (movable.isEmpty()) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        activeBoostBonus = 0,
                        consecutiveSixes = newSixCount,
                        statusBanner = "${active.name} rolled $rollText — No valid moves."
                    )
                }
                delay(pace(750))
                advanceTurn()
                return@launch
            }

            // Check if all movable tokens have identical progress (e.g., all in yard) -> auto move!
            val distinctProgresses = movable.map { it.progress }.distinct()
            val shouldAutoMove = movable.size == 1 || distinctProgresses.size == 1
            val shieldedSet = _state.value.shieldedTurnsRemaining.filterValues { it > 0 }.keys

            if (active.isAi) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = newSixCount,
                        phase = TurnPhase.SELECTING_TOKEN,
                        movableTokenKeys = movable.map { t -> t.color to t.tokenIndex }.toSet(),
                        statusBanner = "${active.name} rolled $rolled!"
                    )
                }
                delay(pace(480))
                val choice = LudoEngine.chooseBestAiMove(
                    allTokens = _state.value.tokens,
                    aiColor = active.color,
                    diceValue = rolled,
                    difficulty = _state.value.config.aiDifficulty,
                    openOnOne = openOnOne,
                    controllingColor = moveColor,
                    isTeammate = { a, b -> _state.value.config.areTeammates(a, b) },
                    shieldedColors = shieldedSet
                ) ?: movable.first()
                performMove(choice, rolled, boostBonus)
            } else if (shouldAutoMove) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = newSixCount,
                        phase = TurnPhase.ANIMATING_MOVE,
                        statusBanner = "${active.name} rolled $rollText!"
                    )
                }
                delay(pace(240))
                performMove(movable.first(), rolled, boostBonus)
            } else {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = newSixCount,
                        phase = TurnPhase.SELECTING_TOKEN,
                        movableTokenKeys = movable.map { t -> t.color to t.tokenIndex }.toSet(),
                        statusBanner = if (helpingPartner) {
                            "${active.name} rolled $rollText — Tap partner's glowing pawn!"
                        } else {
                            "${active.name} rolled $rollText — Tap a glowing pawn!"
                        }
                    )
                }
            }
        }
    }

    fun onTokenTapped(color: PlayerColor, tokenIndex: Int) {
        val current = _state.value
        if (current.phase != TurnPhase.SELECTING_TOKEN || current.activePlayer.isAi) return
        if ((color to tokenIndex) !in current.movableTokenKeys) return
        val token = current.tokens.firstOrNull { it.color == color && it.tokenIndex == tokenIndex } ?: return

        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            performMove(token, current.diceValue, current.activeBoostBonus)
        }
    }

    private suspend fun performMove(token: LudoToken, diceValue: Int, boostBonus: Int = 0) {
        _state.update {
            it.copy(
                phase = TurnPhase.ANIMATING_MOVE,
                movableTokenKeys = emptySet(),
                activeBoostBonus = 0
            )
        }

        val active = _state.value.activePlayer
        val finalProgress = LudoEngine.targetProgress(token, diceValue, boostBonus)

        if (token.isInYard) {
            updateTokenProgress(token.color, token.tokenIndex, 0)
            soundManager.playPawnStep()
            delay(pace(220))
            if (boostBonus > 0 && finalProgress > 0) {
                for (step in 1..finalProgress) {
                    updateTokenProgress(token.color, token.tokenIndex, step)
                    soundManager.playPawnStep()
                    delay(pace(125))
                }
            }
        } else {
            for (step in (token.progress + 1)..finalProgress) {
                updateTokenProgress(token.color, token.tokenIndex, step)
                soundManager.playPawnStep()
                delay(pace(125))
            }
        }

        // Check captures (teammates never capture each other, and shielded pawns are protected!)
        val shieldedSet = _state.value.shieldedTurnsRemaining.filterValues { it > 0 }.keys
        val captured = LudoEngine.findCaptures(
            allTokens = _state.value.tokens,
            moverColor = token.color,
            newProgress = finalProgress,
            isTeammate = { a, b -> _state.value.config.areTeammates(a, b) },
            shieldedColors = shieldedSet
        )
        var gotBonusTurn = (diceValue == 6)

        if (captured.isNotEmpty()) {
            gotBonusTurn = true
            soundManager.playCapture()
            val capturedKeys = captured.map { it.color to it.tokenIndex }.toSet()
            _state.update { st ->
                st.copy(
                    tokens = st.tokens.map { t ->
                        if ((t.color to t.tokenIndex) in capturedKeys) t.copy(progress = -1) else t
                    },
                    totalHumanCaptures = if (!active.isAi) st.totalHumanCaptures + captured.size else st.totalHumanCaptures,
                    statusBanner = "${active.name} captured ${captured.first().color.label}! Bonus roll!"
                )
            }
            emitReaction(active.color, "🔥")
            emitReaction(captured.first().color, "😱")
            delay(pace(420))
        }

        // Check Home Finish
        if (finalProgress == LudoEngine.FINISH_PROGRESS) {
            gotBonusTurn = true
            soundManager.playLadderClimb()
            emitReaction(token.color, "👑")

            val cfg = _state.value.config
            val finishedMover = _state.value.finishedCount(token.color) >= cfg.tokensToWin
            val partnerColor = cfg.partnerColor(token.color)
            val teamFinished = if (cfg.isTeamMode && partnerColor != null) {
                finishedMover && _state.value.finishedCount(partnerColor) >= cfg.tokensToWin
            } else {
                finishedMover
            }

            if (teamFinished) {
                soundManager.playVictory()
                val teamPartners = if (cfg.isTeamMode) {
                    val idx = cfg.teamIndex(token.color)
                    listOfNotNull(cfg.players.getOrNull(idx), cfg.players.getOrNull(idx + 2))
                } else {
                    listOf(active)
                }
                val humanWon = teamPartners.any { !it.isAi }
                val winnerTitle = if (cfg.isTeamMode && teamPartners.size == 2) {
                    "${teamPartners[0].name} & ${teamPartners[1].name}"
                } else {
                    active.name
                }
                val winSub = when {
                    cfg.cupRound == 3 && humanWon -> "GRAND CHAMPION! You won the Royal Cup Trophy!"
                    cfg.cupRound in 1..2 && humanWon -> "Cup Round ${cfg.cupRound} Cleared! Next round unlocked!"
                    cfg.cupRound in 1..3 && !humanWon -> "${active.name} knocked you out. Retry Round ${cfg.cupRound}!"
                    cfg.isTeamMode && humanWon -> "Team Victory! You & your partner conquered the board!"
                    cfg.isTeamMode -> "$winnerTitle claimed the 2v2 Team Crown!"
                    humanWon -> "You conquered the Royal Ludo Board!"
                    else -> "${active.name} claimed the crown this round."
                }
                _state.update {
                    it.copy(
                        phase = TurnPhase.GAME_OVER,
                        winner = active,
                        winnerSubtitle = winSub,
                        humanTeamWon = humanWon,
                        statusBanner = "$winnerTitle won the match!"
                    )
                }
                if (!rewardRecorded) {
                    rewardRecorded = true
                    val coinsEarned = if (humanWon) cfg.prizeCoins else 0
                    onMatchCompleted(
                        humanWon,
                        winnerTitle,
                        coinsEarned,
                        _state.value.totalHumanCaptures,
                        _state.value.totalHumanPowerUpsUsed
                    )
                }
                return
            } else {
                val msg = if (finishedMover && cfg.isTeamMode && partnerColor != null) {
                    "${active.name} finished! Help partner ${partnerColor.label}!"
                } else {
                    "${active.name} brought a pawn HOME! Bonus roll!"
                }
                _state.update { it.copy(statusBanner = msg) }
                delay(pace(380))
            }
        }

        if (gotBonusTurn) {
            val bonusMsg = if (diceValue == 6) {
                "${active.name} rolled a 6 — Bonus Roll!"
            } else {
                "${active.name} earned a Bonus Roll!"
            }
            _state.update {
                it.copy(
                    phase = TurnPhase.WAITING_FOR_ROLL,
                    statusBanner = bonusMsg
                )
            }
            maybeTriggerAiTurn()
        } else {
            advanceTurn()
        }
    }

    private fun updateTokenProgress(color: PlayerColor, tokenIndex: Int, newProgress: Int) {
        _state.update { st ->
            st.copy(
                tokens = st.tokens.map { t ->
                    if (t.color == color && t.tokenIndex == tokenIndex) t.copy(progress = newProgress) else t
                }
            )
        }
    }

    private fun advanceTurn() {
        _state.update { st ->
            val nextIdx = (st.currentTurnIndex + 1) % st.config.players.size
            val nextPlayer = st.config.players[nextIdx]
            val decayedShields = st.shieldedTurnsRemaining
                .mapValues { (_, turns) -> turns - 1 }
                .filterValues { it > 0 }
            st.copy(
                currentTurnIndex = nextIdx,
                consecutiveSixes = 0,
                activeBoostBonus = 0,
                boostActiveForTurn = false,
                shieldedTurnsRemaining = decayedShields,
                phase = TurnPhase.WAITING_FOR_ROLL,
                movableTokenKeys = emptySet(),
                turnCount = st.turnCount + 1,
                statusBanner = if (nextPlayer.isAi) {
                    "${nextPlayer.name} is thinking..."
                } else {
                    "${nextPlayer.name}'s turn — Tap dice to roll!"
                }
            )
        }
        maybeTriggerAiTurn()
    }

    private fun maybeTriggerAiTurn() {
        val current = _state.value
        if (current.phase == TurnPhase.WAITING_FOR_ROLL && current.activePlayer.isAi) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                delay(pace(580))
                executeRoll()
            }
        }
    }
}
