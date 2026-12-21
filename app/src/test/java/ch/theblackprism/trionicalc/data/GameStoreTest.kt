package ch.theblackprism.trionicalc.data

import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Hexagon
import ch.theblackprism.trionicalc.model.Rules
import ch.theblackprism.trionicalc.model.TurnMove
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class GameStoreTest {
    @Test
    fun `state survives a save and load`() {
        val dir = createTempDirectory().toFile()
        val store = GameStore(File(dir, "state.json"))
        val game = Game.create(listOf("Anna", "Ben"), GameMode.TARGET, 400, Rules())
            .place(15, false, 1, true, Hexagon.DOUBLE)
            .pass()
            .endRound(null, mapOf(0 to 3, 1 to 9))
        val state = AppState(
            game = game,
            undo = listOf(game),
            lastSetup = Setup(names = listOf("Anna", "Ben")),
            settings = Settings(language = AppLanguage.GERMAN),
        )

        store.save(state)

        assertEquals(state, store.load())
        dir.deleteRecursively()
    }

    @Test
    fun `saves from the previous version still load`() {
        val dir = createTempDirectory().toFile()
        val file = File(dir, "state.json")
        // A game saved before tiles were entered by value, with the old per-draw pass rule.
        file.writeText(
            """
            {"game":{"players":[{"id":0,"name":"Anna"},{"id":1,"name":"Ben"}],"mode":"TARGET","target":400,
            "rules":{"passPenalty":10,"drawPenalty":5},"round":1,"currentIndex":0,"roundStarterIndex":0,
            "moves":[{"type":"turn","round":1,"playerId":0,"tile":{"a":2,"b":2,"c":2},"draws":0,"opening":true,
            "points":16},{"type":"turn","round":1,"playerId":1,"tile":null,"draws":3,"points":-25}]},
            "lastSetup":{"names":["Anna","Ben"],"rules":{"passPenalty":10}}}
            """.trimIndent(),
        )

        val state = GameStore(file).load()
        val game = state.game!!

        assertEquals(6, (game.moves[0] as TurnMove).placed)
        assertEquals(null, (game.moves[1] as TurnMove).placed)
        assertEquals(16, game.score(0))
        assertTrue(!game.openingPending)
        // The old pass setting is dropped in favour of the new flat penalty.
        assertEquals(25, state.lastSetup.rules.passPenalty)
        assertEquals(AppLanguage.SYSTEM, state.settings.language)
        dir.deleteRecursively()
    }

    @Test
    fun `corrupt file falls back to empty state`() {
        val dir = createTempDirectory().toFile()
        val file = File(dir, "state.json").apply { writeText("{not json") }
        assertEquals(AppState(), GameStore(file).load())
        dir.deleteRecursively()
    }
}
