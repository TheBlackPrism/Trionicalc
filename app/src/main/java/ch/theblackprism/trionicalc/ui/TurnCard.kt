package ch.theblackprism.trionicalc.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.R
import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.Hexagon
import ch.theblackprism.trionicalc.model.MAX_TILE_VALUE
import ch.theblackprism.trionicalc.model.Scoring
import ch.theblackprism.trionicalc.model.TurnMove
import ch.theblackprism.trionicalc.model.canBeTriple
import ch.theblackprism.trionicalc.model.isCertainTriple

private const val VALUES_PER_ROW = 8

/**
 * Entry for the current player's turn. Each new turn slides in, so the inputs start empty;
 * undo slides the other way.
 */
@Composable
fun TurnCard(
    game: Game,
    onPlace: (value: Int, triple: Boolean, draws: Int, bridge: Boolean, hexagon: Hexagon) -> Unit,
    onPass: () -> Unit,
    onEndRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier) {
        AnimatedContent(
            targetState = game,
            contentKey = { it.round to (it.moves.size to it.currentIndex) },
            transitionSpec = {
                val forward = targetState.moves.size >= initialState.moves.size
                (slideInHorizontally { if (forward) it else -it } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (forward) -it / 2 else it / 2 } + fadeOut())
            },
            label = "turn",
        ) { turnGame ->
            TurnInputs(turnGame, onPlace, onPass, onEndRound)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TurnInputs(
    game: Game,
    onPlace: (Int, Boolean, Int, Boolean, Hexagon) -> Unit,
    onPass: () -> Unit,
    onEndRound: () -> Unit,
) {
    val rules = game.rules
    var value by remember { mutableStateOf<Int?>(null) }
    var triple by remember { mutableStateOf(false) }
    var draws by remember { mutableIntStateOf(0) }
    var bridge by remember { mutableStateOf(false) }
    var hexagon by remember { mutableStateOf(Hexagon.NONE) }

    val picked = value
    // Whether the tile is a triple only matters for the opening bonus.
    val askTriple = game.openingPending && picked != null && canBeTriple(picked)
    val isTriple = askTriple && picked != null && (triple || isCertainTriple(picked))

    Column(
        Modifier.padding(16.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.turn_of, playerName(game.currentPlayer)),
            style = MaterialTheme.typography.titleLarge,
        )
        if (game.openingPending) {
            Text(
                stringResource(R.string.opening_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column {
            Text(stringResource(R.string.tile_value), style = MaterialTheme.typography.labelLarge)
            Text(
                stringResource(R.string.tile_value_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ValueGrid(selected = picked) { tapped ->
            value = if (value == tapped) null else tapped
            triple = false
        }

        AnimatedVisibility(
            visible = askTriple,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val digit = (picked ?: 0) / 3
            FilterChip(
                selected = isTriple,
                onClick = { triple = !triple },
                // 0 and 15 can only be 0-0-0 and 5-5-5, so there is nothing to choose.
                enabled = picked == null || !isCertainTriple(picked),
                label = { Text(stringResource(R.string.triple_chip, "$digit-$digit-$digit")) },
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.tiles_drawn), style = MaterialTheme.typography.labelLarge)
                Text(
                    stringResource(R.string.draw_penalty_each, rules.drawPenalty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { draws-- }, enabled = draws > 0) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(R.string.fewer))
            }
            RollingNumber(draws)
            IconButton(onClick = { draws++ }, enabled = draws < rules.maxDraws) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.more))
            }
        }

        Text(stringResource(R.string.bonus), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = bridge,
                onClick = { bridge = !bridge },
                label = { Text(stringResource(R.string.bridge)) },
            )
            listOf(
                Hexagon.SINGLE to R.string.hexagon,
                Hexagon.DOUBLE to R.string.double_hexagon,
                Hexagon.TRIPLE to R.string.triple_hexagon,
            ).forEach { (option, label) ->
                FilterChip(
                    selected = hexagon == option,
                    onClick = { hexagon = if (hexagon == option) Hexagon.NONE else option },
                    label = { Text(stringResource(label)) },
                )
            }
        }

        Button(
            onClick = { picked?.let { onPlace(it, isTriple, draws, bridge, hexagon) } },
            enabled = picked != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (picked == null) {
                Text(stringResource(R.string.pick_value))
            } else {
                Text(stringResource(R.string.place_value, picked))
                RollingNumber(
                    game.previewPlacement(picked, isTriple, draws, bridge, hexagon),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.labelLarge,
                    format = ::signed,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPass, modifier = Modifier.weight(1f)) {
                Text("${stringResource(R.string.pass)}   ${signed(Scoring.pass(rules))}")
            }
            OutlinedButton(onClick = onEndRound, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.end_round))
            }
        }
    }
}

/** Buttons for every possible tile value, 0 to 15. */
@Composable
private fun ValueGrid(selected: Int?, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        (0..MAX_TILE_VALUE).chunked(VALUES_PER_ROW).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { v ->
                    ValueButton(v, selected = v == selected, onClick = { onSelect(v) }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ValueButton(value: Int, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) colors.primary else colors.surfaceVariant,
        label = "value color",
    )
    val content by animateColorAsState(
        if (selected) colors.onPrimary else colors.onSurfaceVariant,
        label = "value content color",
    )
    val scale by animateFloatAsState(
        if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "value scale",
    )
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = container,
        contentColor = content,
        modifier = modifier
            .height(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(value.toString(), style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Asks who went out (or whether the round was blocked) and what everyone still holds. */
@Composable
fun RoundEndDialog(game: Game, onDismiss: () -> Unit, onConfirm: (Int?, Map<Int, Int>) -> Unit) {
    // The player who placed the last tile is most likely the one who went out.
    val lastPlacer = remember {
        game.moves.lastOrNull { it is TurnMove && it.round == game.round && it.placed != null }
            ?.let { (it as TurnMove).playerId }
    }
    var wentOut by remember { mutableStateOf(lastPlacer) }
    val texts = remember { mutableStateMapOf<Int, String>() }
    val names = game.players.associate { it.id to playerName(it) }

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
        title = { Text(stringResource(R.string.end_round_n, game.round)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()).animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.who_went_out), style = MaterialTheme.typography.labelLarge)
                game.players.forEach { player ->
                    ChoiceRow(names.getValue(player.id), selected = wentOut == player.id) { wentOut = player.id }
                }
                ChoiceRow(stringResource(R.string.nobody_blocked), selected = wentOut == null) { wentOut = null }

                Text(
                    stringResource(R.string.points_in_hand),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    stringResource(R.string.points_in_hand_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                holders.forEach { player ->
                    OutlinedTextField(
                        value = texts[player.id] ?: "",
                        onValueChange = { texts[player.id] = it.filter(Char::isDigit).take(3) },
                        label = { Text(names.getValue(player.id)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AnimatedVisibility(visible = awards != null) {
                    Column {
                        Text(
                            stringResource(R.string.result),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        if (awards.isNullOrEmpty()) Text(stringResource(R.string.no_points))
                        awards.orEmpty().forEach { (id, points) ->
                            Row {
                                Text(names[id] ?: "?", Modifier.weight(1f))
                                Text(signed(points), Modifier.width(64.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { remaining?.let { onConfirm(wentOut, it) } }, enabled = remaining != null) {
                Text(stringResource(R.string.end_round))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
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
