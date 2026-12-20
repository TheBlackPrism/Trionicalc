package ch.theblackprism.trionicalc.model

import kotlinx.serialization.Serializable

/**
 * Point values used for scoring. Defaults follow the classic Triominos rules;
 * every value can be changed on the setup screen for house rules.
 */
@Serializable
data class Rules(
    /** Bonus for opening a round with a triple (e.g. 5-5-5), on top of the tile value. */
    val openingTripleBonus: Int = 10,
    /** Bonus for opening a round with the 0-0-0 tile. */
    val openingTripleZeroBonus: Int = 40,
    val bridgeBonus: Int = 40,
    val hexagonBonus: Int = 50,
    val doubleHexagonBonus: Int = 60,
    val tripleHexagonBonus: Int = 70,
    /** Points lost per tile drawn from the pool. */
    val drawPenalty: Int = 5,
    /** Maximum number of tiles a player may draw in one turn. */
    val maxDraws: Int = 3,
    /** Extra points lost when a player cannot play at all and has to pass. */
    val passPenalty: Int = 10,
    /** Bonus for the player who places their last tile. */
    val goingOutBonus: Int = 25,
) {
    fun hexagonPoints(hexagon: Hexagon): Int = when (hexagon) {
        Hexagon.NONE -> 0
        Hexagon.SINGLE -> hexagonBonus
        Hexagon.DOUBLE -> doubleHexagonBonus
        Hexagon.TRIPLE -> tripleHexagonBonus
    }

    fun openingBonus(tile: Tile): Int = when {
        !tile.isTriple -> 0
        tile.a == 0 -> openingTripleZeroBonus
        else -> openingTripleBonus
    }
}

@Serializable
enum class Hexagon { NONE, SINGLE, DOUBLE, TRIPLE }

@Serializable
data class Tile(val a: Int, val b: Int, val c: Int) {
    init {
        require(listOf(a, b, c).all { it in 0..5 }) { "Tile values must be between 0 and 5" }
    }

    val sum: Int get() = a + b + c
    val isTriple: Boolean get() = a == b && b == c

    override fun toString() = "$a-$b-$c"
}

object Scoring {
    /** Points for placing [tile], after drawing [draws] tiles first. */
    fun placement(
        rules: Rules,
        tile: Tile,
        draws: Int = 0,
        bridge: Boolean = false,
        hexagon: Hexagon = Hexagon.NONE,
        opening: Boolean = false,
    ): Int {
        var points = tile.sum - draws * rules.drawPenalty
        if (opening) points += rules.openingBonus(tile)
        if (bridge) points += rules.bridgeBonus
        points += rules.hexagonPoints(hexagon)
        return points
    }

    /** Points (negative) for passing after drawing [draws] tiles without being able to play. */
    fun pass(rules: Rules, draws: Int): Int = -(draws * rules.drawPenalty + rules.passPenalty)

    /**
     * Points awarded at the end of a round.
     *
     * @param remaining sum of the tile values left in each player's hand, by player id.
     * @param wentOutId the player who placed their last tile, or null if the round is blocked
     *   (nobody can play and the pool is empty).
     * @return points per player id; players who receive nothing are omitted.
     */
    fun roundEnd(rules: Rules, remaining: Map<Int, Int>, wentOutId: Int?): Map<Int, Int> {
        if (wentOutId != null) {
            val others = remaining.filterKeys { it != wentOutId }.values.sum()
            return mapOf(wentOutId to rules.goingOutBonus + others)
        }
        // Blocked round: whoever holds the fewest points gets the others' totals minus their own.
        if (remaining.isEmpty()) return emptyMap()
        val lowest = remaining.values.min()
        val total = remaining.values.sum()
        return remaining
            .filterValues { it == lowest }
            .mapValues { (_, own) -> (total - own) - own }
    }
}
