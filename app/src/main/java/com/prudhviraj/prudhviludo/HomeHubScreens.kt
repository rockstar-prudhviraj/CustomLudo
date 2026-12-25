package com.prudhviraj.prudhviludo

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

@Composable
fun PrudhviLudoAppRoot(
    viewModel: LudoViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    val hub by viewModel.hubState.collectAsState()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) {
        viewModel.attachContext(context)
    }

    LaunchedEffect(state.hapticEventId) {
        if (state.hapticEventId > 0L && state.vibrationEnabled) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    LaunchedEffect(hub.toastMessage) {
        if (hub.toastMessage != null) {
            delay(2200)
            viewModel.clearToast()
        }
    }

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.resumeMusic()
                Lifecycle.Event.ON_PAUSE -> viewModel.pauseMusic()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val forcedFestival = when (state.selectedTheme) {
        FestivalTheme.AUTO -> null
        FestivalTheme.NOEL -> FestivalType.CHRISTMAS
        FestivalTheme.NEW_YEAR -> FestivalType.NEW_YEAR
        FestivalTheme.HOLI -> FestivalType.HOLI
        FestivalTheme.DIWALI -> FestivalType.DIWALI
    }
    val boardTheme = remember(forcedFestival) {
        SeasonalThemeEngine.resolveTheme(forcedFestival)
    }
    val skin = hub.equippedBoardSkin

    val infiniteTransition = rememberInfiniteTransition(label = "appRainbow")
    val rainbowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(5500, easing = LinearEasing), RepeatMode.Restart),
        label = "appRainbowPhase",
    )
    val rainbowBrush = remember(rainbowPhase) {
        val shift = (rainbowPhase * (RainbowStops.size - 1)).toInt()
        val coreColors = RainbowStops.dropLast(1)
        val rotated = List(coreColors.size) { i -> coreColors[(i + shift) % coreColors.size] }
        Brush.linearGradient(colors = rotated + rotated.first())
    }

    val bgBrush = remember(skin, boardTheme, state.selectedTheme) {
        if (state.selectedTheme == FestivalTheme.AUTO || skin != BoardSkin.CLASSIC) {
            Brush.verticalGradient(listOf(skin.topBg, skin.midBg, skin.bottomBg))
        } else {
            Brush.verticalGradient(
                listOf(
                    lerp(skin.topBg, boardTheme.backgroundColor, 0.55f),
                    lerp(skin.midBg, boardTheme.backgroundColor, 0.45f),
                    lerp(skin.bottomBg, boardTheme.backgroundColor, 0.65f),
                )
            )
        }
    }

    val colorScheme = remember(skin) {
        darkColorScheme(
            primary = RoyalGold,
            secondary = skin.accent,
            background = skin.bottomBg,
            surface = Color(0xFF102A63),
            onPrimary = Color(0xFF111827),
            onSecondary = Color.White,
            onBackground = Color.White,
            onSurface = Color.White,
        )
    }

    val labels = remember(hub.language) { localizedLabels(hub.language) }
    var showComputerSetup by remember { mutableStateOf(false) }
    var showPassPlaySetup by remember { mutableStateOf(false) }
    var showSnakesSetup by remember { mutableStateOf(false) }

    val showBottomBar = hub.currentScreen == AppScreen.HOME ||
        hub.currentScreen == AppScreen.INVENTORY ||
        hub.currentScreen == AppScreen.STORE

    MaterialTheme(colorScheme = colorScheme) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(rainbowBrush)
                .padding(5.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(bgBrush)
                .border(1.5.dp, RoyalGold.copy(alpha = 0.7f), RoundedCornerShape(22.dp)),
        ) {
            FloatingSparklesOverlay(phase = rainbowPhase, modifier = Modifier.fillMaxSize())

            if (hub.currentScreen == AppScreen.MATCH) {
                LudoKingScreen(
                    viewModel = viewModel,
                    embeddedInHub = true,
                    boardSkin = skin,
                    diceSkin = hub.equippedDiceSkin,
                    tokenSkin = hub.equippedTokenSkin,
                    pet = hub.equippedPet,
                    onExitToHome = { viewModel.navigateTo(AppScreen.HOME) },
                    onSaveGame = { viewModel.saveCurrentMatch() },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                ) {
                    // Persistent Top Bar on Hub tabs
                    if (showBottomBar) {
                        TopEconomyBar(
                            coins = hub.coins,
                            diamonds = hub.diamonds,
                            onAddCoins = { viewModel.navigateTo(AppScreen.STORE, storeSection = StoreSection.COINS) },
                            onAddDiamonds = { viewModel.navigateTo(AppScreen.STORE, storeSection = StoreSection.DIAMONDS) },
                            onOpenStore = { viewModel.navigateTo(AppScreen.STORE, storeSection = StoreSection.FEATURED) },
                            onOpenSettings = { viewModel.setShowGlobalSettings(true) },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }

                    // Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        when (hub.currentScreen) {
                            AppScreen.HOME -> HomeGridScreen(
                                hub = hub,
                                labels = labels,
                                boardTheme = boardTheme,
                                rainbowBrush = rainbowBrush,
                                onOpenComputer = { showComputerSetup = true },
                                onOpenPassAndPlay = { showPassPlaySetup = true },
                                onOpenSnakes = { showSnakesSetup = true },
                                onOpenTournament = { viewModel.navigateTo(AppScreen.TOURNAMENT) },
                                onResumeSaved = { viewModel.resumeSavedMatch() },
                                onDeleteSaved = { viewModel.deleteSavedMatch() },
                                onOpenSpin = { viewModel.navigateTo(AppScreen.STORE, storeSection = StoreSection.SPIN) },
                                onOpenTutorial = { viewModel.showTutorial() },
                            )
                            AppScreen.INVENTORY -> InventoryScreen(
                                hub = hub,
                                rainbowBrush = rainbowBrush,
                                onSelectTab = { viewModel.setInventoryTab(it) },
                                onSelectTheme = { viewModel.selectOrBuyTheme(it) },
                                onSelectDice = { viewModel.selectOrBuyDice(it) },
                                onSelectToken = { viewModel.selectOrBuyToken(it) },
                                onSelectPet = { viewModel.selectOrBuyPet(it) },
                            )
                            AppScreen.STORE -> StoreAndEventsScreen(
                                hub = hub,
                                rainbowBrush = rainbowBrush,
                                onSelectSection = { viewModel.setStoreSection(it) },
                                onClaimOfflinePack = { c, d, lbl -> viewModel.claimOfflineCurrencyPack(c, d, lbl) },
                                onBuyDailyDeal = { id, cost, t, bonus -> viewModel.buyDailyDeal(id, cost, t, bonus) },
                                onSpinWheel = { viewModel.spinWheel() },
                                onClaimDailyBonus = { viewModel.claimDailyBonus() },
                                onClaimQuest = { viewModel.claimQuestReward(it) },
                                onUnlockSeasonPremium = { viewModel.unlockSeasonPassPremium() },
                                onClaimSeasonTier = { tier, prem -> viewModel.claimSeasonTier(tier, prem) },
                            )
                            AppScreen.SNAKES_AND_LADDERS -> SnakesAndLaddersScreen(
                                state = hub.snakesState,
                                diceSkin = hub.equippedDiceSkin,
                                soundEnabled = state.soundEnabled,
                                musicEnabled = state.musicEnabled,
                                vibrationEnabled = state.vibrationEnabled,
                                rainbowBrush = rainbowBrush,
                                onRoll = { viewModel.rollSnakesDice() },
                                onStart = { viewModel.startSnakesGame() },
                                onStop = { viewModel.stopSnakesGame() },
                                onReset = { viewModel.resetSnakesGame() },
                                onToggleSound = { viewModel.toggleSound() },
                                onToggleMusic = { viewModel.toggleMusic() },
                                onToggleVibration = { viewModel.toggleVibration() },
                                onExitHome = { viewModel.navigateTo(AppScreen.HOME) },
                            )
                            AppScreen.TOURNAMENT -> TournamentBracketScreen(
                                bracket = hub.tournament,
                                rainbowBrush = rainbowBrush,
                                onPlayMatch = { viewModel.playTournamentMatchInLudo(it) },
                                onSimulateMatch = { viewModel.simulateTournamentMatch(it) },
                                onNewTournament = { viewModel.startNewTournament() },
                                onBackHome = { viewModel.navigateTo(AppScreen.HOME) },
                            )
                            AppScreen.MATCH -> Unit
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // Bottom Navigation Bar
                    if (showBottomBar) {
                        BottomNavigationBar(
                            currentScreen = hub.currentScreen,
                            labels = labels,
                            onSelect = { screen -> viewModel.navigateTo(screen) },
                        )
                    }
                }
            }

            // Toast notification banner
            AnimatedVisibility(
                visible = hub.toastMessage != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 60.dp, start = 18.dp, end = 18.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0A1D4E),
                    border = BorderStroke(1.5.dp, RoyalGold),
                    shadowElevation = 6.dp,
                ) {
                    Text(
                        text = hub.toastMessage.orEmpty(),
                        color = RoyalGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }

            if (hub.showGlobalSettings) {
                GlobalSettingsDialog(
                    soundEnabled = state.soundEnabled,
                    musicEnabled = state.musicEnabled,
                    vibrationEnabled = state.vibrationEnabled,
                    notificationsEnabled = hub.notificationsEnabled,
                    language = hub.language,
                    rainbowBrush = rainbowBrush,
                    onToggleSound = { viewModel.toggleSound() },
                    onToggleMusic = { viewModel.toggleMusic() },
                    onToggleVibration = { viewModel.toggleVibration() },
                    onToggleNotifications = { viewModel.toggleNotifications() },
                    onSelectLanguage = { viewModel.setLanguage(it) },
                    onRestorePurchases = { viewModel.restorePurchasesOffline() },
                    onOpenTutorial = { viewModel.showTutorial() },
                    onDismiss = { viewModel.setShowGlobalSettings(false) },
                )
            }

            if (showComputerSetup) {
                ComputerSetupDialog(
                    ownedThemeIds = hub.ownedThemeIds,
                    equippedThemeId = hub.equippedThemeId,
                    rainbowBrush = rainbowBrush,
                    onStart = { count, color, subMode, themeId ->
                        showComputerSetup = false
                        viewModel.launchComputerMatch(count, color, subMode, themeId)
                    },
                    onDismiss = { showComputerSetup = false },
                )
            }

            if (showPassPlaySetup) {
                PassAndPlaySetupDialog(
                    initialNames = state.playerNames,
                    rainbowBrush = rainbowBrush,
                    onStart = { count, subMode, seats, names ->
                        showPassPlaySetup = false
                        viewModel.launchPassAndPlayMatch(count, subMode, seats, names)
                    },
                    onDismiss = { showPassPlaySetup = false },
                )
            }

            if (showSnakesSetup) {
                SnakesSetupDialog(
                    rainbowBrush = rainbowBrush,
                    onStart = { layout, count, vsBots ->
                        showSnakesSetup = false
                        viewModel.launchSnakesAndLadders(layout, count, vsBots)
                    },
                    onDismiss = { showSnakesSetup = false },
                )
            }

            if (state.showTutorial) {
                TutorialDialog(
                    rainbowBrush = rainbowBrush,
                    onDismiss = { viewModel.dismissTutorial() },
                )
            }
        }
    }
}

