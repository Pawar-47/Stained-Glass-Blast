package com.pawar47.stainedglassblast.game

import kotlin.math.max

/**
 * Pure Kotlin rules engine. It has no Android, Compose, storage or UI dependencies.
 * Every random decision is derived from GameState.randomState for reproducible runs.
 */
class GameEngine {

    fun newGame(seed: Long, bestScore: Long = 0L): GameState {
        val random = SeededRandom(seed)
        val bottles = (0 until GameState.BOTTLE_COUNT).map { id ->
            Bottle(id, createBottleLayers(random))
        }
        var nextId = 1L
        val tray = createTrayBatch(
            board = List(GameState.BOARD_CELL_COUNT) { null },
            level = 1,
            random = random,
            firstId = nextId
        )
        nextId += tray.size
        val initial = GameState(
            board = List(GameState.BOARD_CELL_COUNT) { null },
            bottles = bottles,
            tray = tray,
            score = 0L,
            bestScore = bestScore,
            level = 1,
            totalLinesCleared = 0,
            combo = 0,
            boosters = BoosterInventory(),
            randomState = random.state,
            nextPieceId = nextId
        )
        return protectSoftLock(initial).first
    }

    fun transition(state: GameState, command: GameCommand): GameTransition {
        if (state.isGameOver) return invalid(state, "The run has ended.")
        return when (command) {
            is GameCommand.Pour -> pour(state, command)
            is GameCommand.Place -> place(state, command)
            is GameCommand.UseHammer -> useHammer(state, command)
            is GameCommand.FlushBottle -> flushBottle(state, command)
        }
    }

    fun canPour(state: GameState, bottleId: Int, traySlot: Int): Boolean {
        val bottle = state.bottles.getOrNull(bottleId) ?: return false
        val piece = state.tray.getOrNull(traySlot) ?: return false
        val color = bottle.topColor ?: return false
        return piece.remainingCapacity > 0 && (piece.color == null || piece.color == color)
    }

    fun canPlace(state: GameState, traySlot: Int, anchorRow: Int, anchorColumn: Int): Boolean {
        val piece = state.tray.getOrNull(traySlot) ?: return false
        if (!piece.isComplete) return false
        return piece.shape.cells.all { offset ->
            val row = anchorRow + offset.row
            val column = anchorColumn + offset.column
            row in 0 until GameState.BOARD_SIZE &&
                column in 0 until GameState.BOARD_SIZE &&
                state.board[index(row, column)] == null
        }
    }

    fun hasAnyLegalPlacement(state: GameState): Boolean =
        state.tray.indices.any { slot ->
            val piece = state.tray[slot] ?: return@any false
            if (!piece.isComplete) return@any false
            (0 until GameState.BOARD_SIZE).any { row ->
                (0 until GameState.BOARD_SIZE).any { column ->
                    canPlace(state, slot, row, column)
                }
            }
        }

    fun hasAnyLegalPour(state: GameState): Boolean =
        state.bottles.indices.any { bottle ->
            state.tray.indices.any { slot -> canPour(state, bottle, slot) }
        }

    private fun pour(state: GameState, command: GameCommand.Pour): GameTransition {
        if (!canPour(state, command.bottleId, command.traySlot)) {
            return invalid(state, "That bottle and glass mould cannot be matched.")
        }

        val random = SeededRandom(state.randomState)
        val bottle = state.bottles[command.bottleId]
        val piece = state.tray[command.traySlot]!!
        val color = bottle.topColor!!
        val runLength = bottle.layers.asReversed().takeWhile { it == color }.size
        val amount = minOf(runLength, piece.remainingCapacity)
        val updatedBottleLayers = bottle.layers.dropLast(amount)
        val updatedPiece = piece.copy(color = color, filledUnits = piece.filledUnits + amount)
        val bottles = state.bottles.toMutableList()
        val tray = state.tray.toMutableList()
        val events = mutableListOf<GameEvent>()

        bottles[command.bottleId] = if (updatedBottleLayers.isEmpty()) {
            events += GameEvent.BottleRefilled(command.bottleId)
            Bottle(command.bottleId, createBottleLayers(random))
        } else {
            Bottle(command.bottleId, updatedBottleLayers)
        }
        tray[command.traySlot] = updatedPiece
        events += GameEvent.Poured(command.bottleId, command.traySlot, amount, color)
        if (updatedPiece.isComplete) {
            events += GameEvent.PieceSolidified(command.traySlot, updatedPiece.id)
        }

        val next = state.copy(
            bottles = bottles,
            tray = tray,
            randomState = random.state
        )
        return finish(next, events)
    }

