package com.prudhviraj.prudhviludo

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object BoardGeometry {
    // 10 safe global indices on the 52-tile loop
    val safeGlobalIndices: Set<Int> = setOf(0, 8, 13, 21, 26, 34, 39, 47, 5, 31)

    // Clockwise 15x15 grid coordinates (col, row) for the 52 outer squares
    val mainTrackCells: List<Pair<Int, Int>> = listOf(
        1 to 6,  2 to 6,  3 to 6,  4 to 6,  5 to 6,
        6 to 5,  6 to 4,  6 to 3,  6 to 2,  6 to 1,  6 to 0,
        7 to 0,  8 to 0,
        8 to 1,  8 to 2,  8 to 3,  8 to 4,  8 to 5,
        9 to 6,  10 to 6, 11 to 6, 12 to 6, 13 to 6, 14 to 6,
        14 to 7, 14 to 8,
        13 to 8, 12 to 8, 11 to 8, 10 to 8, 9 to 8,
        8 to 9,  8 to 10, 8 to 11, 8 to 12, 8 to 13, 8 to 14,
        7 to 14, 6 to 14,
        6 to 13, 6 to 12, 6 to 11, 6 to 10, 6 to 9,
        5 to 8,  4 to 8,  3 to 8,  2 to 8,  1 to 8,  0 to 8,
        0 to 7,  0 to 6,
    )

    internal fun startIndex(color: PlayerColor): Int = when (color) {
        PlayerColor.RED -> 0
        PlayerColor.GREEN -> 13
        PlayerColor.YELLOW -> 26
        PlayerColor.BLUE -> 39
        PlayerColor.PURPLE -> 6
        PlayerColor.ORANGE -> 32
    }

    fun globalTrackIndex(color: PlayerColor, progress: Int): Int? {
        if (progress !in (0..MAIN_TRACK_LAST_PROGRESS)) return null
        return (startIndex(color) + progress) % 52
    }

    fun isSafeGlobalIndex(globalIndex: Int): Boolean = globalIndex in safeGlobalIndices

    fun isSafePosition(color: PlayerColor, progress: Int): Boolean {
        val global = globalTrackIndex(color, progress) ?: return false
        return isSafeGlobalIndex(global)
    }

    fun homeColumnCell(owner: PlayerColor, stepIndex: Int): Pair<Int, Int> {
        val clamped = stepIndex.coerceIn(0, 4)
        return when (owner) {
            PlayerColor.RED -> (1 + clamped) to 7
            PlayerColor.GREEN -> 7 to (1 + clamped)
            PlayerColor.YELLOW -> (13 - clamped) to 7
            PlayerColor.BLUE -> 7 to (13 - clamped)
            PlayerColor.PURPLE -> (2 + clamped) to 6
            PlayerColor.ORANGE -> (12 - clamped) to 8
        }
    }

    fun yardSlots(owner: PlayerColor): List<Pair<Float, Float>> = when (owner) {
        PlayerColor.RED -> listOf(
            2f to 2f, 4f to 2f, 2f to 4f, 4f to 4f, 3f to 3f
        )
        PlayerColor.GREEN -> listOf(
            11f to 2f, 13f to 2f, 11f to 4f, 13f to 4f, 12f to 3f
        )
        PlayerColor.BLUE -> listOf(
            2f to 11f, 4f to 11f, 2f to 13f, 4f to 13f, 3f to 12f
        )
        PlayerColor.YELLOW -> listOf(
            11f to 11f, 13f to 11f, 11f to 13f, 13f to 13f, 12f to 12f
        )
        PlayerColor.PURPLE -> listOf(
            6.5f to 0.5f, 7.5f to 0.5f, 6.5f to 1.5f, 7.5f to 1.5f, 7f to 1f
        )
        PlayerColor.ORANGE -> listOf(
            6.5f to 13.5f, 7.5f to 13.5f, 6.5f to 14.5f, 7.5f to 14.5f, 7f to 14f
        )
    }

    fun tokenCenter(
        token: TokenState,
        allTokens: List<TokenState>,
        cell: Float
    ): Offset {
        val owner = token.color
        val ownerStart = startIndex(owner)

        if (token.progress == -1) {
            val slots = yardSlots(owner)
            val (col, row) = slots[token.id % slots.size]
            return Offset(col * cell, row * cell)
        }

        if (token.progress >= HOME_FINISH_PROGRESS) {
            return finishedTokenCenter(token, allTokens, cell)
        }

        val (col, row) = if (token.progress in 0..MAIN_TRACK_LAST_PROGRESS) {
            val global = (ownerStart + token.progress) % 52
            mainTrackCells[global]
        } else {
            homeColumnCell(owner, token.progress - 51)
        }

        val coLocated = allTokens.filter { (_, otherColor, otherProgress) ->
            when (otherProgress) {
                in 0..MAIN_TRACK_LAST_PROGRESS ->
                    token.progress in 0..MAIN_TRACK_LAST_PROGRESS &&
                        ((startIndex(otherColor) + otherProgress) % 52) ==
                        ((ownerStart + token.progress) % 52)
                in 51 until HOME_FINISH_PROGRESS ->
                    token.progress in 51 until HOME_FINISH_PROGRESS &&
                        otherColor == owner && otherProgress == token.progress
                else -> false
            }
        }

        val stackIndex = coLocated
            .indexOfFirst { it.color == owner && it.id == token.id }
            .coerceAtLeast(0)

        val jitter = if (coLocated.size > 1) {
            val angle = 2.0 * PI * stackIndex / coLocated.size
            Offset(
                (cos(angle) * cell * 0.19f).toFloat(),
                (sin(angle) * cell * 0.19f).toFloat()
            )
        } else {
            Offset.Zero
        }

        return Offset((col + 0.5f) * cell, (row + 0.5f) * cell) + jitter
    }

    private fun finishedTokenCenter(
        token: TokenState,
        allTokens: List<TokenState>,
        cell: Float
    ): Offset {
        val owner = token.color
        val finished = allTokens.filter { it.color == owner && it.progress >= HOME_FINISH_PROGRESS }
        val idx = finished.indexOfFirst { it.id == token.id }.coerceAtLeast(0)
        val spread = (idx - (finished.size - 1) / 2f) * cell * 0.28f
        val (baseX, baseY) = when (owner) {
            PlayerColor.RED -> 6.58f * cell to 7.5f * cell + spread
            PlayerColor.GREEN -> 7.5f * cell + spread to 6.58f * cell
            PlayerColor.YELLOW -> 8.42f * cell to 7.5f * cell + spread
            PlayerColor.BLUE -> 7.5f * cell + spread to 8.42f * cell
            PlayerColor.PURPLE -> 6.85f * cell + spread * 0.6f to 6.95f * cell
            PlayerColor.ORANGE -> 8.15f * cell + spread * 0.6f to 8.05f * cell
        }
        return Offset(baseX, baseY)
    }
}