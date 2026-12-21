package ch.theblackprism.trionicalc.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.R
import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Hexagon
import ch.theblackprism.trionicalc.model.Move
import ch.theblackprism.trionicalc.model.RoundEndMove
import ch.theblackprism.trionicalc.model.TurnMove
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    game: Game,
    canUndo: Boolean,
    onPlace: (Int, Boolean, Int, Boolean, Hexagon) -> Unit,
    onPass: () -> Unit,
    onEndRound: (Int?, Map<Int, Int>) -> Unit,
    onSelectPlayer: (Int) -> Unit,
    onUndo: () -> Unit,
    onNewGame: () -> Unit,
    onRematch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmNewGame by rememberSaveable { mutableStateOf(false) }
    var roundEndOpen by rememberSaveable { mutableStateOf(false) }

    // Celebrate only when the game ends while we watch, not when reopening a finished game.
    var wasFinished by remember { mutableStateOf(game.finished) }
    var celebrate by remember { mutableStateOf(false) }
    LaunchedEffect(game.finished) {
        celebrate = game.finished && !wasFinished
        wasFinished = game.finished
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                if (game.finished) {
                                    stringResource(R.string.game_over)
                                } else {
                                    stringResource(R.string.round_n, game.round)
                                },
                            )
                            Text(
                                when (game.mode) {
                                    GameMode.SINGLE_ROUND -> stringResource(R.string.mode_single_round)
                                    GameMode.TARGET -> stringResource(R.string.playing_to, game.target)
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onUndo, enabled = canUndo) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.undo))
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more))
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.new_game)) },
                                    onClick = { menuOpen = false; confirmNewGame = true },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.settings)) },
                                    onClick = { menuOpen = false; onOpenSettings() },
                                )
                            }
                        }
                    },
                )
            },
        ) { padding ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (game.finished) {
                    item(key = "winner") { WinnerCard(game, onRematch, onNewGame, Modifier.animateItem()) }
                }
                item(key = "scoreboard") { Scoreboard(game, onSelectPlayer, Modifier.animateItem()) }
                if (!game.finished) {
                    item(key = "turn") {
                        TurnCard(
                            game,
                            onPlace,
                            onPass,
                            onEndRound = { roundEndOpen = true },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (game.moves.isNotEmpty()) {
                    item(key = "history") {
                        Text(
                            stringResource(R.string.history),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 8.dp).animateItem(),
                        )
                    }
                    // Keyed by position in the game, so new moves animate in and undone ones out.
                    items(game.moves.indices.reversed().toList(), key = { "move-$it" }) { index ->
                        MoveRow(game, game.moves[index], Modifier.animateItem())
                    }
                }
            }
        }
        if (celebrate && game.finished) {
            Confetti(Modifier.fillMaxSize())
        }
    }

    if (roundEndOpen && !game.finished) {
        RoundEndDialog(
            game = game,
            onDismiss = { roundEndOpen = false },
            onConfirm = { wentOut, remaining ->
                roundEndOpen = false
                onEndRound(wentOut, remaining)
            },
        )
    }

    if (confirmNewGame) {
        AlertDialog(
            onDismissRequest = { confirmNewGame = false },
            title = { Text(stringResource(R.string.confirm_new_game_title)) },
            text = {
                Text(
                    stringResource(
                        if (game.finished) R.string.confirm_new_game_finished else R.string.confirm_new_game_running,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmNewGame = false; onNewGame() }) { Text(stringResource(R.string.new_game)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmNewGame = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun WinnerCard(game: Game, onRematch: () -> Unit, onNewGame: () -> Unit, modifier: Modifier = Modifier) {
    val leaders = game.leaders
    val best = game.score(leaders.first().id)
    val leaderNames = leaders.map { playerName(it) }

    // Pop in once, then keep the trophy gently swinging.
    val entrance = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
    }
    val swing = rememberInfiniteTransition(label = "trophy")
    val angle by swing.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "trophy angle",
    )

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier.graphicsLayer {
            scaleX = entrance.value
            scaleY = entrance.value
        },
    ) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .size(48.dp)
                    .graphicsLayer { rotationZ = angle },
            )
            Text(
                if (leaders.size == 1) {
                    stringResource(R.string.winner, leaderNames.single())
                } else {
                    stringResource(R.string.tie, leaderNames.joinToString(" & "))
                },
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(stringResource(R.string.points_total, best), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRematch) { Text(stringResource(R.string.rematch)) }
                OutlinedButton(onClick = onNewGame) { Text(stringResource(R.string.new_game)) }
            }
        }
    }
}

