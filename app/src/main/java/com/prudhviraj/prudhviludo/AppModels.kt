package com.prudhviraj.prudhviludo

import androidx.compose.ui.graphics.Color

enum class AppScreen {
    HOME,
    INVENTORY,
    STORE,
    MATCH,
    SNAKES_AND_LADDERS,
    TOURNAMENT,
}

enum class InventoryTab(val label: String) {
    THEMES("Themes"),
    DICE("Dice"),
    TOKENS("Tokens"),
    PETS("Pets"),
}

enum class StoreSection(val label: String) {
    FEATURED("Featured"),
    COINS("Coins"),
    DIAMONDS("Diamonds"),
    SPIN("Spin Wheel"),
    QUESTS("Quests"),
    SEASON_PASS("Season Pass"),
}

enum class CurrencyType {
    COINS,
    DIAMONDS,
}

enum class BoardSkin(
    val id: String,
    val label: String,
    val subtitle: String,
    val cost: Int,
    val currency: CurrencyType,
    val topBg: Color,
    val midBg: Color,
    val bottomBg: Color,
    val boardSurface: Color,
    val trackTile: Color,
    val accent: Color,
    val lineColor: Color,
) {
    CLASSIC(
        id = "classic",
        label = "Classic Royal",
        subtitle = "Timeless navy & ivory board",
        cost = 0,
        currency = CurrencyType.COINS,
        topBg = Color(0xFF0A2463),
        midBg = Color(0xFF1543A1),
        bottomBg = Color(0xFF081A45),
        boardSurface = Color(0xFFFFFEFA),
        trackTile = Color(0xFFFFFEFA),
        accent = Color(0xFFFFD54F),
        lineColor = Color(0xFF334155),
    ),
    NATURE(
        id = "nature",
        label = "Nature Grove",
        subtitle = "Forest greens & soft parchment",
        cost = 1200,
        currency = CurrencyType.COINS,
        topBg = Color(0xFF0C3B2E),
        midBg = Color(0xFF1D6A4E),
        bottomBg = Color(0xFF06211A),
        boardSurface = Color(0xFFF3F9EE),
        trackTile = Color(0xFFFAFDF5),
        accent = Color(0xFF81C784),
        lineColor = Color(0xFF2E5E3E),
    ),
    EGYPT(
        id = "egypt",
        label = "Egypt Sands",
        subtitle = "Pharaoh gold & desert sandstone",
        cost = 1800,
        currency = CurrencyType.COINS,
        topBg = Color(0xFF3E2723),
        midBg = Color(0xFF6D4C41),
        bottomBg = Color(0xFF231512),
        boardSurface = Color(0xFFFFF3D6),
        trackTile = Color(0xFFFFF8E6),
        accent = Color(0xFFFFCA28),
        lineColor = Color(0xFF6D4C41),
    ),
    DISCO(
        id = "disco",
        label = "Disco Night",
        subtitle = "Neon glow dance floor vibe",
        cost = 35,
        currency = CurrencyType.DIAMONDS,
        topBg = Color(0xFF140B2D),
        midBg = Color(0xFF2D1458),
        bottomBg = Color(0xFF090418),
        boardSurface = Color(0xFF1A1736),
        trackTile = Color(0xFF24204A),
        accent = Color(0xFF00E5FF),
        lineColor = Color(0xFF8B5CF6),
    ),
    CANDY(
        id = "candy",
        label = "Candy Pop",
        subtitle = "Pastel berry & frosting squares",
        cost = 2200,
        currency = CurrencyType.COINS,
        topBg = Color(0xFF561643),
        midBg = Color(0xFF8E2462),
        bottomBg = Color(0xFF340D28),
        boardSurface = Color(0xFFFFF0F6),
        trackTile = Color(0xFFFFF7FA),
        accent = Color(0xFFFF80AB),
        lineColor = Color(0xFFB85C8A),
    ),
    PINBALL(
        id = "pinball",
        label = "Pinball Arcade",
        subtitle = "Retro steel rails & bright bumpers",
        cost = 45,
        currency = CurrencyType.DIAMONDS,
        topBg = Color(0xFF102A43),
        midBg = Color(0xFF1D4E89),
        bottomBg = Color(0xFF0B1C2E),
        boardSurface = Color(0xFFE3F2FD),
        trackTile = Color(0xFFF4F9FF),
        accent = Color(0xFFFF6D00),
        lineColor = Color(0xFF1565C0),
    ),
    TAJ_MAHAL(
        id = "taj_mahal",
        label = "Taj Mahal",
        subtitle = "Marble white & sunset dome gold",
        cost = 60,
        currency = CurrencyType.DIAMONDS,
        topBg = Color(0xFF1E3A5F),
        midBg = Color(0xFF355C7D),
        bottomBg = Color(0xFF12233B),
        boardSurface = Color(0xFFFAF6F0),
        trackTile = Color(0xFFFFFCF7),
        accent = Color(0xFFF6C270),
        lineColor = Color(0xFF7B6D5A),
    );

    companion object {
        fun fromId(id: String?): BoardSkin = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class DiceSkin(
    val id: String,
    val label: String,
    val subtitle: String,
    val cost: Int,
    val currency: CurrencyType,
    val faceTop: Color,
    val faceBottom: Color,
    val pipColor: Color,
    val rimOverride: Color? = null,
) {
    CLASSIC(
        id = "classic",
        label = "Classic Ivory",
        subtitle = "Crisp white cube & obsidian pips",
        cost = 0,
        currency = CurrencyType.COINS,
        faceTop = Color(0xFFFFFFFF),
        faceBottom = Color(0xFFE2E8F0),
        pipColor = Color(0xFF0F172A),
    ),
    ROYAL_GOLD(
        id = "royal_gold",
        label = "Royal Gold",
        subtitle = "Brushed bullion & deep ink pips",
        cost = 900,
        currency = CurrencyType.COINS,
        faceTop = Color(0xFFFFF3B0),
        faceBottom = Color(0xFFF59E0B),
        pipColor = Color(0xFF3E2723),
        rimOverride = Color(0xFFFFD54F),
    ),
    RUBY_FLAME(
        id = "ruby_flame",
        label = "Ruby Flame",
        subtitle = "Fiery crimson dice with gold pips",
        cost = 1500,
        currency = CurrencyType.COINS,
        faceTop = Color(0xFFFF5252),
        faceBottom = Color(0xFFB71C1C),
        pipColor = Color(0xFFFFF59D),
        rimOverride = Color(0xFFFF8A80),
    ),
    EMERALD_GEM(
        id = "emerald_gem",
        label = "Emerald Gem",
        subtitle = "Jewel-toned jade & pearl pips",
        cost = 25,
        currency = CurrencyType.DIAMONDS,
        faceTop = Color(0xFF34D399),
        faceBottom = Color(0xFF065F46),
        pipColor = Color.White,
        rimOverride = Color(0xFF6EE7B7),
    ),
    NEON_CYBER(
        id = "neon_cyber",
        label = "Neon Cyber",
        subtitle = "Midnight cube & cyan glow pips",
        cost = 35,
        currency = CurrencyType.DIAMONDS,
        faceTop = Color(0xFF1E293B),
        faceBottom = Color(0xFF0F172A),
        pipColor = Color(0xFF00E5FF),
        rimOverride = Color(0xFF00E5FF),
    ),
    COSMIC(
        id = "cosmic",
        label = "Cosmic Violet",
        subtitle = "Nebula purple & starlight pips",
        cost = 50,
        currency = CurrencyType.DIAMONDS,
        faceTop = Color(0xFF9333EA),
        faceBottom = Color(0xFF311B92),
        pipColor = Color(0xFFFDE047),
        rimOverride = Color(0xFFE879F9),
    );

    companion object {
        fun fromId(id: String?): DiceSkin = entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class TokenSkin(
    val id: String,
    val label: String,
    val subtitle: String,
    val cost: Int,
    val currency: CurrencyType,
) {
    CLASSIC_PIN("classic_pin", "Classic Pin", "Glossy rounded dome pawn", 0, CurrencyType.COINS),
    CROWN_PAWN("crown_pawn", "Crown Royal", "Golden crest on every piece", 1000, CurrencyType.COINS),
    GEM_FACET("gem_facet", "Diamond Cut", "Faceted crystal token style", 1600, CurrencyType.COINS),
    STAR_SHIELD("star_shield", "Star Shield", "Heroic star-emblem pawn", 30, CurrencyType.DIAMONDS),
    NEON_RING("neon_ring", "Neon Halo", "Double glowing arcade ring", 45, CurrencyType.DIAMONDS);

    companion object {
        fun fromId(id: String?): TokenSkin = entries.firstOrNull { it.id == id } ?: CLASSIC_PIN
    }
}

enum class PetCompanion(
    val id: String,
    val label: String,
    val emoji: String,
    val subtitle: String,
    val cost: Int,
    val currency: CurrencyType,
) {
    NONE("none", "No Pet", "—", "Keep the HUD minimal", 0, CurrencyType.COINS),
    PUP("pup", "Lucky Pup", "🐶", "Cheers every six you roll", 800, CurrencyType.COINS),
    CAT("cat", "Fortune Cat", "🐱", "Calm purr on safe squares", 1200, CurrencyType.COINS),
    OWL("owl", "Royal Owl", "🦉", "Sharp eyes for captures", 25, CurrencyType.DIAMONDS),
    DRAGON("dragon", "Pocket Dragon", "🐲", "Fiery friend for victories", 40, CurrencyType.DIAMONDS),
    LION("lion", "Golden Lion", "🦁", "King of the Ludo board", 60, CurrencyType.DIAMONDS);

    companion object {
        fun fromId(id: String?): PetCompanion = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class AppLanguage(val code: String, val englishName: String, val nativeName: String) {
    ENGLISH("en", "English", "English"),
    HINDI("hi", "Hindi", "हिन्दी"),
    TELUGU("te", "Telugu", "తెలుగు"),
    TAMIL("ta", "Tamil", "தமிழ்"),
    BENGALI("bn", "Bengali", "বাংলা"),
    MARATHI("mr", "Marathi", "मराठी"),
    GUJARATI("gu", "Gujarati", "ગુજરાતી"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ"),
    MALAYALAM("ml", "Malayalam", "മലയാളം"),
    ARABIC("ar", "Arabic", "العربية"),
    FRENCH("fr", "French", "Français"),
    GERMAN("de", "German", "Deutsch"),
    SPANISH("es", "Spanish", "Español"),
    ITALIAN("it", "Italian", "Italiano"),
    INDONESIAN("id", "Indonesian", "Bahasa Indonesia");

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

data class LocalizedLabels(
    val home: String,
    val inventory: String,
    val store: String,
    val settings: String,
    val computer: String,
    val passAndPlay: String,
    val snakesAndLadders: String,
    val tournaments: String,
)

fun localizedLabels(language: AppLanguage): LocalizedLabels = when (language) {
    AppLanguage.HINDI -> LocalizedLabels("होम", "कलेक्शन", "स्टोर", "सेटिंग्स", "कंप्यूटर", "पास एंड प्ले", "साँप सीढ़ी", "टूर्नामेंट")
    AppLanguage.TELUGU -> LocalizedLabels("హోమ్", "కలెక్షన్", "స్టోర్", "సెట్టింగ్స్", "కంప్యూటర్", "పాస్ ఎన్ ప్లే", "పాము నిచ్చెన", "టోర్నమెంట్")
    AppLanguage.TAMIL -> LocalizedLabels("முகப்பு", "சேகரிப்பு", "கடை", "அமைப்புகள்", "கணினி", "பாஸ் & பிளே", "பாம்பு ஏணி", "போட்டி")
    AppLanguage.BENGALI -> LocalizedLabels("হোম", "সংগ্রহ", "স্টোর", "সেটিংস", "কম্পিউটার", "পাস ও প্লে", "সাপ লুডু", "টুর্নামেন্ট")
    AppLanguage.MARATHI -> LocalizedLabels("होम", "संग्रह", "स्टोअर", "सेटिंग्ज", "कंप्यूटर", "पास अँड प्ले", "सापशिडी", "स्पर्धा")
    AppLanguage.GUJARATI -> LocalizedLabels("હોમ", "કલેક્શન", "સ્ટોર", "સેટિંગ્સ", "કમ્પ્યુટર", "પાસ એન પ્લે", "સાપ સીડી", "ટૂર્નામેન્ટ")
    AppLanguage.KANNADA -> LocalizedLabels("ಹೋಮ್", "ಸಂಗ್ರಹ", "ಸ್ಟೋರ್", "ಸೆಟ್ಟಿಂಗ್ಸ್", "ಕಂಪ್ಯೂಟರ್", "ಪಾಸ್ & ಪ್ಲೇ", "ಹಾವು ಏಣಿ", "ಟೂರ್ನಮೆಂಟ್")
    AppLanguage.MALAYALAM -> LocalizedLabels("ഹോം", "ശേഖരം", "സ്റ്റോർ", "ക്രമീകരണങ്ങൾ", "കമ്പ്യൂട്ടർ", "പാസ് & പ്ലേ", "പാമ്പ് കോണി", "ടൂർണമെന്റ്")
    AppLanguage.ARABIC -> LocalizedLabels("الرئيسية", "المجموعة", "المتجر", "الإعدادات", "كمبيوتر", "لعب مشترك", "السلم والثعبان", "البطولة")
    AppLanguage.FRENCH -> LocalizedLabels("Accueil", "Collection", "Boutique", "Réglages", "Ordinateur", "Passe & Joue", "Serpents", "Tournois")
    AppLanguage.GERMAN -> LocalizedLabels("Start", "Sammlung", "Shop", "Einstellungen", "Computer", "Pass & Play", "Schlangen", "Turniere")
    AppLanguage.SPANISH -> LocalizedLabels("Inicio", "Colección", "Tienda", "Ajustes", "Computadora", "Pasa y Juega", "Serpientes", "Torneos")
    AppLanguage.ITALIAN -> LocalizedLabels("Home", "Collezione", "Negozio", "Impostazioni", "Computer", "Passa & Gioca", "Scale e Serpenti", "Tornei")
    AppLanguage.INDONESIAN -> LocalizedLabels("Beranda", "Koleksi", "Toko", "Setelan", "Komputer", "Pass & Play", "Ular Tangga", "Turnamen")
    AppLanguage.ENGLISH -> LocalizedLabels("Home", "Inventory", "Store", "Settings", "Computer", "Pass N Play", "Snakes & Ladders", "Tournaments")
}

enum class ComputerSubMode(val label: String, val detail: String) {
    CLASSIC("Classic", "Standard relaxed pace"),
    RUSH("Rush", "Faster rolls & bot turns (same rules)"),
}

enum class PassAndPlaySubMode(val label: String, val detail: String) {
    CLASSIC("Classic", "Standard 2–6 player match"),
    TEAM_UP("Team Up", "Paired seats badge (same rules)"),
    QUICK("Quick", "Snappy turn pace (same rules)"),
}

enum class SnakesLayout(
    val id: String,
    val label: String,
    val subtitle: String,
    val snakes: Map<Int, Int>,
    val ladders: Map<Int, Int>,
) {
    CLASSIC_100(
        id = "classic_100",
        label = "Classic 100",
        subtitle = "Balanced chutes & golden ladders",
        snakes = mapOf(99 to 78, 95 to 56, 87 to 24, 62 to 18, 49 to 11, 36 to 6),
        ladders = mapOf(4 to 14, 9 to 31, 21 to 42, 28 to 84, 51 to 67, 71 to 91),
    ),
    JUNGLE(
        id = "jungle",
        label = "Jungle Rapids",
        subtitle = "Wild vines & steep drops",
        snakes = mapOf(98 to 40, 92 to 51, 79 to 29, 64 to 19, 54 to 23, 38 to 5, 17 to 7),
        ladders = mapOf(3 to 22, 8 to 30, 15 to 44, 34 to 68, 46 to 76, 61 to 94),
    ),
    ROYAL(
        id = "royal",
        label = "Royal Palace",
        subtitle = "Fast royal climbs to square 100",
        snakes = mapOf(97 to 74, 89 to 48, 75 to 32, 58 to 21, 43 to 16),
        ladders = mapOf(2 to 23, 12 to 46, 26 to 63, 39 to 72, 55 to 88, 69 to 96),
    );

    companion object {
        fun fromId(id: String?): SnakesLayout = entries.firstOrNull { it.id == id } ?: CLASSIC_100
    }
}

data class DailyQuest(
    val id: String,
    val title: String,
    val progress: Int,
    val target: Int,
    val rewardCoins: Int,
    val rewardDiamonds: Int = 0,
    val rewardXp: Int = 25,
    val claimed: Boolean = false,
) {
    val isComplete: Boolean get() = progress >= target
}

data class SeasonTier(
    val tier: Int,
    val requiredXp: Int,
    val freeRewardLabel: String,
    val freeCoins: Int,
    val freeDiamonds: Int = 0,
    val premiumRewardLabel: String,
    val premiumCoins: Int,
    val premiumDiamonds: Int = 0,
)

val SeasonPassTiers: List<SeasonTier> = listOf(
    SeasonTier(1, 25, "300 Coins", 300, 0, "15 Diamonds", 0, 15),
    SeasonTier(2, 60, "450 Coins", 450, 0, "800 Coins", 800, 0),
    SeasonTier(3, 100, "10 Diamonds", 0, 10, "25 Diamonds", 0, 25),
    SeasonTier(4, 150, "700 Coins", 700, 0, "1500 Coins", 1500, 0),
    SeasonTier(5, 220, "20 Diamonds", 0, 20, "40 Diamonds", 0, 40),
)

data class SpinSlice(
    val label: String,
    val coins: Int,
    val diamonds: Int,
    val color: Color,
)

val SpinWheelSlices: List<SpinSlice> = listOf(
    SpinSlice("250", 250, 0, Color(0xFFE53935)),
    SpinSlice("500", 500, 0, Color(0xFFFB8C00)),
    SpinSlice("5 💎", 0, 5, Color(0xFF8E24AA)),
    SpinSlice("150", 150, 0, Color(0xFF43A047)),
    SpinSlice("1000", 1000, 0, Color(0xFF1E88E5)),
    SpinSlice("10 💎", 0, 10, Color(0xFF00ACC1)),
    SpinSlice("350", 350, 0, Color(0xFFFDD835)),
    SpinSlice("750", 750, 0, Color(0xFFD81B60)),
)

data class SnakesUiState(
    val layout: SnakesLayout = SnakesLayout.CLASSIC_100,
    val playerCount: Int = 2,
    val seatTypes: List<SeatType> = listOf(SeatType.HUMAN, SeatType.BOT),
    val positions: List<Int> = listOf(1, 1),
    val currentPlayerIndex: Int = 0,
    val diceValue: Int = 6,
    val isRolling: Boolean = false,
    val isStarted: Boolean = false,
    val winnerIndex: Int? = null,
    val statusMessage: String = "Press Start to play Snakes & Ladders!",
)

data class TournamentMatch(
    val id: Int,
    val round: Int, // 0 = Quarterfinal, 1 = Semifinal, 2 = Final
    val player1: String,
    val player2: String,
    val player1IsHuman: Boolean = false,
    val player2IsHuman: Boolean = false,
    val winner: String? = null,
)

data class TournamentBracket(
    val matches: List<TournamentMatch> = createInitialBracket(),
    val champion: String? = null,
    val rewardClaimed: Boolean = false,
)

fun createInitialBracket(): List<TournamentMatch> = listOf(
    TournamentMatch(0, 0, "You", "Bot Blaze", player1IsHuman = true),
    TournamentMatch(1, 0, "Bot Nova", "Bot Cobra"),
    TournamentMatch(2, 0, "Bot Lion", "Bot Spark"),
    TournamentMatch(3, 0, "Bot Titan", "Bot Viper"),
    TournamentMatch(4, 1, "TBD", "TBD"),
    TournamentMatch(5, 1, "TBD", "TBD"),
    TournamentMatch(6, 2, "TBD", "TBD"),
)

data class SavedLudoMatch(
    val playerCount: Int,
    val activePlayers: List<PlayerColor>,
    val seatTypes: Map<PlayerColor, SeatType>,
    val playerNames: Map<PlayerColor, String>,
    val playerAvatars: Map<PlayerColor, String>,
    val captures: Map<PlayerColor, Int>,
    val currentTurn: PlayerColor,
    val diceValue: Int,
    val hasRolledThisTurn: Boolean,
    val consecutiveSixes: Int,
    val bonusRollsRemaining: Int,
    val tokens: List<TokenState>,
    val winners: List<PlayerColor>,
    val matchModeLabel: String,
    val isRushPace: Boolean,
    val savedAtMillis: Long,
)

fun defaultDailyQuests(): List<DailyQuest> = listOf(
    DailyQuest("roll_10", "Roll the dice 10 times", 0, 10, rewardCoins = 300, rewardXp = 30),
    DailyQuest("capture_2", "Capture 2 opponent tokens", 0, 2, rewardCoins = 400, rewardDiamonds = 5, rewardXp = 45),
    DailyQuest("spin_1", "Use the daily Spin Wheel", 0, 1, rewardCoins = 200, rewardXp = 20),
    DailyQuest("finish_1", "Finish any match", 0, 1, rewardCoins = 500, rewardDiamonds = 10, rewardXp = 55),
)

data class AppHubState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val inventoryTab: InventoryTab = InventoryTab.THEMES,
    val storeSection: StoreSection = StoreSection.FEATURED,
    val coins: Int = 2500,
    val diamonds: Int = 60,
    val ownedThemeIds: Set<String> = setOf(BoardSkin.CLASSIC.id),
    val ownedDiceIds: Set<String> = setOf(DiceSkin.CLASSIC.id),
    val ownedTokenIds: Set<String> = setOf(TokenSkin.CLASSIC_PIN.id),
    val ownedPetIds: Set<String> = setOf(PetCompanion.NONE.id),
    val equippedThemeId: String = BoardSkin.CLASSIC.id,
    val equippedDiceId: String = DiceSkin.CLASSIC.id,
    val equippedTokenId: String = TokenSkin.CLASSIC_PIN.id,
    val equippedPetId: String = PetCompanion.NONE.id,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = true,
    val seasonXp: Int = 20,
    val seasonPassPremium: Boolean = false,
    val claimedFreeTiers: Set<Int> = emptySet(),
    val claimedPremiumTiers: Set<Int> = emptySet(),
    val claimedDealIds: Set<String> = emptySet(),
    val lastSpinDay: String = "",
    val lastBonusClaimDay: String = "",
    val lastQuestDay: String = "",
    val quests: List<DailyQuest> = defaultDailyQuests(),
    val savedMatch: SavedLudoMatch? = null,
    val snakesState: SnakesUiState = SnakesUiState(),
    val tournament: TournamentBracket = TournamentBracket(),
    val toastMessage: String? = null,
    val spinWheelAngle: Float = 0f,
    val isSpinning: Boolean = false,
    val lastSpinReward: String? = null,
    val showGlobalSettings: Boolean = false,
) {
    val equippedBoardSkin: BoardSkin get() = BoardSkin.fromId(equippedThemeId)
    val equippedDiceSkin: DiceSkin get() = DiceSkin.fromId(equippedDiceId)
    val equippedTokenSkin: TokenSkin get() = TokenSkin.fromId(equippedTokenId)
    val equippedPet: PetCompanion get() = PetCompanion.fromId(equippedPetId)
}
