package ch.theblackprism.trionicalc.ui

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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.data.Setup
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Rules

private const val MIN_PLAYERS = 2
private const val MAX_PLAYERS = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(initial: Setup, onStart: (Setup) -> Unit) {
    val names = remember { mutableStateListOf(*initial.names.toTypedArray()) }
    var mode by rememberSaveable { mutableStateOf(initial.mode) }
    var targetText by rememberSaveable { mutableStateOf(initial.target.toString()) }
    var rules by remember { mutableStateOf(initial.rules) }
    var rulesOpen by rememberSaveable { mutableStateOf(false) }

    val target = targetText.toIntOrNull()
    val canStart = names.size >= MIN_PLAYERS && (mode == GameMode.SINGLE_ROUND || (target != null && target > 0))

    Scaffold(topBar = { TopAppBar(title = { Text("New game") }) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Players", style = MaterialTheme.typography.titleMedium)
            names.forEachIndexed { i, name ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { names[i] = it },
                        label = { Text("Player ${i + 1}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { names.removeAt(i) }, enabled = names.size > MIN_PLAYERS) {
                        Icon(Icons.Default.Close, contentDescription = "Remove player")
                    }
                }
            }
            if (names.size < MAX_PLAYERS) {
                TextButton(onClick = { names.add("") }) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null)
                    Text("  Add player")
                }
            }

            Text("Game", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val options = listOf(GameMode.SINGLE_ROUND to "One round", GameMode.TARGET to "Target points")
                options.forEachIndexed { i, (option, label) ->
                    SegmentedButton(
                        selected = mode == option,
                        onClick = { mode = option },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    ) { Text(label) }
                }
            }
            if (mode == GameMode.TARGET) {
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Play until") },
                    suffix = { Text("points") },
                    isError = target == null || target <= 0,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Card(Modifier.fillMaxWidth()) {
                TextButton(onClick = { rulesOpen = !rulesOpen }, modifier = Modifier.fillMaxWidth()) {
                    Text("Scoring rules", Modifier.weight(1f))
                    Icon(if (rulesOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                }
                if (rulesOpen) {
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
            ) { Text("Start game") }
        }
    }
}

@Composable
private fun RulesEditor(rules: Rules, onChange: (Rules) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RuleField("Opening with a triple", rules.openingTripleBonus) { onChange(rules.copy(openingTripleBonus = it)) }
        RuleField("Opening with 0-0-0", rules.openingTripleZeroBonus) { onChange(rules.copy(openingTripleZeroBonus = it)) }
        RuleField("Bridge", rules.bridgeBonus) { onChange(rules.copy(bridgeBonus = it)) }
        RuleField("Hexagon", rules.hexagonBonus) { onChange(rules.copy(hexagonBonus = it)) }
        RuleField("Double hexagon", rules.doubleHexagonBonus) { onChange(rules.copy(doubleHexagonBonus = it)) }
        RuleField("Triple hexagon", rules.tripleHexagonBonus) { onChange(rules.copy(tripleHexagonBonus = it)) }
        RuleField("Penalty per drawn tile", rules.drawPenalty) { onChange(rules.copy(drawPenalty = it)) }
        RuleField("Max tiles drawn per turn", rules.maxDraws) { onChange(rules.copy(maxDraws = it)) }
        RuleField("Penalty for passing", rules.passPenalty) { onChange(rules.copy(passPenalty = it)) }
        RuleField("Going out bonus", rules.goingOutBonus) { onChange(rules.copy(goingOutBonus = it)) }
        TextButton(onClick = { onChange(Rules()) }) { Text("Reset to classic rules") }
    }
}

@Composable
private fun RuleField(label: String, value: Int, onChange: (Int) -> Unit) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            text = new.filter(Char::isDigit).take(4)
            text.toIntOrNull()?.let(onChange)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
