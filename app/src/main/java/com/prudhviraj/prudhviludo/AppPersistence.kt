package com.prudhviraj.prudhviludo

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Calendar

data class PersistedHubData(
    val coins: Int,
    val diamonds: Int,
    val ownedThemeIds: Set<String>,
    val ownedDiceIds: Set<String>,
    val ownedTokenIds: Set<String>,
    val ownedPetIds: Set<String>,
    val equippedThemeId: String,
    val equippedDiceId: String,
    val equippedTokenId: String,
    val equippedPetId: String,
    val soundEnabled: Boolean,
    val musicEnabled: Boolean,
    val vibrationEnabled: Boolean,
    val notificationsEnabled: Boolean,
    val language: AppLanguage,
    val seasonXp: Int,
    val seasonPassPremium: Boolean,
    val claimedFreeTiers: Set<Int>,
    val claimedPremiumTiers: Set<Int>,
    val claimedDealIds: Set<String>,
    val lastSpinDay: String,
    val lastBonusClaimDay: String,
    val lastQuestDay: String,
    val quests: List<DailyQuest>,
    val savedMatch: SavedLudoMatch?,
)

object AppPersistence {
    private const val PREFS_NAME = "prudhvi_ludo_offline_prefs"
    private const val MAX_CURRENCY = 999_999_999
    private const val KEY_COINS = "coins"
    private const val KEY_DIAMONDS = "diamonds"
    private const val KEY_OWNED_THEMES = "owned_themes"
    private const val KEY_OWNED_DICE = "owned_dice"
    private const val KEY_OWNED_TOKENS = "owned_tokens"
    private const val KEY_OWNED_PETS = "owned_pets"
    private const val KEY_EQUIP_THEME = "equip_theme"
    private const val KEY_EQUIP_DICE = "equip_dice"
    private const val KEY_EQUIP_TOKEN = "equip_token"
    private const val KEY_EQUIP_PET = "equip_pet"
    private const val KEY_SOUND = "sound"
    private const val KEY_MUSIC = "music"
    private const val KEY_VIBRATION = "vibration"
    private const val KEY_NOTIFICATIONS = "notifications"
    private const val KEY_LANGUAGE = "language"
    private const val KEY_SEASON_XP = "season_xp"
    private const val KEY_SEASON_PREMIUM = "season_premium"
    private const val KEY_FREE_TIERS = "free_tiers"
    private const val KEY_PREMIUM_TIERS = "premium_tiers"
    private const val KEY_DEALS = "claimed_deals"
    private const val KEY_LAST_SPIN_DAY = "last_spin_day"
    private const val KEY_LAST_BONUS_DAY = "last_bonus_day"
    private const val KEY_LAST_QUEST_DAY = "last_quest_day"
    private const val KEY_QUESTS = "quests_json"
    private const val KEY_SAVED_MATCH = "saved_match_json"

