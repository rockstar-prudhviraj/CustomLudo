package com.prudhviraj.prudhviludo

import android.content.Context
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

    private val _hubState = MutableStateFlow(AppHubState())
    val hubState: StateFlow<AppHubState> = _hubState.asStateFlow()

    private var appContext: Context? = null
    private var persistenceLoaded: Boolean = false
    private var turnJob: Job? = null
    private var snakesJob: Job? = null
    private var celebrationCounter: Long = 0L
    private var hapticCounter: Long = 0L
    private val soundManager = LudoSoundManager()
    private val musicPlayer = LudoMusicPlayer()

    init {
        musicPlayer.setEnabled(_uiState.value.musicEnabled)
    }

    fun attachContext(context: Context) {
        if (persistenceLoaded) return
        persistenceLoaded = true
        val appCtx = context.applicationContext
        appContext = appCtx

        val data = runCatching { AppPersistence.load(appCtx) }.getOrNull() ?: return
        soundManager.enabled = data.soundEnabled
        musicPlayer.setEnabled(data.musicEnabled)

        _uiState.value = _uiState.value.copy(
            soundEnabled = data.soundEnabled,
            musicEnabled = data.musicEnabled,
            vibrationEnabled = data.vibrationEnabled,
        )
        _hubState.value = _hubState.value.copy(
            coins = data.coins,
            diamonds = data.diamonds,
            ownedThemeIds = data.ownedThemeIds,
            ownedDiceIds = data.ownedDiceIds,
            ownedTokenIds = data.ownedTokenIds,
            ownedPetIds = data.ownedPetIds,
            equippedThemeId = data.equippedThemeId,
            equippedDiceId = data.equippedDiceId,
            equippedTokenId = data.equippedTokenId,
            equippedPetId = data.equippedPetId,
            notificationsEnabled = data.notificationsEnabled,
            language = data.language,
            seasonXp = data.seasonXp,
            seasonPassPremium = data.seasonPassPremium,
            claimedFreeTiers = data.claimedFreeTiers,
            claimedPremiumTiers = data.claimedPremiumTiers,
            claimedDealIds = data.claimedDealIds,
            lastSpinDay = data.lastSpinDay,
            lastBonusClaimDay = data.lastBonusClaimDay,
            lastQuestDay = data.lastQuestDay,
            quests = data.quests,
            savedMatch = data.savedMatch,
        )
    }

    private fun persist() {
        val ctx = appContext ?: return
        AppPersistence.saveHub(ctx, _hubState.value, _uiState.value)
    }

    private fun safeAdd(current: Int, delta: Int): Int =
        (current.toLong() + delta.toLong()).coerceIn(0L, 999_999_999L).toInt()

    private fun postToast(message: String) {
        _hubState.value = _hubState.value.copy(toastMessage = message)
    }

    fun clearToast() {
        if (_hubState.value.toastMessage != null) {
            _hubState.value = _hubState.value.copy(toastMessage = null)
        }
    }

    private fun triggerHaptic() {
        if (!_uiState.value.vibrationEnabled) return
        _uiState.value = _uiState.value.copy(hapticEventId = ++hapticCounter)
    }

    // --- Navigation ---

    fun navigateTo(screen: AppScreen, storeSection: StoreSection? = null, inventoryTab: InventoryTab? = null) {
        if (screen != AppScreen.MATCH) {
            cancelTurnJob()
            _uiState.value = _uiState.value.copy(isRolling = false)
        }
        if (screen != AppScreen.SNAKES_AND_LADDERS) {
            cancelSnakesJob()
            _hubState.value = _hubState.value.copy(
                snakesState = _hubState.value.snakesState.copy(isRolling = false)
            )
        }
        _hubState.value = _hubState.value.copy(
            currentScreen = screen,
            storeSection = storeSection ?: _hubState.value.storeSection,
            inventoryTab = inventoryTab ?: _hubState.value.inventoryTab,
        )
    }

    fun setInventoryTab(tab: InventoryTab) {
        _hubState.value = _hubState.value.copy(inventoryTab = tab)
    }

    fun setStoreSection(section: StoreSection) {
        _hubState.value = _hubState.value.copy(storeSection = section)
    }

    fun setShowGlobalSettings(show: Boolean) {
        _hubState.value = _hubState.value.copy(showGlobalSettings = show)
    }

    // --- Settings ---

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundManager.enabled = next
        _uiState.value = _uiState.value.copy(soundEnabled = next)
        if (next) soundManager.playBonusRoll()
        persist()
    }

    fun toggleMusic() {
        val next = !_uiState.value.musicEnabled
        musicPlayer.setEnabled(next)
        _uiState.value = _uiState.value.copy(musicEnabled = next)
        persist()
    }

    fun toggleVibration() {
        val next = !_uiState.value.vibrationEnabled
        _uiState.value = _uiState.value.copy(vibrationEnabled = next)
        if (next) triggerHaptic()
        persist()
    }

    fun toggleNotifications() {
        val next = !_hubState.value.notificationsEnabled
        _hubState.value = _hubState.value.copy(notificationsEnabled = next)
        persist()
        postToast(if (next) "Local reward reminders enabled." else "Notifications turned off.")
    }

    fun setLanguage(language: AppLanguage) {
        _hubState.value = _hubState.value.copy(language = language)
        persist()
        postToast("Language set to ${language.englishName}.")
    }

    fun restorePurchasesOffline() {
        postToast("All unlocked items are stored locally on this device — nothing missing!")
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

    // --- Mode Launches ---

    fun launchComputerMatch(
        playerCount: Int,
        humanColor: PlayerColor,
        subMode: ComputerSubMode,
        themeId: String? = null,
    ) {
        val clamped = playerCount.coerceIn(2, 4)
        val others = PlayerColor.entries.filter { it != humanColor }
        val players = listOf(humanColor) + others.take(clamped - 1)
        val seats = players.associateWith { if (it == humanColor) SeatType.HUMAN else SeatType.BOT }

        if (themeId != null && themeId in _hubState.value.ownedThemeIds) {
            _hubState.value = _hubState.value.copy(equippedThemeId = themeId)
        }

        cancelTurnJob()
        soundManager.playReset()
        _uiState.value = LudoUiState(
            playerCount = clamped,
            activePlayers = players,
            seatTypes = seats,
            playerNames = _uiState.value.playerNames,
            playerAvatars = _uiState.value.playerAvatars,
            currentTurn = humanColor,
            tokens = createInitialTokens(players),
            selectedTheme = _uiState.value.selectedTheme,
            soundEnabled = _uiState.value.soundEnabled,
            musicEnabled = _uiState.value.musicEnabled,
            vibrationEnabled = _uiState.value.vibrationEnabled,
            showTutorial = false,
            isGameStarted = true,
            matchModeLabel = "Computer • ${subMode.label} (${clamped}P)",
            isRushPace = subMode == ComputerSubMode.RUSH,
            statusMessage = "Game started! ${humanColor.displayName}'s turn — roll 5 or 6 to unlock!",
        )
        _hubState.value = _hubState.value.copy(currentScreen = AppScreen.MATCH)
        persist()
        scheduleBotTurnIfNeeded()
    }

    fun launchPassAndPlayMatch(
        playerCount: Int,
        subMode: PassAndPlaySubMode,
        seatTypes: Map<PlayerColor, SeatType>,
        playerNames: Map<PlayerColor, String>,
    ) {
        val clamped = playerCount.coerceIn(2, 6)
        val players = PlayerColor.entries.take(clamped)
        val mergedNames = _uiState.value.playerNames.toMutableMap().apply {
            players.forEach { color ->
                val custom = playerNames[color]?.trim()?.take(14)
                if (!custom.isNullOrBlank()) put(color, custom)
            }
        }
        val finalSeats = players.associateWith { color -> seatTypes[color] ?: SeatType.HUMAN }

        cancelTurnJob()
        soundManager.playReset()
        _uiState.value = LudoUiState(
            playerCount = clamped,
            activePlayers = players,
            seatTypes = finalSeats,
            playerNames = mergedNames,
            playerAvatars = _uiState.value.playerAvatars,
            currentTurn = players.first(),
            tokens = createInitialTokens(players),
            selectedTheme = _uiState.value.selectedTheme,
            soundEnabled = _uiState.value.soundEnabled,
            musicEnabled = _uiState.value.musicEnabled,
            vibrationEnabled = _uiState.value.vibrationEnabled,
            showTutorial = false,
            isGameStarted = true,
            matchModeLabel = "Pass N Play • ${subMode.label} (${clamped}P)",
            isRushPace = subMode == PassAndPlaySubMode.QUICK,
            statusMessage = "Game started! ${mergedNames[players.first()] ?: players.first().displayName}'s turn!",
        )
        _hubState.value = _hubState.value.copy(currentScreen = AppScreen.MATCH)
        persist()
        scheduleBotTurnIfNeeded()
    }

    // --- Save & Resume Offline Match ---

    fun saveCurrentMatch() {
        val s = _uiState.value
        if (s.activePlayers.isEmpty() || s.tokens.isEmpty()) return
        val saved = SavedLudoMatch(
            playerCount = s.playerCount,
            activePlayers = s.activePlayers,
            seatTypes = s.seatTypes,
            playerNames = s.playerNames,
            playerAvatars = s.playerAvatars,
            captures = s.captures,
            currentTurn = s.currentTurn,
            diceValue = s.diceValue,
            hasRolledThisTurn = s.hasRolledThisTurn,
            consecutiveSixes = s.consecutiveSixes,
            bonusRollsRemaining = s.bonusRollsRemaining,
            tokens = s.tokens,
            winners = s.winners,
            matchModeLabel = s.matchModeLabel,
            isRushPace = s.isRushPace,
            savedAtMillis = System.currentTimeMillis(),
        )
        _hubState.value = _hubState.value.copy(savedMatch = saved)
        persist()
        postToast("Match saved! Resume anytime from Home.")
    }

    fun resumeSavedMatch() {
        val saved = _hubState.value.savedMatch ?: return
        if (saved.activePlayers.isEmpty() || saved.tokens.isEmpty() || saved.currentTurn !in saved.activePlayers) {
            _hubState.value = _hubState.value.copy(savedMatch = null)
            persist()
            postToast("Saved match was corrupted and has been cleared.")
            return
        }
        cancelTurnJob()
        soundManager.playBonusRoll()
        _uiState.value = LudoUiState(
            playerCount = saved.playerCount,
            activePlayers = saved.activePlayers,
            seatTypes = saved.seatTypes,
            playerNames = saved.playerNames,
            playerAvatars = saved.playerAvatars,
            captures = saved.captures,
            currentTurn = saved.currentTurn,
            diceValue = saved.diceValue,
            isRolling = false,
            hasRolledThisTurn = saved.hasRolledThisTurn,
            consecutiveSixes = saved.consecutiveSixes,
            bonusRollsRemaining = saved.bonusRollsRemaining,
            tokens = saved.tokens,
            winners = saved.winners,
            selectedTheme = _uiState.value.selectedTheme,
            soundEnabled = _uiState.value.soundEnabled,
            musicEnabled = _uiState.value.musicEnabled,
            vibrationEnabled = _uiState.value.vibrationEnabled,
            showTutorial = false,
            isGameStarted = true,
            matchModeLabel = saved.matchModeLabel,
            isRushPace = saved.isRushPace,
            statusMessage = "Resumed saved match! ${saved.playerNames[saved.currentTurn] ?: saved.currentTurn.displayName}'s turn.",
        )
        _hubState.value = _hubState.value.copy(currentScreen = AppScreen.MATCH)
        scheduleBotTurnIfNeeded()
    }

    fun deleteSavedMatch() {
        _hubState.value = _hubState.value.copy(savedMatch = null)
        persist()
        postToast("Saved match cleared.")
    }

    // --- Inventory & Store ---

    private fun purchaseWithCurrency(cost: Int, currency: CurrencyType): Boolean {
        val hub = _hubState.value
        return when (currency) {
            CurrencyType.COINS -> {
                if (hub.coins < cost) {
                    postToast("Not enough Coins! Visit Store or Spin Wheel.")
                    false
                } else {
                    _hubState.value = hub.copy(coins = hub.coins - cost)
                    true
                }
            }
            CurrencyType.DIAMONDS -> {
                if (hub.diamonds < cost) {
                    postToast("Not enough Diamonds! Claim daily bonus or quests.")
                    false
                } else {
                    _hubState.value = hub.copy(diamonds = hub.diamonds - cost)
                    true
                }
            }
        }
    }

    fun selectOrBuyTheme(skin: BoardSkin) {
        val hub = _hubState.value
        if (skin.id in hub.ownedThemeIds) {
            _hubState.value = hub.copy(equippedThemeId = skin.id)
            soundManager.playBonusRoll()
            postToast("Equipped ${skin.label} theme.")
            persist()
            return
        }
        if (purchaseWithCurrency(skin.cost, skin.currency)) {
            val updated = _hubState.value
            _hubState.value = updated.copy(
                ownedThemeIds = updated.ownedThemeIds + skin.id,
                equippedThemeId = skin.id,
            )
            soundManager.playVictory()
            postToast("Unlocked & equipped ${skin.label}!")
            persist()
        }
    }

    fun selectOrBuyDice(skin: DiceSkin) {
        val hub = _hubState.value
        if (skin.id in hub.ownedDiceIds) {
            _hubState.value = hub.copy(equippedDiceId = skin.id)
            soundManager.playBonusRoll()
            postToast("Equipped ${skin.label} dice.")
            persist()
            return
        }
        if (purchaseWithCurrency(skin.cost, skin.currency)) {
            val updated = _hubState.value
            _hubState.value = updated.copy(
                ownedDiceIds = updated.ownedDiceIds + skin.id,
                equippedDiceId = skin.id,
            )
            soundManager.playVictory()
            postToast("Unlocked & equipped ${skin.label}!")
            persist()
        }
    }

    fun selectOrBuyToken(skin: TokenSkin) {
        val hub = _hubState.value
        if (skin.id in hub.ownedTokenIds) {
            _hubState.value = hub.copy(equippedTokenId = skin.id)
            soundManager.playBonusRoll()
            postToast("Equipped ${skin.label} tokens.")
            persist()
            return
        }
        if (purchaseWithCurrency(skin.cost, skin.currency)) {
            val updated = _hubState.value
            _hubState.value = updated.copy(
                ownedTokenIds = updated.ownedTokenIds + skin.id,
                equippedTokenId = skin.id,
            )
            soundManager.playVictory()
            postToast("Unlocked & equipped ${skin.label}!")
            persist()
        }
    }

    fun selectOrBuyPet(pet: PetCompanion) {
        val hub = _hubState.value
        if (pet.id in hub.ownedPetIds) {
            _hubState.value = hub.copy(equippedPetId = pet.id)
            soundManager.playBonusRoll()
            postToast(if (pet == PetCompanion.NONE) "Pet hidden." else "${pet.label} is now cheering you on!")
            persist()
            return
        }
        if (purchaseWithCurrency(pet.cost, pet.currency)) {
            val updated = _hubState.value
            _hubState.value = updated.copy(
                ownedPetIds = updated.ownedPetIds + pet.id,
                equippedPetId = pet.id,
            )
            soundManager.playVictory()
            postToast("Adopted ${pet.label}!")
            persist()
        }
    }

    fun claimOfflineCurrencyPack(coins: Int, diamonds: Int, label: String) {
        val hub = _hubState.value
        _hubState.value = hub.copy(
            coins = safeAdd(hub.coins, coins),
            diamonds = safeAdd(hub.diamonds, diamonds),
        )
        soundManager.playBonusRoll()
        postToast("Added $label (offline mode).")
        persist()
    }

    fun buyDailyDeal(dealId: String, costDiamonds: Int, themeToUnlock: BoardSkin?, coinBonus: Int) {
        val hub = _hubState.value
        if (dealId in hub.claimedDealIds) {
            postToast("Daily deal already claimed today.")
            return
        }
        if (!purchaseWithCurrency(costDiamonds, CurrencyType.DIAMONDS)) return
        val updated = _hubState.value
        _hubState.value = updated.copy(
            coins = safeAdd(updated.coins, coinBonus),
            ownedThemeIds = if (themeToUnlock != null) updated.ownedThemeIds + themeToUnlock.id else updated.ownedThemeIds,
            equippedThemeId = themeToUnlock?.id ?: updated.equippedThemeId,
            claimedDealIds = updated.claimedDealIds + dealId,
        )
        soundManager.playVictory()
        postToast("Bundle unlocked!")
        persist()
    }

    fun spinWheel() {
        val hub = _hubState.value
        val today = AppPersistence.todayKey()
        if (hub.isSpinning) return
        if (hub.lastSpinDay == today) {
            postToast("Daily spin already used! Come back tomorrow.")
            return
        }
        val sliceIndex = Random.nextInt(SpinWheelSlices.size)
        val slice = SpinWheelSlices[sliceIndex]
        val sliceAngle = 360f / SpinWheelSlices.size
        val targetRotation = hub.spinWheelAngle + 1440f + (360f - (sliceIndex * sliceAngle + sliceAngle / 2f)) % 360f

        _hubState.value = hub.copy(
            isSpinning = true,
            spinWheelAngle = targetRotation,
            lastSpinReward = null,
        )
        soundManager.playDiceRoll()
        viewModelScope.launch {
            delay(1800.milliseconds)
            val latest = _hubState.value
            if (!latest.isSpinning) return@launch
            val rewardText = if (slice.diamonds > 0) "${slice.diamonds} Diamonds" else "${slice.coins} Coins"
            _hubState.value = latest.copy(
                isSpinning = false,
                coins = safeAdd(latest.coins, slice.coins),
                diamonds = safeAdd(latest.diamonds, slice.diamonds),
                lastSpinDay = today,
                lastSpinReward = "Won $rewardText!",
            )
            incrementQuestProgress("spin_1", 1)
            soundManager.playVictory()
            postToast("Spin Wheel: Won $rewardText!")
            persist()
        }
    }

    fun claimDailyBonus() {
        val hub = _hubState.value
        val today = AppPersistence.todayKey()
        if (hub.lastBonusClaimDay == today) {
            postToast("Daily bonus already claimed today.")
            return
        }
        _hubState.value = hub.copy(
            coins = safeAdd(hub.coins, 400),
            diamonds = safeAdd(hub.diamonds, 8),
            lastBonusClaimDay = today,
        )
        soundManager.playBonusRoll()
        postToast("Claimed +400 Coins & +8 Diamonds (offline reward)!")
        persist()
    }

    private fun incrementQuestProgress(questId: String, amount: Int) {
        val hub = _hubState.value
        val updated = hub.quests.map { q ->
            if (q.id == questId && !q.claimed) {
                q.copy(progress = (q.progress + amount).coerceAtMost(q.target))
            } else {
                q
            }
        }
        _hubState.value = hub.copy(quests = updated)
    }

    fun claimQuestReward(questId: String) {
        val hub = _hubState.value
        val quest = hub.quests.firstOrNull { it.id == questId } ?: return
        if (!quest.isComplete || quest.claimed) return
        _hubState.value = hub.copy(
            coins = safeAdd(hub.coins, quest.rewardCoins),
            diamonds = safeAdd(hub.diamonds, quest.rewardDiamonds),
            seasonXp = safeAdd(hub.seasonXp, quest.rewardXp),
            quests = hub.quests.map { if (it.id == questId) it.copy(claimed = true) else it },
        )
        soundManager.playVictory()
        postToast("Quest claimed: +${quest.rewardCoins} Coins & +${quest.rewardXp} XP!")
        persist()
    }

    fun unlockSeasonPassPremium() {
        val hub = _hubState.value
        if (hub.seasonPassPremium) return
        if (!purchaseWithCurrency(40, CurrencyType.DIAMONDS)) return
        _hubState.value = _hubState.value.copy(seasonPassPremium = true)
        soundManager.playVictory()
        postToast("Season Pass Premium track unlocked!")
        persist()
    }

    fun claimSeasonTier(tier: SeasonTier, premium: Boolean) {
        val hub = _hubState.value
        if (hub.seasonXp < tier.requiredXp) return
        if (premium) {
            if (!hub.seasonPassPremium || tier.tier in hub.claimedPremiumTiers) return
            _hubState.value = hub.copy(
                coins = safeAdd(hub.coins, tier.premiumCoins),
                diamonds = safeAdd(hub.diamonds, tier.premiumDiamonds),
                claimedPremiumTiers = hub.claimedPremiumTiers + tier.tier,
            )
        } else {
            if (tier.tier in hub.claimedFreeTiers) return
            _hubState.value = hub.copy(
                coins = safeAdd(hub.coins, tier.freeCoins),
                diamonds = safeAdd(hub.diamonds, tier.freeDiamonds),
                claimedFreeTiers = hub.claimedFreeTiers + tier.tier,
            )
        }
        soundManager.playBonusRoll()
        postToast("Claimed Season Tier ${tier.tier}!")
        persist()
    }

    // --- Snakes & Ladders Companion Mode ---

    fun launchSnakesAndLadders(layout: SnakesLayout, playerCount: Int, vsBots: Boolean) {
        val clamped = playerCount.coerceIn(2, 4)
        val seats = List(clamped) { idx ->
            if (!vsBots || idx == 0) SeatType.HUMAN else SeatType.BOT
        }
        cancelSnakesJob()
        soundManager.playReset()
        _hubState.value = _hubState.value.copy(
            currentScreen = AppScreen.SNAKES_AND_LADDERS,
            snakesState = SnakesUiState(
                layout = layout,
                playerCount = clamped,
                seatTypes = seats,
                positions = List(clamped) { 1 },
                currentPlayerIndex = 0,
                diceValue = 6,
                isRolling = false,
                isStarted = true,
                winnerIndex = null,
                statusMessage = "Player 1's turn — roll to climb!",
            ),
        )
        scheduleSnakesBotIfNeeded()
    }

    fun startSnakesGame() {
        val s = _hubState.value.snakesState
        if (s.winnerIndex != null) {
            launchSnakesAndLadders(
                layout = s.layout,
                playerCount = s.playerCount,
                vsBots = s.seatTypes.drop(1).any { it == SeatType.BOT },
            )
            return
        }
        _hubState.value = _hubState.value.copy(
            snakesState = s.copy(
                isStarted = true,
                statusMessage = "Game resumed! Player ${s.currentPlayerIndex + 1}'s turn.",
            )
        )
        scheduleSnakesBotIfNeeded()
    }

    fun stopSnakesGame() {
        cancelSnakesJob()
        val s = _hubState.value.snakesState
        _hubState.value = _hubState.value.copy(
            snakesState = s.copy(
                isStarted = false,
                isRolling = false,
                statusMessage = "Game paused. Press Start to resume.",
            )
        )
    }

    fun resetSnakesGame() {
        val s = _hubState.value.snakesState
        cancelSnakesJob()
        soundManager.playReset()
        _hubState.value = _hubState.value.copy(
            snakesState = s.copy(
                positions = List(s.playerCount) { 1 },
                currentPlayerIndex = 0,
                diceValue = 6,
                isRolling = false,
                isStarted = false,
                winnerIndex = null,
                statusMessage = "Board reset. Press Start to play!",
            )
        )
    }

    fun rollSnakesDice(fromBot: Boolean = false) {
        val s = _hubState.value.snakesState
        if (!s.isStarted || s.isRolling || s.winnerIndex != null) return
        val isBot = s.seatTypes.getOrNull(s.currentPlayerIndex) == SeatType.BOT
        if (!fromBot && isBot) return

        cancelSnakesJob()
        snakesJob = viewModelScope.launch {
            _hubState.value = _hubState.value.copy(snakesState = s.copy(isRolling = true))
            soundManager.playDiceRoll()
            triggerHaptic()
            delay(320.milliseconds)

            val latest = _hubState.value.snakesState
            if (!latest.isStarted || latest.winnerIndex != null) return@launch

            val rolled = Random.nextInt(1, 7)
            val idx = latest.currentPlayerIndex
            if (latest.playerCount <= 0 || idx !in latest.positions.indices) return@launch
            val oldPos = latest.positions[idx]
            val candidate = oldPos + rolled
            var newPos = if (candidate <= 100) candidate else oldPos
            var note = "P${idx + 1} rolled $rolled"

            if (candidate > 100) {
                note += " (need exact ${100 - oldPos})"
            } else {
                val ladderTop = latest.layout.ladders[newPos]
                val snakeTail = latest.layout.snakes[newPos]
                if (ladderTop != null) {
                    newPos = ladderTop
                    note += " — Ladder up to $newPos!"
                    soundManager.playHomeReached()
                } else if (snakeTail != null) {
                    newPos = snakeTail
                    note += " — Snake down to $newPos!"
                    soundManager.playCapture()
                    triggerHaptic()
                } else {
                    note += " → square $newPos"
                    soundManager.playTokenMove()
                }
            }

            val updatedPositions = latest.positions.toMutableList().apply { this[idx] = newPos }
            val won = newPos == 100
            if (won) {
                soundManager.playVictory()
                triggerHaptic()
                val hub = _hubState.value
                _hubState.value = hub.copy(
                    coins = safeAdd(hub.coins, 350),
                    seasonXp = safeAdd(hub.seasonXp, 20),
                    snakesState = latest.copy(
                        positions = updatedPositions,
                        diceValue = rolled,
                        isRolling = false,
                        isStarted = false,
                        winnerIndex = idx,
                        statusMessage = "Player ${idx + 1} wins! (+350 Coins)",
                    ),
                )
                incrementQuestProgress("finish_1", 1)
                persist()
            } else {
                val nextIdx = if (rolled == 6) idx else (idx + 1) % latest.playerCount
                if (rolled == 6) note += " • Bonus roll!"
                _hubState.value = _hubState.value.copy(
                    snakesState = latest.copy(
                        positions = updatedPositions,
                        currentPlayerIndex = nextIdx,
                        diceValue = rolled,
                        isRolling = false,
                        statusMessage = note,
                    )
                )
                scheduleSnakesBotIfNeeded()
            }
        }
    }

    private fun scheduleSnakesBotIfNeeded() {
        val s = _hubState.value.snakesState
        if (!s.isStarted || s.isRolling || s.winnerIndex != null) return
        if (s.seatTypes.getOrNull(s.currentPlayerIndex) != SeatType.BOT) return
        cancelSnakesJob()
        snakesJob = viewModelScope.launch {
            delay(650.milliseconds)
            val latest = _hubState.value.snakesState
            if (latest.isStarted && !latest.isRolling && latest.winnerIndex == null &&
                latest.seatTypes.getOrNull(latest.currentPlayerIndex) == SeatType.BOT
            ) {
                rollSnakesDice(fromBot = true)
            }
        }
    }

    private fun cancelSnakesJob() {
        snakesJob?.cancel()
        snakesJob = null
    }

    // --- Offline 8-Slot Tournament Bracket ---

    fun startNewTournament() {
        _hubState.value = _hubState.value.copy(tournament = TournamentBracket())
        postToast("New 8-player local bracket created!")
    }

    fun simulateTournamentMatch(matchId: Int) {
        val bracket = _hubState.value.tournament
        val match = bracket.matches.firstOrNull { it.id == matchId } ?: return
        if (match.winner != null || match.player1 == "TBD" || match.player2 == "TBD") return
        val winner = if (Random.nextBoolean()) match.player1 else match.player2
        applyTournamentWinner(matchId, winner)
    }

    fun playTournamentMatchInLudo(matchId: Int) {
        val bracket = _hubState.value.tournament
        val match = bracket.matches.firstOrNull { it.id == matchId } ?: return
        if (match.winner != null || match.player1 == "TBD" || match.player2 == "TBD") return

        val players = listOf(PlayerColor.RED, PlayerColor.GREEN)
        val humanIsP1 = match.player1IsHuman
        val seats = mapOf(
            PlayerColor.RED to if (humanIsP1) SeatType.HUMAN else SeatType.BOT,
            PlayerColor.GREEN to if (match.player2IsHuman) SeatType.HUMAN else SeatType.BOT,
        )
        val names = _uiState.value.playerNames.toMutableMap().apply {
            put(PlayerColor.RED, match.player1)
            put(PlayerColor.GREEN, match.player2)
        }
        val roundLabel = when (match.round) {
            0 -> "Quarterfinal"
            1 -> "Semifinal"
            else -> "Grand Final"
        }

        cancelTurnJob()
        soundManager.playReset()
        _uiState.value = LudoUiState(
            playerCount = 2,
            activePlayers = players,
            seatTypes = seats,
            playerNames = names,
            playerAvatars = _uiState.value.playerAvatars,
            currentTurn = PlayerColor.RED,
            tokens = createInitialTokens(players),
            selectedTheme = _uiState.value.selectedTheme,
            soundEnabled = _uiState.value.soundEnabled,
            musicEnabled = _uiState.value.musicEnabled,
            vibrationEnabled = _uiState.value.vibrationEnabled,
            showTutorial = false,
            isGameStarted = true,
            matchModeLabel = "Tournament • $roundLabel",
            activeTournamentMatchId = matchId,
            statusMessage = "${match.player1} vs ${match.player2} — winner advances!",
        )
        _hubState.value = _hubState.value.copy(currentScreen = AppScreen.MATCH)
        scheduleBotTurnIfNeeded()
    }

    private fun applyTournamentWinner(matchId: Int, winnerName: String) {
        val bracket = _hubState.value.tournament
        val updated = bracket.matches.map { m ->
            if (m.id == matchId) m.copy(winner = winnerName) else m
        }.toMutableList()
        if (updated.size < 7) return

        val match = updated.firstOrNull { it.id == matchId } ?: return
        val isHumanWinner = (match.player1IsHuman && winnerName == match.player1) ||
            (match.player2IsHuman && winnerName == match.player2)

        when (matchId) {
            0 -> updated[4] = updated[4].copy(player1 = winnerName, player1IsHuman = isHumanWinner)
            1 -> updated[4] = updated[4].copy(player2 = winnerName, player2IsHuman = isHumanWinner)
            2 -> updated[5] = updated[5].copy(player1 = winnerName, player1IsHuman = isHumanWinner)
            3 -> updated[5] = updated[5].copy(player2 = winnerName, player2IsHuman = isHumanWinner)
            4 -> updated[6] = updated[6].copy(player1 = winnerName, player1IsHuman = isHumanWinner)
            5 -> updated[6] = updated[6].copy(player2 = winnerName, player2IsHuman = isHumanWinner)
        }

        val champion = if (matchId == 6) winnerName else bracket.champion
        var coins = _hubState.value.coins
        var diamonds = _hubState.value.diamonds
        var rewardClaimed = bracket.rewardClaimed
        if (matchId == 6 && !rewardClaimed) {
            rewardClaimed = true
            if (isHumanWinner) {
                coins = safeAdd(coins, 1200)
                diamonds = safeAdd(diamonds, 20)
                postToast("Champion! +1200 Coins & +20 Diamonds!")
            } else {
                postToast("$winnerName won the tournament!")
            }
            soundManager.playVictory()
        } else {
            soundManager.playBonusRoll()
            postToast("$winnerName advances!")
        }

        _hubState.value = _hubState.value.copy(
            coins = coins,
            diamonds = diamonds,
            tournament = TournamentBracket(
                matches = updated,
                champion = champion,
                rewardClaimed = rewardClaimed,
            ),
        )
        persist()
    }

    // --- Core Ludo Controls (Existing Rules Preserved) ---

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
                vibrationEnabled = current.vibrationEnabled,
                showTutorial = false,
                isGameStarted = true,
                matchModeLabel = current.matchModeLabel,
                isRushPace = current.isRushPace,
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
            vibrationEnabled = _uiState.value.vibrationEnabled,
            showTutorial = _uiState.value.showTutorial,
            isGameStarted = false,
            matchModeLabel = "Custom • ${clamped}P",
            statusMessage = "$clamped-player game ready. Press Start to begin!",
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
        _uiState.value = current.copy(
            seatTypes = updatedSeats,
            isRolling = !resetRolling && current.isRolling,
            statusMessage = "${current.playerName(color)} set to $label.",
        )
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
            statusMessage = "$modeLabel enabled.",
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
            statusMessage = "${current.playerName(firstPlayer)} is Human; others are Bots.",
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
            vibrationEnabled = current.vibrationEnabled,
            showTutorial = current.showTutorial,
            isGameStarted = true,
            matchModeLabel = current.matchModeLabel,
            isRushPace = current.isRushPace,
            activeTournamentMatchId = current.activeTournamentMatchId,
            statusMessage = "Board restarted! ${current.playerName(firstPlayer)}'s turn.",
        )
        scheduleBotTurnIfNeeded()
    }

    fun rollDice(fromBot: Boolean = false) {
        val current = _uiState.value
        if (!current.isGameStarted || current.showTutorial || current.isRolling || current.hasRolledThisTurn || isGameOver(current)) return
        if (!fromBot && current.isCurrentTurnBot) return

        val turnOwner = current.currentTurn
        val rollDelayMs = if (current.isRushPace) 180L else 320L
        val botMoveDelayMs = if (current.isRushPace) 240L else 450L
        cancelTurnJob()

        turnJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRolling = true)
            soundManager.playDiceRoll()
            triggerHaptic()
            delay(rollDelayMs.milliseconds)

            val stateAfterDelay = _uiState.value
            if (!stateAfterDelay.isGameStarted || stateAfterDelay.showTutorial || stateAfterDelay.currentTurn != turnOwner || isGameOver(stateAfterDelay)) return@launch

            val rolled = Random.nextInt(1, 7)
            if (!fromBot) {
                incrementQuestProgress("roll_10", 1)
            }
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
                    statusMessage = "Four 6s in a row! ${stateAfterDelay.playerName(turnOwner)}'s turn is cancelled.",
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
                        statusMessage = "${stateAfterDelay.playerName(turnOwner)} rolled $rolled (no legal move). $remainingBonusAfterRoll extra roll(s) left.",
                    )
                } else {
                    _uiState.value = stateAfterDelay.copy(
                        diceValue = rolled,
                        isRolling = false,
                        hasRolledThisTurn = false,
                        consecutiveSixes = 0,
                        bonusRollsRemaining = 0,
                        currentTurn = nextPlayer(stateAfterDelay),
                        statusMessage = "${stateAfterDelay.playerName(turnOwner)} rolled $rolled (no legal move).",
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
                statusMessage = "${stateAfterDelay.playerName(turnOwner)} rolled $rolled. Pick a token.",
            )

            if (_uiState.value.isCurrentTurnBot && _uiState.value.currentTurn == turnOwner) {
                val chosenId = LudoBotAi.chooseTokenId(_uiState.value, rolled) ?: legalTokens.random()
                delay(botMoveDelayMs.milliseconds)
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
                isVictory = playerFinishedAll,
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
            playerFinishedAll -> {
                soundManager.playVictory()
                triggerHaptic()
            }
            reachedHome -> soundManager.playHomeReached()
            capturedCount > 0 -> {
                soundManager.playCapture()
                triggerHaptic()
                if (!fromBot) incrementQuestProgress("capture_2", capturedCount)
            }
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
            statusMessage = status,
        )

        if (isGameOver(nextState)) {
            _uiState.value = nextState.copy(isGameStarted = false)
            val hub = _hubState.value
            val winnerColor = nextState.winners.firstOrNull()
            val winnerName = winnerColor?.let { nextState.playerName(it) } ?: "Winner"
            _hubState.value = hub.copy(
                coins = safeAdd(hub.coins, 500),
                seasonXp = safeAdd(hub.seasonXp, 35),
            )
            incrementQuestProgress("finish_1", 1)
            nextState.activeTournamentMatchId?.let { matchId ->
                applyTournamentWinner(matchId, winnerName)
            }
            persist()
        } else {
            _uiState.value = nextState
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
        winners: List<PlayerColor> = state.winners,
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

        val waitRollMs = if (state.isRushPace) 260L else 550L
        val waitMoveMs = if (state.isRushPace) 220L else 450L
        cancelTurnJob()
        val turnOwner = state.currentTurn

        turnJob = viewModelScope.launch {
            if (!state.hasRolledThisTurn) {
                delay(waitRollMs.milliseconds)
                val latest = _uiState.value
                if (latest.isGameStarted && !latest.showTutorial && latest.isCurrentTurnBot && latest.currentTurn == turnOwner && !latest.hasRolledThisTurn && !latest.isRolling) {
                    rollDice(fromBot = true)
                }
            } else {
                val legalIds = movableTokenIds(state, state.diceValue)
                if (legalIds.isNotEmpty()) {
                    delay(waitMoveMs.milliseconds)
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
        cancelSnakesJob()
        musicPlayer.release()
        soundManager.release()
    }
}
