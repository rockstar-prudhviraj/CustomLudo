package com.prudhviraj.prudhviludo

import android.content.Intent
import android.os.Build
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
internal fun GlobalSettingsDialog(
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    vibrationEnabled: Boolean,
    notificationsEnabled: Boolean,
    language: AppLanguage,
    rainbowBrush: Brush,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onToggleNotifications: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenTutorial: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appVersion = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
            "v${info.versionName ?: "2.0"} (build $code)"
        }.getOrDefault("v2.0")
    }

    var showLanguagePicker by remember { mutableStateOf(false) }
    var infoPopup by remember { mutableStateOf<Pair<String, String>?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, Color(0xFF0A1D4E), RoyalNavyBottom)))
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "⚙ Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGold,
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                SettingsSectionHeader("Audio")
                SettingsToggleRow("🔊", "Sound Effects", "Dice, steps, captures & fanfare", soundEnabled, onToggleSound)
                SettingsToggleRow("🎵", "Background Music", "Lobby & in-game music", musicEnabled, onToggleMusic)
                SettingsToggleRow("📳", "Vibration", "Dice roll & capture haptics", vibrationEnabled, onToggleVibration)

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                SettingsSectionHeader("Display & Gameplay")
                SettingsActionRow(
                    icon = "🌐",
                    title = "Language",
                    subtitle = "${language.nativeName} (${language.englishName})",
                    onClick = { showLanguagePicker = true },
                )
                SettingsToggleRow(
                    icon = "🔔",
                    title = "Notifications",
                    subtitle = "Daily reward & quest reminders (local)",
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                )
                SettingsActionRow(
                    icon = "📖",
                    title = "How to Play / Tutorial",
                    subtitle = "Replay the 5-step interactive guide",
                    onClick = {
                        onDismiss()
                        onOpenTutorial()
                    },
                )

                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                SettingsSectionHeader("Support & Info")
                SettingsActionRow(
                    icon = "♻",
                    title = "Restore Purchases",
                    subtitle = "Verify locally unlocked offline items",
                    onClick = onRestorePurchases,
                )
                SettingsActionRow(
                    icon = "❓",
                    title = "Help / Support",
                    subtitle = "Offline FAQ & GitHub Issues",
                    onClick = {
                        infoPopup = "Help & Support" to
                            "• All modes work 100% offline with zero login.\n" +
                            "• Custom rules: 5 tokens per player, roll 5 or 6 to unlock, +2 bonus rolls on 6 or capture, 0 on Home, 4 consecutive sixes cancel your turn.\n" +
                            "• Need to report a bug or suggest a feature? Visit:\nhttps://github.com/rockstar-prudhviraj/PrudhviLudo/issues"
                    },
                )
                SettingsActionRow(
                    icon = "🔒",
                    title = "Privacy Policy",
                    subtitle = "Zero data collection • Zero permissions",
                    onClick = {
                        infoPopup = "Privacy Policy" to
                            "Prudhvi Ludo is completely offline.\n\n" +
                            "• No accounts, no logins, no chat, and no clubs.\n" +
                            "• No analytics, ads, or external servers.\n" +
                            "• Coins, diamonds, unlocked themes, names, and saved matches stay strictly on your device in local app storage."
                    },
                )
                SettingsActionRow(
                    icon = "📜",
                    title = "Terms of Service",
                    subtitle = "Offline personal entertainment license",
                    onClick = {
                        infoPopup = "Terms of Service" to
                            "Prudhvi Ludo is provided free for offline personal entertainment.\n\n" +
                            "All in-game coins, diamonds, and season pass milestones are simulated offline currencies with no real-world monetary value."
                    },
                )

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Prudhvi Ludo • $appVersion\n100% Offline Edition",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showLanguagePicker) {
        LanguagePickerDialog(
            selected = language,
            rainbowBrush = rainbowBrush,
            onSelect = {
                onSelectLanguage(it)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false },
        )
    }

    infoPopup?.let { (title, body) ->
        InfoTextDialog(
            title = title,
            body = body,
            rainbowBrush = rainbowBrush,
            linkUrl = if (title == "Help & Support") "https://github.com/rockstar-prudhviraj/PrudhviLudo/issues" else null,
            onDismiss = { infoPopup = null },
            onOpenLink = { url ->
                runCatching {
                    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        color = RoyalGold,
    )
}

@Composable
internal fun SettingsToggleRow(
    icon: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable { onCheckedChange() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = icon, fontSize = 18.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = 0.68f))
        }
        Switch(
            checked = checked,
            onCheckedChange = { onCheckedChange() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF111827),
                checkedTrackColor = RoyalGold,
                uncheckedThumbColor = Color.White.copy(alpha = 0.8f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.2f),
            ),
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(text = icon, fontSize = 18.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, fontSize = 11.sp, color = Color.White.copy(alpha = 0.68f))
        }
        Text("›", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = RoyalGold)
    }
}

