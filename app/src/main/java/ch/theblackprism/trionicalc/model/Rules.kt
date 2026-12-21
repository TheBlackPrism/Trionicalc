package ch.theblackprism.trionicalc.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Highest value a single tile can be worth (5-5-5). */
const val MAX_TILE_VALUE = 15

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
    /** Points lost per tile drawn from the pool before placing a tile. */
    val drawPenalty: Int = 5,
    /** Maximum number of tiles a player may draw in one turn. */
    val maxDraws: Int = 3,
    /**
     * Points lost for passing. This is a flat amount: tiles drawn before passing are not counted.
     * Stored under a new name so setups saved with the old per-draw pass rule pick up the new default.
     */
    @SerialName("flatPassPenalty")
    val passPenalty: Int = 25,
    /** Bonus for the player who places their last tile. */
    val goingOutBonus: Int = 25,
) {
    fun hexagonPoints(hexagon: Hexagon): Int = when (hexagon) {
        Hexagon.NONE -> 0
        Hexagon.SINGLE -> hexagonBonus
        Hexagon.DOUBLE -> doubleHexagonBonus
        Hexagon.TRIPLE -> tripleHexagonBonus
    }

    /** Opening bonus for a triple worth [value] points (0 means the 0-0-0 tile). */
    fun openingTripleBonus(value: Int): Int = if (value == 0) openingTripleZeroBonus else openingTripleBonus
}

@Serializable
enum class Hexagon { NONE, SINGLE, DOUBLE, TRIPLE }

/** A tile as saved by earlier versions, which recorded all three numbers. Only read from old saves. */
@Serializable
data class Tile(val a: Int, val b: Int, val c: Int) {
    val sum: Int get() = a + b + c
    val isTriple: Boolean get() = a == b && b == c
}

/** 0-0-0 and 5-5-5 are the only tiles worth 0 and 15, so those values are always triples. */
fun isCertainTriple(value: Int) = value == 0 || value == MAX_TILE_VALUE

/** Whether some triple (x-x-x) is worth [value] points. */
fun canBeTriple(value: Int) = value in 0..MAX_TILE_VALUE && value % 3 == 0

object Scoring {
    /**
     * Points for placing a tile worth [value] (the sum of its three numbers), after drawing [draws]
     * tiles first. [openingTriple] is true when the tile is a triple that opens the round.
     */
    fun placement(
        rules: Rules,
        value: Int,
        draws: Int = 0,
        bridge: Boolean = false,
        hexagon: Hexagon = Hexagon.NONE,
        openingTriple: Boolean = false,
    ): Int {
        var points = value - draws * rules.drawPenalty
        if (openingTriple) points += rules.openingTripleBonus(value)
        if (bridge) points += rules.bridgeBonus
        points += rules.hexagonPoints(hexagon)
        return points
    }

    /** Points (negative) for passing. Drawn tiles don't change it. */
    fun pass(rules: Rules): Int = -rules.passPenalty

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
