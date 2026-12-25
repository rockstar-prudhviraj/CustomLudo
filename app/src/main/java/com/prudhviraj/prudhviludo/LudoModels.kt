package com.prudhviraj.prudhviludo

import androidx.compose.ui.graphics.Color

enum class PlayerColor(
    val displayName: String,
    val primary: Color,
) {
    RED("Red", Color(0xFFE53935)),
    GREEN("Green", Color(0xFF43A047)),
    YELLOW("Yellow", Color(0xFFFDD835)),
    BLUE("Blue", Color(0xFF1E88E5)),
    PURPLE("Purple", Color(0xFF8E24AA)),
    ORANGE("Orange", Color(0xFFFB8C00))
}

enum class SeatType {
    HUMAN,
    BOT
}

enum class FestivalTheme(val label: String) {
    AUTO("Auto"),
    NOEL("Noel"),
    NEW_YEAR("New Year"),
    HOLI("Holi"),
    DIWALI("Diwali")
}

const val TOKENS_PER_PLAYER = 5
const val MAIN_TRACK_LAST_PROGRESS = 50
const val HOME_FINISH_PROGRESS = 56 // -1 = yard, 0..50 = main track, 51..55 = 5-square home path, 56 = center Home
const val MAX_CONSECUTIVE_SIXES = 4
const val SIX_BONUS_ROLLS = 2
const val CAPTURE_BONUS_ROLLS = 2
const val HOME_BONUS_ROLLS = 0
val UNLOCK_ROLLS: Set<Int> = setOf(5, 6)

val AVATAR_OPTIONS: List<String> = listOf(
    "👑", "🔥", "⚡", "🦁", "🚀", "🎯", "🌟", "💎", "🐉", "🎲"
)

data class CelebrationEvent(
    val id: Long,
    val color: Color,
    val isVictory: Boolean
)

data class TokenState(
    val id: Int,
    val color: PlayerColor,
    val progress: Int = -1 // -1 = yard, 0..55 = track/home path, 56 = finished (center Home)
)

data class LudoUiState(
    val playerCount: Int = 4,
    val activePlayers: List<PlayerColor> = PlayerColor.entries.take(4),
    val seatTypes: Map<PlayerColor, SeatType> = defaultSeatTypes(PlayerColor.entries.take(4), botsEnabled = true),
    val playerNames: Map<PlayerColor, String> = defaultPlayerNames(),
    val playerAvatars: Map<PlayerColor, String> = defaultPlayerAvatars(),
    val captures: Map<PlayerColor, Int> = emptyMap(),
    val currentTurn: PlayerColor = PlayerColor.RED,
    val diceValue: Int = 6,
    val isRolling: Boolean = false,
    val hasRolledThisTurn: Boolean = false,
    val consecutiveSixes: Int = 0,
    val bonusRollsRemaining: Int = 0,
    val tokens: List<TokenState> = createInitialTokens(PlayerColor.entries.take(4)),
    val selectedTheme: FestivalTheme = FestivalTheme.AUTO,
    val statusMessage: String = "Press Start to begin the game!",
    val winners: List<PlayerColor> = emptyList(),
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val showTutorial: Boolean = true,
    val isGameStarted: Boolean = false,
    val matchModeLabel: String = "Pass N Play • 4P",
    val isRushPace: Boolean = false,
    val activeTournamentMatchId: Int? = null,
    val celebrationEvent: CelebrationEvent? = null,
    val hapticEventId: Long = 0L,
) {
    val currentSeatType: SeatType
        get() = seatTypes[currentTurn] ?: SeatType.HUMAN

    val isCurrentTurnBot: Boolean
        get() = currentSeatType == SeatType.BOT

    fun playerName(color: PlayerColor): String =
        playerNames[color]?.takeIf { it.isNotBlank() } ?: color.displayName

    fun playerAvatar(color: PlayerColor): String =
        playerAvatars[color]?.takeIf { it.isNotBlank() } ?: color.displayName.first().toString()
}

fun defaultPlayerNames(): Map<PlayerColor, String> =
    PlayerColor.entries.associateWith { it.displayName }

fun defaultPlayerAvatars(): Map<PlayerColor, String> = mapOf(
    PlayerColor.RED to "👑",
    PlayerColor.GREEN to "🦁",
    PlayerColor.YELLOW to "⚡",
    PlayerColor.BLUE to "💎",
    PlayerColor.PURPLE to "🐉",
    PlayerColor.ORANGE to "🔥"
)

fun defaultSeatTypes(
    players: List<PlayerColor>,
    botsEnabled: Boolean
): Map<PlayerColor, SeatType> = players.mapIndexed { index, color ->
    color to if ((index == 0) || !botsEnabled) SeatType.HUMAN else SeatType.BOT
}.toMap()

fun createInitialTokens(players: List<PlayerColor>): List<TokenState> =
    players.flatMap { color ->
        (0 until TOKENS_PER_PLAYER).map { id -> TokenState(id = id, color = color, progress = -1) }
    }