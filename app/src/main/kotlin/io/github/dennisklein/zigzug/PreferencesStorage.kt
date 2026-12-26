package io.github.dennisklein.zigzug

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import java.util.concurrent.Executors

class PreferencesStorage(context: Context) : Storage {
    private val preferences = context.getSharedPreferences("zigzug", Context.MODE_PRIVATE)
    private val writer = Executors.newSingleThreadExecutor()

    override fun load(): SavedState {
        val text = preferences.getString(KEY, null) ?: return SavedState()
        return SavedState.fromJson(text) { Log.w("Zigzug", "Saved state is not readable", it) }
    }

    /** A long game has a large history, thus the work is not done on the main thread. */
    override fun save(state: SavedState) = writer.execute {
        preferences.edit { putString(KEY, state.toJson()) }
    }

    private companion object {
        const val KEY = "state"
    }
}
