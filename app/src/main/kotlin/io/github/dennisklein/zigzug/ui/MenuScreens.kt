package io.github.dennisklein.zigzug.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import io.github.dennisklein.zigzug.AppModel
import io.github.dennisklein.zigzug.R
import io.github.dennisklein.zigzug.Screen
import io.github.dennisklein.zigzug.game.GameStyle
import io.github.dennisklein.zigzug.game.LeaveTime
import io.github.dennisklein.zigzug.game.Token
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PlayerScreen(model: AppModel, player: Token) {
    val game = model.game ?: return
    val look = player.look
    val seat = model.table.seats[player] ?: 180f
    // The menu is upright for the half of the table where the player sits.
    val turned = seat < 89 || seat > 271
    Box(Modifier.fillMaxSize().background(look.ground).safeDrawingPadding(), Alignment.Center) {
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxSize().rotate(if (turned) 180f else 0f).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(.4f))
            Symbol(player, look.ink, Modifier.width(180.dp))
            Text(playerName(player, model.table.names), style = Title.copy(textAlign = TextAlign.Center), color = look.text)
            Spacer(Modifier.weight(1f))
            when {
                player in game.leaving ->
                    Button(stringResource(R.string.player_stay), kind = ButtonKind.Light) { model.stay(player) }
                game.options.leave == LeaveTime.AfterRound && !game.isStream ->
                    Button(stringResource(R.string.player_out_round), kind = ButtonKind.Light) { model.leave(player) }
                else ->
                    Button(stringResource(R.string.player_out), kind = ButtonKind.Light) { model.leave(player) }
            }
            Button(
                stringResource(if (game.isStream) R.string.player_skip_stream else R.string.player_skip),
                kind = ButtonKind.Light,
                enabled = model.canSkip(player),
            ) { model.skip(player) }
            Button(
                stringResource(R.string.player_next),
                kind = ButtonKind.Light,
                enabled = model.canGoNext(player),
            ) { model.goNext(player) }
            Button(stringResource(R.string.back_to_game), content = White) { model.back() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuScreen(model: AppModel) {
    val game = model.game ?: return
    val style = GameStyle.of(game.options)?.title() ?: stringResource(R.string.style_own)
    val onOff = listOf(true to stringResource(R.string.on), false to stringResource(R.string.off))
    Page(
        if (game.isStream) GameStyle.Stream.title() else stringResource(R.string.round_number, game.round),
        buttons = {
            Button(stringResource(R.string.menu_names), kind = ButtonKind.Outline) { model.show(Screen.Names(inGame = true)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(stringResource(R.string.menu_new_table), Modifier.weight(1f), ButtonKind.Outline) { model.show(Screen.Who) }
                Button(stringResource(R.string.menu_end), Modifier.weight(1f), ButtonKind.Outline) { model.finish() }
            }
            Button(stringResource(R.string.back_to_game)) { model.back() }
        },
    ) {
        val players = game.players.size
        Text(pluralStringResource(R.plurals.menu_status, players, style, players))
        if (game.out.isNotEmpty()) {
            Text(stringResource(R.string.menu_bring_back), Modifier.padding(top = 8.dp), Strong)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                maxItemsInEachRow = 4,
            ) {
                game.out.forEach { player ->
                    Column(
                        Modifier.width(70.dp).clickable(role = Role.Button) { model.bringBack(player) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TokenImage(player, Modifier.fillMaxWidth())
                        Text(playerName(player, model.table.names), style = Label.copy(fontSize = 14.sp), maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Choice(stringResource(R.string.menu_sound), onOff, model.state.sound, Modifier.weight(1f)) { model.setSound(it) }
            Choice(stringResource(R.string.menu_vibration), onOff, model.state.vibration, Modifier.weight(1f)) {
                model.setVibration(it)
            }
        }
    }
}

@Composable
fun ResultScreen(model: AppModel) {
    val game = model.game ?: return
    Page(
        stringResource(R.string.result_title),
        background = Blue,
        content = White,
        centered = true,
        buttons = {
            Button(stringResource(R.string.result_again), kind = ButtonKind.Accent) { model.startGame() }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(stringResource(R.string.turn_undo), Modifier.weight(1f), ButtonKind.Outline, White) { model.undo() }
                Button(stringResource(R.string.start_new_table), Modifier.weight(1f), ButtonKind.Outline, White) {
                    model.show(Screen.Who)
                }
            }
        },
    ) {
        val isBluff = GameStyle.of(game.options) == GameStyle.Bluff
        Text(stringResource(if (isBluff) R.string.result_text_bluff else R.string.result_text), color = White)
        Spacer(Modifier.weight(1f))
        val ranking = game.out + game.players
        ranking.forEachIndexed { index, player ->
            val name = playerName(player, model.table.names)
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val big = index == 0 && ranking.size <= 7
                val large = big && name.length < 10
                val font = Strong.copy(fontSize = if (large) 27.sp else 19.sp, lineHeight = if (large) 31.sp else 23.sp)
                Text("${index + 1}", Modifier.width(28.dp), font, White)
                TokenImage(player, Modifier.width(if (big) 92.dp else if (ranking.size > 7) 46.dp else 60.dp))
                Text(if (player in game.out) name else stringResource(R.string.result_still_in, name), style = font, color = White)
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

enum class Slicer { Bambu, Prusa, Other }

/** The print files in the assets. The STL file has no test token, because it has each single token. */
private fun printFile(slicer: Slicer, test: Boolean) = when (slicer) {
    Slicer.Bambu -> if (test) "test-bambu-orca.3mf" else "tokens-bambu-orca.3mf"
    Slicer.Prusa -> if (test) "test-prusaslicer.3mf" else "tokens-prusaslicer.3mf"
    Slicer.Other -> "tokens-stl.zip"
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
    send.clipData = android.content.ClipData.newUri(contentResolver, file, uri)
    startActivity(Intent.createChooser(send, null))
}

@Composable
fun PrintScreen(model: AppModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var slicer by rememberSaveable { mutableStateOf(Slicer.Bambu) }
    var test by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    val file = printFile(slicer, test)
    val save = rememberLauncherForActivityResult(remember { SaveInDownloads() }) { target ->
        if (target != null) scope.launch {
            message = if (context.save(file, target)) R.string.print_saved else R.string.print_failed
        }
    }

    Page(
        stringResource(R.string.print_title),
        background = Blue,
        content = White,
        buttons = {
            message?.let {
                Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Strong, White)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(stringResource(R.string.print_share), Modifier.weight(1f), ButtonKind.Outline, White) {
                    scope.launch { context.share(file) }
                }
                Button(stringResource(R.string.print_save), Modifier.weight(1f), ButtonKind.Accent) { save.launch(file) }
            }
            Button(stringResource(R.string.back), kind = ButtonKind.Outline, content = White) { model.back() }
        },
    ) {
        Text(stringResource(R.string.print_text), color = White)
        Box(Modifier.padding(horizontal = 8.dp)) {
            TokenGrid(columns = 4, spacing = 16.dp) { token ->
                val included = slicer == Slicer.Other || !test || token == Token.Duck
                TokenImage(token, Modifier.alpha(if (included) 1f else .2f))
            }
        }
        Choice(
            stringResource(R.string.print_slicer),
            listOf(
                Slicer.Bambu to stringResource(R.string.print_slicer_bambu),
                Slicer.Prusa to stringResource(R.string.print_slicer_prusa),
                Slicer.Other to stringResource(R.string.print_slicer_other),
            ),
            slicer,
            accent = Black,
            labelColor = White,
        ) { slicer = it; message = null }
        if (slicer == Slicer.Other) {
            Text(stringResource(R.string.print_zip), color = White)
        } else {
            Choice(
                stringResource(R.string.print_tokens),
                listOf(false to stringResource(R.string.print_all), true to stringResource(R.string.print_test)),
                test,
                accent = Black,
                labelColor = White,
            ) { test = it; message = null }
        }
        Text(stringResource(R.string.print_filaments), style = Label, color = White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(R.string.color_black to Black, R.string.color_white to White, R.string.color_orange to Orange, R.string.color_blue to Blue)
                .forEachIndexed { index, (name, color) ->
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.weight(1f).clip(shape).background(color).border(1.5.dp, White, shape).heightIn(min = 38.dp),
                        Alignment.Center,
                    ) {
                        Text(
                            "${index + 1} ${stringResource(name)}",
                            style = Label.copy(fontSize = 13.sp),
                            color = if (color == White || color == Orange) Black else White,
                            maxLines = 1,
                        )
                    }
                }
        }
        val plate = if (slicer == Slicer.Other || !test) " " + stringResource(R.string.print_plate) else ""
        Text(stringResource(R.string.print_settings) + plate, style = Body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = White)
    }
}
