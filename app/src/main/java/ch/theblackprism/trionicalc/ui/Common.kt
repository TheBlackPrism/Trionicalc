package ch.theblackprism.trionicalc.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ch.theblackprism.trionicalc.R
import ch.theblackprism.trionicalc.data.AppLanguage
import ch.theblackprism.trionicalc.model.Player
import java.util.Locale

/** Points with an explicit sign, using a real minus sign: +12, 0, −25. */
fun signed(points: Int) = when {
    points > 0 -> "+$points"
    points < 0 -> "\u2212${-points}"
    else -> "0"
}

/** The player's name, or "Player 2" (in the app's language) if they left it blank. */
@Composable
fun playerName(player: Player): String =
    player.name.ifBlank { stringResource(R.string.player_n, player.id + 1) }

/**
 * Shows [content] in [language]. Only the resources seen by Compose are swapped, so changing the
 * language takes effect at once, without restarting the activity.
 */
@Composable
fun ProvideLanguage(language: AppLanguage, content: @Composable () -> Unit) {
    val tag = language.tag
    val base = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val config = remember(baseConfig, tag) {
        if (tag == null) baseConfig else Configuration(baseConfig).apply { setLocale(Locale.forLanguageTag(tag)) }
    }
    val context = remember(base, config) {
        if (config === baseConfig) base else LocalizedContext(base, base.createConfigurationContext(config).resources)
    }
    // Always provide, even for the system language, so switching keeps the UI's state.
    CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides config) {
        content()
    }
}

/** Keeps the activity as base context (for anything that needs it) but serves other resources. */
private class LocalizedContext(base: Context, private val localized: Resources) : ContextWrapper(base) {
    override fun getResources(): Resources = localized
}

/** A number that rolls up or down when it changes. */
@Composable
fun RollingNumber(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    format: (Int) -> String = Int::toString,
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                (slideOutVertically { if (up) -it else it } + fadeOut()) using
                SizeTransform(clip = false)
        },
        modifier = modifier,
        label = "rolling number",
    ) { Text(format(it), style = style) }
}

/**
 * Briefly shows how much [score] just changed by ("+12"), floating up and fading out.
 * Nothing is shown on first composition, or while [enabled] is false (e.g. a fresh game).
 */
@Composable
fun ScoreChangeBubble(score: Int, enabled: Boolean, modifier: Modifier = Modifier) {
    var previous by remember { mutableIntStateOf(score) }
    var change by remember { mutableStateOf<Int?>(null) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(score) {
        val diff = score - previous
        previous = score
        if (diff == 0 || !enabled) return@LaunchedEffect
        change = diff
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1400))
        change = null
    }
    val diff = change ?: return
    Text(
        signed(diff),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = if (diff < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
        modifier = modifier.graphicsLayer {
            val p = progress.value
            translationY = -p * 28.dp.toPx()
            alpha = if (p < 0.6f) 1f else 1f - (p - 0.6f) / 0.4f
            val pop = if (p < 0.15f) 0.6f + p / 0.15f * 0.5f else 1.1f - (p - 0.15f).coerceAtMost(0.1f)
            scaleX = pop
            scaleY = pop
        },
    )
}
