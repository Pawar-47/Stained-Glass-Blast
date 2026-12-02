package com.pawar47.stainedglassblast.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pawar47.stainedglassblast.game.BoosterMode
import com.pawar47.stainedglassblast.game.GameState
import com.pawar47.stainedglassblast.game.GameViewModel
import com.pawar47.stainedglassblast.game.GlassColor
import com.pawar47.stainedglassblast.game.TrayPiece

private val Night = Color(0xFF101827)
private val Panel = Color(0xFF19263A)
private val Gold = Color(0xFFFFD58A)
private val Muted = Color(0xFF9BAAC0)

@Composable
fun GameScreen(gameViewModel: GameViewModel = viewModel()) {
    val ui by gameViewModel.uiState.collectAsStateWithLifecycle()
    val game = ui.game

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Night) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Header(game = game, onPause = gameViewModel::pause)
                ScorePanel(game = game)
                Text(
                    text = "POUR COLOUR INTO THE MATCHING GLASS MOULD",
                    color = Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    game.bottles.forEach { bottle ->
                        BottleView(
                            layers = bottle.layers,
                            selected = ui.selectedBottleId == bottle.id,
                            onClick = { gameViewModel.onBottleTapped(bottle.id) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = when {
                        ui.boosterMode == BoosterMode.HAMMER -> "Choose a board cell to smash nearby glass"
                        ui.boosterMode == BoosterMode.FLUSH_BOTTLE -> "Choose a bottle to refresh its colours"
                        ui.selectedBottleId != null -> "Now tap a mould that accepts the top colour"
                        ui.selectedTraySlot != null -> "Choose an empty area on the board"
                        else -> "Fill a mould, then place the solid glass piece"
                    },
                    color = Gold,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                BoardView(
                    game = game,
                    onCellTap = gameViewModel::onBoardCellTapped,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "GLASS MOULDS",
                    color = Muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    game.tray.forEachIndexed { index, piece ->
                        if (piece == null) {
                            Box(modifier = Modifier.weight(1f).height(92.dp), contentAlignment = Alignment.Center) {
                                Text("PLACED", color = Muted, fontSize = 9.sp)
                            }
                        } else {
                            TrayPieceView(
                                piece = piece,
                                selected = ui.selectedTraySlot == index,
                                onClick = { gameViewModel.onTrayTapped(index) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BoosterButton(
                        title = "HAMMER",
                        count = game.boosters.hammerCharges,
                        selected = ui.boosterMode == BoosterMode.HAMMER,
                        modifier = Modifier.weight(1f),
                        onClick = gameViewModel::activateHammer
                    )
                    BoosterButton(
                        title = "FLUSH",
                        count = game.boosters.flushCharges,
                        selected = ui.boosterMode == BoosterMode.FLUSH_BOTTLE,
                        modifier = Modifier.weight(1f),
                        onClick = gameViewModel::activateBottleFlush
                    )
                    BoosterButton(
                        title = "CANCEL",
                        count = null,
                        selected = false,
                        modifier = Modifier.weight(1f),
                        onClick = gameViewModel::cancelSelection
                    )
                }
                if (game.isGameOver) {
                    Text(
                        text = "JOURNEY COMPLETE  •  SCORE ${game.score}",
                        color = Gold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(12.dp)
                    )
                    ActionPill("PLAY AGAIN") { gameViewModel.startNewGame() }
                }
                if (ui.isPaused) {
                    ActionPill("RESUME", gameViewModel::resume)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun Header(game: GameState, onPause: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("STAINED", color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("GLASS BLAST", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
        }
        Text("LEVEL ${game.level}", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(14.dp))
        Text(
            "Ⅱ",
            color = Color.White,
            fontSize = 20.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Panel)
                .clickable(onClick = onPause)
                .padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ScorePanel(game: GameState) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF243B58), Panel)))
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        ScoreValue("SCORE", game.score.toString())
        ScoreValue("BEST", game.bestScore.toString())
        ScoreValue("COMBO", "×${game.combo}")
    }
}

@Composable
private fun ScoreValue(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
        Text(value, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BottleView(
    layers: List<GlassColor>,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        val w = size.width
        val h = size.height
        val left = w * .18f
        val right = w * .82f
        val neckLeft = w * .37f
        val neckRight = w * .63f
        val top = h * .08f
        val neckBottom = h * .28f
        val bottom = h * .94f
        val bottle = Path().apply {
            moveTo(neckLeft, top)
            lineTo(neckRight, top)
            lineTo(neckRight, neckBottom)
            quadraticTo(right, h * .34f, right, h * .43f)
            lineTo(right, bottom - 8f)
            quadraticTo(right, bottom, right - 8f, bottom)
            lineTo(left + 8f, bottom)
            quadraticTo(left, bottom, left, bottom - 8f)
            lineTo(left, h * .43f)
            quadraticTo(left, h * .34f, neckLeft, neckBottom)
            close()
        }
        val innerLeft = left + 4f
        val innerRight = right - 4f
        val innerTop = h * .42f
        val innerBottom = bottom - 5f
        val layerHeight = (innerBottom - innerTop) / GameState.BOTTLE_CAPACITY
        layers.forEachIndexed { index, color ->
            val y = innerBottom - (index + 1) * layerHeight
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(color.glass().copy(alpha = .94f), color.glass().copy(alpha = .58f), color.glass().copy(alpha = .88f)),
                    startY = y,
                    endY = y + layerHeight
                ),
                topLeft = androidx.compose.ui.geometry.Offset(innerLeft, y),
                size = androidx.compose.ui.geometry.Size(innerRight - innerLeft, layerHeight + 1f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f)
            )
        }
        drawPath(
            bottle,
            brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = .32f), Color.White.copy(alpha = .03f), Color.White.copy(alpha = .22f))),
            style = Stroke(width = if (selected) 3.5f else 2.2f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = .20f),
            topLeft = androidx.compose.ui.geometry.Offset(w * .39f, top + 3f),
            size = androidx.compose.ui.geometry.Size(w * .22f, h * .12f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f),
            style = Stroke(width = 1.2f)
        )
        drawLine(Color.White.copy(alpha = .55f), androidx.compose.ui.geometry.Offset(left + 5f, h * .49f), androidx.compose.ui.geometry.Offset(left + 5f, h * .82f), 2.5f)
        drawLine(Color.White.copy(alpha = .24f), androidx.compose.ui.geometry.Offset(right - 5f, h * .52f), androidx.compose.ui.geometry.Offset(right - 5f, h * .85f), 1.5f)
        if (selected) drawRoundRect(Gold, style = Stroke(width = 2.5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f))
    }
}

@Composable
private fun BoardView(game: GameState, onCellTap: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0B1320))
            .pointerInput(game) {
                detectTapGestures { point ->
                    val cell = size.width / GameState.BOARD_SIZE
                    val column = (point.x / cell).toInt().coerceIn(0, 7)
                    val row = (point.y / cell).toInt().coerceIn(0, 7)
                    onCellTap(row, column)
                }
            }
            .padding(5.dp)
    ) {
        val cell = size.width / GameState.BOARD_SIZE
        for (row in 0 until GameState.BOARD_SIZE) {
            for (column in 0 until GameState.BOARD_SIZE) {
                val x = column * cell
                val y = row * cell
                val color = game.board[row * GameState.BOARD_SIZE + column]
                if (color == null) {
                    drawRoundRect(
                        color = Color(0xFF1A2A3D),
                        topLeft = androidx.compose.ui.geometry.Offset(x + 2f, y + 2f),
                        size = androidx.compose.ui.geometry.Size(cell - 4f, cell - 4f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .16f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = .035f),
                        topLeft = androidx.compose.ui.geometry.Offset(x + 3f, y + 3f),
                        size = androidx.compose.ui.geometry.Size(cell - 6f, cell - 6f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .14f),
                        style = Stroke(width = 1f)
                    )
                } else {
                    drawGlassCell(x, y, cell, color)
                }
            }
        }
    }
}

