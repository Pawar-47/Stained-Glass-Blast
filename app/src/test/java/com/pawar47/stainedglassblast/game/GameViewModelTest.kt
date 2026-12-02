package com.pawar47.stainedglassblast.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameViewModelTest {

    @Test
    fun bottleThenCompatibleMouldDispatchesPourAndClearsSelection() {
        val engine = GameEngine()
        val viewModel = GameViewModel(engine = engine, initialSeed = 1234L)
        val initial = viewModel.uiState.value.game
        val bottleId = initial.bottles.indices.first()
        val traySlot = initial.tray.indices.first { slot ->
            engine.canPour(initial, bottleId, slot)
        }

        viewModel.onBottleTapped(bottleId)
        assertEquals(bottleId, viewModel.uiState.value.selectedBottleId)

        viewModel.onTrayTapped(traySlot)

        assertNull(viewModel.uiState.value.selectedBottleId)
        assertNotEquals(initial, viewModel.uiState.value.game)
        assertTrue(viewModel.uiState.value.game.tray[traySlot]!!.filledUnits > 0)
    }

    @Test
    fun pausedGameIgnoresBottleSelection() {
        val viewModel = GameViewModel(initialSeed = 9876L)
        viewModel.pause()

        viewModel.onBottleTapped(0)

        assertTrue(viewModel.uiState.value.isPaused)
        assertNull(viewModel.uiState.value.selectedBottleId)
    }

    @Test
    fun newGameResetsSelectionsAndPauseState() {
        val viewModel = GameViewModel(initialSeed = 9876L)
        viewModel.pause()
        viewModel.activateHammer()

        viewModel.startNewGame(seed = 4321L)

        assertEquals(false, viewModel.uiState.value.isPaused)
        assertEquals(BoosterMode.NONE, viewModel.uiState.value.boosterMode)
        assertNull(viewModel.uiState.value.selectedBottleId)
        assertNull(viewModel.uiState.value.selectedTraySlot)
        assertEquals(0L, viewModel.uiState.value.game.score)
    }
}
