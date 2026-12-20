package ch.theblackprism.trionicalc.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreVert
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Hexagon
import ch.theblackprism.trionicalc.model.Move
import ch.theblackprism.trionicalc.model.RoundEndMove
import ch.theblackprism.trionicalc.model.Tile
import ch.theblackprism.trionicalc.model.TurnMove

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    game: Game,
    canUndo: Boolean,
    onPlace: (Tile, Int, Boolean, Hexagon) -> Unit,
    onPass: (Int) -> Unit,
    onEndRound: (Int?, Map<Int, Int>) -> Unit,
    onSelectPlayer: (Int) -> Unit,
    onUndo: () -> Unit,
    onNewGame: () -> Unit,
    onRematch: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    var confirmNewGame by rememberSaveable { mutableStateOf(false) }
    var roundEndOpen by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (game.finished) "Game over" else "Round ${game.round}")
                        Text(
                            when (game.mode) {
                                GameMode.SINGLE_ROUND -> "One round"
                                GameMode.TARGET -> "Playing to ${game.target}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onUndo, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("New game") },
                                onClick = { menuOpen = false; confirmNewGame = true },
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
                item { WinnerCard(game, onRematch, onNewGame) }
            }
            item { Scoreboard(game, onSelectPlayer) }
            if (!game.finished) {
                item(key = "turn-${game.moves.size}-${game.currentIndex}") {
                    TurnCard(game, onPlace, onPass, onEndRound = { roundEndOpen = true })
                }
            }
            if (game.moves.isNotEmpty()) {
                item {
                    Text("History", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
                items(game.moves.asReversed()) { move -> MoveRow(game, move) }
            }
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
            title = { Text("Start a new game?") },
            text = { Text(if (game.finished) "Go back to the setup screen." else "The current game will be discarded.") },
            confirmButton = {
                TextButton(onClick = { confirmNewGame = false; onNewGame() }) { Text("New game") }
            },
            dismissButton = { TextButton(onClick = { confirmNewGame = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun WinnerCard(game: Game, onRematch: () -> Unit, onNewGame: () -> Unit) {
    val leaders = game.leaders
    val best = game.score(leaders.first().id)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, Modifier.padding(bottom = 8.dp))
            Text(
                if (leaders.size == 1) "${leaders.first().name} wins!" else "Tie: ${leaders.joinToString(" & ") { it.name }}",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text("$best points", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRematch) { Text("Rematch") }
                OutlinedButton(onClick = onNewGame) { Text("New game") }
            }
        }
    }
}

@Composable
private fun Scoreboard(game: Game, onSelectPlayer: (Int) -> Unit) {
    Card {
        Column(Modifier.padding(vertical = 8.dp)) {
            game.players.forEachIndexed { i, player ->
                val score = game.score(player.id)
                val isCurrent = !game.finished && i == game.currentIndex
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !game.finished) { onSelectPlayer(i) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (isCurrent) "▶ ${player.name}" else player.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            score.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (game.mode == GameMode.TARGET) {
                        LinearProgressIndicator(
                            progress = { (score.toFloat() / game.target).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
            }
            if (!game.finished) {
                Text(
                    "Tap a player to make it their turn",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun MoveRow(game: Game, move: Move) {
    val name = { id: Int -> game.players.firstOrNull { it.id == id }?.name ?: "?" }
    when (move) {
        is TurnMove -> {
            val details = buildList {
                if (move.tile != null) add("placed ${move.tile}") else add("passed")
                if (move.draws > 0) add("drew ${move.draws}")
                if (move.opening) add("opening triple")
                if (move.bridge) add("bridge")
                when (move.hexagon) {
                    Hexagon.NONE -> {}
                    Hexagon.SINGLE -> add("hexagon")
                    Hexagon.DOUBLE -> add("double hexagon")
                    Hexagon.TRIPLE -> add("triple hexagon")
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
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
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider()
                Text(
                    "Round ${move.round} ended — " +
                        (move.wentOutId?.let { "${name(it)} went out" } ?: "blocked"),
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
        if (points > 0) "+$points" else points.toString(),
        style = MaterialTheme.typography.titleMedium,
        color = if (points < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = Modifier.width(56.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.End,
    )
}
