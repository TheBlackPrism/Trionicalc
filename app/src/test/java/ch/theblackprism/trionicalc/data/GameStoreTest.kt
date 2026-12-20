package ch.theblackprism.trionicalc.data

import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Hexagon
import ch.theblackprism.trionicalc.model.Rules
import ch.theblackprism.trionicalc.model.Tile
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class GameStoreTest {
    @Test
    fun `state survives a save and load`() {
        val dir = createTempDirectory().toFile()
        val store = GameStore(File(dir, "state.json"))
        val game = Game.create(listOf("Anna", "Ben"), GameMode.TARGET, 400, Rules())
            .place(Tile(5, 5, 5), 1, true, Hexagon.DOUBLE)
            .pass(3)
            .endRound(null, mapOf(0 to 3, 1 to 9))
        val state = AppState(game = game, undo = listOf(game), lastSetup = Setup(names = listOf("Anna", "Ben")))

        store.save(state)

        assertEquals(state, store.load())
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