    private fun place(state: GameState, command: GameCommand.Place): GameTransition {
        if (!canPlace(state, command.traySlot, command.anchorRow, command.anchorColumn)) {
            return invalid(state, "That glass piece does not fit there.")
        }

        val piece = state.tray[command.traySlot]!!
        val color = piece.color!!
        val board = state.board.toMutableList()
        val placedCells = piece.shape.cells.map { offset ->
            index(command.anchorRow + offset.row, command.anchorColumn + offset.column)
        }
        placedCells.forEach { board[it] = color }

        val completedRows = (0 until GameState.BOARD_SIZE).filter { row ->
            (0 until GameState.BOARD_SIZE).all { column -> board[index(row, column)] != null }
        }
        val completedColumns = (0 until GameState.BOARD_SIZE).filter { column ->
            (0 until GameState.BOARD_SIZE).all { row -> board[index(row, column)] != null }
        }
        val cleared = linkedSetOf<Int>()
        completedRows.forEach { row ->
            (0 until GameState.BOARD_SIZE).forEach { column -> cleared += index(row, column) }
        }
        completedColumns.forEach { column ->
            (0 until GameState.BOARD_SIZE).forEach { row -> cleared += index(row, column) }
        }
        cleared.forEach { board[it] = null }

        val lineCount = completedRows.size + completedColumns.size
        val newCombo = if (lineCount > 0) state.combo + 1 else 0
        val lineScore = lineCount * POINTS_PER_LINE
        val multiLineBonus = max(0, lineCount - 1) * MULTI_LINE_BONUS
        val comboBonus = if (lineCount > 0) newCombo * COMBO_BONUS else 0
        val gained = piece.capacity + lineScore + multiLineBonus + comboBonus
        val totalLines = state.totalLinesCleared + lineCount
        val newLevel = 1 + totalLines / LINES_PER_LEVEL
        val boosters = state.boosters.copy(
            hammerCharges = state.boosters.hammerCharges + (state.level until newLevel).count { it % 2 == 1 },
            flushCharges = state.boosters.flushCharges + (state.level until newLevel).count { it % 3 == 2 }
        )

        val tray = state.tray.toMutableList()
        tray[command.traySlot] = null
        val random = SeededRandom(state.randomState)
        var nextPieceId = state.nextPieceId
        val events = mutableListOf<GameEvent>()
        events += GameEvent.PiecePlaced(command.traySlot, placedCells)
        if (lineCount > 0) {
            events += GameEvent.LinesCleared(completedRows, completedColumns, cleared.toList())
        }
        if (newLevel > state.level) events += GameEvent.LevelAdvanced(newLevel)

        if (tray.all { it == null }) {
            val fresh = createTrayBatch(board, newLevel, random, nextPieceId)
            nextPieceId += fresh.size
            for (i in tray.indices) tray[i] = fresh[i]
            events += GameEvent.TrayRefilled
        }

        val next = state.copy(
            board = board,
            tray = tray,
            score = state.score + gained,
            bestScore = maxOf(state.bestScore, state.score + gained),
            level = newLevel,
            totalLinesCleared = totalLines,
            combo = newCombo,
            boosters = boosters,
            randomState = random.state,
            nextPieceId = nextPieceId
        )
        return finish(next, events)
    }

