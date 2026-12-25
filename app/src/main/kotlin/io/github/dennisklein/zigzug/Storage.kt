package io.github.dennisklein.zigzug

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import io.github.dennisklein.zigzug.game.Game
import io.github.dennisklein.zigzug.game.Table
import java.util.concurrent.Executors
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Everything that stays when Android stops the app. */
@Serializable
data class SavedState(
    val table: Table = Table(),
    val game: Game? = null,
    /** Earlier moments of [game] for undo, the oldest first. */
    val history: List<Game> = emptyList(),
    val sound: Boolean = true,
    val vibration: Boolean = true,
)

interface Storage {
    fun load(): SavedState
    fun save(state: SavedState)
}

class PreferencesStorage(context: Context) : Storage {
    private val preferences = context.getSharedPreferences("zigzug", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val writer = Executors.newSingleThreadExecutor()

    override fun load(): SavedState {
        val text = preferences.getString(KEY, null) ?: return SavedState()
        return try {
            json.decodeFromString(text)
        } catch (e: IllegalArgumentException) {
            // This is also the type of SerializationException. An unreadable table must not block the app.
            Log.w("Zigzug", "Saved state is not readable", e)
            SavedState()
        }
    }

    /** A long game has a large history, thus the work is not done on the main thread. */
    override fun save(state: SavedState) = writer.execute {
        preferences.edit { putString(KEY, json.encodeToString(state)) }
    }

    private companion object {
        const val KEY = "state"
    }
}
