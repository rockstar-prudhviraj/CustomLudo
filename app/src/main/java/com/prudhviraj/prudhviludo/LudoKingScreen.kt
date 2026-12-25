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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

internal val RainbowStops = listOf(
    Color(0xFFFF1744), // Red
    Color(0xFFFF9100), // Orange
    Color(0xFFFFEA00), // Yellow
    Color(0xFF00E676), // Green
    Color(0xFF00E5FF), // Cyan
    Color(0xFF2979FF), // Blue
    Color(0xFFAA00FF), // Violet
    Color(0xFFFF4081), // Magenta
    Color(0xFFFF1744), // Wrap back to Red
)

internal val RoyalGold = Color(0xFFFFD54F)
internal val DeepGold = Color(0xFFF59E0B)
internal val RoyalNavyTop = Color(0xFF0A2463)
internal val RoyalNavyMid = Color(0xFF1543A1)
internal val RoyalNavyBottom = Color(0xFF081A45)

internal fun contrastingText(background: Color): Color =
    if ((background == PlayerColor.YELLOW.primary) || (background == RoyalGold)) {
        Color(0xFF111827)
    } else {
        Color.White
    }

@Composable
fun LudoKingScreen(
    viewModel: LudoViewModel,
    modifier: Modifier = Modifier,
    embeddedInHub: Boolean = false,
    boardSkin: BoardSkin = BoardSkin.CLASSIC,
    diceSkin: DiceSkin = DiceSkin.CLASSIC,
    tokenSkin: TokenSkin = TokenSkin.CLASSIC_PIN,
    pet: PetCompanion = PetCompanion.NONE,
    onExitToHome: (() -> Unit)? = null,
    onSaveGame: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    if (!embeddedInHub) {
        DisposableEffect(lifecycleOwner, viewModel) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> viewModel.resumeMusic()
                    Lifecycle.Event.ON_PAUSE -> viewModel.pauseMusic()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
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

    val infiniteTransition = rememberInfiniteTransition(label = "rainbowAndPulse")
    val rainbowPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rainbowPhase"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val diceShakeAngle by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 90, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "diceShake"
    )

    val rainbowBrush = remember(rainbowPhase) {
        val shift = (rainbowPhase * (RainbowStops.size - 1)).toInt()
        val coreColors = RainbowStops.dropLast(1)
        val rotated = List(coreColors.size) { i ->
            coreColors[(i + shift) % coreColors.size]
        }
        Brush.linearGradient(colors = rotated + rotated.first())
    }

    val colorScheme = remember(boardTheme) {
        darkColorScheme(
            primary = RoyalGold,
            secondary = boardTheme.boardBorderColor,
            background = RoyalNavyBottom,
            surface = Color(0xFF102A63),
            onPrimary = Color(0xFF111827),
            onSecondary = Color.White,
            onBackground = Color.White,
            onSurface = Color.White
        )
    }

    val legalTokenIds = remember(
        state.tokens,
        state.currentTurn,
        state.diceValue,
        state.hasRolledThisTurn,
        state.isRolling
    ) {
        if (!state.hasRolledThisTurn || state.isRolling) {
            emptySet()
        } else {
            state.tokens
                .asSequence()
                .filter { it.color == state.currentTurn && LudoBotAi.isLegalMove(it, state.diceValue) }
                .map { (id, _, _) -> id }
                .toSet()
        }
    }

    val activeHumanLegalIds = if (!state.isGameStarted || state.showTutorial || state.isCurrentTurnBot) {
        emptySet()
    } else {
        legalTokenIds
    }
    val gameOver = state.activePlayers.isNotEmpty() &&
        state.winners.size >= (state.activePlayers.size - 1).coerceAtLeast(1)

    val bgBrush = remember(boardTheme, state.selectedTheme) {
        if (state.selectedTheme == FestivalTheme.AUTO) {
            Brush.verticalGradient(listOf(RoyalNavyTop, RoyalNavyMid, RoyalNavyBottom))
        } else {
            Brush.verticalGradient(
                listOf(
                    lerp(RoyalNavyTop, boardTheme.backgroundColor, 0.55f),
                    lerp(RoyalNavyMid, boardTheme.backgroundColor, 0.45f),
                    lerp(RoyalNavyBottom, boardTheme.backgroundColor, 0.65f)
                )
            )
        }
    }

    var renameTarget by remember { mutableStateOf<PlayerColor?>(null) }
    var showMatchMenu by remember { mutableStateOf(false) }
    var showQuickRules by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val screenContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // In-Match Royal Header with Top-Left Menu (≡), Pet Badge, and Rules Info (i)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        onClick = { showMatchMenu = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0E2A6E).copy(alpha = 0.85f),
                        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.75f)),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("≡", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                        }
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = "PRUDHVI LUDO",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp,
                                color = RoyalGold
                            )
                            if (pet != PetCompanion.NONE) {
                                Text(text = pet.emoji, fontSize = 15.sp)
                            }
                        }
                        Text(
                            text = "${state.matchModeLabel} • ${boardSkin.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showQuickRules = true },
                        shape = CircleShape,
                        color = Color(0xFF0E2A6E).copy(alpha = 0.85f),
                        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.75f)),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("i", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                        }
                    }
                    CompactTogglePill(
                        label = if (state.musicEnabled) "♪ ON" else "♪ OFF",
                        active = state.musicEnabled,
                    ) { viewModel.toggleMusic() }
                    CompactTogglePill(
                        label = if (state.soundEnabled) "SFX" else "MUTE",
                        active = state.soundEnabled,
                        onClick = { viewModel.toggleSound() }
                    )
                }
            }

            // Winners Banner
            if (state.winners.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(rainbowBrush)
                        .padding(1.5.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF1A1040))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    val ranking = state.winners.mapIndexed { idx, color ->
                        "#${idx + 1} ${state.playerName(color)}"
                    }.joinToString("   •   ")
                    Text(
                        text = "🏆 Winners: $ranking",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalGold
                    )
                }
            }

            // Top Corner Player Cards (Red & Green) — tap any card to rename & change avatar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerBadgeCard(
                    color = PlayerColor.RED,
                    state = state,
                    rainbowBrush = rainbowBrush,
                    onClick = { renameTarget = PlayerColor.RED },
                    modifier = Modifier.weight(1f)
                )
                PlayerBadgeCard(
                    color = PlayerColor.GREEN,
                    state = state,
                    rainbowBrush = rainbowBrush,
                    onClick = { renameTarget = PlayerColor.GREEN },
                    modifier = Modifier.weight(1f)
                )
            }

            // 15x15 Ludo Board framed with Rainbow + Gold trim + Celebration Burst overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(rainbowBrush)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RoyalGold)
                    .padding(2.dp)
            ) {
                LudoBoardCanvas(
                    state = state,
                    legalTokenIds = activeHumanLegalIds,
                    pulseScale = pulseScale,
                    boardSkin = boardSkin,
                    tokenSkin = tokenSkin,
                    onTokenTapped = { tokenId -> viewModel.moveToken(tokenId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                CelebrationBurstOverlay(
                    event = state.celebrationEvent,
                    modifier = Modifier
                        .matchParentSize()
                )
            }

            // Bottom Corner Player Cards (Blue & Yellow)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerBadgeCard(
                    color = PlayerColor.BLUE,
                    state = state,
                    rainbowBrush = rainbowBrush,
                    onClick = { renameTarget = PlayerColor.BLUE },
                    modifier = Modifier.weight(1f)
                )
                PlayerBadgeCard(
                    color = PlayerColor.YELLOW,
                    state = state,
                    rainbowBrush = rainbowBrush,
                    onClick = { renameTarget = PlayerColor.YELLOW },
                    modifier = Modifier.weight(1f)
                )
            }

            // Optional Extra Player Cards for 5P / 6P
            if (state.playerCount >= 5) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (PlayerColor.PURPLE in state.activePlayers) {
                        PlayerBadgeCard(
                            color = PlayerColor.PURPLE,
                            state = state,
                            rainbowBrush = rainbowBrush,
                            onClick = { renameTarget = PlayerColor.PURPLE },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (PlayerColor.ORANGE in state.activePlayers) {
                        PlayerBadgeCard(
                            color = PlayerColor.ORANGE,
                            state = state,
                            rainbowBrush = rainbowBrush,
                            onClick = { renameTarget = PlayerColor.ORANGE },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // Glossy Prudhvi Ludo Dice & Turn Control Dock
            val canRoll = state.isGameStarted && !state.showTutorial && !state.isRolling && !state.hasRolledThisTurn && !state.isCurrentTurnBot && !gameOver
            val canStart = !state.isGameStarted || gameOver
            val canStop = state.isGameStarted && !gameOver
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (canRoll) rainbowBrush else Brush.linearGradient(listOf(RoyalGold.copy(alpha = 0.5f), DeepGold.copy(alpha = 0.5f))))
                    .padding(2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0A1D4E).copy(alpha = 0.94f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Start & Stop Game Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.startGame() },
                            enabled = canStart,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF00C853),
                                contentColor = Color(0xFF052E16),
                                disabledContainerColor = Color.White.copy(alpha = 0.12f),
                                disabledContentColor = Color.White.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(
                                text = "▶ Start Game",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Button(
                            onClick = { viewModel.stopGame() },
                            enabled = canStop,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE53935),
                                contentColor = Color.White,
                                disabledContainerColor = Color.White.copy(alpha = 0.12f),
                                disabledContentColor = Color.White.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Text(
                                text = "■ Stop Game",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DiceFace(
                            value = state.diceValue,
                            isRolling = state.isRolling,
                            accentColor = state.currentTurn.primary,
                            diceSkin = diceSkin,
                            modifier = Modifier
                                .size(58.dp)
                                .rotate(if (state.isRolling) diceShakeAngle else 0f)
                                .clickable(enabled = canRoll) { viewModel.rollDice() }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(state.currentTurn.primary)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                                Text(
                                    text = "${state.playerName(state.currentTurn)} (${if (state.isCurrentTurnBot) "Bot" else "You"})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.bonusRollsRemaining > 0) {
                                    Surface(
                                        color = RoyalGold,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "+${state.bonusRollsRemaining} ROLL",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF111827),
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = state.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { viewModel.rollDice() },
                            enabled = canRoll,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = state.currentTurn.primary,
                                contentColor = contrastingText(state.currentTurn.primary),
                                disabledContainerColor = Color.White.copy(alpha = 0.14f),
                                disabledContentColor = Color.White.copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = when {
                                    gameOver -> "DONE"
                                    !state.isGameStarted -> "PAUSED"
                                    state.isRolling -> "..."
                                    else -> "ROLL"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    // Quick Move Chips (handy when multiple movable tokens stack)
                    if (activeHumanLegalIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Move:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = RoyalGold
                            )
                            activeHumanLegalIds.sorted().forEach { tokenId ->
                                FilterChip(
                                    selected = true,
                                    onClick = { viewModel.moveToken(tokenId) },
                                    label = {
                                        Text(
                                            "Token #${tokenId + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = state.currentTurn.primary,
                                        selectedLabelColor = contrastingText(state.currentTurn.primary)
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Lobby Settings Card (wrapped inside MaterialTheme for consistent chips)
            MaterialTheme(colorScheme = colorScheme) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF0A1D4E).copy(alpha = 0.85f)
                    ),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Players",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = RoyalGold
                            )
                            CompactTogglePill(
                                label = "? Tutorial",
                                active = false,
                                onClick = { viewModel.showTutorial() }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            (2..6).forEach { count ->
                                FilterChip(
                                    selected = state.playerCount == count,
                                    onClick = { viewModel.setPlayerCount(count) },
                                    label = { Text("${count}P", fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Festival Theme",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FestivalTheme.entries.forEach { festival ->
                                FilterChip(
                                    selected = state.selectedTheme == festival,
                                    onClick = { viewModel.setFestivalTheme(festival) },
                                    label = { Text(festival.label) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        SeatBotSelectorSection(
                            state = state,
                            onToggleSeat = { viewModel.toggleSeatType(it) },
                            onPassAndPlay = { viewModel.setAllSeats(SeatType.HUMAN) },
                            onOneVsBots = { viewModel.setOneVsBots() },
                            onAllBots = { viewModel.setAllSeats(SeatType.BOT) }
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Rename Players & Avatars",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.activePlayers.forEach { color ->
                                FilterChip(
                                    selected = false,
                                    onClick = { renameTarget = color },
                                    label = {
                                        Text("${state.playerAvatar(color)} ${state.playerName(color)} ✎")
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        renameTarget?.let { targetColor ->
            RenamePlayerDialog(
                color = targetColor,
                initialName = state.playerName(targetColor),
                initialAvatar = state.playerAvatar(targetColor),
                rainbowBrush = rainbowBrush,
                onDismiss = { renameTarget = null },
                onSave = { newName, newAvatar ->
                    viewModel.renamePlayer(targetColor, newName, newAvatar)
                    renameTarget = null
                },
            )
        }

        if (showMatchMenu) {
            InMatchMenuDialog(
                title = "Match Menu",
                soundEnabled = state.soundEnabled,
                musicEnabled = state.musicEnabled,
                vibrationEnabled = state.vibrationEnabled,
                showSaveOption = onSaveGame != null && state.activeTournamentMatchId == null,
                rainbowBrush = rainbowBrush,
                onToggleSound = { viewModel.toggleSound() },
                onToggleMusic = { viewModel.toggleMusic() },
                onToggleVibration = { viewModel.toggleVibration() },
                onSaveGame = { onSaveGame?.invoke() },
                onRestart = { viewModel.resetGame() },
                onRequestExit = {
                    if (onExitToHome != null) {
                        showExitConfirm = true
                    } else {
                        viewModel.stopGame()
                    }
                },
                onDismiss = { showMatchMenu = false },
            )
        }

        if (showQuickRules) {
            QuickRulesDialog(
                isSnakesAndLadders = false,
                rainbowBrush = rainbowBrush,
                onOpenFullTutorial = { viewModel.showTutorial() },
                onDismiss = { showQuickRules = false },
            )
        }

        if (showExitConfirm && onExitToHome != null) {
            ExitConfirmDialog(
                rainbowBrush = rainbowBrush,
                showSaveHint = state.activeTournamentMatchId == null,
                onConfirmExit = {
                    showExitConfirm = false
                    onExitToHome()
                },
                onDismiss = { showExitConfirm = false },
            )
        }

        if (!embeddedInHub && state.showTutorial) {
            TutorialDialog(
                rainbowBrush = rainbowBrush,
                onDismiss = { viewModel.dismissTutorial() }
            )
        }
    }

    if (embeddedInHub) {
        Box(modifier = modifier.fillMaxSize()) {
            screenContent()
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(rainbowBrush)
                .padding(5.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(bgBrush)
                .border(1.5.dp, RoyalGold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
        ) {
            FloatingSparklesOverlay(
                phase = rainbowPhase,
                modifier = Modifier.fillMaxSize()
            )
            screenContent()
        }
    }
}

@Composable
private fun CompactTogglePill(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (active) RoyalGold else Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, if (active) Color.White.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.25f)),
        modifier = Modifier.height(34.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 9.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) Color(0xFF111827) else Color.White
            )
        }
    }
}

@Composable
private fun PlayerBadgeCard(
    color: PlayerColor,
    state: LudoUiState,
    rainbowBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = color in state.activePlayers
    val isTurn = active && state.currentTurn == color
    val isBot = (state.seatTypes[color] ?: SeatType.HUMAN) == SeatType.BOT
    val finished = if (active) {
        state.tokens.count { it.color == color && it.progress >= HOME_FINISH_PROGRESS }
    } else {
        0
    }
    val captureCount = state.captures[color] ?: 0
    val winRank = state.winners.indexOf(color)
    val displayName = state.playerName(color)
    val avatar = state.playerAvatar(color)

    val outerBrush = when {
        isTurn -> rainbowBrush
        active -> Brush.linearGradient(listOf(color.primary.copy(alpha = 0.85f), color.primary.copy(alpha = 0.5f)))
        else -> Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.14f)))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(outerBrush)
            .padding(if (isTurn) 2.5.dp else 1.2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0A1D4E).copy(alpha = if (active) 0.92f else 0.45f))
            .clickable(enabled = active, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (active) color.primary else Color.Gray.copy(alpha = 0.4f))
                    .border(2.dp, if (isTurn) RoyalGold else Color.White, CircleShape)
            ) {
                Text(
                    text = if (winRank >= 0) "#${winRank + 1}" else avatar,
                    fontSize = if (winRank >= 0) 11.sp else 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (active) contrastingText(color.primary) else Color.White.copy(alpha = 0.5f)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = displayName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.4f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (active) {
                        Text(
                            text = if (isBot) "BOT" else "✎",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isTurn) RoyalGold else Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (active) {
                        repeat(TOKENS_PER_PLAYER) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx < finished) color.primary else Color.White.copy(alpha = 0.22f)
                                    )
                            )
                        }
                        if (captureCount > 0) {
                            Spacer(modifier = Modifier.size(3.dp))
                            Text(
                                text = "⚔$captureCount",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoyalGold
                            )
                        }
                    } else {
                        Text(
                            text = "Inactive",
                            fontSize = 9.sp,
                            color = Color.White.copy(alpha = 0.35f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenamePlayerDialog(
    color: PlayerColor,
    initialName: String,
    initialAvatar: String,
    rainbowBrush: Brush,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var text by remember(color, initialName) { mutableStateOf(initialName) }
    var selectedAvatar by remember(color, initialAvatar) { mutableStateOf(initialAvatar) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xFF0A1D4E))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(color.primary)
                            .border(2.dp, RoyalGold, CircleShape)
                    ) {
                        Text(text = selectedAvatar, fontSize = 18.sp)
                    }
                    Column {
                        Text(
                            text = "Customize ${color.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalGold
                        )
                        Text(
                            text = "Set a player name & emblem",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= 14) text = it },
                    label = { Text("Player Name (max 14)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalGold,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.4f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = RoyalGold,
                        unfocusedLabelColor = Color.White.copy(alpha = 0.6f),
                        cursorColor = RoyalGold
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Pick Emblem",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalGold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AVATAR_OPTIONS.forEach { emoji ->
                        val isSelected = selectedAvatar == emoji
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) color.primary else Color.White.copy(alpha = 0.12f)
                                )
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) RoyalGold else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { selectedAvatar = emoji }
                        ) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { text = color.displayName }) {
                        Text("Default", color = Color.White.copy(alpha = 0.75f))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = Color.White)
                    }
                    Spacer(modifier = Modifier.size(6.dp))
                    Button(
                        onClick = { onSave(text, selectedAvatar) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = Color(0xFF111827)
                        )
                    ) {
                        Text("Save", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

private data class TutorialStep(
    val badge: String,
    val accent: Color,
    val title: String,
    val subtitle: String,
    val points: List<String>
)

private val TutorialSteps = listOf(
    TutorialStep(
        badge = "👑",
        accent = RoyalGold,
        title = "Welcome to Prudhvi Ludo!",
        subtitle = "Race all $TOKENS_PER_PLAYER tokens home to claim victory.",
        points = listOf(
            "Supports 2 to 6 players — each seat starts with $TOKENS_PER_PLAYER tokens.",
            "Move clockwise around the 52-square track, then up your 5-square home path.",
            "First player to bring all $TOKENS_PER_PLAYER tokens into center Home wins!"
        )
    ),
    TutorialStep(
        badge = "🎲",
        accent = Color(0xFF00E676),
        title = "Unlock & Move Tokens",
        subtitle = "Roll ${UNLOCK_ROLLS.sorted().joinToString(" or ")} to enter the track.",
        points = listOf(
            "Tap the dice or press ROLL on your turn.",
            "A roll of ${UNLOCK_ROLLS.sorted().joinToString(" or ")} unlocks a token from your yard onto Start.",
            "Tap a glowing token on the board — or use the Move chips under the dice."
        )
    ),
    TutorialStep(
        badge = "⚡",
        accent = Color(0xFF2979FF),
        title = "Bonus Rolls & 4-Sixes Rule",
        subtitle = "Chain extra rolls — but watch out for four 6s!",
        points = listOf(
            "Rolling a 6 grants +$SIX_BONUS_ROLLS extra rolls.",
            "Capturing an opponent grants +$CAPTURE_BONUS_ROLLS extra rolls.",
            "Reaching Home grants $HOME_BONUS_ROLLS extra rolls.",
            "Rolling $MAX_CONSECUTIVE_SIXES sixes in a row cancels your turn immediately!"
        )
    ),
    TutorialStep(
        badge = "⚔️",
        accent = Color(0xFFFF4081),
        title = "Safe Squares & Captures",
        subtitle = "Protect your tokens and send rivals back.",
        points = listOf(
            "${BoardGeometry.safeGlobalIndices.size} safe squares (colored starts & stars) block captures.",
            "Land on an opponent on any non-safe square to send them back to yard.",
            "You need the exact dice number to enter the center Home triangle."
        )
    ),
    TutorialStep(
        badge = "🎨",
        accent = Color(0xFFAA00FF),
        title = "Customize & Play Your Way",
        subtitle = "Bots, avatars, audio, and festival themes.",
        points = listOf(
            "Tap any player card to rename it and pick an emoji emblem.",
            "Switch seats anytime between Human and Bot (or Pass & Play / 1P vs Bots / All Bots).",
            "Toggle Music, SFX, and Festival Themes below the board.",
            "Reopen this guide anytime with the \"? Tutorial\" button."
        )
    )
)

@Composable
internal fun TutorialDialog(
    rainbowBrush: Brush,
    onDismiss: () -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TutorialSteps[stepIndex]
    val isFirst = stepIndex == 0
    val isLast = stepIndex == TutorialSteps.lastIndex

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(RoyalNavyMid, Color(0xFF0A1D4E), RoyalNavyBottom)
                    )
                )
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top bar: step counter & skip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "Tutorial • ${stepIndex + 1} / ${TutorialSteps.size}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoyalGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (!isLast) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = "Skip",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Emblem medallion
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(step.accent.copy(alpha = 0.2f))
                        .border(2.5.dp, step.accent, CircleShape)
                ) {
                    Text(text = step.badge, fontSize = 30.sp)
                }

                // Title & subtitle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = step.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center
                    )
                }

                // Bullet points card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.24f))
                        .border(1.dp, step.accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    step.points.forEach { point ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(step.accent)
                            )
                            Text(
                                text = point,
                                style = MaterialTheme.typography.bodySmall,
                                lineHeight = 18.sp,
                                color = Color.White.copy(alpha = 0.94f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Page dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TutorialSteps.indices.forEach { idx ->
                        val active = idx == stepIndex
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) RoyalGold else Color.White.copy(alpha = 0.28f)
                                )
                                .clickable { stepIndex = idx }
                        )
                    }
                }

                // Navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (!isFirst) stepIndex-- },
                        enabled = !isFirst,
                        border = BorderStroke(
                            1.2.dp,
                            if (!isFirst) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White,
                            disabledContentColor = Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Back", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            if (isLast) onDismiss() else stepIndex++
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = Color(0xFF111827)
                        ),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Text(
                            text = if (isLast) "Let's Play!" else "Next",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun FloatingSparklesOverlay(
    phase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val seeds = listOf(
            Triple(0.08f, 0.12f, 3.5f),
            Triple(0.91f, 0.10f, 4.0f),
            Triple(0.16f, 0.34f, 2.5f),
            Triple(0.84f, 0.28f, 3.0f),
            Triple(0.06f, 0.62f, 3.0f),
            Triple(0.93f, 0.58f, 3.5f),
            Triple(0.18f, 0.85f, 4.0f),
            Triple(0.82f, 0.88f, 2.8f),
            Triple(0.49f, 0.06f, 2.6f),
            Triple(0.52f, 0.94f, 3.2f)
        )
        seeds.forEachIndexed { idx, (fx, fy, baseR) ->
            val twinkle = 0.5f + 0.5f * sin(2.0 * PI * (phase + idx * 0.17)).toFloat()
            val yDrift = sin(2.0 * PI * (phase + idx * 0.23)).toFloat() * 14f
            drawCircle(
                color = RainbowStops[idx % (RainbowStops.size - 1)].copy(alpha = 0.18f + 0.28f * twinkle),
                radius = baseR * (0.8f + 0.5f * twinkle),
                center = Offset(size.width * fx, size.height * fy + yDrift)
            )
        }
    }
}

@Composable
private fun CelebrationBurstOverlay(
    event: CelebrationEvent?,
    modifier: Modifier = Modifier
) {
    if (event == null) return
    val progress = remember(event.id) { androidx.compose.animation.core.Animatable(0f) }

    LaunchedEffect(event.id) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (event.isVictory) 1400 else 950, easing = LinearEasing)
        )
    }

    val p = progress.value
    if (p >= 1f) return

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val count = if (event.isVictory) 32 else 18
        val maxDist = min(size.width, size.height) * if (event.isVictory) 0.52f else 0.36f
        val alpha = (1f - p).coerceIn(0f, 1f)

        for (i in 0 until count) {
            val angle = (2.0 * PI * i) / count + p * 0.6
            val dist = maxDist * (0.15f + 0.85f * p) * (0.72f + (i % 3) * 0.16f)
            val pos = center + Offset(
                (cos(angle) * dist).toFloat(),
                (sin(angle) * dist).toFloat()
            )
            val particleColor = if (event.isVictory || i % 2 == 0) {
                RainbowStops[i % (RainbowStops.size - 1)]
            } else {
                event.color
            }
            drawCircle(
                color = particleColor.copy(alpha = alpha),
                radius = (10f - 5f * p).coerceAtLeast(3f),
                center = pos
            )
        }
    }
}

@Composable
private fun LudoBoardCanvas(
    state: LudoUiState,
    legalTokenIds: Set<Int>,
    pulseScale: Float,
    onTokenTapped: (Int) -> Unit,
    modifier: Modifier = Modifier,
    boardSkin: BoardSkin = BoardSkin.CLASSIC,
    tokenSkin: TokenSkin = TokenSkin.CLASSIC_PIN,
) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(boardSkin.boardSurface)
            .pointerInput(state.tokens, state.currentTurn, legalTokenIds) {
                detectTapGestures { tapOffset ->
                    if (legalTokenIds.isEmpty()) return@detectTapGestures
                    val cell = min(size.width, size.height) / 15f
                    if (cell <= 0f) return@detectTapGestures
                    val hitRadius = cell * 0.95f
                    val tapped = state.tokens
                        .filter { it.color == state.currentTurn && it.id in legalTokenIds }
                        .map { token ->
                            val center = BoardGeometry.tokenCenter(token, state.tokens, cell)
                            val dist = hypot(tapOffset.x - center.x, tapOffset.y - center.y)
                            token.id to dist
                        }
                        .filter { it.second <= hitRadius }
                        .minByOrNull { it.second }
                    tapped?.let { onTokenTapped(it.first) }
                }
            }
    ) {
        val boardPx = min(size.width, size.height)
        val cell = boardPx / 15f
        if (cell <= 0f) return@Canvas
        val lineColor = boardSkin.lineColor.copy(alpha = 0.55f)

        // 1. Classic 4 Corner Yards (Red, Green, Blue, Yellow)
        drawCornerYard(0, 0, PlayerColor.RED.primary, cell)
        drawCornerYard(9, 0, PlayerColor.GREEN.primary, cell)
        drawCornerYard(0, 9, PlayerColor.BLUE.primary, cell)
        drawCornerYard(9, 9, PlayerColor.YELLOW.primary, cell)

        // 2. Main 52-cell track (draw subtle tint under stars for 5P/6P home paths so stars never vanish)
        val extraHomeCells = buildMap {
            listOf(PlayerColor.PURPLE, PlayerColor.ORANGE)
                .filter { it in state.activePlayers }
                .forEach { owner ->
                    for (step in 0..4) {
                        put(BoardGeometry.homeColumnCell(owner, step), owner.primary.copy(alpha = 0.22f))
                    }
                }
        }
        val startCellColors = mapOf(
            0 to PlayerColor.RED.primary,
            13 to PlayerColor.GREEN.primary,
            26 to PlayerColor.YELLOW.primary,
            39 to PlayerColor.BLUE.primary
        )

        BoardGeometry.mainTrackCells.forEachIndexed { idx, cellCoord ->
            val (col, row) = cellCoord
            val topLeft = Offset(col * cell, row * cell)
            val cellSize = Size(cell, cell)
            val fill = startCellColors[idx]
                ?: extraHomeCells[cellCoord]
                ?: boardSkin.trackTile

            drawRect(color = fill, topLeft = topLeft, size = cellSize)
            drawRect(
                color = lineColor,
                topLeft = topLeft,
                size = cellSize,
                style = Stroke(width = 1.4f)
            )

            // Draw subtle directional entry arrows pointing toward each standard home path
            when (idx) {
                50 -> drawEntryArrow(col, row, 1f, 0f, PlayerColor.RED.primary, cell)
                11 -> drawEntryArrow(col, row, 0f, 1f, PlayerColor.GREEN.primary, cell)
                24 -> drawEntryArrow(col, row, -1f, 0f, PlayerColor.YELLOW.primary, cell)
                37 -> drawEntryArrow(col, row, 0f, -1f, PlayerColor.BLUE.primary, cell)
            }

            if (idx in BoardGeometry.safeGlobalIndices) {
                drawStar(
                    center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
                    outerRadius = cell * 0.31f,
                    innerRadius = cell * 0.13f,
                    color = if (idx in startCellColors) Color.White else Color(0xFF475569)
                )
            }
        }

        // 3. Standard 4 colored Home paths (5 squares each leading to center)
        listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE).forEach { owner ->
            for (step in 0..4) {
                val (col, row) = BoardGeometry.homeColumnCell(owner, step)
                val topLeft = Offset(col * cell, row * cell)
                val cellSize = Size(cell, cell)
                drawRect(color = owner.primary, topLeft = topLeft, size = cellSize)
                drawRect(
                    color = Color.White.copy(alpha = 0.65f),
                    topLeft = topLeft,
                    size = cellSize,
                    style = Stroke(width = 1.4f)
                )
            }
        }

        // 4. Center Home triangle + golden crown emblem
        drawCenterHome(cell)

        // 5. Yard slot circles (5 recessed bases per standard corner yard; compact ring for Purple/Orange)
        state.activePlayers.forEach { owner ->
            val isExtra = owner == PlayerColor.PURPLE || owner == PlayerColor.ORANGE
            BoardGeometry.yardSlots(owner).take(TOKENS_PER_PLAYER).forEach { (col, row) ->
                val center = Offset(col * cell, row * cell)
                val radius = cell * if (isExtra) 0.28f else 0.43f
                drawCircle(color = owner.primary.copy(alpha = if (isExtra) 0.18f else 0.16f), radius = radius, center = center)
                drawCircle(
                    color = owner.primary,
                    radius = radius,
                    center = center,
                    style = Stroke(width = cell * if (isExtra) 0.055f else 0.085f)
                )
            }
        }

        // 6. Glossy 3D Pin-Style Tokens (draw movable/current tokens on top)
        val sortedTokens = state.tokens.sortedBy { token ->
            when (token.color) {
                state.currentTurn if token.id in legalTokenIds -> 2
                state.currentTurn -> 1
                else -> 0
            }
        }
        sortedTokens.forEach { token ->
            val center = BoardGeometry.tokenCenter(token, state.tokens, cell)
            val isLegal = token.color == state.currentTurn && token.id in legalTokenIds
            val isFinished = token.progress >= HOME_FINISH_PROGRESS
            val radius = cell * when {
                isFinished -> 0.18f
                isLegal -> 0.34f
                else -> 0.30f
            }

            if (isLegal) {
                drawCircle(
                    color = RoyalGold.copy(alpha = 0.42f),
                    radius = radius * 1.48f * pulseScale,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF111827),
                    radius = radius * 1.24f * pulseScale,
                    center = center,
                    style = Stroke(width = cell * 0.065f)
                )
            }

            drawTokenWithSkin(
                center = center,
                radius = radius,
                color = token.color.primary,
                skin = tokenSkin,
                isLegal = isLegal,
            )
        }
    }
}

