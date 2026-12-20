package ch.theblackprism.trionicalc

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ch.theblackprism.trionicalc.ui.GameScreen
import ch.theblackprism.trionicalc.ui.ProvideLanguage
import ch.theblackprism.trionicalc.ui.SettingsScreen
import ch.theblackprism.trionicalc.ui.SetupScreen
import ch.theblackprism.trionicalc.ui.TrionicalcTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            var settingsOpen by rememberSaveable { mutableStateOf(false) }

            ProvideLanguage(state.settings.language) {
                TrionicalcTheme {
                    Box(Modifier.fillMaxSize()) {
                        // Switch between setup and game. The outgoing screen keeps the state it had.
                        AnimatedContent(
                            targetState = state,
                            contentKey = { it.game == null },
                            transitionSpec = {
                                (fadeIn(tween(350)) + scaleIn(tween(350), initialScale = 0.92f)) togetherWith
                                    (fadeOut(tween(200)) + scaleOut(tween(350), targetScale = 1.05f))
                            },
                            label = "screen",
                        ) { shown ->
                            val game = shown.game
                            if (game == null) {
                                SetupScreen(
                                    initial = shown.lastSetup,
                                    onStart = viewModel::startGame,
                                    onOpenSettings = { settingsOpen = true },
                                )
                            } else {
                                GameScreen(
                                    game = game,
                                    canUndo = shown.undo.isNotEmpty(),
                                    onPlace = viewModel::place,
                                    onPass = viewModel::pass,
                                    onEndRound = viewModel::endRound,
                                    onSelectPlayer = viewModel::selectPlayer,
                                    onUndo = viewModel::undo,
                                    onNewGame = viewModel::newGame,
                                    onRematch = viewModel::rematch,
                                    onOpenSettings = { settingsOpen = true },
                                )
                            }
                        }

                        // Settings slide over the current screen, so nothing typed there is lost.
                        AnimatedVisibility(
                            visible = settingsOpen,
                            enter = slideInHorizontally { it } + fadeIn(),
                            exit = slideOutHorizontally { it } + fadeOut(),
                        ) {
                            SettingsScreen(
                                settings = state.settings,
                                onLanguageChange = viewModel::setLanguage,
                                onBack = { settingsOpen = false },
                            )
                        }
                    }
                    BackHandler(enabled = settingsOpen) { settingsOpen = false }
                }
            }
        }
    }
}