@Composable
private fun TopEconomyBar(
    coins: Int,
    diamonds: Int,
    onAddCoins: () -> Unit,
    onAddDiamonds: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CurrencyPill(icon = "🪙", value = coins, onClick = onAddCoins, modifier = Modifier.weight(1f))
        CurrencyPill(icon = "💎", value = diamonds, onClick = onAddDiamonds, modifier = Modifier.weight(1f))
        Surface(
            onClick = onOpenStore,
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF0A1D4E).copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.7f)),
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("🛒", fontSize = 17.sp)
            }
        }
        Surface(
            onClick = onOpenSettings,
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFF0A1D4E).copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.7f)),
            modifier = Modifier.size(38.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("⚙", fontSize = 18.sp, color = RoyalGold)
            }
        }
    }
}

@Composable
private fun CurrencyPill(
    icon: String,
    value: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A1D4E).copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.65f)),
        modifier = modifier.height(38.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(icon, fontSize = 14.sp)
                Text(
                    text = value.toString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 1,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF00C853)),
            ) {
                Text("+", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF052E16))
            }
        }
    }
}

@Composable
private fun HomeGridScreen(
    hub: AppHubState,
    labels: LocalizedLabels,
    boardTheme: BoardTheme,
    rainbowBrush: Brush,
    onOpenComputer: () -> Unit,
    onOpenPassAndPlay: () -> Unit,
    onOpenSnakes: () -> Unit,
    onOpenTournament: () -> Unit,
    onResumeSaved: () -> Unit,
    onDeleteSaved: () -> Unit,
    onOpenSpin: () -> Unit,
    onOpenTutorial: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Royal Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(rainbowBrush)
                .padding(2.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFF0A2463), Color(0xFF1A3A8A), Color(0xFF081A45))))
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    CrownIcon(
                        primaryColor = RoyalGold,
                        outlineColor = DeepGold,
                        modifier = Modifier.size(42.dp),
                    )
                    Column {
                        Text(
                            text = "PRUDHVI LUDO",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            color = RoyalGold,
                        )
                        Text(
                            text = "Offline Edition • ${boardTheme.name}",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
                if (hub.equippedPet != PetCompanion.NONE) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(RoyalGold.copy(alpha = 0.18f))
                                .border(2.dp, RoyalGold, CircleShape),
                        ) {
                            Text(hub.equippedPet.emoji, fontSize = 22.sp)
                        }
                        Text(hub.equippedPet.label, fontSize = 9.sp, color = RoyalGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Resume Saved Game banner if present
        hub.savedMatch?.let { saved ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF004D40).copy(alpha = 0.92f))
                    .border(1.5.dp, Color(0xFF00E676), RoundedCornerShape(14.dp))
                    .padding(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("💾 Saved Match Ready", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00E676))
                        Text(saved.matchModeLabel, fontSize = 11.sp, color = Color.White.copy(alpha = 0.85f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onDeleteSaved) {
                            Text("Clear", fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f))
                        }
                        Button(
                            onClick = onResumeSaved,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E676), contentColor = Color(0xFF052E16)),
                        ) {
                            Text("Resume", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // 2x2 Central Game Mode Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GameModeCard(
                emoji = "🤖",
                title = labels.computer,
                subtitle = "Solo vs AI • 2–4P\nClassic / Rush",
                accent = Color(0xFF2979FF),
                rainbowBrush = rainbowBrush,
                onClick = onOpenComputer,
                modifier = Modifier.weight(1f),
            )
            GameModeCard(
                emoji = "👥",
                title = labels.passAndPlay,
                subtitle = "Local 2–6 Players\nClassic / Team / Quick",
                accent = Color(0xFF00E676),
                rainbowBrush = rainbowBrush,
                onClick = onOpenPassAndPlay,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GameModeCard(
                emoji = "🐍",
                title = labels.snakesAndLadders,
                subtitle = "3 Board Layouts\n2–4P • AI or Local",
                accent = Color(0xFFFF9100),
                rainbowBrush = rainbowBrush,
                onClick = onOpenSnakes,
                modifier = Modifier.weight(1f),
            )
            GameModeCard(
                emoji = "🏆",
                title = labels.tournaments,
                subtitle = "8-Slot Knockout\nOffline Bot Bracket",
                accent = Color(0xFFAA00FF),
                rainbowBrush = rainbowBrush,
                onClick = onOpenTournament,
                modifier = Modifier.weight(1f),
            )
        }

        // Quick Action Strip (Daily Spin & Tutorial)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val spinReady = hub.lastSpinDay != AppPersistence.todayKey()
            Surface(
                onClick = onOpenSpin,
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0A1D4E).copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, if (spinReady) RoyalGold else Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("🎡", fontSize = 22.sp)
                    Column {
                        Text("Spin Wheel", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(if (spinReady) "Free spin!" else "Used today", fontSize = 10.sp, color = RoyalGold)
                    }
                }
            }
            Surface(
                onClick = onOpenTutorial,
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0A1D4E).copy(alpha = 0.92f),
                border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.55f)),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("📖", fontSize = 22.sp)
                    Column {
                        Text("Tutorial", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("House rules", fontSize = 10.sp, color = RoyalGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GameModeCard(
    emoji: String,
    title: String,
    subtitle: String,
    accent: Color,
    rainbowBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(rainbowBrush)
            .padding(2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.35f), Color(0xFF0A1D4E))
                )
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f))
                    .border(2.dp, accent, CircleShape),
            ) {
                Text(emoji, fontSize = 28.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RoyalGold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun BottomNavigationBar(
    currentScreen: AppScreen,
    labels: LocalizedLabels,
    onSelect: (AppScreen) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF07163B).copy(alpha = 0.96f))
            .border(1.dp, RoyalGold.copy(alpha = 0.25f))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        BottomNavItem("🏠", labels.home, currentScreen == AppScreen.HOME, Modifier.weight(1f)) { onSelect(AppScreen.HOME) }
        BottomNavItem("🎒", labels.inventory, currentScreen == AppScreen.INVENTORY, Modifier.weight(1f)) { onSelect(AppScreen.INVENTORY) }
        BottomNavItem("🛍", labels.store, currentScreen == AppScreen.STORE, Modifier.weight(1f)) { onSelect(AppScreen.STORE) }
    }
}