private fun DrawScope.drawCornerYard(
    startCol: Int,
    startRow: Int,
    color: Color,
    cell: Float
) {
    val origin = Offset(startCol * cell, startRow * cell)
    val yardSize = Size(cell * 6f, cell * 6f)
    drawRect(color = color, topLeft = origin, size = yardSize)
    // Subtle bevel border
    drawRect(
        color = Color.Black.copy(alpha = 0.2f),
        topLeft = origin,
        size = yardSize,
        style = Stroke(width = 2.5f)
    )
    // Inner white pad
    drawRoundRect(
        color = Color(0xFFFFFEFA),
        topLeft = origin + Offset(cell * 0.75f, cell * 0.75f),
        size = Size(cell * 4.5f, cell * 4.5f),
        cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
    )
    drawRoundRect(
        color = color.copy(alpha = 0.35f),
        topLeft = origin + Offset(cell * 0.75f, cell * 0.75f),
        size = Size(cell * 4.5f, cell * 4.5f),
        cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f),
        style = Stroke(width = 2f)
    )
}

private fun DrawScope.drawCenterHome(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val right = 9f * cell
    val bottom = 9f * cell
    val mid = Offset(7.5f * cell, 7.5f * cell)

    val triangles = listOf(
        PlayerColor.RED.primary to listOf(Offset(left, top), Offset(left, bottom), mid),
        PlayerColor.GREEN.primary to listOf(Offset(left, top), Offset(right, top), mid),
        PlayerColor.YELLOW.primary to listOf(Offset(right, top), Offset(right, bottom), mid),
        PlayerColor.BLUE.primary to listOf(Offset(left, bottom), Offset(right, bottom), mid)
    )
    triangles.forEach { (color, pts) ->
        val path = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            lineTo(pts[1].x, pts[1].y)
            lineTo(pts[2].x, pts[2].y)
            close()
        }
        drawPath(path = path, color = color)
        drawPath(path = path, color = Color.White, style = Stroke(width = 2f))
    }

    // Gold crown badge in exact center
    drawCircle(color = Color(0xFF1E293B), radius = cell * 0.42f, center = mid)
    drawCircle(color = RoyalGold, radius = cell * 0.42f, center = mid, style = Stroke(width = cell * 0.06f))
    drawCrownShape(
        center = mid,
        width = cell * 0.50f,
        height = cell * 0.36f,
        fillColor = RoyalGold,
        strokeColor = DeepGold
    )
}

