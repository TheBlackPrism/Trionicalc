package ch.theblackprism.trionicalc.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScoringTest {
    private val rules = Rules()

    @Test
    fun `placing a tile scores its sum`() {
        assertEquals(12, Scoring.placement(rules, Tile(3, 4, 5)))
    }

    @Test
    fun `drawn tiles are subtracted`() {
        assertEquals(12 - 10, Scoring.placement(rules, Tile(3, 4, 5), draws = 2))
    }

    @Test
    fun `bridge and hexagon bonuses add up`() {
        assertEquals(6 + 40, Scoring.placement(rules, Tile(1, 2, 3), bridge = true))
        assertEquals(6 + 50, Scoring.placement(rules, Tile(1, 2, 3), hexagon = Hexagon.SINGLE))
        assertEquals(6 + 60, Scoring.placement(rules, Tile(1, 2, 3), hexagon = Hexagon.DOUBLE))
        assertEquals(6 + 70, Scoring.placement(rules, Tile(1, 2, 3), hexagon = Hexagon.TRIPLE))
        assertEquals(6 + 40 + 50, Scoring.placement(rules, Tile(1, 2, 3), bridge = true, hexagon = Hexagon.SINGLE))
    }

    @Test
    fun `opening triple earns a bonus only when opening`() {
        assertEquals(15 + 10, Scoring.placement(rules, Tile(5, 5, 5), opening = true))
        assertEquals(15, Scoring.placement(rules, Tile(5, 5, 5), opening = false))
        assertEquals(0 + 40, Scoring.placement(rules, Tile(0, 0, 0), opening = true))
        assertEquals(12, Scoring.placement(rules, Tile(3, 4, 5), opening = true))
    }

    @Test
    fun `passing after drawing three costs 25`() {
        assertEquals(-25, Scoring.pass(rules, draws = 3))
        assertEquals(-10, Scoring.pass(rules, draws = 0))
    }

    @Test
    fun `going out earns bonus plus opponents' tiles`() {
        val awards = Scoring.roundEnd(rules, mapOf(0 to 0, 1 to 17, 2 to 8), wentOutId = 0)
        assertEquals(mapOf(0 to 25 + 17 + 8), awards)
    }

    @Test
    fun `blocked round goes to lowest hand`() {
        val awards = Scoring.roundEnd(rules, mapOf(0 to 10, 1 to 4, 2 to 20), wentOutId = null)
        assertEquals(mapOf(1 to (10 + 20) - 4), awards)
    }

    @Test
    fun `custom rules are respected`() {
        val house = Rules(bridgeBonus = 20, drawPenalty = 1)
        assertEquals(6 + 20 - 3, Scoring.placement(house, Tile(1, 2, 3), draws = 3, bridge = true))
    }
}

class GameTest {
    private fun newGame(mode: GameMode = GameMode.TARGET, target: Int = 100) =
        Game.create(listOf("Anna", "Ben", ""), mode, target, Rules())

    @Test
    fun `blank names get a default`() {
        assertEquals("Player 3", newGame().players[2].name)
    }

    @Test
    fun `turns rotate and scores accumulate`() {
        val g = newGame()
            .place(Tile(5, 5, 5), 0, false, Hexagon.NONE) // Anna opens with a triple: 25
            .place(Tile(1, 2, 3), 1, false, Hexagon.NONE) // Ben: 6 - 5 = 1
            .pass(3) // Player 3: -25
            .place(Tile(2, 2, 4), 0, true, Hexagon.NONE) // Anna: 8 + 40
        assertEquals(25 + 48, g.score(0))
        assertEquals(1, g.score(1))
        assertEquals(-25, g.score(2))
        assertEquals(1, g.currentIndex)
    }

    @Test
    fun `only the first tile of a round counts as opening`() {
        val g = newGame().place(Tile(1, 2, 3), 0, false, Hexagon.NONE)
        assertFalse(g.openingPending)
        val triple = g.place(Tile(4, 4, 4), 0, false, Hexagon.NONE)
        assertEquals(12, triple.score(1))
    }

    @Test
    fun `passing does not use up the opening`() {
        val g = newGame().pass(3)
        assertTrue(g.openingPending)
    }

    @Test
    fun `single round game ends after the round`() {
        val g = newGame(GameMode.SINGLE_ROUND)
            .place(Tile(1, 2, 3), 0, false, Hexagon.NONE)
            .endRound(0, mapOf(0 to 0, 1 to 10, 2 to 5))
        assertTrue(g.finished)
        assertEquals(listOf("Anna"), g.leaders.map { it.name })
        assertEquals(6 + 25 + 15, g.score(0))
    }

    @Test
    fun `target game continues until someone reaches the target`() {
        val afterRound1 = newGame(target = 100)
            .place(Tile(1, 2, 3), 0, false, Hexagon.NONE)
            .endRound(0, mapOf(0 to 0, 1 to 10, 2 to 5))
        assertFalse(afterRound1.finished)
        assertEquals(2, afterRound1.round)
        assertEquals(1, afterRound1.currentIndex) // next player starts round 2
        assertTrue(afterRound1.openingPending)

        val afterRound2 = afterRound1
            .place(Tile(5, 5, 5), 0, false, Hexagon.SINGLE)
            .endRound(1, mapOf(0 to 30, 1 to 0, 2 to 20))
        assertTrue(afterRound2.finished)
        assertEquals("Ben", afterRound2.leaders.single().name)
    }

    @Test
    fun `choosing the starting player before the opening moves the rotation`() {
        val g = newGame().withCurrent(2)
        assertEquals(2, g.roundStarterIndex)
        val next = g.place(Tile(1, 2, 3), 0, false, Hexagon.NONE)
            .endRound(null, mapOf(0 to 10, 1 to 10, 2 to 10))
        assertEquals(0, next.currentIndex)
    }
}
