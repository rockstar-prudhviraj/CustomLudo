package com.prudhviraj.prudhviludo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LudoRulesTest {

    @Test
    fun houseRuleConstantsMatchSpec() {
        assertEquals(5, TOKENS_PER_PLAYER)
        assertEquals(setOf(5, 6), UNLOCK_ROLLS)
        assertEquals(2, SIX_BONUS_ROLLS)
        assertEquals(2, CAPTURE_BONUS_ROLLS)
        assertEquals(0, HOME_BONUS_ROLLS)
        assertEquals(4, MAX_CONSECUTIVE_SIXES)
        assertEquals(56, HOME_FINISH_PROGRESS)
        assertEquals(10, BoardGeometry.safeGlobalIndices.size)
    }

    @Test
    fun mainTrackHas52UniqueInBoundsCells() {
        val cells = BoardGeometry.mainTrackCells
        assertEquals(52, cells.size)
        assertEquals(52, cells.toSet().size)
        cells.forEach { (col, row) ->
            assertTrue("col out of bounds: $col", col in 0..14)
            assertTrue("row out of bounds: $row", row in 0..14)
        }
        BoardGeometry.safeGlobalIndices.forEach { idx ->
            assertTrue("safe index out of bounds: $idx", idx in 0 until 52)
        }
    }

    @Test
    fun tokenCentersStayFiniteForAllPlayersAndPositions() {
        val allPlayers = PlayerColor.entries
        val tokens = allPlayers.flatMap { color ->
            listOf(
                TokenState(0, color, -1),
                TokenState(1, color, 0),
                TokenState(2, color, 25),
                TokenState(3, color, 53),
                TokenState(4, color, HOME_FINISH_PROGRESS),
            )
        }
        tokens.forEach { token ->
            val center = BoardGeometry.tokenCenter(token, tokens, cell = 24f)
            assertTrue("x not finite for $token", center.x.isFinite())
            assertTrue("y not finite for $token", center.y.isFinite())
            assertTrue("x negative for $token", center.x >= 0f)
            assertTrue("y negative for $token", center.y >= 0f)
        }
    }

    @Test
    fun botAiLegalMoveEnforcesUnlockAndExactFinish() {
        val inYard = TokenState(0, PlayerColor.RED, -1)
        assertFalse(LudoBotAi.isLegalMove(inYard, 1))
        assertFalse(LudoBotAi.isLegalMove(inYard, 4))
        assertTrue(LudoBotAi.isLegalMove(inYard, 5))
        assertTrue(LudoBotAi.isLegalMove(inYard, 6))

        val nearHome = TokenState(1, PlayerColor.RED, 54)
        assertTrue(LudoBotAi.isLegalMove(nearHome, 2))
        assertFalse(LudoBotAi.isLegalMove(nearHome, 3))

        val finished = TokenState(2, PlayerColor.RED, HOME_FINISH_PROGRESS)
        assertFalse(LudoBotAi.isLegalMove(finished, 1))
        assertFalse(LudoBotAi.isLegalMove(finished, 6))
    }

    @Test
    fun botAiReturnsLegalTokenOrNull() {
        val players = PlayerColor.entries.take(4)
        val initial = LudoUiState(
            playerCount = 4,
            activePlayers = players,
            currentTurn = PlayerColor.RED,
            tokens = createInitialTokens(players),
        )
        assertNull(LudoBotAi.chooseTokenId(initial, dice = 3))
        val unlockChoice = LudoBotAi.chooseTokenId(initial, dice = 5)
        assertNotNull(unlockChoice)
        assertTrue(unlockChoice!! in 0 until TOKENS_PER_PLAYER)

        val captureState = initial.copy(
            tokens = listOf(
                TokenState(0, PlayerColor.RED, 2),
                TokenState(0, PlayerColor.GREEN, 41), // global (13+41)%52 = 2 -> actually wait, check dist:
                TokenState(0, PlayerColor.BLUE, 19), // (39+19)%52 = 6 -> capturable by RED rolling 4
                TokenState(1, PlayerColor.RED, 10),
            )
        )
        assertEquals(0, LudoBotAi.chooseTokenId(captureState, dice = 4, difficulty = BotDifficulty.AGGRESSIVE))
    }

    @Test
    fun snakesLayoutsAreValidAndCycleFree() {
        SnakesLayout.entries.forEach { layout ->
            assertTrue("${layout.id} should have snakes", layout.snakes.isNotEmpty())
            assertTrue("${layout.id} should have ladders", layout.ladders.isNotEmpty())
            layout.snakes.forEach { (head, tail) ->
                assertTrue("snake head out of bounds: $head", head in 2..99)
                assertTrue("snake tail out of bounds: $tail", tail in 1..98)
                assertTrue("snake must go down: $head -> $tail", tail < head)
            }
            layout.ladders.forEach { (bottom, top) ->
                assertTrue("ladder bottom out of bounds: $bottom", bottom in 2..99)
                assertTrue("ladder top out of bounds: $top", top in 3..99)
                assertTrue("ladder must go up: $bottom -> $top", top > bottom)
            }
            val overlap = layout.snakes.keys.intersect(layout.ladders.keys)
            assertTrue("${layout.id} snake/ladder start overlap: $overlap", overlap.isEmpty())
        }
    }

    @Test
    fun tournamentBracketHasExpectedStructure() {
        val matches = createInitialBracket()
        assertEquals(7, matches.size)
        assertEquals((0..6).toList(), matches.map { it.id })
        assertEquals(4, matches.count { it.round == 0 })
        assertEquals(2, matches.count { it.round == 1 })
        assertEquals(1, matches.count { it.round == 2 })
        assertEquals(1, matches.count { it.player1IsHuman || it.player2IsHuman })
    }

    @Test
    fun all15LanguagesHaveCompleteLabels() {
        assertEquals(15, AppLanguage.entries.size)
        AppLanguage.entries.forEach { lang ->
            val labels = localizedLabels(lang)
            assertTrue(labels.home.isNotBlank())
            assertTrue(labels.inventory.isNotBlank())
            assertTrue(labels.store.isNotBlank())
            assertTrue(labels.settings.isNotBlank())
            assertTrue(labels.computer.isNotBlank())
            assertTrue(labels.passAndPlay.isNotBlank())
            assertTrue(labels.snakesAndLadders.isNotBlank())
            assertTrue(labels.tournaments.isNotBlank())
            assertEquals(lang, AppLanguage.fromCode(lang.code))
        }
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
    }

    @Test
    fun skinLookupsFallbackSafely() {
        assertEquals(BoardSkin.CLASSIC, BoardSkin.fromId("missing"))
        assertEquals(BoardSkin.CLASSIC, BoardSkin.fromId(null))
        assertEquals(DiceSkin.CLASSIC, DiceSkin.fromId("missing"))
        assertEquals(DiceSkin.CLASSIC, DiceSkin.fromId(null))
        assertEquals(TokenSkin.CLASSIC_PIN, TokenSkin.fromId("missing"))
        assertEquals(TokenSkin.CLASSIC_PIN, TokenSkin.fromId(null))
        assertEquals(PetCompanion.NONE, PetCompanion.fromId("missing"))
        assertEquals(PetCompanion.NONE, PetCompanion.fromId(null))
        assertEquals(SnakesLayout.CLASSIC_100, SnakesLayout.fromId("missing"))
        assertEquals(SnakesLayout.CLASSIC_100, SnakesLayout.fromId(null))
    }

    @Test
    fun persistenceHandlesBlankAndNullGracefully() {
        assertNull(AppPersistence.decodeSavedMatch(null))
        assertNull(AppPersistence.decodeSavedMatch(""))
        assertNull(AppPersistence.decodeSavedMatch("   "))
        assertEquals(defaultDailyQuests().size, AppPersistence.decodeQuests(null).size)
        assertEquals(defaultDailyQuests().size, AppPersistence.decodeQuests("").size)
    }

    @Test
    fun seasonalThemesResolveForAllFestivalTypes() {
        FestivalType.entries.forEach { type ->
            val theme = SeasonalThemeEngine.resolveTheme(type)
            assertTrue(theme.name.isNotBlank())
            assertTrue(theme.greeting.isNotBlank())
        }
    }
}