    private fun useHammer(state: GameState, command: GameCommand.UseHammer): GameTransition {
        if (state.boosters.hammerCharges <= 0) return invalid(state, "No hammer charges remain.")
        if (command.centerRow !in 0 until GameState.BOARD_SIZE ||
            command.centerColumn !in 0 until GameState.BOARD_SIZE
        ) return invalid(state, "Choose a cell on the board.")

        val cells = mutableListOf<Int>()
        for (row in max(0, command.centerRow - 1)..minOf(GameState.BOARD_SIZE - 1, command.centerRow + 1)) {
            for (column in max(0, command.centerColumn - 1)..minOf(GameState.BOARD_SIZE - 1, command.centerColumn + 1)) {
                val cell = index(row, column)
                if (state.board[cell] != null) cells += cell
            }
        }
        if (cells.isEmpty()) return invalid(state, "The hammer must hit at least one glass cell.")

        val board = state.board.toMutableList()
        cells.forEach { board[it] = null }
        val next = state.copy(
            board = board,
            boosters = state.boosters.copy(hammerCharges = state.boosters.hammerCharges - 1)
        )
        return finish(next, listOf(GameEvent.HammerCleared(cells)))
    }

    private fun flushBottle(state: GameState, command: GameCommand.FlushBottle): GameTransition {
        if (state.boosters.flushCharges <= 0) return invalid(state, "No bottle-flush charges remain.")
        val bottle = state.bottles.getOrNull(command.bottleId)
            ?: return invalid(state, "Choose a valid bottle.")

        val random = SeededRandom(state.randomState)
        val bottles = state.bottles.toMutableList()
        bottles[command.bottleId] = Bottle(command.bottleId, createBottleLayers(random))
        val next = state.copy(
            bottles = bottles,
            boosters = state.boosters.copy(flushCharges = state.boosters.flushCharges - 1),
            randomState = random.state
        )
        return finish(next, listOf(GameEvent.BottleFlushed(bottle.id)))
    }

    private fun finish(state: GameState, priorEvents: List<GameEvent>): GameTransition {
        val (protectedState, softLockEvent) = protectSoftLock(state)
        val hammerCanRecover = protectedState.boosters.hammerCharges > 0 &&
            protectedState.board.any { it != null }
        val flushCanRecover = protectedState.boosters.flushCharges > 0 &&
            protectedState.tray.any { piece -> piece != null && !piece.isComplete }
        val gameOver = !hasAnyLegalPlacement(protectedState) &&
            !hasAnyLegalPour(protectedState) &&
            !hammerCanRecover &&
            !flushCanRecover
        val next = protectedState.copy(isGameOver = gameOver)
        val events = priorEvents.toMutableList()
        if (softLockEvent != null) events += softLockEvent
        if (gameOver) events += GameEvent.GameOver
        return GameTransition(next, events)
    }

    /**
     * Last-resort fairness guard: only intervene when no bottle can pour into
     * any unfinished mould. It exposes a compatible colour at one bottle top;
     * hidden layers are never changed or skipped.
     */
    private fun protectSoftLock(state: GameState): Pair<GameState, GameEvent.SoftLockPrevented?> {
        if (hasAnyLegalPour(state)) return state to null
        val targetSlot = state.tray.indices.firstOrNull { slot ->
            val piece = state.tray[slot]
            piece != null && !piece.isComplete
        } ?: return state to null

        val targetPiece = state.tray[targetSlot]!!
        val random = SeededRandom(state.randomState)
        val targetColor = targetPiece.color
            ?: GlassColor.entries[random.nextInt(GlassColor.entries.size)]
        val bottleId = random.nextInt(state.bottles.size)
        val bottle = state.bottles[bottleId]
        val layers = bottle.layers.toMutableList()
        if (layers.isEmpty()) {
            layers += targetColor
        } else {
            layers[layers.lastIndex] = targetColor
        }
        val bottles = state.bottles.toMutableList()
        bottles[bottleId] = Bottle(bottleId, layers)
        return state.copy(bottles = bottles, randomState = random.state) to
            GameEvent.SoftLockPrevented(bottleId, targetSlot, targetColor)
    }

    private fun invalid(state: GameState, reason: String) =
        GameTransition(state, listOf(GameEvent.InvalidAction(reason)))

    private fun createBottleLayers(random: SeededRandom): List<GlassColor> {
        val result = mutableListOf<GlassColor>()
        repeat(GameState.BOTTLE_CAPACITY) {
            var color = GlassColor.entries[random.nextInt(GlassColor.entries.size)]
            if (result.size >= 2 && result.takeLast(2).all { it == color }) {
                color = GlassColor.entries[(GlassColor.entries.indexOf(color) + 1 + random.nextInt(GlassColor.entries.size - 1)) % GlassColor.entries.size]
            }
            result += color
        }
        return result
    }

