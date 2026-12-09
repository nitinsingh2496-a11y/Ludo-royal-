package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SoundEffectsManager
import com.example.game.LudoEngine
import com.example.game.LudoToken
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerSlotConfig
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
    val totalHumanCaptures: Int = 0,
    val reactions: List<ReactionEvent> = emptyList(),
    val turnCount: Int = 1
) {
    val activePlayer: PlayerSlotConfig get() = config.players[currentTurnIndex]
    fun finishedCount(color: PlayerColor): Int = tokens.count { it.color == color && it.isFinished }
}

class LudoViewModel(
    private val initialConfig: MatchConfig,
    private val soundManager: SoundEffectsManager,
    private val onMatchCompleted: (humanWon: Boolean, winnerName: String, coinsWon: Int, captures: Int) -> Unit
) : ViewModel() {

    private val _state = MutableStateFlow(createInitialState(initialConfig))
    val state: StateFlow<LudoUiState> = _state.asStateFlow()

    private var turnJob: Job? = null
    private var rewardRecorded = false

    init {
        maybeTriggerAiTurn()
    }

    private fun createInitialState(config: MatchConfig): LudoUiState {
        val tokens = config.players.flatMap { slot ->
            (0..3).map { idx ->
                val startProgress = if (config.startWithOneOut && idx == 0) 0 else -1
                LudoToken(color = slot.color, tokenIndex = idx, progress = startProgress)
            }
        }
        val firstName = config.players.first().name
        return LudoUiState(
            config = config,
            tokens = tokens,
            statusBanner = "$firstName's turn — Tap dice to roll!"
        )
    }

    fun restartMatch() {
        turnJob?.cancel()
        rewardRecorded = false
        _state.value = createInitialState(initialConfig)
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

    private fun executeRoll() {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val active = _state.value.activePlayer
            _state.update {
                it.copy(
                    phase = TurnPhase.ROLLING,
                    movableTokenKeys = emptySet(),
                    statusBanner = "${active.name} is rolling..."
                )
            }
            soundManager.playDiceRoll()

            // Crisp animated tumble through faces
            repeat(7) {
                _state.update { st -> st.copy(diceValue = Random.nextInt(1, 7)) }
                delay(55)
            }

            // Slight helpful bias early when all 4 tokens are stuck in yard so matches feel snappy
            val currentTokens = _state.value.tokens
            val openOnOne = _state.value.config.openOnOne
            val activeTokens = currentTokens.filter { it.color == active.color }
            val allInYard = activeTokens.all { it.isInYard }
            val rolled = if (allInYard && !openOnOne && Random.nextFloat() < 0.24f) 6 else Random.nextInt(1, 7)

            val newSixCount = if (rolled == 6) _state.value.consecutiveSixes + 1 else 0
            if (newSixCount >= 3) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = 0,
                        statusBanner = "${active.name} rolled three 6s! Turn forfeited."
                    )
                }
                emitReaction(active.color, "😱")
                delay(900)
                advanceTurn()
                return@launch
            }

            val movable = LudoEngine.getMovableTokens(currentTokens, active.color, rolled, openOnOne)
            if (movable.isEmpty()) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = newSixCount,
                        statusBanner = "${active.name} rolled $rolled — No valid moves."
                    )
                }
                delay(750)
                advanceTurn()
                return@launch
            }

            // Check if all movable tokens have identical progress (e.g., 4 tokens in yard) -> auto move!
            val distinctProgresses = movable.map { it.progress }.distinct()
            val shouldAutoMove = movable.size == 1 || distinctProgresses.size == 1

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
                delay(480)
                val choice = LudoEngine.chooseBestAiMove(
                    allTokens = _state.value.tokens,
                    aiColor = active.color,
                    diceValue = rolled,
                    difficulty = _state.value.config.aiDifficulty,
                    openOnOne = openOnOne
                ) ?: movable.first()
                performMove(choice, rolled)
            } else if (shouldAutoMove) {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = newSixCount,
                        phase = TurnPhase.ANIMATING_MOVE,
                        statusBanner = "${active.name} rolled $rolled!"
                    )
                }
                delay(240)
                performMove(movable.first(), rolled)
            } else {
                _state.update {
                    it.copy(
                        diceValue = rolled,
                        consecutiveSixes = newSixCount,
                        phase = TurnPhase.SELECTING_TOKEN,
                        movableTokenKeys = movable.map { t -> t.color to t.tokenIndex }.toSet(),
                        statusBanner = "${active.name} rolled $rolled — Tap a glowing pawn!"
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
            performMove(token, current.diceValue)
        }
    }

    private suspend fun performMove(token: LudoToken, diceValue: Int) {
        _state.update {
            it.copy(phase = TurnPhase.ANIMATING_MOVE, movableTokenKeys = emptySet())
        }

        val active = _state.value.activePlayer
        val finalProgress = LudoEngine.targetProgress(token, diceValue)

        if (token.isInYard) {
            updateTokenProgress(token.color, token.tokenIndex, 0)
            soundManager.playPawnStep()
            delay(220)
        } else {
            for (step in (token.progress + 1)..finalProgress) {
                updateTokenProgress(token.color, token.tokenIndex, step)
                soundManager.playPawnStep()
                delay(125)
            }
        }

        // Check captures
        val captured = LudoEngine.findCaptures(_state.value.tokens, token.color, finalProgress)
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
            delay(420)
        }

        // Check Home Finish
        if (finalProgress == LudoEngine.FINISH_PROGRESS) {
            gotBonusTurn = true
            soundManager.playLadderClimb()
            emitReaction(active.color, "👑")
            val finishedNow = _state.value.finishedCount(active.color)
            if (finishedNow >= _state.value.config.tokensToWin) {
                soundManager.playVictory()
                _state.update {
                    it.copy(
                        phase = TurnPhase.GAME_OVER,
                        winner = active,
                        statusBanner = "${active.name} is the Ludo Royal Champion!"
                    )
                }
                if (!rewardRecorded) {
                    rewardRecorded = true
                    val humanWon = !active.isAi
                    val coinsEarned = if (humanWon) _state.value.config.prizeCoins else 0
                    onMatchCompleted(humanWon, active.name, coinsEarned, _state.value.totalHumanCaptures)
                }
                return
            } else {
                _state.update {
                    it.copy(statusBanner = "${active.name} brought a pawn HOME! Bonus roll!")
                }
                delay(380)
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
            st.copy(
                currentTurnIndex = nextIdx,
                consecutiveSixes = 0,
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
                delay(580)
                executeRoll()
            }
        }
    }
}