@Composable
private fun BottomNavItem(
    icon: String,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RoyalGold.copy(alpha = 0.2f) else Color.Transparent,
        modifier = modifier.padding(horizontal = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(icon, fontSize = 18.sp)
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (selected) RoyalGold else Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ComputerSetupDialog(
    ownedThemeIds: Set<String>,
    equippedThemeId: String,
    rainbowBrush: Brush,
    onStart: (Int, PlayerColor, ComputerSubMode, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var subMode by remember { mutableStateOf(ComputerSubMode.CLASSIC) }
    var playerCount by remember { mutableIntStateOf(4) }
    var selectedColor by remember { mutableStateOf(PlayerColor.RED) }
    var selectedThemeId by remember { mutableStateOf(equippedThemeId) }
    val ownedThemes = remember(ownedThemeIds) { BoardSkin.entries.filter { it.id in ownedThemeIds } }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, RoyalNavyBottom)))
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🤖 Computer (vs. AI)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RoyalGold)

                Text("Mode Style", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ComputerSubMode.entries.forEach { m ->
                        FilterChip(
                            selected = subMode == m,
                            onClick = { subMode = m },
                            label = { Text(m.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = Color(0xFF111827)),
                        )
                    }
                }
                Text(subMode.detail, fontSize = 11.sp, color = Color.White.copy(alpha = 0.72f))

                Text("Players", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cnt ->
                        FilterChip(
                            selected = playerCount == cnt,
                            onClick = { playerCount = cnt },
                            label = { Text("${cnt}P") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = Color(0xFF111827)),
                        )
                    }
                }

                Text("Choose Your Color", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE).forEach { c ->
                        val picked = c == selectedColor
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(c.primary)
                                .border(if (picked) 3.dp else 1.5.dp, if (picked) RoyalGold else Color.White, CircleShape)
                                .clickable { selectedColor = c },
                        )
                    }
                }

                if (ownedThemes.size > 1) {
                    Text("Board Theme", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ownedThemes.forEach { t ->
                            FilterChip(
                                selected = selectedThemeId == t.id,
                                onClick = { selectedThemeId = t.id },
                                label = { Text(t.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = Color(0xFF111827)),
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)), modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = Color.White)
                    }
                    Button(
                        onClick = { onStart(playerCount, selectedColor, subMode, selectedThemeId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853), contentColor = Color(0xFF052E16)),
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Text("▶ Play", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PassAndPlaySetupDialog(
    initialNames: Map<PlayerColor, String>,
    rainbowBrush: Brush,
    onStart: (Int, PassAndPlaySubMode, Map<PlayerColor, SeatType>, Map<PlayerColor, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var subMode by remember { mutableStateOf(PassAndPlaySubMode.CLASSIC) }
    var playerCount by remember { mutableIntStateOf(4) }
    var names by remember { mutableStateOf(initialNames) }
    var seats by remember {
        mutableStateOf(PlayerColor.entries.associateWith { SeatType.HUMAN })
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, RoyalNavyBottom)))
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("👥 Pass N Play Setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RoyalGold)

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PassAndPlaySubMode.entries.forEach { m ->
                        FilterChip(
                            selected = subMode == m,
                            onClick = { subMode = m },
                            label = { Text(m.label, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = Color(0xFF111827)),
                        )
                    }
                }
                Text(subMode.detail, fontSize = 11.sp, color = Color.White.copy(alpha = 0.72f))

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (2..6).forEach { cnt ->
                        FilterChip(
                            selected = playerCount == cnt,
                            onClick = { playerCount = cnt },
                            label = { Text("${cnt}P") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RoyalGold, selectedLabelColor = Color(0xFF111827)),
                        )
                    }
                }

                PlayerColor.entries.take(playerCount).forEachIndexed { idx, color ->
                    val seat = seats[color] ?: SeatType.HUMAN
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(color.primary).border(1.dp, Color.White, CircleShape))
                        OutlinedTextField(
                            value = names[color] ?: color.displayName,
                            onValueChange = { value ->
                                if (value.length <= 14) {
                                    names = names.toMutableMap().apply { put(color, value) }
                                }
                            },
                            singleLine = true,
                            label = {
                                Text(
                                    if (subMode == PassAndPlaySubMode.TEAM_UP) "Team ${(idx % 2) + 1} • ${color.displayName}" else color.displayName,
                                    fontSize = 10.sp,
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = RoyalGold,
                                unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = seat == SeatType.BOT,
                            onClick = {
                                seats = seats.toMutableMap().apply {
                                    put(color, if (seat == SeatType.HUMAN) SeatType.BOT else SeatType.HUMAN)
                                }
                            },
                            label = { Text(if (seat == SeatType.BOT) "Bot" else "Human", fontSize = 11.sp) },
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)), modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = Color.White)
                    }
                    Button(
                        onClick = { onStart(playerCount, subMode, seats, names) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853), contentColor = Color(0xFF052E16)),
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Text("▶ Start", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SnakesSetupDialog(
    rainbowBrush: Brush,
    onStart: (SnakesLayout, Int, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var vsBots by remember { mutableStateOf(true) }
    var playerCount by remember { mutableIntStateOf(2) }
    var layout by remember { mutableStateOf(SnakesLayout.CLASSIC_100) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, RoyalNavyBottom)))
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🐍 Snakes & Ladders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RoyalGold)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = vsBots, onClick = { vsBots = true }, label = { Text("Computer") })
                    FilterChip(selected = !vsBots, onClick = { vsBots = false }, label = { Text("Pass N Play") })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(2, 3, 4).forEach { cnt ->
                        FilterChip(selected = playerCount == cnt, onClick = { playerCount = cnt }, label = { Text("${cnt}P") })
                    }
                }

                Text("Board Layout", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
                SnakesLayout.entries.forEach { option ->
                    val picked = option == layout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (picked) RoyalGold.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f))
                            .border(1.dp, if (picked) RoyalGold else Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                            .clickable { layout = option }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(option.label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(option.subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f))
                        }
                        if (picked) Text("✓", color = RoyalGold, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)), modifier = Modifier.weight(1f)) {
                        Text("Cancel", color = Color.White)
                    }
                    Button(
                        onClick = { onStart(layout, playerCount, vsBots) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C853), contentColor = Color(0xFF052E16)),
                        modifier = Modifier.weight(1.3f),
                    ) {
                        Text("▶ Play", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