@Composable
internal fun LanguagePickerDialog(
    selected: AppLanguage,
    rainbowBrush: Brush,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, RoyalNavyBottom)))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "🌐 Choose Language (${AppLanguage.entries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = RoyalGold,
                )
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        val isSelected = lang == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) RoyalGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) RoyalGold else Color.White.copy(alpha = 0.14f),
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSelect(lang) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(lang.nativeName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(lang.englishName, fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                            }
                            if (isSelected) {
                                Text("✓", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Close", color = RoyalGold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun InMatchMenuDialog(
    title: String,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    vibrationEnabled: Boolean,
    showSaveOption: Boolean,
    rainbowBrush: Brush,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleVibration: () -> Unit,
    onSaveGame: () -> Unit,
    onRestart: () -> Unit,
    onRequestExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, Color(0xFF0A1D4E), RoyalNavyBottom)))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "≡ $title",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGold,
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Resume", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                SettingsToggleRow("🔊", "Sound Effects", "Dice, moves, captures", soundEnabled, onToggleSound)
                SettingsToggleRow("🎵", "Background Music", "Toggle game soundtrack", musicEnabled, onToggleMusic)
                SettingsToggleRow("📳", "Vibration", "Roll & capture haptics", vibrationEnabled, onToggleVibration)

                if (showSaveOption) {
                    Button(
                        onClick = {
                            onSaveGame()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF00B8D4),
                            contentColor = Color(0xFF042630),
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("💾 Save Game", fontWeight = FontWeight.ExtraBold)
                    }
                }

                Button(
                    onClick = {
                        onRestart()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = Color(0xFF111827),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("↻ Restart Match", fontWeight = FontWeight.ExtraBold)
                }

                Button(
                    onClick = {
                        onDismiss()
                        onRequestExit()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFE53935),
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("🚪 Exit Match", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
internal fun ExitConfirmDialog(
    rainbowBrush: Brush,
    showSaveHint: Boolean,
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(rainbowBrush)
                .padding(2.5.dp)
                .clip(RoundedCornerShape(17.5.dp))
                .background(Color(0xFF0A1D4E))
                .padding(18.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Exit Match?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                Text(
                    text = if (showSaveHint) {
                        "Leave this match and return to Home? Unsaved progress will be lost."
                    } else {
                        "Leave this match and return to Home?"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Stay", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onConfirmExit,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935), contentColor = Color.White),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Leave", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickRulesDialog(
    isSnakesAndLadders: Boolean,
    rainbowBrush: Brush,
    onOpenFullTutorial: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val rules = if (isSnakesAndLadders) {
        listOf(
            "Goal" to "Race from square 1 to square 100 first.",
            "Ladders" to "Land on the bottom of a ladder to climb straight up.",
            "Snakes" to "Land on a snake's head to slide down to its tail.",
            "Bonus Roll" to "Rolling a 6 gives another roll right away.",
            "Exact Finish" to "You must roll the exact number to land on 100.",
            "Reward" to "Win to earn +350 Coins and +20 Season XP.",
        )
    } else {
        listOf(
            "Players & Tokens" to "2–6 players, $TOKENS_PER_PLAYER tokens per player on a 52-square track + 5-square home path.",
            "Unlocking" to "Roll ${UNLOCK_ROLLS.sorted().joinToString(" or ")} to move a token out of your yard.",
            "Bonus Rolls" to "Rolling a 6 grants +$SIX_BONUS_ROLLS extra rolls; capturing grants +$CAPTURE_BONUS_ROLLS extra rolls; reaching Home grants $HOME_BONUS_ROLLS.",
            "Four 6s Rule" to "Rolling $MAX_CONSECUTIVE_SIXES sixes in a row cancels your turn immediately.",
            "Safe Zones" to "${BoardGeometry.safeGlobalIndices.size} safe squares (colored starts & stars) block captures.",
            "Exact Finish" to "Roll the exact number to enter center Home; finish all $TOKENS_PER_PLAYER tokens to win!",
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(rainbowBrush)
                .padding(3.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(listOf(RoyalNavyMid, RoyalNavyBottom)))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isSnakesAndLadders) "ⓘ Snakes & Ladders Rules" else "ⓘ Prudhvi Ludo Rules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGold,
                    )
                    Surface(color = Color.White.copy(alpha = 0.14f), shape = CircleShape) {
                        Text(
                            text = "✕",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onDismiss() }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
                rules.forEach { (heading, body) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(10.dp),
                    ) {
                        Text(heading, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                        Text(body, fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f), lineHeight = 16.sp)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (onOpenFullTutorial != null && !isSnakesAndLadders) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onOpenFullTutorial()
                            },
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Full Tutorial", color = RoyalGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = Color(0xFF111827)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Got It", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTextDialog(
    title: String,
    body: String,
    rainbowBrush: Brush,
    linkUrl: String?,
    onDismiss: () -> Unit,
    onOpenLink: (String) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(rainbowBrush)
                .padding(2.5.dp)
                .clip(RoundedCornerShape(17.5.dp))
                .background(Color(0xFF0A1D4E))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RoyalGold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.9f), lineHeight = 18.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (linkUrl != null) {
                        OutlinedButton(
                            onClick = { onOpenLink(linkUrl) },
                            border = BorderStroke(1.dp, RoyalGold),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Open Link", color = RoyalGold, fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = Color(0xFF111827)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("OK", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
