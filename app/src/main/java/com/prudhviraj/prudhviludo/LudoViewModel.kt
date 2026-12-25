package com.prudhviraj.prudhviludo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.milliseconds

class LudoViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LudoUiState())
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    private var turnJob: Job? = null
    private var celebrationCounter: Long = 0L
    private val soundManager = LudoSoundManager()
    private val musicPlayer = LudoMusicPlayer()

    init {
        musicPlayer.setEnabled(_uiState.value.musicEnabled)
    }

    fun renamePlayer(color: PlayerColor, newName: String, newAvatar: String? = null) {
        val current = _uiState.value
        val trimmed = newName.trim().take(14).ifBlank { color.displayName }
        val updatedNames = current.playerNames.toMutableMap().apply {
            put(color, trimmed)
        }
        val updatedAvatars = if (!newAvatar.isNullOrBlank()) {
            current.playerAvatars.toMutableMap().apply {
                put(color, newAvatar)
            }
        } else {
            current.playerAvatars
        }
        _uiState.value = current.copy(
            playerNames = updatedNames,
            playerAvatars = updatedAvatars,
            statusMessage = "${color.displayName} is now playing as $trimmed.",
        )
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundManager.enabled = next
        _uiState.value = _uiState.value.copy(soundEnabled = next)
        if (next) {
            soundManager.playBonusRoll()
        }
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        musicPlayer.setEnabled(next)
        _uiState.value = _uiState.value.copy(musicEnabled = next)
    }

    fun pauseMusic() {
        musicPlayer.pause()
    }

    fun resumeMusic() {
        musicPlayer.resume()
    }

    fun showTutorial() {
        cancelTurnJob()
        _uiState.value = _uiState.value.copy(
            showTutorial = true,
            isRolling = false,
        )
    }

    fun dismissTutorial() {
        if (!_uiState.value.showTutorial) return
        _uiState.value = _uiState.value.copy(showTutorial = false)
        scheduleBotTurnIfNeeded()
    }

    fun startGame() {
        val current = _uiState.value
        val firstPlayer = current.activePlayers.firstOrNull() ?: return

        if (isGameOver(current)) {
            cancelTurnJob()
            soundManager.playBonusRoll()
            _uiState.value = LudoUiState(
                playerCount = current.playerCount,
                activePlayers = current.activePlayers,
                seatTypes = current.seatTypes,
                playerNames = current.playerNames,
                playerAvatars = current.playerAvatars,
                currentTurn = firstPlayer,
                tokens = createInitialTokens(current.activePlayers),
                selectedTheme = current.selectedTheme,
                soundEnabled = current.soundEnabled,
                musicEnabled = current.musicEnabled,
                showTutorial = false,
                isGameStarted = true,
                statusMessage = "New game started! ${current.playerName(firstPlayer)}'s turn.",
            )
            scheduleBotTurnIfNeeded()
            return
        }

        if (current.isGameStarted) return

        val actor = current.playerName(current.currentTurn)
        val hasProgress = current.hasRolledThisTurn ||
            current.winners.isNotEmpty() ||
            current.captures.isNotEmpty() ||
            current.tokens.any { it.progress >= 0 }
        val message = when {
            current.hasRolledThisTurn -> "Game resumed! $actor rolled ${current.diceValue}. Pick a token."
            hasProgress -> "Game resumed! $actor's turn."
            else -> "Game started! $actor's turn — roll 5 or 6 to unlock!"
        }
        soundManager.playBonusRoll()
        _uiState.value = current.copy(
            showTutorial = false,
            isGameStarted = true,
            isRolling = false,
            statusMessage = message,
        )
        scheduleBotTurnIfNeeded()
    }

    fun stopGame() {
        val current = _uiState.value
        if (!current.isGameStarted && !current.isRolling) return

        cancelTurnJob()
        _uiState.value = current.copy(
            isGameStarted = false,
            isRolling = false,
            statusMessage = "Game stopped. Press Start to resume.",
        )
    }

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(2, 6)
        val players = PlayerColor.entries.take(clamped)
        val prevSeats = _uiState.value.seatTypes
        val updatedSeats = players.mapIndexed { index, color ->
            color to (prevSeats[color] ?: if (index == 0) SeatType.HUMAN else SeatType.BOT)
        }.toMap()

        cancelTurnJob()
        soundManager.playReset()
        _uiState.value = LudoUiState(
            playerCount = clamped,
            activePlayers = players,
            seatTypes = updatedSeats,
            playerNames = _uiState.value.playerNames,
            playerAvatars = _uiState.value.playerAvatars,
            currentTurn = players.first(),
            tokens = createInitialTokens(players),
            selectedTheme = _uiState.value.selectedTheme,
            soundEnabled = _uiState.value.soundEnabled,
            musicEnabled = _uiState.value.musicEnabled,
            showTutorial = _uiState.value.showTutorial,
            isGameStarted = false,
            statusMessage = "$clamped-player game ready. Press Start to begin!"
        )
    }

    fun setSeatType(color: PlayerColor, seatType: SeatType) {
        val current = _uiState.value
        if (color !in current.activePlayers) return

        val updatedSeats = current.seatTypes.toMutableMap().apply {
            put(color, seatType)
        }
        val label = if (seatType == SeatType.BOT) "Bot" else "Human"
        val resetRolling = seatType == SeatType.HUMAN && current.currentTurn == color
        if (resetRolling) {
            cancelTurnJob()
        }
        val updatedState = current.copy(
            seatTypes = updatedSeats,
            isRolling = !resetRolling && current.isRolling,
            statusMessage = "${current.playerName(color)} set to $label."
        )
        _uiState.value = updatedState
        scheduleBotTurnIfNeeded()
    }

    fun toggleSeatType(color: PlayerColor) {
        val current = _uiState.value.seatTypes[color] ?: SeatType.HUMAN
        val next = if (current == SeatType.HUMAN) SeatType.BOT else SeatType.HUMAN
        setSeatType(color, next)
    }

    fun setAllSeats(seatType: SeatType) {
        val current = _uiState.value
        if (current.activePlayers.isEmpty()) return

        val updatedSeats = current.activePlayers.associateWith { seatType }
        val modeLabel = if (seatType == SeatType.BOT) "All Bots" else "All Human (Pass & Play)"
        cancelTurnJob()
        _uiState.value = current.copy(
            seatTypes = updatedSeats,
            isRolling = false,
            statusMessage = "$modeLabel enabled."
        )
        scheduleBotTurnIfNeeded()
    }

    fun setOneVsBots() {
        val current = _uiState.value
        val firstPlayer = current.activePlayers.firstOrNull() ?: return

        val updatedSeats = current.activePlayers.mapIndexed { index, color ->
            color to if (index == 0) SeatType.HUMAN else SeatType.BOT
        }.toMap()
        cancelTurnJob()
        _uiState.value = current.copy(
            seatTypes = updatedSeats,
            isRolling = false,
            statusMessage = "${current.playerName(firstPlayer)} is Human; others are Bots."
        )
        scheduleBotTurnIfNeeded()
    }

    fun setFestivalTheme(theme: FestivalTheme) {
        _uiState.value = _uiState.value.copy(selectedTheme = theme)
    }

    fun resetGame() {
        val current = _uiState.value
        val firstPlayer = current.activePlayers.firstOrNull() ?: return

        cancelTurnJob()
        soundManager.playReset()
        _uiState.value = LudoUiState(
            playerCount = current.playerCount,
            activePlayers = current.activePlayers,
            seatTypes = current.seatTypes,
            playerNames = current.playerNames,
            playerAvatars = current.playerAvatars,
            currentTurn = firstPlayer,
            tokens = createInitialTokens(current.activePlayers),
            selectedTheme = current.selectedTheme,
            soundEnabled = current.soundEnabled,
            musicEnabled = current.musicEnabled,
            showTutorial = current.showTutorial,
            isGameStarted = false,
            statusMessage = "Board reset. Press Start to begin!"
        )
    }

    fun rollDice(fromBot: Boolean = false) {
        val current = _uiState.value
        if (!current.isGameStarted || current.showTutorial || current.isRolling || current.hasRolledThisTurn || isGameOver(current)) return
        if (!fromBot && current.isCurrentTurnBot) return

        val turnOwner = current.currentTurn
        cancelTurnJob()

        turnJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRolling = true)
            soundManager.playDiceRoll()
            delay(320.milliseconds)

            val stateAfterDelay = _uiState.value
            if (stateAfterDelay.currentTurn != turnOwner || isGameOver(stateAfterDelay)) return@launch

            val rolled = Random.nextInt(1, 7)
            val nextSixes = if (rolled == 6) stateAfterDelay.consecutiveSixes + 1 else 0
            val remainingBonusAfterRoll = (stateAfterDelay.bonusRollsRemaining - 1).coerceAtLeast(0)

            if (nextSixes >= MAX_CONSECUTIVE_SIXES) {
                soundManager.playTurnForfeit()
                val next = nextPlayer(stateAfterDelay)
                _uiState.value = stateAfterDelay.copy(
                    diceValue = rolled,
                    isRolling = false,
                    hasRolledThisTurn = false,
                    consecutiveSixes = 0,
                    bonusRollsRemaining = 0,
                    currentTurn = next,
                    statusMessage = "Four 6s in a row! ${stateAfterDelay.playerName(turnOwner)}'s turn is cancelled."
                )
                scheduleBotTurnIfNeeded()
                return@launch
            }

            val legalTokens = movableTokenIds(stateAfterDelay, rolled)
            if (legalTokens.isEmpty()) {
                if (remainingBonusAfterRoll > 0) {
                    _uiState.value = stateAfterDelay.copy(
                        diceValue = rolled,
                        isRolling = false,
                        hasRolledThisTurn = false,
                        consecutiveSixes = nextSixes,
                        bonusRollsRemaining = remainingBonusAfterRoll,
                        statusMessage = "${stateAfterDelay.playerName(turnOwner)} rolled $rolled (no legal move). $remainingBonusAfterRoll extra roll(s) left."
                    )
                } else {
                    _uiState.value = stateAfterDelay.copy(
                        diceValue = rolled,
                        isRolling = false,
                        hasRolledThisTurn = false,
                        consecutiveSixes = 0,
                        bonusRollsRemaining = 0,
                        currentTurn = nextPlayer(stateAfterDelay),
                        statusMessage = "${stateAfterDelay.playerName(turnOwner)} rolled $rolled (no legal move)."
                    )
                }
                scheduleBotTurnIfNeeded()
                return@launch
            }

            _uiState.value = stateAfterDelay.copy(
                diceValue = rolled,
                isRolling = false,
                hasRolledThisTurn = true,
                consecutiveSixes = nextSixes,
                bonusRollsRemaining = remainingBonusAfterRoll,
                statusMessage = "${stateAfterDelay.playerName(turnOwner)} rolled $rolled. Pick a token."
            )

            if (_uiState.value.isCurrentTurnBot && _uiState.value.currentTurn == turnOwner) {
                val chosenId = LudoBotAi.chooseTokenId(_uiState.value, rolled) ?: legalTokens.random()
                delay(450.milliseconds)
                val latest = _uiState.value
                if (latest.isCurrentTurnBot && latest.currentTurn == turnOwner && latest.hasRolledThisTurn) {
                    moveToken(chosenId, fromBot = true)
                }
            }
        }
    }

    fun moveToken(tokenId: Int, fromBot: Boolean = false) {
        val current = _uiState.value
        if (!current.isGameStarted || current.showTutorial || current.isRolling || !current.hasRolledThisTurn || isGameOver(current)) return
        if (!fromBot && current.isCurrentTurnBot) return

        val legalIds = movableTokenIds(current, current.diceValue)
        if (tokenId !in legalIds) return

        val dice = current.diceValue
        val movingToken = current.tokens.firstOrNull { (id, color, _) ->
            color == current.currentTurn && id == tokenId
        } ?: return
        val nextProgress = if (movingToken.progress == -1) 0 else movingToken.progress + dice

        val destGlobal = BoardGeometry.globalTrackIndex(current.currentTurn, nextProgress)
        val canCaptureHere = destGlobal != null && !BoardGeometry.isSafeGlobalIndex(destGlobal)
        var capturedCount = 0

        val updatedTokens = current.tokens.map { token ->
            when {
                token.color == current.currentTurn && token.id == tokenId ->
                    token.copy(progress = nextProgress)
                canCaptureHere &&
                    token.color != current.currentTurn &&
                    BoardGeometry.globalTrackIndex(token.color, token.progress) == destGlobal -> {
                    capturedCount++
                    token.copy(progress = -1)
                }
                else -> token
            }
        }

        val reachedHome = nextProgress == HOME_FINISH_PROGRESS
        val finishedCount = updatedTokens.count {
            it.color == current.currentTurn && it.progress == HOME_FINISH_PROGRESS
        }
        val playerFinishedAll = finishedCount == TOKENS_PER_PLAYER
        val updatedWinners = if (playerFinishedAll && current.currentTurn !in current.winners) {
            current.winners + current.currentTurn
        } else {
            current.winners
        }

        val bonusFromSix = if (dice == 6) SIX_BONUS_ROLLS else 0
        val bonusFromCapture = if (capturedCount > 0) CAPTURE_BONUS_ROLLS else 0
        val earnedBonus = bonusFromSix + bonusFromCapture + (if (reachedHome) HOME_BONUS_ROLLS else 0)
        val nextBonusRolls = if (playerFinishedAll) {
            0
        } else {
            current.bonusRollsRemaining + earnedBonus
        }

        val keepTurn = !playerFinishedAll && nextBonusRolls > 0
        val nextTurn = if (keepTurn) {
            current.currentTurn
        } else {
            nextPlayer(current, winners = updatedWinners)
        }

        val updatedCaptures = if (capturedCount > 0) {
            current.captures.toMutableMap().apply {
                put(current.currentTurn, (get(current.currentTurn) ?: 0) + capturedCount)
            }
        } else {
            current.captures
        }

        val newCelebration = if (playerFinishedAll || capturedCount > 0) {
            CelebrationEvent(
                id = ++celebrationCounter,
                color = current.currentTurn.primary,
                isVictory = playerFinishedAll
            )
        } else {
            current.celebrationEvent
        }

        val actorName = current.playerName(current.currentTurn)
        val status = buildString {
            append("$actorName moved token #${tokenId + 1}")
            when {
                playerFinishedAll -> append(" and finished all $TOKENS_PER_PLAYER tokens!")
                reachedHome -> append(" into Home (0 extra roll).")
                capturedCount > 0 -> append(" and captured $capturedCount opponent token(s)!")
                else -> append(".")
            }
            if (keepTurn) {
                append(" $nextBonusRolls extra roll(s) remaining.")
            }
        }

        when {
            playerFinishedAll -> soundManager.playVictory()
            reachedHome -> soundManager.playHomeReached()
            capturedCount > 0 -> soundManager.playCapture()
            movingToken.progress == -1 -> soundManager.playTokenUnlock()
            else -> soundManager.playTokenMove()
        }
        if (!playerFinishedAll && dice == 6) {
            soundManager.playBonusRoll()
        }

        val nextState = current.copy(
            tokens = updatedTokens,
            captures = updatedCaptures,
            winners = updatedWinners,
            currentTurn = nextTurn,
            hasRolledThisTurn = false,
            bonusRollsRemaining = nextBonusRolls,
            consecutiveSixes = if (keepTurn) current.consecutiveSixes else 0,
            celebrationEvent = newCelebration,
            statusMessage = status
        )
        _uiState.value = if (isGameOver(nextState)) {
            nextState.copy(isGameStarted = false)
        } else {
            nextState
        }
        scheduleBotTurnIfNeeded()
    }

    private fun movableTokenIds(state: LudoUiState, dice: Int): Set<Int> {
        return state.tokens
            .asSequence()
            .filter { it.color == state.currentTurn && LudoBotAi.isLegalMove(it, dice) }
            .map { it.id }
            .toSet()
    }

    private fun isGameOver(state: LudoUiState): Boolean {
        return state.activePlayers.isNotEmpty() &&
            state.winners.size >= (state.activePlayers.size - 1).coerceAtLeast(1)
    }

    private fun nextPlayer(
        state: LudoUiState,
        winners: List<PlayerColor> = state.winners
    ): PlayerColor {
        val players = state.activePlayers
        if (players.isEmpty()) return state.currentTurn
        val currentIdx = players.indexOf(state.currentTurn).coerceAtLeast(0)
        for (offset in 1..players.size) {
            val candidate = players[(currentIdx + offset) % players.size]
            if (candidate !in winners) return candidate
        }
        return players.first()
    }

    private fun scheduleBotTurnIfNeeded() {
        val state = _uiState.value
        if (!state.isGameStarted || state.showTutorial || state.activePlayers.isEmpty() || isGameOver(state)) return
        if (!state.isCurrentTurnBot || state.isRolling) return

        cancelTurnJob()
        val turnOwner = state.currentTurn

        turnJob = viewModelScope.launch {
            if (!state.hasRolledThisTurn) {
                delay(550.milliseconds)
                val latest = _uiState.value
                if (latest.isGameStarted && !latest.showTutorial && latest.isCurrentTurnBot && latest.currentTurn == turnOwner && !latest.hasRolledThisTurn && !latest.isRolling) {
                    rollDice(fromBot = true)
                }
            } else {
                val legalIds = movableTokenIds(state, state.diceValue)
                if (legalIds.isNotEmpty()) {
                    delay(450.milliseconds)
                    val latest = _uiState.value
                    if (latest.isGameStarted && !latest.showTutorial && latest.isCurrentTurnBot && latest.currentTurn == turnOwner && latest.hasRolledThisTurn && !latest.isRolling) {
                        val chosenId = LudoBotAi.chooseTokenId(latest, latest.diceValue) ?: legalIds.random()
                        moveToken(chosenId, fromBot = true)
                    }
                }
            }
        }
    }

    private fun cancelTurnJob() {
        turnJob?.cancel()
        turnJob = null
    }

    override fun onCleared() {
        cancelTurnJob()
        musicPlayer.release()
        soundManager.release()
    }
}