private fun DrawScope.drawEntryArrow(
    col: Int,
    row: Int,
    dirX: Float,
    dirY: Float,
    color: Color,
    cell: Float
) {
    val center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell)
    val len = cell * 0.24f
    val perpX = -dirY
    val tip = center + Offset(dirX * len, dirY * len)
    val base1 = center - Offset(dirX * len * 0.7f, dirY * len * 0.7f) + Offset(perpX * len * 0.75f, dirX * len * 0.75f)
    val base2 = center - Offset(dirX * len * 0.7f, dirY * len * 0.7f) - Offset(perpX * len * 0.75f, dirX * len * 0.75f)
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(base1.x, base1.y)
        lineTo(base2.x, base2.y)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = 0.85f))
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = -PI / 2 + i * (PI / 5)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (cos(angle) * r).toFloat()
        val y = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

@Composable
internal fun CrownIcon(
    primaryColor: Color,
    outlineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCrownShape(
            center = center,
            width = size.width * 0.88f,
            height = size.height * 0.68f,
            fillColor = primaryColor,
            strokeColor = outlineColor
        )
    }
}

internal fun DrawScope.drawCrownShape(
    center: Offset,
    width: Float,
    height: Float,
    fillColor: Color,
    strokeColor: Color
) {
    val left = center.x - width / 2f
    val right = center.x + width / 2f
    val top = center.y - height / 2f
    val bottom = center.y + height / 2f
    val path = Path().apply {
        moveTo(left + width * 0.1f, bottom)
        lineTo(left, top + height * 0.25f)
        lineTo(left + width * 0.28f, top + height * 0.58f)
        lineTo(center.x, top)
        lineTo(right - width * 0.28f, top + height * 0.58f)
        lineTo(right, top + height * 0.25f)
        lineTo(right - width * 0.1f, bottom)
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(path = path, color = strokeColor, style = Stroke(width = 1.6f))
}

@Composable
internal fun DiceFace(
    value: Int,
    isRolling: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    diceSkin: DiceSkin = DiceSkin.CLASSIC,
) {
    val borderColor = diceSkin.rimOverride ?: accentColor
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    listOf(diceSkin.faceTop, diceSkin.faceBottom)
                )
            )
            .border(3.dp, borderColor, RoundedCornerShape(12.dp))
    ) {
        val w = size.width
        val h = size.height
        val pipRadius = min(w, h) * 0.095f
        val left = w * 0.27f
        val midX = w * 0.50f
        val right = w * 0.73f
        val top = h * 0.27f
        val midY = h * 0.50f
        val bottom = h * 0.73f

        val pips = when (if (isRolling) ((value % 6) + 1) else value) {
            1 -> listOf(Offset(midX, midY))
            2 -> listOf(Offset(left, top), Offset(right, bottom))
            3 -> listOf(Offset(left, top), Offset(midX, midY), Offset(right, bottom))
            4 -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(left, bottom), Offset(right, bottom)
            )
            5 -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(midX, midY),
                Offset(left, bottom), Offset(right, bottom)
            )
            else -> listOf(
                Offset(left, top), Offset(right, top),
                Offset(left, midY), Offset(right, midY),
                Offset(left, bottom), Offset(right, bottom)
            )
        }

        val pipColor = if (isRolling) diceSkin.pipColor.copy(alpha = 0.65f) else diceSkin.pipColor
        pips.forEach { pos ->
            drawCircle(color = pipColor, radius = pipRadius, center = pos)
        }
    }
}