@Composable
private fun TrayPieceView(piece: TrayPiece, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFF34445A) else Panel)
            .clickable(onClick = onClick)
            .padding(7.dp)
    ) {
        val maxRow = piece.shape.cells.maxOf { it.row } + 1
        val maxColumn = piece.shape.cells.maxOf { it.column } + 1
        val unit = minOf(size.width / maxColumn, size.height / maxRow) * .78f
        val originX = (size.width - maxColumn * unit) / 2f
        val originY = (size.height - maxRow * unit) / 2f
        piece.shape.cells.forEachIndexed { index, offset ->
            val x = originX + offset.column * unit
            val y = originY + offset.row * unit
            val filled = index < piece.filledUnits
            if (filled && piece.color != null) {
                drawGlassCell(x, y, unit, piece.color)
            } else {
                drawRoundRect(
                    color = Color.White.copy(alpha = .06f),
                    topLeft = androidx.compose.ui.geometry.Offset(x + 2f, y + 2f),
                    size = androidx.compose.ui.geometry.Size(unit - 4f, unit - 4f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * .16f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = .35f),
                    topLeft = androidx.compose.ui.geometry.Offset(x + 2f, y + 2f),
                    size = androidx.compose.ui.geometry.Size(unit - 4f, unit - 4f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(unit * .16f),
                    style = Stroke(width = 1.5f)
                )
            }
        }
        if (selected) {
            drawRoundRect(Gold, style = Stroke(width = 2.5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f))
        }
    }
}

