package com.prudhviraj.prudhviludo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.min

private val SnakeColors = listOf(
    Color(0xFFE53935),
    Color(0xFF43A047),
    Color(0xFF1E88E5),
    Color(0xFFFDD835),
)

@Composable
internal fun SnakesAndLaddersScreen(
    state: SnakesUiState,
    diceSkin: DiceSkin,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    vibrationEnabled: Boolean,
    rainbowBrush: Brush,
    onRoll: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onExitHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val infiniteTransition = rememberInfiniteTransition(label = "snakesDice")
    val shakeAngle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(90, easing = LinearEasing), RepeatMode.Reverse),
        label = "snakesShake",
    )

    val currentIsBot = state.seatTypes.getOrNull(state.currentPlayerIndex) == SeatType.BOT
    val canRoll = state.isStarted && !state.isRolling && state.winnerIndex == null && !currentIsBot

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Match Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { showMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("≡", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                    }
                }
                Column {
                    Text(
                        text = "SNAKES & LADDERS",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGold,
                    )
                    Text(
                        text = "${state.layout.label} • ${state.playerCount}P",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.8f),
                    )
                }
            }
            Surface(
                onClick = { showRules = true },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("i", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                }
            }
        }

        // Player Positions Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            (0 until state.playerCount).forEach { idx ->
                val active = state.currentPlayerIndex == idx && state.winnerIndex == null
                val color = SnakeColors[idx % SnakeColors.size]
                val isBot = state.seatTypes.getOrNull(idx) == SeatType.BOT
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) color.copy(alpha = 0.28f) else Color(0xFF0A1D4E).copy(alpha = 0.85f))
                        .border(if (active) 2.dp else 1.dp, if (active) RoyalGold else color.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "P${idx + 1}${if (isBot) " 🤖" else ""}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    )
                    Text(
                        text = "Sq ${state.positions.getOrNull(idx) ?: 1}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalGold,
                    )
                }
            }
        }

        // 10x10 Board
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(rainbowBrush)
                .padding(4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RoyalGold)
                .padding(2.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFFEFA)),
            ) {
                val board = min(size.width, size.height)
                val cell = board / 10f
                if (cell <= 0f) return@Canvas

                for (sq in 1..100) {
                    val (col, row) = snakeSquareToGrid(sq)
                    val isEven = (col + row) % 2 == 0
                    val bg = when {
                        sq == 100 -> Color(0xFFFFD54F)
                        sq in state.layout.ladders -> Color(0xFFD1FAE5)
                        sq in state.layout.snakes -> Color(0xFFFEE2E2)
                        isEven -> Color(0xFFFFF8E1)
                        else -> Color(0xFFE0F2FE)
                    }
                    drawRect(bg, Offset(col * cell, row * cell), Size(cell, cell))
                    drawRect(
                        Color(0xFF334155).copy(alpha = 0.25f),
                        Offset(col * cell, row * cell),
                        Size(cell, cell),
                        style = Stroke(width = 1.2f),
                    )
                }

                // Ladders
                state.layout.ladders.forEach { (start, end) ->
                    val a = snakeSquareCenter(start, cell)
                    val b = snakeSquareCenter(end, cell)
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val px = (-dy / len) * cell * 0.14f
                    val py = (dx / len) * cell * 0.14f
                    val wood = Color(0xFF8D5524)
                    drawLine(wood, a + Offset(px, py), b + Offset(px, py), strokeWidth = cell * 0.08f, cap = StrokeCap.Round)
                    drawLine(wood, a - Offset(px, py), b - Offset(px, py), strokeWidth = cell * 0.08f, cap = StrokeCap.Round)
                    val rungs = 5
                    for (i in 1 until rungs) {
                        val t = i.toFloat() / rungs
                        val mid = Offset(a.x + dx * t, a.y + dy * t)
                        drawLine(Color(0xFFFFB300), mid + Offset(px, py), mid - Offset(px, py), strokeWidth = cell * 0.055f, cap = StrokeCap.Round)
                    }
                }

                // Snakes
                state.layout.snakes.forEach { (head, tail) ->
                    val a = snakeSquareCenter(head, cell)
                    val b = snakeSquareCenter(tail, cell)
                    val mid = Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f)
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val len = hypot(dx, dy).coerceAtLeast(1f)
                    val cx = (-dy / len) * cell * 0.55f
                    val cy = (dx / len) * cell * 0.55f
                    val path = Path().apply {
                        moveTo(a.x, a.y)
                        quadraticTo(mid.x + cx, mid.y + cy, b.x, b.y)
                    }
                    drawPath(path, color = Color(0xFF16A34A), style = Stroke(width = cell * 0.16f, cap = StrokeCap.Round))
                    drawPath(path, color = Color(0xFF4ADE80), style = Stroke(width = cell * 0.07f, cap = StrokeCap.Round))
                    // Snake head
                    drawCircle(color = Color(0xFFDC2626), radius = cell * 0.18f, center = a)
                    drawCircle(color = Color.White, radius = cell * 0.045f, center = a + Offset(-cell * 0.05f, -cell * 0.05f))
                    drawCircle(color = Color.White, radius = cell * 0.045f, center = a + Offset(cell * 0.05f, -cell * 0.05f))
                }

                // Tokens
                state.positions.forEachIndexed { idx, sq ->
                    val base = snakeSquareCenter(sq, cell)
                    val offset = Offset(
                        ((idx % 2) - 0.5f) * cell * 0.28f,
                        ((idx / 2) - 0.5f) * cell * 0.28f,
                    )
                    val center = if (state.positions.count { it == sq } > 1) base + offset else base
                    val color = SnakeColors[idx % SnakeColors.size]
                    drawCircle(Color.Black.copy(alpha = 0.28f), cell * 0.26f, center + Offset(0f, 3f))
                    drawCircle(Color.White, cell * 0.26f, center)
                    drawCircle(color, cell * 0.2f, center)
                }
            }
        }

        // Dice & Start/Stop Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (canRoll) rainbowBrush else Brush.linearGradient(listOf(RoyalGold.copy(alpha = 0.5f), DeepGold.copy(alpha = 0.5f))))
                .padding(2.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A1D4E).copy(alpha = 0.94f))
                .padding(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onStart,
                        enabled = !state.isStarted || state.winnerIndex != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00C853),
                            contentColor = Color(0xFF052E16),
                            disabledContainerColor = Color.White.copy(alpha = 0.12f),
                            disabledContentColor = Color.White.copy(alpha = 0.4f),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Text("▶ Start Game", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Button(
                        onClick = onStop,
                        enabled = state.isStarted && state.winnerIndex == null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE53935),
                            contentColor = Color.White,
                            disabledContainerColor = Color.White.copy(alpha = 0.12f),
                            disabledContentColor = Color.White.copy(alpha = 0.4f),
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(38.dp),
                    ) {
                        Text("■ Stop Game", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    DiceFace(
                        value = state.diceValue,
                        isRolling = state.isRolling,
                        accentColor = SnakeColors[state.currentPlayerIndex % SnakeColors.size],
                        diceSkin = diceSkin,
                        modifier = Modifier
                            .size(56.dp)
                            .rotate(if (state.isRolling) shakeAngle else 0f)
                            .clickable(enabled = canRoll, onClick = onRoll),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.winnerIndex != null) {
                                "🏆 Player ${state.winnerIndex + 1} Won!"
                            } else {
                                "Player ${state.currentPlayerIndex + 1}${if (currentIsBot) " (Bot)" else " (You)"}"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalGold,
                        )
                        Text(
                            text = state.statusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onRoll,
                        enabled = canRoll,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SnakeColors[state.currentPlayerIndex % SnakeColors.size],
                            contentColor = contrastingText(SnakeColors[state.currentPlayerIndex % SnakeColors.size]),
                        ),
                    ) {
                        Text(
                            text = when {
                                state.winnerIndex != null -> "DONE"
                                !state.isStarted -> "PAUSED"
                                state.isRolling -> "..."
                                else -> "ROLL"
                            },
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }

    if (showMenu) {
        InMatchMenuDialog(
            title = "Snakes & Ladders",
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            vibrationEnabled = vibrationEnabled,
            showSaveOption = false,
            rainbowBrush = rainbowBrush,
            onToggleSound = onToggleSound,
            onToggleMusic = onToggleMusic,
            onToggleVibration = onToggleVibration,
            onSaveGame = {},
            onRestart = onReset,
            onRequestExit = { showExitConfirm = true },
            onDismiss = { showMenu = false },
        )
    }

    if (showRules) {
        QuickRulesDialog(
            isSnakesAndLadders = true,
            rainbowBrush = rainbowBrush,
            onDismiss = { showRules = false },
        )
    }

    if (showExitConfirm) {
        ExitConfirmDialog(
            rainbowBrush = rainbowBrush,
            showSaveHint = false,
            onConfirmExit = {
                showExitConfirm = false
                onExitHome()
            },
            onDismiss = { showExitConfirm = false },
        )
    }
}

private fun snakeSquareToGrid(square: Int): Pair<Int, Int> {
    val zero = (square - 1).coerceIn(0, 99)
    val rowFromBottom = zero / 10
    val colInRow = zero % 10
    val col = if (rowFromBottom % 2 == 0) colInRow else 9 - colInRow
    val row = 9 - rowFromBottom
    return col to row
}

private fun snakeSquareCenter(square: Int, cell: Float): Offset {
    val (col, row) = snakeSquareToGrid(square)
    return Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
}

@Composable
internal fun TournamentBracketScreen(
    bracket: TournamentBracket,
    rainbowBrush: Brush,
    onPlayMatch: (Int) -> Unit,
    onSimulateMatch: (Int) -> Unit,
    onNewTournament: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onBackHome,
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                ) {
                    Text("← Home", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
                Column {
                    Text("8-Player Bracket", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                    Text("Offline Bot Knockout", fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f))
                }
            }
            OutlinedButton(
                onClick = onNewTournament,
                border = BorderStroke(1.dp, RoyalGold),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text("New", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
            }
        }

        if (bracket.champion != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(rainbowBrush)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF1A1040))
                    .padding(14.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("🏆 Champion: ${bracket.champion}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                    Text("Grand Prize: +1,200 Coins & +20 Diamonds", fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        listOf(0 to "Quarterfinals", 1 to "Semifinals", 2 to "Grand Final").forEach { (round, title) ->
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
            bracket.matches.filter { it.round == round }.forEach { match ->
                val ready = match.winner == null && match.player1 != "TBD" && match.player2 != "TBD"
                val hasHuman = match.player1IsHuman || match.player2IsHuman
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (ready && hasHuman) rainbowBrush else Brush.linearGradient(listOf(RoyalGold.copy(alpha = 0.35f), Color.White.copy(alpha = 0.15f))))
                        .padding(1.5.dp)
                        .clip(RoundedCornerShape(12.5.dp))
                        .background(Color(0xFF0A1D4E).copy(alpha = 0.94f))
                        .padding(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${match.player1}  vs  ${match.player2}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                )
                                Text(
                                    text = when {
                                        match.winner != null -> "Winner: ${match.winner}"
                                        !ready -> "Waiting for previous round"
                                        hasHuman -> "Your match — play live or simulate"
                                        else -> "AI vs AI match"
                                    },
                                    fontSize = 11.sp,
                                    color = if (match.winner != null) Color(0xFF00E676) else Color.White.copy(alpha = 0.7f),
                                )
                            }
                            if (ready) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (hasHuman) {
                                        Button(
                                            onClick = { onPlayMatch(match.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853), contentColor = Color(0xFF052E16)),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Text("Play", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onSimulateMatch(match.id) },
                                        border = BorderStroke(1.dp, RoyalGold),
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Text("Sim", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
