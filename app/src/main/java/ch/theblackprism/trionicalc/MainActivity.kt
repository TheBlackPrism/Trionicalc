package ch.theblackprism.trionicalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.theblackprism.trionicalc.ui.GameScreen
import ch.theblackprism.trionicalc.ui.SetupScreen
import ch.theblackprism.trionicalc.ui.TrionicalcTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TrionicalcTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val game = state.game
                if (game == null) {
                    SetupScreen(initial = state.lastSetup, onStart = viewModel::startGame)
                } else {
                    GameScreen(
                        game = game,
                        canUndo = state.undo.isNotEmpty(),
                        onPlace = viewModel::place,
                        onPass = viewModel::pass,
                        onEndRound = viewModel::endRound,
                        onSelectPlayer = viewModel::selectPlayer,
                        onUndo = viewModel::undo,
                        onNewGame = viewModel::newGame,
                        onRematch = viewModel::rematch,
                    )
                }
            }
        }
    }
}
