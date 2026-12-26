package io.github.dennisklein.zigzug.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.uikit.LocalUIViewController
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.darwin.NSObject

actual val hasBackKey = false

@Composable
actual fun rememberPrintFile(name: String, onSaved: (Boolean) -> Unit): PrintFile {
    val screen = LocalUIViewController.current
    val currentOnSaved by rememberUpdatedState(onSaved)
    return remember(screen, name) { BundledPrintFile(screen, name) { currentOnSaved(true) } }
}

private class BundledPrintFile(
    private val screen: UIViewController,
    name: String,
    onSaved: () -> Unit,
) : PrintFile {
    private val file = checkNotNull(NSBundle.mainBundle.resourceURL).URLByAppendingPathComponent("print/$name")!!

    // The picker does not keep its delegate. iOS shows the errors itself, thus there is no signal for them.
    private val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) = onSaved()
    }

    override fun share() = show(UIActivityViewController(listOf(file), null))

    override fun save() = show(
        UIDocumentPickerViewController(forExportingURLs = listOf<NSURL>(file), asCopy = true).also { it.delegate = delegate },
    )

    private fun show(controller: UIViewController) = screen.presentViewController(controller, animated = true, completion = null)
}
