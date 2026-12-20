package ch.theblackprism.trionicalc.data

import ch.theblackprism.trionicalc.model.Game
import ch.theblackprism.trionicalc.model.GameMode
import ch.theblackprism.trionicalc.model.Rules
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Settings from the last setup screen, reused to prefill the next game. */
@Serializable
data class Setup(
    val names: List<String> = listOf("", ""),
    val mode: GameMode = GameMode.TARGET,
    val target: Int = 400,
    val rules: Rules = Rules(),
)

/** Language the app is shown in. [tag] is null for the phone's own language. */
@Serializable
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    GERMAN("de"),
}

@Serializable
data class Settings(
    val language: AppLanguage = AppLanguage.SYSTEM,
)

@Serializable
data class AppState(
    val game: Game? = null,
    /** Earlier snapshots of [game], newest last, for undo. */
    val undo: List<Game> = emptyList(),
    val lastSetup: Setup = Setup(),
    val settings: Settings = Settings(),
)

class GameStore(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): AppState = try {
        if (file.exists()) json.decodeFromString(AppState.serializer(), file.readText()) else AppState()
    } catch (e: Exception) {
        // A corrupt or incompatible save should never stop the app from starting.
        AppState()
    }

    fun save(state: AppState) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.encodeToString(AppState.serializer(), state))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }
}
