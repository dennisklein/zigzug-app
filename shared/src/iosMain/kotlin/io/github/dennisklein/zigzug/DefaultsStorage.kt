package io.github.dennisklein.zigzug

import platform.Foundation.NSLog
import platform.Foundation.NSUserDefaults
import platform.darwin.dispatch_async
import platform.darwin.dispatch_queue_create

class DefaultsStorage : Storage {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val writer = dispatch_queue_create("io.github.dennisklein.zigzug.storage", null)

    override fun load(): SavedState {
        val text = defaults.stringForKey(KEY) ?: return SavedState()
        return SavedState.fromJson(text) { NSLog("Saved state is not readable: ${it.message?.replace("%", "%%")}") }
    }

    /** A long game has a large history, thus the work is not done on the main thread. */
    override fun save(state: SavedState) = dispatch_async(writer) {
        defaults.setObject(state.toJson(), KEY)
    }

    private companion object {
        const val KEY = "state"
    }
}