@Composable
fun SeatBotSelectorSection(
    state: LudoUiState,
    onToggleSeat: (PlayerColor) -> Unit,
    onPassAndPlay: () -> Unit,
    onOneVsBots: () -> Unit,
    onAllBots: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePlayers = state.activePlayers
    val hasPlayers = activePlayers.isNotEmpty()
    val firstPlayer = activePlayers.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Seat Mode (Human / Bot)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = RoyalGold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = hasPlayers && activePlayers.all { state.seatTypes[it] == SeatType.HUMAN },
                onClick = onPassAndPlay,
                label = { Text("No Bots") }
            )
            FilterChip(
                selected = (firstPlayer != null) &&
                    (state.seatTypes[firstPlayer] == SeatType.HUMAN) &&
                    activePlayers.asSequence().drop(1).all { state.seatTypes[it] == SeatType.BOT },
                onClick = onOneVsBots,
                label = { Text("1P vs Bots") }
            )
            FilterChip(
                selected = hasPlayers && activePlayers.all { state.seatTypes[it] == SeatType.BOT },
                onClick = onAllBots,
                label = { Text("All Bots") }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activePlayers.forEach { color ->
                val isBot = state.seatTypes[color] == SeatType.BOT
                FilterChip(
                    selected = isBot,
                    onClick = { onToggleSeat(color) },
                    label = {
                        Text("${state.playerName(color)}: ${if (isBot) "Bot" else "Human"}")
                    }
                )
            }
        }
    }
}