    private fun createTrayBatch(
        board: List<GlassColor?>,
        level: Int,
        random: SeededRandom,
        firstId: Long
    ): List<TrayPiece?> {
        val eligible = shapePool(level)
        val chosen = mutableListOf<TrayPiece>()
        repeat(GameState.TRAY_SIZE) {
            val shape = eligible[random.nextInt(eligible.size)]
            chosen += TrayPiece(firstId + it, shape)
        }
        if (chosen.none { shapeFitsSomewhere(board, it.shape) }) {
            val fallback = TWO_CELL_SHAPES[random.nextInt(TWO_CELL_SHAPES.size)]
            chosen[0] = TrayPiece(firstId, fallback)
        }
        return chosen
    }

    private fun shapeFitsSomewhere(board: List<GlassColor?>, shape: GlassShape): Boolean =
        (0 until GameState.BOARD_SIZE).any { row ->
            (0 until GameState.BOARD_SIZE).any { column ->
                shape.cells.all { offset ->
                    val r = row + offset.row
                    val c = column + offset.column
                    r in 0 until GameState.BOARD_SIZE &&
                        c in 0 until GameState.BOARD_SIZE &&
                        board[index(r, c)] == null
                }
            }
        }

    private fun shapePool(level: Int): List<GlassShape> = buildList {
        addAll(TWO_CELL_SHAPES)
        addAll(THREE_CELL_SHAPES)
        if (level >= 2) addAll(FOUR_CELL_SHAPES)
        if (level >= 4) addAll(ADVANCED_FOUR_CELL_SHAPES)
    }

    private fun index(row: Int, column: Int) = row * GameState.BOARD_SIZE + column

    private class SeededRandom(var state: Long) {
        fun nextInt(bound: Int): Int {
            require(bound > 0)
            state = state * 6364136223846793005L + 1442695040888963407L
            return ((state ushr 1) % bound).toInt()
        }
    }

    private companion object {
        const val POINTS_PER_LINE = 10
        const val MULTI_LINE_BONUS = 5
        const val COMBO_BONUS = 5
        const val LINES_PER_LEVEL = 10

        val DOMINO_HORIZONTAL = shape(0 to 0, 0 to 1)
        val TWO_CELL_SHAPES = listOf(
            DOMINO_HORIZONTAL,
            shape(0 to 0, 1 to 0)
        )
        val THREE_CELL_SHAPES = listOf(
            shape(0 to 0, 0 to 1, 0 to 2),
            shape(0 to 0, 1 to 0, 2 to 0),
            shape(0 to 0, 1 to 0, 1 to 1),
            shape(0 to 0, 0 to 1, 1 to 0),
            shape(0 to 0, 0 to 1, 1 to 1),
            shape(0 to 1, 1 to 0, 1 to 1)
        )
        val FOUR_CELL_SHAPES = listOf(
            shape(0 to 0, 0 to 1, 1 to 0, 1 to 1),
            shape(0 to 0, 0 to 1, 0 to 2, 0 to 3),
            shape(0 to 0, 1 to 0, 2 to 0, 3 to 0),
            shape(0 to 0, 1 to 0, 2 to 0, 2 to 1),
            shape(0 to 0, 0 to 1, 0 to 2, 1 to 0),
            shape(0 to 0, 0 to 1, 1 to 1, 2 to 1),
            shape(0 to 1, 1 to 1, 2 to 0, 2 to 1)
        )
        val ADVANCED_FOUR_CELL_SHAPES = listOf(
            shape(0 to 0, 0 to 1, 0 to 2, 1 to 1),
            shape(0 to 1, 1 to 0, 1 to 1, 1 to 2),
            shape(0 to 0, 1 to 0, 1 to 1, 2 to 1)
        )

        fun shape(vararg points: Pair<Int, Int>) =
            GlassShape(points.map { CellOffset(it.first, it.second) })
    }
}
