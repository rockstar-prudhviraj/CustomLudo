package com.prudhviraj.prudhviludo

import kotlin.random.Random

enum class BotDifficulty {
    CASUAL,
    SMART,
    AGGRESSIVE
}

object LudoBotAi {

    fun chooseTokenId(
        state: LudoUiState,
        dice: Int,
        difficulty: BotDifficulty = BotDifficulty.SMART,
    ): Int? {
        val myTokens = state.tokens.filter { (_, color, _) -> color == state.currentTurn }
        val legalTokens = myTokens.filter { isLegalMove(it, dice) }
        if (legalTokens.isEmpty()) return null
        if (legalTokens.size == 1) return legalTokens.first().id

        if ((difficulty == BotDifficulty.CASUAL) && (Random.nextFloat() < 0.35f)) {
            return legalTokens.random().id
        }

        val scored = legalTokens.map { token ->
            token.id to scoreMove(state, token, dice, difficulty)
        }

        val maxScore = scored.maxOf { it.second }
        val bestCandidates = scored.filter { it.second == maxScore }
        return bestCandidates.random().first
    }

    fun isLegalMove(token: TokenState, dice: Int): Boolean {
        return when (token.progress) {
            -1 -> dice in UNLOCK_ROLLS
            in 0 until HOME_FINISH_PROGRESS ->
                token.progress + dice <= HOME_FINISH_PROGRESS
            else -> false
        }
    }

    private fun scoreMove(
        state: LudoUiState,
        token: TokenState,
        dice: Int,
        difficulty: BotDifficulty
    ): Int {
        var score = 0
        val currentProgress = token.progress
        val nextProgress = if (currentProgress == -1) 0 else currentProgress + dice

        // 1. Exiting the yard on 5 or 6 is high priority.
        if (currentProgress == -1 && dice in UNLOCK_ROLLS) {
            score += 65
        }

        // 2. Finishing a token into the center Home triangle.
        if (nextProgress == HOME_FINISH_PROGRESS) {
            score += 120
        }

        // 3. Entering the protected home path (51..55).
        if (currentProgress <= MAIN_TRACK_LAST_PROGRESS &&
            nextProgress in (MAIN_TRACK_LAST_PROGRESS + 1) until HOME_FINISH_PROGRESS
        ) {
            score += 55
        }

        // 4. Capturing an opponent token on a non-safe main track square.
        val destAbs = BoardGeometry.globalTrackIndex(state.currentTurn, nextProgress)
        if (destAbs != null && !BoardGeometry.isSafeGlobalIndex(destAbs)) {
            val enemyTokensAtDest = state.tokens.count { other ->
                other.color != state.currentTurn &&
                    BoardGeometry.globalTrackIndex(other.color, other.progress) == destAbs
            }
            if (enemyTokensAtDest > 0) {
                val captureWeight = if (difficulty == BotDifficulty.AGGRESSIVE) 140 else 100
                score += captureWeight * enemyTokensAtDest
            }
        }

        val currentSafe = BoardGeometry.isSafePosition(state.currentTurn, currentProgress)
        val nextSafe = BoardGeometry.isSafePosition(state.currentTurn, nextProgress)

        // 5. Landing on one of the 10 safe squares.
        if (nextSafe) {
            score += 40
        }

        // 6. Escaping danger if currently on an unsafe square.
        val currentAbs = BoardGeometry.globalTrackIndex(state.currentTurn, currentProgress)
        if (currentAbs != null && !currentSafe) {
            val threatened = isThreatenedByOpponent(state, currentAbs)
            if (threatened) {
                score += if (difficulty == BotDifficulty.AGGRESSIVE) 45 else 75
            }
        }

        // 7. Leaving a safe square only if moving forward is clearly better.
        if (currentSafe && !nextSafe) {
            score -= 15
        }

        // 8. Slight preference for advancing tokens already in play.
        if (currentProgress >= 0) {
            score += nextProgress / 3
        }

        return score
    }

    private fun isThreatenedByOpponent(state: LudoUiState, targetAbsIndex: Int): Boolean {
        return state.tokens.any { other ->
            if (other.color == state.currentTurn) return@any false
            val otherAbs = BoardGeometry.globalTrackIndex(other.color, other.progress)
                ?: return@any false
            val distance = (targetAbsIndex - otherAbs + 52) % 52
            distance in 1..6
        }
    }
}