private fun DrawScope.drawGlassCell(x: Float, y: Float, cell: Float, color: GlassColor) {
    val base = color.glass()
    val inset = cell * .07f
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(base.copy(alpha = .96f), base.copy(alpha = .55f), base.copy(alpha = .88f)),
            start = androidx.compose.ui.geometry.Offset(x, y),
            end = androidx.compose.ui.geometry.Offset(x + cell, y + cell)
        ),
        topLeft = androidx.compose.ui.geometry.Offset(x + inset, y + inset),
        size = androidx.compose.ui.geometry.Size(cell - inset * 2, cell - inset * 2),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .17f)
    )
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = .76f), Color.White.copy(alpha = .08f), Color.Black.copy(alpha = .18f)),
            start = androidx.compose.ui.geometry.Offset(x, y),
            end = androidx.compose.ui.geometry.Offset(x + cell, y + cell)
        ),
        topLeft = androidx.compose.ui.geometry.Offset(x + inset, y + inset),
        size = androidx.compose.ui.geometry.Size(cell - inset * 2, cell - inset * 2),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .17f),
        style = Stroke(width = maxOf(1f, cell * .035f))
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = .56f), Color.White.copy(alpha = 0f))),
        topLeft = androidx.compose.ui.geometry.Offset(x + cell * .17f, y + cell * .12f),
        size = androidx.compose.ui.geometry.Size(cell * .42f, cell * .12f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * .08f)
    )
    drawLine(
        Color.White.copy(alpha = .48f),
        androidx.compose.ui.geometry.Offset(x + cell * .16f, y + cell * .3f),
        androidx.compose.ui.geometry.Offset(x + cell * .16f, y + cell * .72f),
        strokeWidth = maxOf(1f, cell * .045f)
    )
    drawCircle(Color.White.copy(alpha = .36f), radius = cell * .035f, center = androidx.compose.ui.geometry.Offset(x + cell * .78f, y + cell * .24f))
}

@Composable
private fun BoosterButton(
    title: String,
    count: Int?,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFF5A4931) else Panel)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = if (selected) Gold else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        if (count != null) Text("×$count", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun ActionPill(title: String, onClick: () -> Unit) {
    Text(
        title,
        color = Night,
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Gold)
            .clickable(onClick = onClick)
            .padding(13.dp)
    )
}

private fun GlassColor.glass(): Color = when (this) {
    GlassColor.RUBY -> Color(0xFFFF3F62)
    GlassColor.SAPPHIRE -> Color(0xFF388BFF)
    GlassColor.EMERALD -> Color(0xFF20D6A0)
    GlassColor.AMBER -> Color(0xFFFFB52E)
    GlassColor.AMETHYST -> Color(0xFFB06CFF)
    GlassColor.CYAN -> Color(0xFF38D9E8)
}
