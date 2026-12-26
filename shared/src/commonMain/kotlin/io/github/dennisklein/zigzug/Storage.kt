package io.github.dennisklein.zigzug

import io.github.dennisklein.zigzug.game.Game
import io.github.dennisklein.zigzug.game.Table
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Everything that stays when the system stops the app. */
@Serializable
data class SavedState(
    val table: Table = Table(),
    val game: Game? = null,
    /** Earlier moments of [game] for undo, the oldest first. */
    val history: List<Game> = emptyList(),
    val sound: Boolean = true,
    val vibration: Boolean = true,
) {
    fun toJson(): String = json.encodeToString(this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** An unreadable text gives an empty state, because it must not block the app. */
        fun fromJson(text: String, onError: (Exception) -> Unit): SavedState = try {
            json.decodeFromString(text)
        } catch (e: IllegalArgumentException) {
            // This is also the type of SerializationException.
            onError(e)
            SavedState()
        }
    }
}

interface Storage {
    fun load(): SavedState
    fun save(state: SavedState)
}
