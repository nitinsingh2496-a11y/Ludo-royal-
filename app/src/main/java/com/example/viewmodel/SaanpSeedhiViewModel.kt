package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SoundEffectsManager
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerSlotConfig
import com.example.game.ReactionEvent
import com.example.game.SaanpPlayerState
import com.example.game.SaanpSeedhiEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class SaanpPhase {
    WAITING_FOR_ROLL,
    ROLLING,
    MOVING,
    GAME_OVER
}

data class SaanpUiState(
    val config: MatchConfig,
    val players: List<SaanpPlayerState>,
    val currentTurnIndex: Int = 0,
    val diceValue: Int = 1,
    val phase: SaanpPhase = SaanpPhase.WAITING_FOR_ROLL,
    val statusBanner: String = "Roll to race to 100!",
    val eventCallout: String? = null,
    val winner: PlayerSlotConfig? = null,
    val reactions: List<ReactionEvent> = emptyList(),
    val isFastMode: Boolean = false
) {
    val activePlayer: SaanpPlayerState get() = players[currentTurnIndex]
}

class SaanpSeedhiViewModel(
    private val initialConfig: MatchConfig,
    private val soundManager: SoundEffectsManager,
    private val onMatchCompleted: (humanWon: Boolean, winnerName: String, coinsWon: Int) -> Unit
) : ViewModel() {

    private val _state = MutableStateFlow(createInitialState(initialConfig))
    val state: StateFlow<SaanpUiState> = _state.asStateFlow()

    private var turnJob: Job? = null
    private var rewardRecorded = false

    init {
        maybeTriggerAiTurn()
    }

    private fun createInitialState(config: MatchConfig): SaanpUiState {
        val players = config.players.map { SaanpPlayerState(config = it, tile = 0) }
        return SaanpUiState(
            config = config,
            players = players,
            statusBanner = "${players.first().config.name}'s turn — Roll to start!"
        )
    }

    private fun pace(normalMs: Long): Long =
        if (_state.value.isFastMode) (normalMs / 2L).coerceAtLeast(25L) else normalMs

    fun toggleFastMode() {
        _state.update { it.copy(isFastMode = !it.isFastMode) }
    }

    fun restartMatch() {
        turnJob?.cancel()
        rewardRecorded = false
        val keepFast = _state.value.isFastMode
        _state.value = createInitialState(initialConfig).copy(isFastMode = keepFast)
        maybeTriggerAiTurn()
    }

    fun sendReaction(emoji: String) {
        val sender = _state.value.players.firstOrNull { !it.config.isAi } ?: _state.value.activePlayer
        emitReaction(sender.config.color, emoji)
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
        val cur = _state.value
        if (cur.phase != SaanpPhase.WAITING_FOR_ROLL || cur.activePlayer.config.isAi) return
        executeRoll()
    }

    private fun executeRoll() {
        turnJob?.cancel()
        turnJob = viewModelScope.launch {
            val active = _state.value.activePlayer
            _state.update {
                it.copy(
                    phase = SaanpPhase.ROLLING,
                    eventCallout = null,
                    statusBanner = "${active.config.name} is rolling..."
                )
            }
            soundManager.playDiceRoll()

            repeat(if (_state.value.isFastMode) 5 else 7) {
                _state.update { st -> st.copy(diceValue = Random.nextInt(1, 7)) }
                delay(pace(55))
            }

            val rolled = Random.nextInt(1, 7)
            val currentTile = active.tile
            val targetTile = currentTile + rolled

            _state.update {
                it.copy(
                    diceValue = rolled,
                    phase = SaanpPhase.MOVING,
                    statusBanner = "${active.config.name} rolled a $rolled!"
                )
            }

            if (targetTile > SaanpSeedhiEngine.GOAL_TILE) {
                val needed = SaanpSeedhiEngine.GOAL_TILE - currentTile
                _state.update {
                    it.copy(
                        statusBanner = "${active.config.name} needs an exact $needed to reach 100!"
                    )
                }
                delay(pace(750))
                advanceTurn()
                return@launch
            }

            // Step-by-step tile hopping
            for (stepTile in (currentTile + 1)..targetTile) {
                updatePlayerTile(_state.value.currentTurnIndex, stepTile)
                soundManager.playPawnStep()
                delay(pace(145))
            }

            var finalTile = targetTile

            // Check Ladder
            val ladderEnd = SaanpSeedhiEngine.ladderMap[finalTile]
            if (ladderEnd != null) {
                soundManager.playLadderClimb()
                emitReaction(active.config.color, "🎉")
                _state.update {
                    it.copy(
                        eventCallout = "🪜 Ladder! $finalTile → $ladderEnd",
                        statusBanner = "${active.config.name} climbed a ladder to $ladderEnd!"
                    )
                }
                delay(pace(320))
                finalTile = ladderEnd
                updatePlayerTile(_state.value.currentTurnIndex, finalTile)
                delay(pace(480))
            } else {
                // Check Snake
                val snakeTail = SaanpSeedhiEngine.snakeMap[finalTile]
                if (snakeTail != null) {
                    soundManager.playSnakeBite()
                    emitReaction(active.config.color, "😱")
                    _state.update {
                        it.copy(
                            eventCallout = "🐍 Snake Bite! $finalTile → $snakeTail",
                            statusBanner = "Oh no! ${active.config.name} slid down to $snakeTail!"
                        )
                    }
                    delay(pace(320))
                    finalTile = snakeTail
                    updatePlayerTile(_state.value.currentTurnIndex, finalTile)
                    delay(pace(480))
                }
            }

            // Victory check
            if (finalTile == SaanpSeedhiEngine.GOAL_TILE) {
                soundManager.playVictory()
                emitReaction(active.config.color, "👑")
                _state.update {
                    it.copy(
                        phase = SaanpPhase.GAME_OVER,
                        winner = active.config,
                        eventCallout = "🏆 Reached 100!",
                        statusBanner = "${active.config.name} wins Saanp Seedhi!"
                    )
                }
                if (!rewardRecorded) {
                    rewardRecorded = true
                    val humanWon = !active.config.isAi
                    val coinsWon = if (humanWon) _state.value.config.prizeCoins else 0
                    onMatchCompleted(humanWon, active.config.name, coinsWon)
                }
                return@launch
            }

            // Bonus roll on 6
            if (rolled == 6) {
                _state.update {
                    it.copy(
                        phase = SaanpPhase.WAITING_FOR_ROLL,
                        statusBanner = "${active.config.name} rolled a 6 — Bonus Roll!"
                    )
                }
                maybeTriggerAiTurn()
            } else {
                advanceTurn()
            }
        }
    }

    private fun updatePlayerTile(playerIndex: Int, newTile: Int) {
        _state.update { st ->
            st.copy(
                players = st.players.mapIndexed { idx, player ->
                    if (idx == playerIndex) player.copy(tile = newTile) else player
                }
            )
        }
    }

    private fun advanceTurn() {
        _state.update { st ->
            val nextIdx = (st.currentTurnIndex + 1) % st.players.size
            val nextPlayer = st.players[nextIdx].config
            st.copy(
                currentTurnIndex = nextIdx,
                phase = SaanpPhase.WAITING_FOR_ROLL,
                eventCallout = null,
                statusBanner = if (nextPlayer.isAi) {
                    "${nextPlayer.name} is rolling next..."
                } else {
                    "${nextPlayer.name}'s turn — Tap dice!"
                }
            )
        }
        maybeTriggerAiTurn()
    }

    private fun maybeTriggerAiTurn() {
        val cur = _state.value
        if (cur.phase == SaanpPhase.WAITING_FOR_ROLL && cur.activePlayer.config.isAi) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                delay(pace(600))
                executeRoll()
            }
        }
    }
}
