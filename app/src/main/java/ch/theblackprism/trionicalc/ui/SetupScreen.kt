package ch.theblackprism.trionicalc.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.R
import ch.theblackprism.trionicalc.data.Setup
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Rules

private const val MIN_PLAYERS = 2
private const val MAX_PLAYERS = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(initial: Setup, onStart: (Setup) -> Unit, onOpenSettings: () -> Unit) {
    val names = remember { mutableStateListOf(*initial.names.toTypedArray()) }
    // Rows shown on first composition appear at once; rows added later slide in.
    val initialCount = remember { initial.names.size }
    var mode by rememberSaveable { mutableStateOf(initial.mode) }
    var targetText by rememberSaveable { mutableStateOf(initial.target.toString()) }
    var rules by remember { mutableStateOf(initial.rules) }
    var rulesOpen by rememberSaveable { mutableStateOf(false) }

    val target = targetText.toIntOrNull()
    val canStart = names.size >= MIN_PLAYERS && (mode == GameMode.SINGLE_ROUND || (target != null && target > 0))

    val expandIconAngle by animateFloatAsState(if (rulesOpen) 180f else 0f, label = "expand icon")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_game)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.players), style = MaterialTheme.typography.titleMedium)
            Column(Modifier.animateContentSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                names.forEachIndexed { i, name ->
                    val appear = remember { MutableTransitionState(i < initialCount) }.apply { targetState = true }
                    AnimatedVisibility(visibleState = appear, enter = expandVertically() + fadeIn()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { names[i] = it },
                                label = { Text(stringResource(R.string.player_n, i + 1)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { names.removeAt(i) }, enabled = names.size > MIN_PLAYERS) {
                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.remove_player))
                            }
                        }
                    }
                }
            }
            AnimatedVisibility(visible = names.size < MAX_PLAYERS) {
                TextButton(onClick = { names.add("") }) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Text(stringResource(R.string.add_player), Modifier.padding(start = 8.dp))
                }
            }

            Text(stringResource(R.string.game_section), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val options = listOf(
                    GameMode.SINGLE_ROUND to stringResource(R.string.mode_single_round),
                    GameMode.TARGET to stringResource(R.string.mode_target),
                )
                options.forEachIndexed { i, (option, label) ->
                    SegmentedButton(
                        selected = mode == option,
                        onClick = { mode = option },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    ) { Text(label) }
                }
            }
            AnimatedVisibility(
                visible = mode == GameMode.TARGET,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit).take(5) },
                    label = { Text(stringResource(R.string.play_until)) },
                    suffix = { Text(stringResource(R.string.points_unit)) },
                    isError = target == null || target <= 0,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Card(Modifier.fillMaxWidth()) {
                TextButton(onClick = { rulesOpen = !rulesOpen }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.scoring_rules), Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, contentDescription = null, Modifier.rotate(expandIconAngle))
                }
                AnimatedVisibility(
                    visible = rulesOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    RulesEditor(rules, onChange = { rules = it }, Modifier.padding(16.dp))
                }
            }

            Button(
                onClick = {
                    onStart(
                        Setup(
                            names = names.toList(),
                            mode = mode,
                            target = target ?: initial.target,
                            rules = rules,
                        ),
                    )
                },
                enabled = canStart,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.start_game)) }
        }
    }
}

@Composable
private fun RulesEditor(rules: Rules, onChange: (Rules) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RuleField(R.string.rule_opening_triple, rules.openingTripleBonus) { onChange(rules.copy(openingTripleBonus = it)) }
        RuleField(R.string.rule_opening_zero, rules.openingTripleZeroBonus) {
            onChange(rules.copy(openingTripleZeroBonus = it))
        }
        RuleField(R.string.rule_bridge, rules.bridgeBonus) { onChange(rules.copy(bridgeBonus = it)) }
        RuleField(R.string.rule_hexagon, rules.hexagonBonus) { onChange(rules.copy(hexagonBonus = it)) }
        RuleField(R.string.rule_double_hexagon, rules.doubleHexagonBonus) { onChange(rules.copy(doubleHexagonBonus = it)) }
        RuleField(R.string.rule_triple_hexagon, rules.tripleHexagonBonus) { onChange(rules.copy(tripleHexagonBonus = it)) }
        RuleField(R.string.rule_draw_penalty, rules.drawPenalty) { onChange(rules.copy(drawPenalty = it)) }
        RuleField(R.string.rule_max_draws, rules.maxDraws) { onChange(rules.copy(maxDraws = it)) }
        RuleField(R.string.rule_pass_penalty, rules.passPenalty) { onChange(rules.copy(passPenalty = it)) }
        RuleField(R.string.rule_going_out, rules.goingOutBonus) { onChange(rules.copy(goingOutBonus = it)) }
        TextButton(onClick = { onChange(Rules()) }) { Text(stringResource(R.string.reset_rules)) }
    }
}

@Composable
private fun RuleField(@StringRes label: Int, value: Int, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            text = new.filter(Char::isDigit).take(4)
            text.toIntOrNull()?.let(onChange)
        },
        label = { Text(stringResource(label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
