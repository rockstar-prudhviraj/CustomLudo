package com.example.customludo

import android.os.Build
import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.Month
import java.util.Calendar

enum class SeasonType { SPRING, SUMMER, MONSOON, AUTUMN, WINTER }

enum class FestivalType {
    NONE,
    NEW_YEAR,
    SANKRANTI_PONGAL,
    HOLI,
    DIWALI,
    CHRISTMAS
}

data class BoardTheme(
    val name: String,
    val season: SeasonType,
    val festival: FestivalType,
    val backgroundColor: Color,
    val boardBorderColor: Color,
    val gridLineColor: Color,
    val starColor: Color,
    val bannerAccent: Color,
    val unlockRollsOverride: Set<Int>? = null,
    val bonusRollsOnCaptureOverride: Int? = null,
    val greeting: String
)

object SeasonalThemeEngine {

    fun resolveTheme(
        forcedFestival: FestivalType? = null
    ): BoardTheme {
        val (monthNumber, dayOfMonth) = currentMonthAndDay()
        val festival = forcedFestival ?: detectFestival(monthNumber, dayOfMonth)
        val season = detectSeason(monthNumber)

        return when (festival) {
            FestivalType.CHRISTMAS -> BoardTheme(
                name = "Winter Noel",
                season = season,
                festival = festival,
                backgroundColor = Color(0xFF0B251C),
                boardBorderColor = Color(0xFFEF4444),
                gridLineColor = Color(0xFF86EFAC),
                starColor = Color(0xFFFEF9C3),
                bannerAccent = Color(0xFFDC2626),
                greeting = "Season's Greetings!"
            )
            FestivalType.NEW_YEAR -> BoardTheme(
                name = "New Year Gold",
                season = season,
                festival = festival,
                backgroundColor = Color(0xFF090D16),
                boardBorderColor = Color(0xFFFACC15),
                gridLineColor = Color(0xFF64748B),
                starColor = Color(0xFFFEF08A),
                bannerAccent = Color(0xFFEAB308),
                greeting = "Happy New Year!"
            )
            FestivalType.SANKRANTI_PONGAL -> BoardTheme(
                name = "Harvest Kite",
                season = season,
                festival = festival,
                backgroundColor = Color(0xFF0F2922),
                boardBorderColor = Color(0xFFF59E0B),
                gridLineColor = Color(0xFF34D399),
                starColor = Color(0xFFFEF08A),
                bannerAccent = Color(0xFFF97316),
                greeting = "Festive Harvest Edition!"
            )
            FestivalType.HOLI -> BoardTheme(
                name = "Holi Gulal",
                season = season,
                festival = festival,
                backgroundColor = Color(0xFF1F1135),
                boardBorderColor = Color(0xFFEC4899),
                gridLineColor = Color(0xFFA855F7),
                starColor = Color(0xFFFDE047),
                bannerAccent = Color(0xFF06B6D4),
                unlockRollsOverride = setOf(1, 5, 6),
                greeting = "Happy Holi! 1, 5, or 6 unlocks tokens."
            )
            FestivalType.DIWALI -> BoardTheme(
                name = "Diwali Lights",
                season = season,
                festival = festival,
                backgroundColor = Color(0xFF1A0B2E),
                boardBorderColor = Color(0xFFFFB300),
                gridLineColor = Color(0xFFD97706),
                starColor = Color(0xFFFFF59D),
                bannerAccent = Color(0xFFFF6F00),
                bonusRollsOnCaptureOverride = 2,
                greeting = "Happy Diwali!"
            )
            FestivalType.NONE -> seasonalBaseTheme(season)
        }
    }

    private fun currentMonthAndDay(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val now = LocalDate.now()
            now.monthValue to now.dayOfMonth
        } else {
            val cal = Calendar.getInstance()
            (cal.get(Calendar.MONTH) + 1) to cal.get(Calendar.DAY_OF_MONTH)
        }
    }

    private fun detectFestival(monthNumber: Int, dayOfMonth: Int): FestivalType {
        return when {
            monthNumber == Month.DECEMBER.value && dayOfMonth in 20..31 -> FestivalType.CHRISTMAS
            monthNumber == Month.JANUARY.value && dayOfMonth in 1..3 -> FestivalType.NEW_YEAR
            monthNumber == Month.JANUARY.value && dayOfMonth in 13..16 -> FestivalType.SANKRANTI_PONGAL
            monthNumber == Month.MARCH.value && dayOfMonth in 1..25 -> FestivalType.HOLI
            monthNumber == Month.OCTOBER.value && dayOfMonth in 15..31 -> FestivalType.DIWALI
            monthNumber == Month.NOVEMBER.value && dayOfMonth in 1..10 -> FestivalType.DIWALI
            else -> FestivalType.NONE
        }
    }

    private fun detectSeason(monthNumber: Int): SeasonType = when (monthNumber) {
        3, 4, 5 -> SeasonType.SUMMER
        6, 7, 8, 9 -> SeasonType.MONSOON
        10, 11 -> SeasonType.AUTUMN
        else -> SeasonType.WINTER
    }

    private fun seasonalBaseTheme(season: SeasonType): BoardTheme = when (season) {
        SeasonType.SPRING -> BoardTheme(
            name = "Spring Bloom", season, FestivalType.NONE,
            Color(0xFF102A1E), Color(0xFF4ADE80), Color(0xFF86EFAC),
            Color(0xFFFEF08A), Color(0xFF22C55E), greeting = "Spring Season Mode"
        )
        SeasonType.SUMMER -> BoardTheme(
            name = "Summer Sun", season, FestivalType.NONE,
            Color(0xFF1C1917), Color(0xFFFBBF24), Color(0xFFD6D3D1),
            Color(0xFFF59E0B), Color(0xFFF59E0B), greeting = "Summer Season Mode"
        )
        SeasonType.MONSOON -> BoardTheme(
            name = "Monsoon Splash", season, FestivalType.NONE,
            Color(0xFF0C1E2C), Color(0xFF38BDF8), Color(0xFF7DD3FC),
            Color(0xFFE0F2FE), Color(0xFF0284C7), greeting = "Monsoon Season Mode"
        )
        SeasonType.AUTUMN -> BoardTheme(
            name = "Autumn Amber", season, FestivalType.NONE,
            Color(0xFF231712), Color(0xFFEA580C), Color(0xFFFDBA74),
            Color(0xFFFEF3C7), Color(0xFFEA580C), greeting = "Autumn Season Mode"
        )
        SeasonType.WINTER -> BoardTheme(
            name = "Winter Frost", season, FestivalType.NONE,
            Color(0xFF0F172A), Color(0xFF93C5FD), Color(0xFFCBD5E1),
            Color(0xFFE2E8F0), Color(0xFF3B82F6), greeting = "Winter Season Mode"
        )
    }
}