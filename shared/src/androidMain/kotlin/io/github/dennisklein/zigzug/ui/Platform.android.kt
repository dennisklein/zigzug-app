package io.github.dennisklein.zigzug.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

actual val hasBackKey = true

@Composable
actual fun rememberPrintFile(name: String, onSaved: (Boolean) -> Unit): PrintFile {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(remember { SaveInDownloads() }) { target ->
        if (target != null) scope.launch { onSaved(context.save(name, target)) }
    }
    return object : PrintFile {
        override fun share() {
            scope.launch { context.share(name) }
        }

        override fun save() = launcher.launch(name)
    }
}

// Android adds a second extension to a file name if it does not know the type model/3mf.
private const val FILE_TYPE = "application/octet-stream"

private class SaveInDownloads : ActivityResultContracts.CreateDocument(FILE_TYPE) {
    override fun createIntent(context: Context, input: String): Intent = super.createIntent(context, input).putExtra(
        DocumentsContract.EXTRA_INITIAL_URI,
        DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:Download"),
    )
}

private suspend fun Context.save(file: String, target: Uri): Boolean = withContext(Dispatchers.IO) {
    try {
        val output = contentResolver.openOutputStream(target, "wt") ?: return@withContext false
        output.use { out -> assets.open("print/$file").use { it.copyTo(out) } }
        true
    } catch (_: IOException) {
        false
    }
}

private suspend fun Context.share(file: String) {
    val copy = withContext(Dispatchers.IO) {
        File(cacheDir, "print").apply { mkdirs() }.resolve(file).also { target ->
            assets.open("print/$file").use { input -> target.outputStream().use(input::copyTo) }
        }
    }
    val uri = FileProvider.getUriForFile(this, "$packageName.files", copy)
    val send = Intent(Intent.ACTION_SEND)
        .setType(FILE_TYPE)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The clip data gives the read permission to the app that the user selects.
    send.clipData = ClipData.newUri(contentResolver, file, uri)
    startActivity(Intent.createChooser(send, null))
}