    fun todayKey(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        LocalDate.now().toString()
    } else {
        val c = Calendar.getInstance()
        "${c[Calendar.YEAR]}-${c[Calendar.MONTH] + 1}-${c[Calendar.DAY_OF_MONTH]}"
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun SharedPreferences.safeInt(key: String, default: Int): Int =
        runCatching { getInt(key, default) }.getOrDefault(default)

    private fun SharedPreferences.safeBoolean(key: String, default: Boolean): Boolean =
        runCatching { getBoolean(key, default) }.getOrDefault(default)

    private fun SharedPreferences.safeString(key: String, default: String): String =
        runCatching { getString(key, default) ?: default }.getOrDefault(default)

    private fun SharedPreferences.safeNullableString(key: String): String? =
        runCatching { getString(key, null) }.getOrNull()

    private fun SharedPreferences.safeStringSet(key: String, default: Set<String>): Set<String> =
        runCatching { getStringSet(key, null)?.toSet() ?: default }.getOrDefault(default)

    fun load(context: Context): PersistedHubData {
        val today = todayKey()
        return runCatching {
            val p = prefs(context)
            val lastQuestDay = p.safeString(KEY_LAST_QUEST_DAY, "")
            val quests = if (lastQuestDay == today) {
                decodeQuests(p.safeNullableString(KEY_QUESTS))
            } else {
                defaultDailyQuests()
            }
            val deals = if (lastQuestDay == today) {
                p.safeStringSet(KEY_DEALS, emptySet())
            } else {
                emptySet()
            }

            val ownedThemes = p.safeStringSet(KEY_OWNED_THEMES, setOf(BoardSkin.CLASSIC.id)) + BoardSkin.CLASSIC.id
            val ownedDice = p.safeStringSet(KEY_OWNED_DICE, setOf(DiceSkin.CLASSIC.id)) + DiceSkin.CLASSIC.id
            val ownedTokens = p.safeStringSet(KEY_OWNED_TOKENS, setOf(TokenSkin.CLASSIC_PIN.id)) + TokenSkin.CLASSIC_PIN.id
            val ownedPets = p.safeStringSet(KEY_OWNED_PETS, setOf(PetCompanion.NONE.id)) + PetCompanion.NONE.id

            val equipTheme = p.safeString(KEY_EQUIP_THEME, BoardSkin.CLASSIC.id)
                .let { if (it in ownedThemes) BoardSkin.fromId(it).id else BoardSkin.CLASSIC.id }
            val equipDice = p.safeString(KEY_EQUIP_DICE, DiceSkin.CLASSIC.id)
                .let { if (it in ownedDice) DiceSkin.fromId(it).id else DiceSkin.CLASSIC.id }
            val equipToken = p.safeString(KEY_EQUIP_TOKEN, TokenSkin.CLASSIC_PIN.id)
                .let { if (it in ownedTokens) TokenSkin.fromId(it).id else TokenSkin.CLASSIC_PIN.id }
            val equipPet = p.safeString(KEY_EQUIP_PET, PetCompanion.NONE.id)
                .let { if (it in ownedPets) PetCompanion.fromId(it).id else PetCompanion.NONE.id }

            PersistedHubData(
                coins = p.safeInt(KEY_COINS, 2500).coerceIn(0, MAX_CURRENCY),
                diamonds = p.safeInt(KEY_DIAMONDS, 60).coerceIn(0, MAX_CURRENCY),
                ownedThemeIds = ownedThemes,
                ownedDiceIds = ownedDice,
                ownedTokenIds = ownedTokens,
                ownedPetIds = ownedPets,
                equippedThemeId = equipTheme,
                equippedDiceId = equipDice,
                equippedTokenId = equipToken,
                equippedPetId = equipPet,
                soundEnabled = p.safeBoolean(KEY_SOUND, true),
                musicEnabled = p.safeBoolean(KEY_MUSIC, true),
                vibrationEnabled = p.safeBoolean(KEY_VIBRATION, true),
                notificationsEnabled = p.safeBoolean(KEY_NOTIFICATIONS, true),
                language = AppLanguage.fromCode(p.safeNullableString(KEY_LANGUAGE)),
                seasonXp = p.safeInt(KEY_SEASON_XP, 20).coerceIn(0, MAX_CURRENCY),
                seasonPassPremium = p.safeBoolean(KEY_SEASON_PREMIUM, false),
                claimedFreeTiers = p.safeStringSet(KEY_FREE_TIERS, emptySet())
                    .mapNotNull { it.toIntOrNull() }
                    .toSet(),
                claimedPremiumTiers = p.safeStringSet(KEY_PREMIUM_TIERS, emptySet())
                    .mapNotNull { it.toIntOrNull() }
                    .toSet(),
                claimedDealIds = deals,
                lastSpinDay = p.safeString(KEY_LAST_SPIN_DAY, ""),
                lastBonusClaimDay = p.safeString(KEY_LAST_BONUS_DAY, ""),
                lastQuestDay = today,
                quests = quests,
                savedMatch = decodeSavedMatch(p.safeNullableString(KEY_SAVED_MATCH)),
            )
        }.getOrElse {
            defaultPersistedData(today)
        }
    }

    private fun defaultPersistedData(today: String): PersistedHubData = PersistedHubData(
        coins = 2500,
        diamonds = 60,
        ownedThemeIds = setOf(BoardSkin.CLASSIC.id),
        ownedDiceIds = setOf(DiceSkin.CLASSIC.id),
        ownedTokenIds = setOf(TokenSkin.CLASSIC_PIN.id),
        ownedPetIds = setOf(PetCompanion.NONE.id),
        equippedThemeId = BoardSkin.CLASSIC.id,
        equippedDiceId = DiceSkin.CLASSIC.id,
        equippedTokenId = TokenSkin.CLASSIC_PIN.id,
        equippedPetId = PetCompanion.NONE.id,
        soundEnabled = true,
        musicEnabled = true,
        vibrationEnabled = true,
        notificationsEnabled = true,
        language = AppLanguage.ENGLISH,
        seasonXp = 20,
        seasonPassPremium = false,
        claimedFreeTiers = emptySet(),
        claimedPremiumTiers = emptySet(),
        claimedDealIds = emptySet(),
        lastSpinDay = "",
        lastBonusClaimDay = "",
        lastQuestDay = today,
        quests = defaultDailyQuests(),
        savedMatch = null,
    )

    fun saveHub(context: Context, hub: AppHubState, ludo: LudoUiState) {
        runCatching {
            val encodedQuests = runCatching { encodeQuests(hub.quests) }.getOrNull()
            val encodedMatch = hub.savedMatch?.let { match -> runCatching { encodeSavedMatch(match) }.getOrNull() }
            prefs(context).edit {
                putInt(KEY_COINS, hub.coins.coerceIn(0, MAX_CURRENCY))
                putInt(KEY_DIAMONDS, hub.diamonds.coerceIn(0, MAX_CURRENCY))
                putStringSet(KEY_OWNED_THEMES, hub.ownedThemeIds.toSet())
                putStringSet(KEY_OWNED_DICE, hub.ownedDiceIds.toSet())
                putStringSet(KEY_OWNED_TOKENS, hub.ownedTokenIds.toSet())
                putStringSet(KEY_OWNED_PETS, hub.ownedPetIds.toSet())
                putString(KEY_EQUIP_THEME, hub.equippedThemeId)
                putString(KEY_EQUIP_DICE, hub.equippedDiceId)
                putString(KEY_EQUIP_TOKEN, hub.equippedTokenId)
                putString(KEY_EQUIP_PET, hub.equippedPetId)
                putBoolean(KEY_SOUND, ludo.soundEnabled)
                putBoolean(KEY_MUSIC, ludo.musicEnabled)
                putBoolean(KEY_VIBRATION, ludo.vibrationEnabled)
                putBoolean(KEY_NOTIFICATIONS, hub.notificationsEnabled)
                putString(KEY_LANGUAGE, hub.language.code)
                putInt(KEY_SEASON_XP, hub.seasonXp.coerceIn(0, MAX_CURRENCY))
                putBoolean(KEY_SEASON_PREMIUM, hub.seasonPassPremium)
                putStringSet(KEY_FREE_TIERS, hub.claimedFreeTiers.map { it.toString() }.toSet())
                putStringSet(KEY_PREMIUM_TIERS, hub.claimedPremiumTiers.map { it.toString() }.toSet())
                putStringSet(KEY_DEALS, hub.claimedDealIds.toSet())
                putString(KEY_LAST_SPIN_DAY, hub.lastSpinDay)
                putString(KEY_LAST_BONUS_DAY, hub.lastBonusClaimDay)
                putString(KEY_LAST_QUEST_DAY, hub.lastQuestDay.ifBlank { todayKey() })
                if (encodedQuests != null) putString(KEY_QUESTS, encodedQuests)
                putString(KEY_SAVED_MATCH, encodedMatch)
            }
        }
    }

    private fun encodeQuests(quests: List<DailyQuest>): String {
        val arr = JSONArray()
        quests.forEach { q ->
            arr.put(
                JSONObject()
                    .put("id", q.id)
                    .put("title", q.title)
                    .put("progress", q.progress)
                    .put("target", q.target)
                    .put("rewardCoins", q.rewardCoins)
                    .put("rewardDiamonds", q.rewardDiamonds)
                    .put("rewardXp", q.rewardXp)
                    .put("claimed", q.claimed)
            )
        }
        return arr.toString()
    }

    internal fun decodeQuests(raw: String?): List<DailyQuest> {
        if (raw.isNullOrBlank()) return defaultDailyQuests()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.getJSONObject(idx)
                val target = obj.getInt("target")
                if (target <= 0) return@mapNotNull null
                val progress = obj.getInt("progress").coerceIn(0, target)
                DailyQuest(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    progress = progress,
                    target = target,
                    rewardCoins = obj.getInt("rewardCoins").coerceAtLeast(0),
                    rewardDiamonds = obj.optInt("rewardDiamonds", 0).coerceAtLeast(0),
                    rewardXp = obj.optInt("rewardXp", 25).coerceAtLeast(0),
                    claimed = obj.optBoolean("claimed", false),
                )
            }.ifEmpty { defaultDailyQuests() }
        }.getOrDefault(defaultDailyQuests())
    }

    private fun encodeSavedMatch(m: SavedLudoMatch): String {
        val obj = JSONObject()
        obj.put("playerCount", m.playerCount)
        obj.put("activePlayers", JSONArray(m.activePlayers.map { it.name }))
        val seatsObj = JSONObject()
        m.seatTypes.forEach { (k, v) -> seatsObj.put(k.name, v.name) }
        obj.put("seatTypes", seatsObj)
        val namesObj = JSONObject()
        m.playerNames.forEach { (k, v) -> namesObj.put(k.name, v) }
        obj.put("playerNames", namesObj)
        val avatarsObj = JSONObject()
        m.playerAvatars.forEach { (k, v) -> avatarsObj.put(k.name, v) }
        obj.put("playerAvatars", avatarsObj)
        val capturesObj = JSONObject()
        m.captures.forEach { (k, v) -> capturesObj.put(k.name, v) }
        obj.put("captures", capturesObj)
        obj.put("currentTurn", m.currentTurn.name)
        obj.put("diceValue", m.diceValue)
        obj.put("hasRolledThisTurn", m.hasRolledThisTurn)
        obj.put("consecutiveSixes", m.consecutiveSixes)
        obj.put("bonusRollsRemaining", m.bonusRollsRemaining)
        val tokensArr = JSONArray()
        m.tokens.forEach { t ->
            tokensArr.put(JSONObject().put("id", t.id).put("color", t.color.name).put("progress", t.progress))
        }
        obj.put("tokens", tokensArr)
        obj.put("winners", JSONArray(m.winners.map { it.name }))
        obj.put("matchModeLabel", m.matchModeLabel)
        obj.put("isRushPace", m.isRushPace)
        obj.put("savedAtMillis", m.savedAtMillis)
        return obj.toString()
    }

    internal fun decodeSavedMatch(raw: String?): SavedLudoMatch? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val playerCount = obj.getInt("playerCount")
            if (playerCount !in 2..6) return null

            val activeArr = obj.getJSONArray("activePlayers")
            val active = (0 until activeArr.length()).map { PlayerColor.valueOf(activeArr.getString(it)) }
            if (active.size !in 2..6 || active.size != active.distinct().size) return null

            val currentTurn = PlayerColor.valueOf(obj.getString("currentTurn"))
            if (currentTurn !in active) return null

            val diceValue = obj.getInt("diceValue")
            if (diceValue !in 1..6) return null

            val seatsObj = obj.getJSONObject("seatTypes")
            val seats = buildMap {
                seatsObj.keys().forEach { key -> put(PlayerColor.valueOf(key), SeatType.valueOf(seatsObj.getString(key))) }
            }
            val namesObj = obj.getJSONObject("playerNames")
            val names = buildMap {
                namesObj.keys().forEach { key -> put(PlayerColor.valueOf(key), namesObj.getString(key).take(14)) }
            }
            val avatarsObj = obj.getJSONObject("playerAvatars")
            val avatars = buildMap {
                avatarsObj.keys().forEach { key -> put(PlayerColor.valueOf(key), avatarsObj.getString(key)) }
            }
            val capturesObj = obj.getJSONObject("captures")
            val captures = buildMap {
                capturesObj.keys().forEach { key -> put(PlayerColor.valueOf(key), capturesObj.getInt(key).coerceAtLeast(0)) }
            }
            val tokensArr = obj.getJSONArray("tokens")
            val tokens = (0 until tokensArr.length()).map { idx ->
                val t = tokensArr.getJSONObject(idx)
                val color = PlayerColor.valueOf(t.getString("color"))
                val progress = t.getInt("progress")
                val id = t.getInt("id")
                if (color !in active || progress !in -1..HOME_FINISH_PROGRESS || id !in 0 until TOKENS_PER_PLAYER) {
                    return null
                }
                TokenState(id = id, color = color, progress = progress)
            }
            if (tokens.isEmpty()) return null

            val winnersArr = obj.getJSONArray("winners")
            val winners = (0 until winnersArr.length())
                .map { PlayerColor.valueOf(winnersArr.getString(it)) }
                .filter { it in active }
                .distinct()

            SavedLudoMatch(
                playerCount = playerCount,
                activePlayers = active,
                seatTypes = seats,
                playerNames = names,
                playerAvatars = avatars,
                captures = captures,
                currentTurn = currentTurn,
                diceValue = diceValue,
                hasRolledThisTurn = obj.getBoolean("hasRolledThisTurn"),
                consecutiveSixes = obj.getInt("consecutiveSixes").coerceIn(0, MAX_CONSECUTIVE_SIXES),
                bonusRollsRemaining = obj.getInt("bonusRollsRemaining").coerceAtLeast(0),
                tokens = tokens,
                winners = winners,
                matchModeLabel = obj.optString("matchModeLabel", "Saved Match").ifBlank { "Saved Match" },
                isRushPace = obj.optBoolean("isRushPace", false),
                savedAtMillis = obj.optLong("savedAtMillis", 0L),
            )
        }.getOrNull()
    }
}
