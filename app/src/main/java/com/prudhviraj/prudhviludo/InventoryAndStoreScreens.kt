package com.prudhviraj.prudhviludo

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun InventoryScreen(
    hub: AppHubState,
    rainbowBrush: Brush,
    onSelectTab: (InventoryTab) -> Unit,
    onSelectTheme: (BoardSkin) -> Unit,
    onSelectDice: (DiceSkin) -> Unit,
    onSelectToken: (TokenSkin) -> Unit,
    onSelectPet: (PetCompanion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Inventory & Collection",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = RoyalGold,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InventoryTab.entries.forEach { tab ->
                val selected = hub.inventoryTab == tab
                FilterChip(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    label = { Text(tab.label, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = Color(0xFF111827),
                        containerColor = Color.White.copy(alpha = 0.1f),
                        labelColor = Color.White,
                    ),
                )
            }
        }

        when (hub.inventoryTab) {
            InventoryTab.THEMES -> {
                BoardSkin.entries.forEach { skin ->
                    val owned = skin.id in hub.ownedThemeIds
                    val equipped = skin.id == hub.equippedThemeId
                    CollectionItemCard(
                        title = skin.label,
                        subtitle = skin.subtitle,
                        owned = owned,
                        equipped = equipped,
                        cost = skin.cost,
                        currency = skin.currency,
                        rainbowBrush = rainbowBrush,
                        preview = {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.verticalGradient(listOf(skin.topBg, skin.bottomBg)))
                                    .border(2.dp, skin.accent, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(skin.boardSurface)
                                        .border(1.5.dp, skin.lineColor, RoundedCornerShape(5.dp)),
                                ) {
                                    Row(Modifier.fillMaxWidth()) {
                                        Box(Modifier.size(15.dp).background(PlayerColor.RED.primary))
                                        Box(Modifier.size(15.dp).background(PlayerColor.GREEN.primary))
                                    }
                                    Row(Modifier.fillMaxWidth().align(Alignment.BottomCenter)) {
                                        Box(Modifier.size(15.dp).background(PlayerColor.BLUE.primary))
                                        Box(Modifier.size(15.dp).background(PlayerColor.YELLOW.primary))
                                    }
                                }
                            }
                        },
                        onAction = { onSelectTheme(skin) },
                    )
                }
            }
            InventoryTab.DICE -> {
                DiceSkin.entries.forEach { skin ->
                    val owned = skin.id in hub.ownedDiceIds
                    val equipped = skin.id == hub.equippedDiceId
                    CollectionItemCard(
                        title = skin.label,
                        subtitle = skin.subtitle,
                        owned = owned,
                        equipped = equipped,
                        cost = skin.cost,
                        currency = skin.currency,
                        rainbowBrush = rainbowBrush,
                        preview = {
                            DiceFace(
                                value = 6,
                                isRolling = false,
                                accentColor = skin.rimOverride ?: PlayerColor.RED.primary,
                                diceSkin = skin,
                                modifier = Modifier.size(50.dp),
                            )
                        },
                        onAction = { onSelectDice(skin) },
                    )
                }
            }
            InventoryTab.TOKENS -> {
                TokenSkin.entries.forEach { skin ->
                    val owned = skin.id in hub.ownedTokenIds
                    val equipped = skin.id == hub.equippedTokenId
                    CollectionItemCard(
                        title = skin.label,
                        subtitle = skin.subtitle,
                        owned = owned,
                        equipped = equipped,
                        cost = skin.cost,
                        currency = skin.currency,
                        rainbowBrush = rainbowBrush,
                        preview = {
                            TokenSkinPreview(skin = skin, color = PlayerColor.RED.primary)
                        },
                        onAction = { onSelectToken(skin) },
                    )
                }
            }
            InventoryTab.PETS -> {
                PetCompanion.entries.forEach { pet ->
                    val owned = pet.id in hub.ownedPetIds
                    val equipped = pet.id == hub.equippedPetId
                    CollectionItemCard(
                        title = pet.label,
                        subtitle = pet.subtitle,
                        owned = owned,
                        equipped = equipped,
                        cost = pet.cost,
                        currency = pet.currency,
                        rainbowBrush = rainbowBrush,
                        preview = {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold.copy(alpha = 0.16f))
                                    .border(2.dp, RoyalGold.copy(alpha = 0.65f), CircleShape),
                            ) {
                                Text(pet.emoji, fontSize = 26.sp)
                            }
                        },
                        onAction = { onSelectPet(pet) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionItemCard(
    title: String,
    subtitle: String,
    owned: Boolean,
    equipped: Boolean,
    cost: Int,
    currency: CurrencyType,
    rainbowBrush: Brush,
    preview: @Composable () -> Unit,
    onAction: () -> Unit,
) {
    val borderBrush = if (equipped) {
        rainbowBrush
    } else {
        Brush.linearGradient(listOf(RoyalGold.copy(alpha = 0.4f), Color.White.copy(alpha = 0.15f)))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(borderBrush)
            .padding(if (equipped) 2.dp else 1.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFF0A1D4E).copy(alpha = 0.92f))
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            preview()
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = 0.72f), maxLines = 2)
            }
            Button(
                onClick = onAction,
                enabled = !equipped,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (owned) RoyalGold else Color(0xFF00C853),
                    contentColor = if (owned) Color(0xFF111827) else Color(0xFF052E16),
                    disabledContainerColor = Color.White.copy(alpha = 0.16f),
                    disabledContentColor = RoyalGold,
                ),
            ) {
                val label = when {
                    equipped -> "Active"
                    owned -> "Equip"
                    currency == CurrencyType.COINS -> "🪙 $cost"
                    else -> "💎 $cost"
                }
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun TokenSkinPreview(skin: TokenSkin, color: Color) {
    Canvas(modifier = Modifier.size(50.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.36f
        drawTokenWithSkin(center = center, radius = r, color = color, skin = skin, isLegal = false)
    }
}

@Composable
internal fun StoreAndEventsScreen(
    hub: AppHubState,
    rainbowBrush: Brush,
    onSelectSection: (StoreSection) -> Unit,
    onClaimOfflinePack: (Int, Int, String) -> Unit,
    onBuyDailyDeal: (String, Int, BoardSkin?, Int) -> Unit,
    onSpinWheel: () -> Unit,
    onClaimDailyBonus: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onUnlockSeasonPremium: () -> Unit,
    onClaimSeasonTier: (SeasonTier, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = AppPersistence.todayKey()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Store & Events (Offline)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = RoyalGold,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StoreSection.entries.forEach { section ->
                FilterChip(
                    selected = hub.storeSection == section,
                    onClick = { onSelectSection(section) },
                    label = { Text(section.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = Color(0xFF111827),
                        containerColor = Color.White.copy(alpha = 0.1f),
                        labelColor = Color.White,
                    ),
                )
            }
        }

        when (hub.storeSection) {
            StoreSection.FEATURED -> {
                // Daily Bonus (Offline Rewarded Ad slot equivalent)
                val bonusClaimed = hub.lastBonusClaimDay == today
                StorePromoCard(
                    badge = "🎁",
                    title = "Daily Free Bonus Chest",
                    subtitle = "Offline reward • +400 Coins & +8 Diamonds",
                    buttonText = if (bonusClaimed) "Claimed" else "Claim Free",
                    enabled = !bonusClaimed,
                    rainbowBrush = rainbowBrush,
                    onClick = onClaimDailyBonus,
                )

                // Featured Bundle
                val bundleClaimed = "egypt_bundle" in hub.claimedDealIds
                StorePromoCard(
                    badge = "👑",
                    title = "Pharaoh Bundle",
                    subtitle = "Egypt Sands theme + 1,000 bonus Coins",
                    buttonText = if (bundleClaimed) "Owned" else "💎 25",
                    enabled = !bundleClaimed,
                    rainbowBrush = rainbowBrush,
                    onClick = { onBuyDailyDeal("egypt_bundle", 25, BoardSkin.EGYPT, 1000) },
                )

                // Daily Deal
                val dealClaimed = "coin_deal" in hub.claimedDealIds
                StorePromoCard(
                    badge = "⚡",
                    title = "Today's Coin Boost",
                    subtitle = "Convert 10 Diamonds → 1,500 Coins",
                    buttonText = if (dealClaimed) "Claimed" else "💎 10",
                    enabled = !dealClaimed,
                    rainbowBrush = rainbowBrush,
                    onClick = { onBuyDailyDeal("coin_deal", 10, null, 1500) },
                )

                // Quick shortcuts to Spin & Quests
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickEventTile("🎡", "Spin Wheel", if (hub.lastSpinDay == today) "Used today" else "Free spin!", Modifier.weight(1f)) {
                        onSelectSection(StoreSection.SPIN)
                    }
                    QuickEventTile("🎯", "Daily Quests", "${hub.quests.count { it.isComplete && !it.claimed }} ready", Modifier.weight(1f)) {
                        onSelectSection(StoreSection.QUESTS)
                    }
                }
            }

            StoreSection.COINS -> {
                Text(
                    "Simulated offline coin packs — no real money required.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.7f),
                )
                listOf(
                    Triple("Starter Pouch", 500, "Free Refill"),
                    Triple("Royal Chest", 2000, "Free Claim"),
                    Triple("Champion Vault", 5000, "Free Claim"),
                ).forEach { (title, amount, btn) ->
                    StorePromoCard(
                        badge = "🪙",
                        title = "$title (+$amount Coins)",
                        subtitle = "Offline coin bundle for unlocking themes & dice",
                        buttonText = btn,
                        enabled = true,
                        rainbowBrush = rainbowBrush,
                        onClick = { onClaimOfflinePack(amount, 0, "+$amount Coins") },
                    )
                }
            }

            StoreSection.DIAMONDS -> {
                Text(
                    "Simulated offline diamond packs — no real money required.",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.7f),
                )
                listOf(
                    Triple("Gem Handful", 15, "Free Claim"),
                    Triple("Crystal Box", 40, "Free Claim"),
                    Triple("Crown Treasury", 100, "Free Claim"),
                ).forEach { (title, amount, btn) ->
                    StorePromoCard(
                        badge = "💎",
                        title = "$title (+$amount Diamonds)",
                        subtitle = "Offline diamonds for premium skins & pets",
                        buttonText = btn,
                        enabled = true,
                        rainbowBrush = rainbowBrush,
                        onClick = { onClaimOfflinePack(0, amount, "+$amount Diamonds") },
                    )
                }
            }

            StoreSection.SPIN -> {
                val spinUsed = hub.lastSpinDay == today
                val animatedRotation by animateFloatAsState(
                    targetValue = hub.spinWheelAngle,
                    animationSpec = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
                    label = "spinWheel",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(rainbowBrush)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0A1D4E))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Daily Lucky Spin", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                        Text("▼", fontSize = 20.sp, color = RoyalGold)
                        Box(
                            modifier = Modifier
                                .size(220.dp)
                                .rotate(animatedRotation),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.size(220.dp)) {
                                val sweep = 360f / SpinWheelSlices.size
                                SpinWheelSlices.forEachIndexed { idx, slice ->
                                    drawArc(
                                        color = slice.color,
                                        startAngle = idx * sweep - 90f,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        size = Size(size.width, size.height),
                                    )
                                    drawArc(
                                        color = Color.White,
                                        startAngle = idx * sweep - 90f,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        style = Stroke(width = 3f),
                                        size = Size(size.width, size.height),
                                    )
                                }
                                drawCircle(color = Color(0xFF0A1D4E), radius = size.minDimension * 0.14f)
                                drawCircle(color = RoyalGold, radius = size.minDimension * 0.14f, style = Stroke(width = 6f))
                            }
                            SpinWheelSlices.forEachIndexed { idx, slice ->
                                val sweep = 360.0 / SpinWheelSlices.size
                                val angleRad = (idx * sweep + sweep / 2.0 - 90.0) * PI / 180.0
                                val rx = (cos(angleRad) * 72.0).toFloat()
                                val ry = (sin(angleRad) * 72.0).toFloat()
                                Text(
                                    text = slice.label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (slice.color == Color(0xFFFDD835)) Color(0xFF111827) else Color.White,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(
                                            start = if (rx > 0) (rx * 2).dp else 0.dp,
                                            end = if (rx < 0) (-rx * 2).dp else 0.dp,
                                            top = if (ry > 0) (ry * 2).dp else 0.dp,
                                            bottom = if (ry < 0) (-ry * 2).dp else 0.dp,
                                        ),
                                )
                            }
                        }
                        hub.lastSpinReward?.let {
                            Text(it, fontWeight = FontWeight.ExtraBold, color = Color(0xFF00E676))
                        }
                        Button(
                            onClick = onSpinWheel,
                            enabled = !spinUsed && !hub.isSpinning,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = Color(0xFF111827),
                                disabledContainerColor = Color.White.copy(alpha = 0.16f),
                                disabledContentColor = Color.White.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier.fillMaxWidth(0.75f),
                        ) {
                            Text(
                                text = when {
                                    hub.isSpinning -> "Spinning..."
                                    spinUsed -> "Come Back Tomorrow"
                                    else -> "🎡 SPIN FREE"
                                },
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            }

            StoreSection.QUESTS -> {
                hub.quests.forEach { q ->
                    val safeTarget = q.target.coerceAtLeast(1)
                    val frac = (q.progress.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A1D4E).copy(alpha = 0.92f))
                            .border(1.dp, if (q.isComplete) RoyalGold else Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(q.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    val reward = buildString {
                                        append("🪙 ${q.rewardCoins}")
                                        if (q.rewardDiamonds > 0) append("  💎 ${q.rewardDiamonds}")
                                        append("  +${q.rewardXp} XP")
                                    }
                                    Text(reward, fontSize = 11.sp, color = RoyalGold)
                                }
                                Button(
                                    onClick = { onClaimQuest(q.id) },
                                    enabled = q.isComplete && !q.claimed,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF00C853),
                                        contentColor = Color(0xFF052E16),
                                        disabledContainerColor = Color.White.copy(alpha = 0.14f),
                                        disabledContentColor = Color.White.copy(alpha = 0.5f),
                                    ),
                                ) {
                                    Text(
                                        text = when {
                                            q.claimed -> "Done"
                                            q.isComplete -> "Claim"
                                            else -> "${q.progress}/${q.target}"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                color = RoyalGold,
                                trackColor = Color.White.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            )
                        }
                    }
                }
            }

            StoreSection.SEASON_PASS -> {
                val maxXp = SeasonPassTiers.last().requiredXp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(rainbowBrush)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0A1D4E))
                        .padding(12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Monthly Season Pass", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                                Text("XP: ${hub.seasonXp} / $maxXp", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
                            }
                            Button(
                                onClick = onUnlockSeasonPremium,
                                enabled = !hub.seasonPassPremium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFAA00FF),
                                    contentColor = Color.White,
                                    disabledContainerColor = RoyalGold.copy(alpha = 0.25f),
                                    disabledContentColor = RoyalGold,
                                ),
                            ) {
                                Text(if (hub.seasonPassPremium) "VIP Active" else "Unlock 💎40", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (hub.seasonXp.toFloat() / maxXp.toFloat()).coerceIn(0f, 1f) },
                            color = RoyalGold,
                            trackColor = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        )
                    }
                }

                SeasonPassTiers.forEach { tier ->
                    val unlocked = hub.seasonXp >= tier.requiredXp
                    val freeClaimed = tier.tier in hub.claimedFreeTiers
                    val premClaimed = tier.tier in hub.claimedPremiumTiers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A1D4E).copy(alpha = 0.9f))
                            .border(1.dp, if (unlocked) RoyalGold.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(if (unlocked) RoyalGold else Color.White.copy(alpha = 0.14f)),
                        ) {
                            Text("T${tier.tier}", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = if (unlocked) Color(0xFF111827) else Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Free: ${tier.freeRewardLabel}", fontSize = 11.sp, color = Color.White)
                            Text("VIP: ${tier.premiumRewardLabel}", fontSize = 11.sp, color = RoyalGold)
                        }
                        Button(
                            onClick = { onClaimSeasonTier(tier, false) },
                            enabled = unlocked && !freeClaimed,
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(if (freeClaimed) "✓" else "Free", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onClaimSeasonTier(tier, true) },
                            enabled = unlocked && hub.seasonPassPremium && !premClaimed,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFAA00FF), contentColor = Color.White),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(if (premClaimed) "✓" else "VIP", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StorePromoCard(
    badge: String,
    title: String,
    subtitle: String,
    buttonText: String,
    enabled: Boolean,
    rainbowBrush: Brush,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) rainbowBrush else Brush.linearGradient(listOf(Color.Gray.copy(alpha = 0.3f), Color.Gray.copy(alpha = 0.3f))))
            .padding(1.5.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color(0xFF0A1D4E).copy(alpha = 0.94f))
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(badge, fontSize = 26.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = 0.74f))
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = Color(0xFF111827),
                    disabledContainerColor = Color.White.copy(alpha = 0.14f),
                    disabledContentColor = Color.White.copy(alpha = 0.5f),
                ),
            ) {
                Text(buttonText, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun QuickEventTile(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF0A1D4E).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(emoji, fontSize = 24.sp)
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, textAlign = TextAlign.Center)
            Text(subtitle, fontSize = 10.sp, color = RoyalGold, textAlign = TextAlign.Center)
        }
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTokenWithSkin(
    center: Offset,
    radius: Float,
    color: Color,
    skin: TokenSkin,
    isLegal: Boolean,
) {
    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.32f),
        radius = radius,
        center = center + Offset(0f, radius * 0.18f),
    )
    if (skin == TokenSkin.NEON_RING) {
        drawCircle(color = Color(0xFF00E5FF).copy(alpha = 0.85f), radius = radius * 1.08f, center = center, style = Stroke(width = radius * 0.14f))
    }
    // Outer base rim
    drawCircle(
        color = if (isLegal) RoyalGold else Color.White,
        radius = radius,
        center = center,
    )
    // Colored core
    drawCircle(
        color = color,
        radius = radius * 0.82f,
        center = center,
    )
    if (color == PlayerColor.YELLOW.primary) {
        drawCircle(
            color = Color(0xFF713F12).copy(alpha = 0.7f),
            radius = radius * 0.82f,
            center = center,
            style = Stroke(width = radius * 0.1f),
        )
    }
    when (skin) {
        TokenSkin.CLASSIC_PIN -> {
            drawCircle(color = Color.White.copy(alpha = 0.65f), radius = radius * 0.46f, center = center, style = Stroke(width = radius * 0.12f))
            drawCircle(color = Color.White.copy(alpha = 0.6f), radius = radius * 0.24f, center = center - Offset(radius * 0.25f, radius * 0.26f))
        }
        TokenSkin.CROWN_PAWN -> {
            drawCrownShape(center = center, width = radius * 0.95f, height = radius * 0.68f, fillColor = RoyalGold, strokeColor = DeepGold)
        }
        TokenSkin.GEM_FACET -> {
            val d = Path().apply {
                moveTo(center.x, center.y - radius * 0.56f)
                lineTo(center.x + radius * 0.52f, center.y)
                lineTo(center.x, center.y + radius * 0.56f)
                lineTo(center.x - radius * 0.52f, center.y)
                close()
            }
            drawPath(d, color = Color.White.copy(alpha = 0.65f))
            drawPath(d, color = Color.White, style = Stroke(width = radius * 0.09f))
        }
        TokenSkin.STAR_SHIELD -> {
            val path = Path()
            for (i in 0 until 10) {
                val angle = -PI / 2 + i * (PI / 5)
                val r = if (i % 2 == 0) radius * 0.55f else radius * 0.24f
                val x = center.x + (cos(angle) * r).toFloat()
                val y = center.y + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color = RoyalGold)
        }
        TokenSkin.NEON_RING -> {
            drawCircle(color = Color.White.copy(alpha = 0.85f), radius = radius * 0.35f, center = center)
        }
    }
}
