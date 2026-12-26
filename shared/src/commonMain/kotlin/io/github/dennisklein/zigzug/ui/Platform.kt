package io.github.dennisklein.zigzug.ui

import androidx.compose.runtime.Composable

/** A file of the folder tokens/print. Each app contains these files. */
interface PrintFile {
    fun share()

    /** The user selects the folder. */
    fun save()
}

/** @param onSaved gets false if an error occurs, and nothing if the user cancels */
@Composable
expect fun rememberPrintFile(name: String, onSaved: (Boolean) -> Unit): PrintFile
