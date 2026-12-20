package ch.theblackprism.trionicalc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.Hexagon
import ch.theblackprism.trionicalc.model.Scoring
import ch.theblackprism.trionicalc.model.Tile
import ch.theblackprism.trionicalc.model.TurnMove

private fun signed(points: Int) = if (points > 0) "+$points" else points.toString()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TurnCard(
    game: Game,
    onPlace: (Tile, Int, Boolean, Hexagon) -> Unit,
    onPass: (Int) -> Unit,
    onEndRound: () -> Unit,
) {
    val rules = game.rules
    var corners by remember { mutableStateOf(listOf<Int?>(null, null, null)) }
    var draws by remember { mutableIntStateOf(0) }
    var bridge by remember { mutableStateOf(false) }
    var hexagon by remember { mutableStateOf(Hexagon.NONE) }

    val tile = corners.let { (a, b, c) -> if (a != null && b != null && c != null) Tile(a, b, c) else null }

    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${game.currentPlayer.name}'s turn", style = MaterialTheme.typography.titleLarge)
            if (game.openingPending) {
                Text(
                    "First tile of the round: a triple scores an opening bonus",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Text("Tile", style = MaterialTheme.typography.labelLarge)
            corners.forEachIndexed { corner, value ->
                DigitRow(selected = value) { digit ->
                    corners = corners.toMutableList().also { it[corner] = if (it[corner] == digit) null else digit }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tiles drawn", style = MaterialTheme.typography.labelLarge)
                    Text(
                        "−${rules.drawPenalty} each",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { draws-- }, enabled = draws > 0) {
                    Icon(Icons.Default.Remove, contentDescription = "Fewer")
                }
                Text(draws.toString(), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { draws++ }, enabled = draws < rules.maxDraws) {
                    Icon(Icons.Default.Add, contentDescription = "More")
                }
            }

            Text("Bonus", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = bridge, onClick = { bridge = !bridge }, label = { Text("Bridge") })
                listOf(
                    Hexagon.SINGLE to "Hexagon",
                    Hexagon.DOUBLE to "Double hex",
                    Hexagon.TRIPLE to "Triple hex",
                ).forEach { (option, label) ->
                    FilterChip(
                        selected = hexagon == option,
                        onClick = { hexagon = if (hexagon == option) Hexagon.NONE else option },
                        label = { Text(label) },
                    )
                }
            }

            Button(
                onClick = { tile?.let { onPlace(it, draws, bridge, hexagon) } },
                enabled = tile != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (tile == null) {
                        "Pick the tile's three numbers"
                    } else {
                        "Place $tile   ${signed(game.previewPlacement(tile, draws, bridge, hexagon))}"
                    },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onPass(draws) }, modifier = Modifier.weight(1f)) {
                    Text("Pass   ${signed(Scoring.pass(rules, draws))}")
                }
                OutlinedButton(onClick = onEndRound, modifier = Modifier.weight(1f)) {
                    Text("End round")
                }
            }
        }
    }
}

@Composable
private fun DigitRow(selected: Int?, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (digit in 0..5) {
            val isSelected = digit == selected
            Surface(
                selected = isSelected,
                onClick = { onSelect(digit) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).height(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(digit.toString(), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** Asks who went out (or whether the round was blocked) and what everyone still holds. */
@Composable
fun RoundEndDialog(game: Game, onDismiss: () -> Unit, onConfirm: (Int?, Map<Int, Int>) -> Unit) {
    // The player who placed the last tile is most likely the one who went out.
    val lastPlacer = remember {
        game.moves.lastOrNull { it is TurnMove && it.round == game.round && it.tile != null }
            ?.let { (it as TurnMove).playerId }
    }
    var wentOut by remember { mutableStateOf(lastPlacer) }
    val texts = remember { mutableStateMapOf<Int, String>() }

    val holders = game.players.filter { it.id != wentOut }
    val entered = holders.associate { it.id to texts[it.id]?.toIntOrNull() }
    val remaining: Map<Int, Int>? =
        if (entered.values.all { it != null }) {
            entered.mapValues { it.value!! } + listOfNotNull(wentOut).associateWith { 0 }
        } else {
            null
        }
    val awards = remaining?.let { Scoring.roundEnd(game.rules, it, wentOut) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("End round ${game.round}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Who went out?", style = MaterialTheme.typography.labelLarge)
                game.players.forEach { player ->
                    ChoiceRow(player.name, selected = wentOut == player.id) { wentOut = player.id }
                }
                ChoiceRow("Nobody (round blocked)", selected = wentOut == null) { wentOut = null }

                Text(
                    "Points left in hand",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    "Sum of all numbers on each player's remaining tiles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                holders.forEach { player ->
                    OutlinedTextField(
                        value = texts[player.id] ?: "",
                        onValueChange = { texts[player.id] = it.filter(Char::isDigit).take(3) },
                        label = { Text(player.name) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (awards != null) {
                    Text("Result", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 12.dp))
                    if (awards.isEmpty()) Text("No points awarded")
                    awards.forEach { (id, points) ->
                        Row {
                            Text(game.players.first { it.id == id }.name, Modifier.weight(1f))
                            Text(signed(points), Modifier.width(64.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { remaining?.let { onConfirm(wentOut, it) } }, enabled = remaining != null) {
                Text("End round")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 8.dp))
    }
}
