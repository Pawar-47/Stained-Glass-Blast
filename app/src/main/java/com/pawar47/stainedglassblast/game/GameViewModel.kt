package com.pawar47.stainedglassblast.game

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BoosterMode {
    NONE,
    HAMMER,
    FLUSH_BOTTLE
}

data class GameUiState(
    val game: GameState,
    val selectedBottleId: Int? = null,
    val selectedTraySlot: Int? = null,
    val boosterMode: BoosterMode = BoosterMode.NONE,
    val isPaused: Boolean = false
)

/**
 * UI coordinator only. All legality, scoring and state transitions stay in GameEngine.
 * The screen may collect [uiState] and [events] without owning game rules.
 */
class GameViewModel(
    private val engine: GameEngine = GameEngine(),
    initialSeed: Long = System.currentTimeMillis()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState(engine.newGame(initialSeed)))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<GameEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<GameEvent> = _events.asSharedFlow()

    fun onBottleTapped(bottleId: Int) {
        val current = _uiState.value
        if (current.isPaused || current.game.isGameOver) return

        when (current.boosterMode) {
            BoosterMode.FLUSH_BOTTLE -> dispatch(GameCommand.FlushBottle(bottleId))
            BoosterMode.HAMMER -> Unit
            BoosterMode.NONE -> {
                if (current.game.bottles.getOrNull(bottleId) != null) {
                    _uiState.update {
                        it.copy(selectedBottleId = bottleId, selectedTraySlot = null)
                    }
                }
            }
        }
    }

    fun onTrayTapped(slot: Int) {
        val current = _uiState.value
        if (current.isPaused || current.game.isGameOver || current.boosterMode != BoosterMode.NONE) return

        if (current.selectedBottleId != null) {
            dispatch(GameCommand.Pour(current.selectedBottleId, slot))
            return
        }

        val piece = current.game.tray.getOrNull(slot) ?: return
        if (piece.isComplete) {
            _uiState.update {
                it.copy(selectedTraySlot = if (it.selectedTraySlot == slot) null else slot)
            }
        }
    }

    fun onBoardCellTapped(row: Int, column: Int) {
        val current = _uiState.value
        if (current.isPaused || current.game.isGameOver) return

        when (current.boosterMode) {
            BoosterMode.HAMMER -> dispatch(GameCommand.UseHammer(row, column))
            BoosterMode.FLUSH_BOTTLE -> Unit
            BoosterMode.NONE -> current.selectedTraySlot?.let { slot ->
                dispatch(GameCommand.Place(slot, row, column))
            }
        }
    }

    fun activateHammer() {
        val current = _uiState.value
        if (!current.isPaused && !current.game.isGameOver && current.game.boosters.hammerCharges > 0) {
            _uiState.update {
                it.copy(
                    boosterMode = BoosterMode.HAMMER,
                    selectedBottleId = null,
                    selectedTraySlot = null
                )
            }
        }
    }

    fun activateBottleFlush() {
        val current = _uiState.value
        if (!current.isPaused && !current.game.isGameOver && current.game.boosters.flushCharges > 0) {
            _uiState.update {
                it.copy(
                    boosterMode = BoosterMode.FLUSH_BOTTLE,
                    selectedBottleId = null,
                    selectedTraySlot = null
                )
            }
        }
    }

    fun cancelSelection() {
        _uiState.update {
            it.copy(
                selectedBottleId = null,
                selectedTraySlot = null,
                boosterMode = BoosterMode.NONE
            )
        }
    }

    fun pause() {
        _uiState.update { it.copy(isPaused = true) }
    }

    fun resume() {
        _uiState.update { it.copy(isPaused = false) }
    }

    fun startNewGame(seed: Long = System.currentTimeMillis()) {
        _uiState.value = GameUiState(engine.newGame(seed))
    }

    private fun dispatch(command: GameCommand) {
        val current = _uiState.value
        val transition = engine.transition(current.game, command)
        transition.events.forEach(_events::tryEmit)
        val rejected = transition.events.any { it is GameEvent.InvalidAction }

        _uiState.update {
            if (rejected) {
                it.copy(game = transition.state)
            } else {
                it.copy(
                    game = transition.state,
                    selectedBottleId = null,
                    selectedTraySlot = null,
                    boosterMode = BoosterMode.NONE
                )
            }
        }
    }
}