@Composable
private fun Scoreboard(game: Game, onSelectPlayer: (Int) -> Unit, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(vertical = 8.dp)) {
            game.players.forEachIndexed { i, player ->
                ScoreRow(
                    game = game,
                    name = playerName(player),
                    score = game.score(player.id),
                    isCurrent = !game.finished && i == game.currentIndex,
                    onClick = { onSelectPlayer(i) },
                )
            }
            if (!game.finished) {
                Text(
                    stringResource(R.string.tap_player_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ScoreRow(game: Game, name: String, score: Int, isCurrent: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        if (isCurrent) colors.primaryContainer.copy(alpha = 0.6f) else Color.Transparent,
        label = "current player background",
    )
    val nameColor by animateColorAsState(if (isCurrent) colors.primary else colors.onSurface, label = "name color")
    val shownScore by animateIntAsState(score, tween(700, easing = FastOutSlowInEasing), label = "score")
    val progress by animateFloatAsState(
        (score.toFloat() / game.target).coerceIn(0f, 1f),
        tween(700, easing = FastOutSlowInEasing),
        label = "progress",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .background(background)
            .clickable(enabled = !game.finished, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(
                visible = isCurrent,
                enter = expandHorizontally() + fadeIn(),
                exit = shrinkHorizontally() + fadeOut(),
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.padding(end = 4.dp).size(20.dp),
                )
            }
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                color = nameColor,
                modifier = Modifier.weight(1f),
            )
            Box(contentAlignment = Alignment.CenterEnd) {
                Text(
                    shownScore.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                ScoreChangeBubble(score, enabled = game.moves.isNotEmpty(), modifier = Modifier.padding(end = 4.dp).graphicsLayer { translationY = -24.dp.toPx() })
            }
        }
        if (game.mode == GameMode.TARGET) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun MoveRow(game: Game, move: Move, modifier: Modifier = Modifier) {
    val names = game.players.associate { it.id to playerName(it) }
    val name = { id: Int -> names[id] ?: "?" }
    when (move) {
        is TurnMove -> {
            val placed = move.placed
            val details = buildList {
                add(
                    if (placed != null) {
                        stringResource(R.string.history_placed, placed)
                    } else {
                        stringResource(R.string.history_passed)
                    },
                )
                if (move.draws > 0) add(stringResource(R.string.history_drew, move.draws))
                if (move.opening) add(stringResource(R.string.history_opening))
                if (move.bridge) add(stringResource(R.string.history_bridge))
                when (move.hexagon) {
                    Hexagon.NONE -> {}
                    Hexagon.SINGLE -> add(stringResource(R.string.history_hexagon))
                    Hexagon.DOUBLE -> add(stringResource(R.string.history_double_hexagon))
                    Hexagon.TRIPLE -> add(stringResource(R.string.history_triple_hexagon))
                }
            }
            Row(modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(name(move.playerId), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Points(move.points)
            }
        }
        is RoundEndMove -> {
            Column(modifier.fillMaxWidth()) {
                HorizontalDivider()
                Text(
                    move.wentOutId?.let { stringResource(R.string.round_ended_out, move.round, name(it)) }
                        ?: stringResource(R.string.round_ended_blocked, move.round),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                )
                move.awards.forEach { (id, points) ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                        Text(name(id), Modifier.weight(1f))
                        Points(points)
                    }
                }
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun Points(points: Int) {
    Text(
        signed(points),
        style = MaterialTheme.typography.titleMedium,
        color = if (points < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.width(56.dp),
        textAlign = TextAlign.End,
    )
}

private class ConfettiPiece(
    val x: Float,
    val delay: Float,
    val speed: Float,
    val drift: Float,
    val spin: Float,
    val size: Float,
    val color: Color,
)

/** A one-off burst of falling confetti, drawn over the screen when the game ends. */
@Composable
private fun Confetti(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val palette = listOf(colors.primary, colors.secondary, colors.tertiary, Color(0xFFE0A526), Color(0xFFC8553D))
    val pieces = remember {
        val random = Random(42)
        List(90) {
            ConfettiPiece(
                x = random.nextFloat(),
                delay = random.nextFloat() * 0.35f,
                speed = 0.8f + random.nextFloat() * 0.6f,
                drift = (random.nextFloat() - 0.5f) * 0.15f,
                spin = (random.nextFloat() - 0.5f) * 1440f,
                size = 6f + random.nextFloat() * 8f,
                color = palette[it % palette.size],
            )
        }
    }
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(durationMillis = 3200, easing = LinearEasing)) }
    if (time.value >= 1f) return

    Canvas(modifier) {
        val t = time.value
        pieces.forEach { piece ->
            val local = ((t - piece.delay) / (1f - piece.delay)).coerceIn(0f, 1f)
            if (local <= 0f || local >= 1f) return@forEach
            val fall = local * piece.speed
            val y = -20f + fall * (size.height + 40f)
            val x = (piece.x + piece.drift * sin(local * 4f * PI.toFloat())) * size.width
            val alpha = if (local > 0.8f) (1f - local) / 0.2f else 1f
            val w = piece.size.dp.toPx()
            rotate(piece.spin * local, pivot = Offset(x, y)) {
                drawRect(
                    color = piece.color.copy(alpha = alpha),
                    topLeft = Offset(x - w / 2, y - w / 4),
                    size = Size(w, w / 2),
                )
            }
        }
    }
}
