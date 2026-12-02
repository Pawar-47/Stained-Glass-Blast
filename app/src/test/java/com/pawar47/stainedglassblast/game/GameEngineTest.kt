package com.pawar47.stainedglassblast.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {
    private val engine = GameEngine()

    @Test
    fun newGameCreatesExpectedBoardBottlesAndTray() {
        val state = engine.newGame(seed = 1234L)
        assertEquals(64, state.board.size)
        assertEquals(5, state.bottles.size)
        assertTrue(state.bottles.all { it.layers.size == 4 })
        assertEquals(3, state.tray.size)
        assertTrue(state.tray.all { it != null })
        assertEquals(1, state.level)
    }

    @Test
    fun pourMovesOnlyTheExposedContiguousRunAndStopsAtCapacity() {
        val piece = TrayPiece(
            id = 10L,
            shape = GlassShape(listOf(CellOffset(0, 0), CellOffset(0, 1)))
        )
        val state = stateWith(
            bottleLayers = listOf(
                GlassColor.RUBY,
                GlassColor.SAPPHIRE,
                GlassColor.SAPPHIRE,
                GlassColor.SAPPHIRE
            ),
            tray = listOf(piece, null, null)
        )

        val result = engine.transition(state, GameCommand.Pour(0, 0))

        assertEquals(2, result.state.tray[0]?.filledUnits)
        assertEquals(GlassColor.SAPPHIRE, result.state.tray[0]?.color)
        assertEquals(listOf(GlassColor.RUBY, GlassColor.SAPPHIRE), result.state.bottles[0].layers)
        assertTrue(result.state.tray[0]?.isComplete == true)
    }

    @Test
    fun pourDoesNotSkipHiddenColours() {
        val piece = TrayPiece(
            id = 10L,
            shape = GlassShape(listOf(CellOffset(0, 0), CellOffset(0, 1)))
        )
        val state = stateWith(
            bottleLayers = listOf(
                GlassColor.RUBY,
                GlassColor.SAPPHIRE,
                GlassColor.SAPPHIRE,
                GlassColor.AMBER
            ),
            tray = listOf(piece, null, null)
        )

        val result = engine.transition(state, GameCommand.Pour(0, 0))

        assertEquals(1, result.state.tray[0]?.filledUnits)
        assertEquals(GlassColor.AMBER, result.state.tray[0]?.color)
        assertEquals(
            listOf(GlassColor.RUBY, GlassColor.SAPPHIRE, GlassColor.SAPPHIRE),
            result.state.bottles[0].layers
        )
    }

    @Test
    fun completedHorizontalAndVerticalLinesClearSimultaneously() {
        val board = MutableList<GlassColor?>(64) { null }
        for (column in 1..7) board[column] = GlassColor.RUBY
        for (row in 2..7) board[row * 8] = GlassColor.RUBY

        val verticalDomino = TrayPiece(
            id = 1L,
            shape = GlassShape(listOf(CellOffset(0, 0), CellOffset(1, 0))),
            color = GlassColor.EMERALD,
            filledUnits = 2
        )
        val state = stateWith(
            board = board,
            tray = listOf(verticalDomino, null, null),
            hammerCharges = 0,
            flushCharges = 0
        )

        val result = engine.transition(state, GameCommand.Place(0, 0, 0))

        assertTrue(result.events.any {
            it is GameEvent.LinesCleared && it.rows == listOf(0) && it.columns == listOf(0)
        })
        assertTrue((0..7).all { result.state.board[it] == null })
        assertTrue((0..7).all { result.state.board[it * 8] == null })
        assertEquals(32L, result.state.score)
        assertEquals(2, result.state.totalLinesCleared)
    }

    @Test
    fun invalidPlacementDoesNotChangeBoardOrScore() {
        val piece = TrayPiece(
            id = 1L,
            shape = GlassShape(listOf(CellOffset(0, 0), CellOffset(0, 1))),
            color = GlassColor.CYAN,
            filledUnits = 2
        )
        val state = stateWith(tray = listOf(piece, null, null))
        val result = engine.transition(state, GameCommand.Place(0, 7, 7))

        assertEquals(state.board, result.state.board)
        assertEquals(0L, result.state.score)
        assertTrue(result.events.single() is GameEvent.InvalidAction)
    }

    @Test
    fun softLockGuardCreatesACompatiblePourOnlyWhenNoLegalPourExists() {
        val piece = TrayPiece(
            id = 1L,
            shape = GlassShape(listOf(CellOffset(0, 0), CellOffset(0, 1))),
            color = GlassColor.RUBY,
            filledUnits = 1
        )
        val board = MutableList<GlassColor?>(64) { null }
        board[0] = GlassColor.CYAN
        val state = stateWith(
            board = board,
            bottleLayers = List(4) { GlassColor.SAPPHIRE },
            tray = listOf(piece, null, null),
            hammerCharges = 1,
            flushCharges = 0
        )

        assertFalse(engine.hasAnyLegalPour(state))
        val result = engine.transition(state, GameCommand.UseHammer(0, 0))

        assertTrue(engine.hasAnyLegalPour(result.state))
        assertTrue(result.events.any { it is GameEvent.SoftLockPrevented })
        assertEquals(GlassColor.RUBY, result.state.bottles.first { it.topColor == GlassColor.RUBY }.topColor)
    }

    private fun stateWith(
        board: List<GlassColor?> = List(64) { null },
        bottleLayers: List<GlassColor> = List(4) { GlassColor.RUBY },
        tray: List<TrayPiece?>,
        hammerCharges: Int = 0,
        flushCharges: Int = 0
    ) = GameState(
        board = board,
        bottles = (0 until 5).map { id ->
            Bottle(id, if (id == 0) bottleLayers else List(4) { GlassColor.CYAN })
        },
        tray = tray,
        score = 0L,
        bestScore = 0L,
        level = 1,
        totalLinesCleared = 0,
        combo = 0,
        boosters = BoosterInventory(hammerCharges, flushCharges),
        randomState = 123L,
        nextPieceId = 20L
    )
}
