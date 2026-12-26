package io.github.dennisklein.zigzug.ui

import androidx.compose.runtime.Composable

/** Android has a key or a gesture to go back on each screen. Without it, the screens show a button. */
expect val hasBackKey: Boolean

/** A file of the folder tokens/print. Each app contains these files. */
interface PrintFile {
    fun share()

    /** The user selects the folder. */
    fun save()
}

/** @param onSaved gets false if an error occurs, and nothing if the user cancels */
@Composable
expect fun rememberPrintFile(name: String, onSaved: (Boolean) -> Unit): PrintFile
