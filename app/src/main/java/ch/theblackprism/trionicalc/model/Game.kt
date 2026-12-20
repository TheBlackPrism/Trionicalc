package ch.theblackprism.trionicalc.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A player. [name] may be blank, in which case the UI shows a numbered default in the app's language. */
@Serializable
data class Player(val id: Int, val name: String)

@Serializable
enum class GameMode {
    /** The game ends after one round. */
    SINGLE_ROUND,

    /** Rounds are played until someone reaches the target score at the end of a round. */
    TARGET,
}

/** One entry in the game log. Points are stored so later rule changes never rewrite history. */
@Serializable
sealed interface Move {
    val round: Int
    fun pointsFor(playerId: Int): Int
}

@Serializable
@SerialName("turn")
data class TurnMove(
    override val round: Int,
    val playerId: Int,
    /** Value of the placed tile (sum of its three numbers), or null if the player passed. */
    val value: Int? = null,
    /** Tiles drawn before placing. Always 0 for a pass, which costs a flat penalty. */
    val draws: Int = 0,
    val bridge: Boolean = false,
    val hexagon: Hexagon = Hexagon.NONE,
    /** True if this tile opened the round as a triple and earned the opening bonus. */
    val opening: Boolean = false,
    val points: Int,
    /** The tile as saved by earlier versions; only set in old saves. */
    val tile: Tile? = null,
) : Move {
    /** Value of the placed tile, or null for a pass. */
    val placed: Int? get() = value ?: tile?.sum

    override fun pointsFor(playerId: Int) = if (playerId == this.playerId) points else 0
}

@Serializable
@SerialName("round_end")
data class RoundEndMove(
    override val round: Int,
    /** Player who went out, or null if the round was blocked. */
    val wentOutId: Int?,
    val remaining: Map<Int, Int>,
    val awards: Map<Int, Int>,
) : Move {
    override fun pointsFor(playerId: Int) = awards[playerId] ?: 0
}

@Serializable
data class Game(
    val players: List<Player>,
    val mode: GameMode,
    val target: Int,
    val rules: Rules,
    val round: Int = 1,
    val currentIndex: Int = 0,
    val roundStarterIndex: Int = 0,
    val moves: List<Move> = emptyList(),
    val finished: Boolean = false,
) {
    init {
        require(players.size >= 2) { "At least two players are needed" }
        require(currentIndex in players.indices)
    }

    val currentPlayer: Player get() = players[currentIndex]

    fun score(playerId: Int): Int = moves.sumOf { it.pointsFor(playerId) }

    /** Players sorted by score, highest first. */
    val standings: List<Pair<Player, Int>>
        get() = players.map { it to score(it.id) }.sortedByDescending { it.second }

    /** True until the first tile of the current round has been placed. */
    val openingPending: Boolean
        get() = moves.none { it is TurnMove && it.round == round && it.placed != null }

    /** All players sharing the highest score (more than one on a tie). */
    val leaders: List<Player>
        get() {
            val best = players.maxOf { score(it.id) }
            return players.filter { score(it.id) == best }
        }

    /**
     * Points a tile worth [value] would score now. [triple] says the tile is a triple (x-x-x);
     * it only matters for the opening tile, and 0 and 15 are always triples.
     */
    fun previewPlacement(value: Int, triple: Boolean, draws: Int, bridge: Boolean, hexagon: Hexagon): Int =
        Scoring.placement(rules, value, draws, bridge, hexagon, openingTriple = opensWithTriple(value, triple))

    fun place(value: Int, triple: Boolean, draws: Int, bridge: Boolean, hexagon: Hexagon): Game {
        check(!finished)
        require(value in 0..MAX_TILE_VALUE) { "A tile is worth 0 to $MAX_TILE_VALUE points" }
        require(!triple || canBeTriple(value)) { "No triple is worth $value points" }
        val opening = opensWithTriple(value, triple)
        val move = TurnMove(
            round = round,
            playerId = currentPlayer.id,
            value = value,
            draws = draws,
            bridge = bridge,
            hexagon = hexagon,
            opening = opening,
            points = Scoring.placement(rules, value, draws, bridge, hexagon, opening),
        )
        return copy(moves = moves + move).advance()
    }

    /** The current player passes. Passing costs a flat penalty, however many tiles were drawn. */
    fun pass(): Game {
        check(!finished)
        val move = TurnMove(
            round = round,
            playerId = currentPlayer.id,
            points = Scoring.pass(rules),
        )
        return copy(moves = moves + move).advance()
    }

    private fun opensWithTriple(value: Int, triple: Boolean) =
        openingPending && (triple || isCertainTriple(value))

    fun endRound(wentOutId: Int?, remaining: Map<Int, Int>): Game {
        check(!finished)
        val awards = Scoring.roundEnd(rules, remaining, wentOutId)
        val after = copy(moves = moves + RoundEndMove(round, wentOutId, remaining, awards))
        val done = when (mode) {
            GameMode.SINGLE_ROUND -> true
            GameMode.TARGET -> players.any { after.score(it.id) >= target }
        }
        if (done) return after.copy(finished = true)
        val nextStarter = (roundStarterIndex + 1) % players.size
        return after.copy(round = round + 1, roundStarterIndex = nextStarter, currentIndex = nextStarter)
    }

    /** Make another player the one to move, e.g. whoever holds the highest triple at round start. */
    fun withCurrent(index: Int): Game {
        require(index in players.indices)
        return if (openingPending) {
            copy(currentIndex = index, roundStarterIndex = index)
        } else {
            copy(currentIndex = index)
        }
    }

    private fun advance() = copy(currentIndex = (currentIndex + 1) % players.size)

    companion object {
        fun create(names: List<String>, mode: GameMode, target: Int, rules: Rules): Game = Game(
            players = names.mapIndexed { i, name -> Player(i, name.trim()) },
            mode = mode,
            target = target,
            rules = rules,
        )
    }
}
