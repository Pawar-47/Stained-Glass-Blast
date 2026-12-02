package com.pawar47.stainedglassblast.game

enum class GlassColor {
    RUBY, SAPPHIRE, EMERALD, AMBER, AMETHYST, CYAN
}

data class CellOffset(val row: Int, val column: Int)

data class GlassShape(val cells: List<CellOffset>) {
    val capacity: Int get() = cells.size

    init {
        require(cells.size in 2..4)
        require(cells.distinct().size == cells.size)
        require(cells.minOf { it.row } == 0 && cells.minOf { it.column } == 0)
    }
}

data class Bottle(
    val id: Int,
    /** Bottom-to-top order; the final element is the exposed colour. */
    val layers: List<GlassColor>
) {
    val topColor: GlassColor? get() = layers.lastOrNull()
    val isEmpty: Boolean get() = layers.isEmpty()
}

data class TrayPiece(
    val id: Long,
    val shape: GlassShape,
    val color: GlassColor? = null,
    val filledUnits: Int = 0
) {
    val capacity: Int get() = shape.capacity
    val remainingCapacity: Int get() = capacity - filledUnits
    val isComplete: Boolean get() = filledUnits == capacity
    val isEmpty: Boolean get() = filledUnits == 0
}

data class BoosterInventory(
    val hammerCharges: Int = 1,
    val flushCharges: Int = 1
)

data class GameState(
    val board: List<GlassColor?>,
    val bottles: List<Bottle>,
    /** Exactly three slots. A null slot means that piece has been placed. */
    val tray: List<TrayPiece?>,
    val score: Long,
    val bestScore: Long,
    val level: Int,
    val totalLinesCleared: Int,
    val combo: Int,
    val boosters: BoosterInventory,
    val randomState: Long,
    val nextPieceId: Long,
    val isGameOver: Boolean = false
) {
    init {
        require(board.size == BOARD_CELL_COUNT)
        require(bottles.size == BOTTLE_COUNT)
        require(tray.size == TRAY_SIZE)
        require(level >= 1)
    }

    companion object {
        const val BOARD_SIZE = 8
        const val BOARD_CELL_COUNT = BOARD_SIZE * BOARD_SIZE
        const val BOTTLE_COUNT = 5
        const val BOTTLE_CAPACITY = 4
        const val TRAY_SIZE = 3
    }
}

sealed interface GameCommand {
    data class Pour(val bottleId: Int, val traySlot: Int) : GameCommand
    data class Place(val traySlot: Int, val anchorRow: Int, val anchorColumn: Int) : GameCommand
    data class UseHammer(val centerRow: Int, val centerColumn: Int) : GameCommand
    data class FlushBottle(val bottleId: Int) : GameCommand
}

sealed interface GameEvent {
    data class Poured(val bottleId: Int, val traySlot: Int, val units: Int, val color: GlassColor) : GameEvent
    data class BottleRefilled(val bottleId: Int) : GameEvent
    data class PieceSolidified(val traySlot: Int, val pieceId: Long) : GameEvent
    data class PiecePlaced(val traySlot: Int, val cells: List<Int>) : GameEvent
    data class LinesCleared(val rows: List<Int>, val columns: List<Int>, val cells: List<Int>) : GameEvent
    data class LevelAdvanced(val newLevel: Int) : GameEvent
    data class HammerCleared(val cells: List<Int>) : GameEvent
    data class SoftLockPrevented(val bottleId: Int, val traySlot: Int, val color: GlassColor) : GameEvent
    data class BottleFlushed(val bottleId: Int) : GameEvent
    data object TrayRefilled : GameEvent
    data object GameOver : GameEvent
    data class InvalidAction(val reason: String) : GameEvent
}

data class GameTransition(
    val state: GameState,
    val events: List<GameEvent>
)
