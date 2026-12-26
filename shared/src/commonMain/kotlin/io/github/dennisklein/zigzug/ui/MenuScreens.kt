package io.github.dennisklein.zigzug.ui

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dennisklein.zigzug.AppModel
import io.github.dennisklein.zigzug.Screen
import io.github.dennisklein.zigzug.game.GameStyle
import io.github.dennisklein.zigzug.game.LeaveTime
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
                    Button(stringResource(Res.string.player_stay), kind = ButtonKind.Light) { model.stay(player) }
                game.options.leave == LeaveTime.AfterRound && !game.isStream ->
                    Button(stringResource(Res.string.player_out_round), kind = ButtonKind.Light) { model.leave(player) }
                else ->
                    Button(stringResource(Res.string.player_out), kind = ButtonKind.Light) { model.leave(player) }
            }
            Button(
                stringResource(if (game.isStream) Res.string.player_skip_stream else Res.string.player_skip),
                kind = ButtonKind.Light,
                enabled = model.canSkip(player),
            ) { model.skip(player) }
            Button(
                stringResource(Res.string.player_next),
                kind = ButtonKind.Light,
                enabled = model.canGoNext(player),
            ) { model.goNext(player) }
            Button(stringResource(Res.string.back_to_game), content = White) { model.back() }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MenuScreen(model: AppModel) {
    val game = model.game ?: return
    val style = GameStyle.of(game.options)?.title() ?: stringResource(Res.string.style_own)
    val onOff = listOf(true to stringResource(Res.string.on), false to stringResource(Res.string.off))
    Page(
        if (game.isStream) GameStyle.Stream.title() else stringResource(Res.string.round_number, game.round),
        buttons = {
            Button(stringResource(Res.string.menu_names), kind = ButtonKind.Outline) { model.show(Screen.Names(inGame = true)) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(stringResource(Res.string.menu_new_table), Modifier.weight(1f), ButtonKind.Outline) { model.show(Screen.Who) }
                Button(stringResource(Res.string.menu_end), Modifier.weight(1f), ButtonKind.Outline) { model.finish() }
            }
            Button(stringResource(Res.string.back_to_game)) { model.back() }
        },
    ) {
        val players = game.players.size
        Text(pluralStringResource(Res.plurals.menu_status, players, style, players))
        if (game.out.isNotEmpty()) {
            Text(stringResource(Res.string.menu_bring_back), Modifier.padding(top = 8.dp), Strong)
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
            Choice(stringResource(Res.string.menu_sound), onOff, model.state.sound, Modifier.weight(1f)) { model.setSound(it) }
            Choice(stringResource(Res.string.menu_vibration), onOff, model.state.vibration, Modifier.weight(1f)) {
                model.setVibration(it)
            }
        }
    }
}

@Composable
fun ResultScreen(model: AppModel) {
    val game = model.game ?: return
    Page(
        stringResource(Res.string.result_title),
        background = Blue,
        content = White,
        centered = true,
        buttons = {
            Button(stringResource(Res.string.result_again), kind = ButtonKind.Accent) { model.startGame() }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(stringResource(Res.string.turn_undo), Modifier.weight(1f), ButtonKind.Outline, White) { model.undo() }
                Button(stringResource(Res.string.start_new_table), Modifier.weight(1f), ButtonKind.Outline, White) {
                    model.show(Screen.Who)
                }
            }
        },
    ) {
        val isBluff = GameStyle.of(game.options) == GameStyle.Bluff
        Text(stringResource(if (isBluff) Res.string.result_text_bluff else Res.string.result_text), color = White)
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
                Text(if (player in game.out) name else stringResource(Res.string.result_still_in, name), style = font, color = White)
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

enum class Slicer { Bambu, Prusa, Other }

/** The names of the files in tokens/print. The STL file has no test token, because it has each single token. */
private fun printFile(slicer: Slicer, test: Boolean) = when (slicer) {
    Slicer.Bambu -> if (test) "test-bambu-orca.3mf" else "tokens-bambu-orca.3mf"
    Slicer.Prusa -> if (test) "test-prusaslicer.3mf" else "tokens-prusaslicer.3mf"
    Slicer.Other -> "tokens-stl.zip"
}

@Composable
fun PrintScreen(model: AppModel) {
    var slicer by rememberSaveable { mutableStateOf(Slicer.Bambu) }
    var test by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf<StringResource?>(null) }
    val file = rememberPrintFile(printFile(slicer, test)) { saved ->
        message = if (saved) Res.string.print_saved else Res.string.print_failed
    }

    Page(
        stringResource(Res.string.print_title),
        background = Blue,
        content = White,
        buttons = {
            message?.let {
                Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, Strong, White)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(stringResource(Res.string.print_share), Modifier.weight(1f), ButtonKind.Outline, White) { file.share() }
                Button(stringResource(Res.string.print_save), Modifier.weight(1f), ButtonKind.Accent) { file.save() }
            }
            Button(stringResource(Res.string.back), kind = ButtonKind.Outline, content = White) { model.back() }
        },
    ) {
        Text(stringResource(Res.string.print_text), color = White)
        Box(Modifier.padding(horizontal = 8.dp)) {
            TokenGrid(columns = 4, spacing = 16.dp) { token ->
                val included = slicer == Slicer.Other || !test || token == Token.Duck
                TokenImage(token, Modifier.alpha(if (included) 1f else .2f))
            }
        }
        Choice(
            stringResource(Res.string.print_slicer),
            listOf(
                Slicer.Bambu to stringResource(Res.string.print_slicer_bambu),
                Slicer.Prusa to stringResource(Res.string.print_slicer_prusa),
                Slicer.Other to stringResource(Res.string.print_slicer_other),
            ),
            slicer,
            accent = Black,
            labelColor = White,
        ) { slicer = it; message = null }
        if (slicer == Slicer.Other) {
            Text(stringResource(Res.string.print_zip), color = White)
        } else {
            Choice(
                stringResource(Res.string.print_tokens),
                listOf(false to stringResource(Res.string.print_all), true to stringResource(Res.string.print_test)),
                test,
                accent = Black,
                labelColor = White,
            ) { test = it; message = null }
        }
        Text(stringResource(Res.string.print_filaments), style = Label, color = White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Res.string.color_black to Black, Res.string.color_white to White, Res.string.color_orange to Orange, Res.string.color_blue to Blue)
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
        val plate = if (slicer == Slicer.Other || !test) " " + stringResource(Res.string.print_plate) else ""
        Text(stringResource(Res.string.print_settings) + plate, style = Body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = White)
    }
}
