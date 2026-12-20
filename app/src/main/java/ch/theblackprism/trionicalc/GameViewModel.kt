package ch.theblackprism.trionicalc

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ch.theblackprism.trionicalc.data.AppLanguage
import ch.theblackprism.trionicalc.data.AppState
import ch.theblackprism.trionicalc.data.GameStore
import ch.theblackprism.trionicalc.data.Setup
import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.Hexagon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

private const val MAX_UNDO = 200

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = GameStore(File(app.filesDir, "state.json"))
    private val saveLock = Mutex()

    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private fun persist() {
        viewModelScope.launch(Dispatchers.IO) {
            // Always write the newest state; serialised so writes never interleave.
            saveLock.withLock { store.save(_state.value) }
        }
    }

    /** Apply [change] to the running game and remember the previous state for undo. */
    private fun play(change: (Game) -> Game) {
        _state.update { s ->
            val game = s.game ?: return@update s
            s.copy(game = change(game), undo = (s.undo + game).takeLast(MAX_UNDO))
        }
        persist()
    }

    fun startGame(setup: Setup) {
        _state.update {
            it.copy(
                game = Game.create(setup.names, setup.mode, setup.target, setup.rules),
                undo = emptyList(),
                lastSetup = setup,
            )
        }
        persist()
    }

    fun rematch() = startGame(_state.value.lastSetup)

    fun newGame() {
        _state.update { it.copy(game = null, undo = emptyList()) }
        persist()
    }

    fun place(value: Int, triple: Boolean, draws: Int, bridge: Boolean, hexagon: Hexagon) =
        play { it.place(value, triple, draws, bridge, hexagon) }

    fun pass() = play { it.pass() }

    fun endRound(wentOutId: Int?, remaining: Map<Int, Int>) = play { it.endRound(wentOutId, remaining) }

    fun selectPlayer(index: Int) = play { it.withCurrent(index) }

    fun setLanguage(language: AppLanguage) {
        _state.update { it.copy(settings = it.settings.copy(language = language)) }
        persist()
    }

    fun undo() {
        _state.update { s ->
            val previous = s.undo.lastOrNull() ?: return@update s
            s.copy(game = previous, undo = s.undo.dropLast(1))
        }
        persist()
    }
}
