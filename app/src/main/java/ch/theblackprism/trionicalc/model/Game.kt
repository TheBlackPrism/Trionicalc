package ch.theblackprism.trionicalc.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
    /** The placed tile, or null if the player passed. */
    val tile: Tile?,
    val draws: Int,
    val bridge: Boolean = false,
    val hexagon: Hexagon = Hexagon.NONE,
    val opening: Boolean = false,
    val points: Int,
) : Move {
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
        get() = moves.none { it is TurnMove && it.round == round && it.tile != null }

    /** All players sharing the highest score (more than one on a tie). */
    val leaders: List<Player>
        get() {
            val best = players.maxOf { score(it.id) }
            return players.filter { score(it.id) == best }
        }

    fun previewPlacement(tile: Tile, draws: Int, bridge: Boolean, hexagon: Hexagon): Int =
        Scoring.placement(rules, tile, draws, bridge, hexagon, opening = openingPending)

    fun place(tile: Tile, draws: Int, bridge: Boolean, hexagon: Hexagon): Game {
        check(!finished)
        val opening = openingPending
        val move = TurnMove(
            round = round,
            playerId = currentPlayer.id,
            tile = tile,
            draws = draws,
            bridge = bridge,
            hexagon = hexagon,
            opening = opening && tile.isTriple,
            points = Scoring.placement(rules, tile, draws, bridge, hexagon, opening),
        )
        return copy(moves = moves + move).advance()
    }

    fun pass(draws: Int): Game {
        check(!finished)
        val move = TurnMove(
            round = round,
            playerId = currentPlayer.id,
            tile = null,
            draws = draws,
            points = Scoring.pass(rules, draws),
        )
        return copy(moves = moves + move).advance()
    }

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
            players = names.mapIndexed { i, name -> Player(i, name.trim().ifEmpty { "Player ${i + 1}" }) },
            mode = mode,
            target = target,
            rules = rules,
        )
    }
}
