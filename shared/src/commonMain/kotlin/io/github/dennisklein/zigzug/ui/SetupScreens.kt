package io.github.dennisklein.zigzug.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dennisklein.zigzug.AppModel
import io.github.dennisklein.zigzug.Screen
import io.github.dennisklein.zigzug.game.Form
import io.github.dennisklein.zigzug.game.GameEnd
import io.github.dennisklein.zigzug.game.GameStyle
import io.github.dennisklein.zigzug.game.LeaveTime
import io.github.dennisklein.zigzug.game.Mix
import io.github.dennisklein.zigzug.game.Preview
import io.github.dennisklein.zigzug.game.Table
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun StartScreen(model: AppModel) = Box(Modifier.fillMaxSize().background(Orange).safeDrawingPadding(), Alignment.Center) {
    Column(
        Modifier.widthIn(max = 480.dp).fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val players = model.table.players.size
        val hasTable = players >= Table.MIN_PLAYERS
        Spacer(Modifier.weight(1f))
        TokenImage(Token.Bolt, Modifier.width(196.dp))
        Text(
            stringResource(Res.string.app_name),
            style = Title.copy(fontSize = 68.sp, lineHeight = 72.sp, letterSpacing = (-2).sp),
        )
        Text(stringResource(Res.string.start_tagline), style = Body.copy(fontSize = 18.sp, textAlign = TextAlign.Center))
        Spacer(Modifier.weight(1f))
        if (model.canContinue) {
            Button(stringResource(Res.string.start_continue)) { model.beginRound() }
        }
        if (hasTable) {
            Button(
                pluralStringResource(Res.plurals.start_same_table, players, players),
                kind = if (model.canContinue) ButtonKind.Outline else ButtonKind.Dark,
            ) { model.startGame() }
        }
        Button(
            stringResource(Res.string.start_new_table),
            kind = if (hasTable) ButtonKind.Outline else ButtonKind.Dark,
        ) { model.show(Screen.Who) }
        TextLink(stringResource(Res.string.start_print)) { model.show(Screen.Print(Screen.Start)) }
    }
}

@Composable
private fun TextLink(text: String, onClick: () -> Unit) = Box(
    Modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 12.dp),
    Alignment.Center,
) {
    Text(text, style = Strong.copy(textDecoration = TextDecoration.Underline))
}

@Composable
fun WhoScreen(model: AppModel) = Page(
    stringResource(Res.string.who_title),
    centered = true,
    onBack = model::back,
    buttons = {
        val players = model.table.players.size
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(stringResource(Res.string.who_print), Modifier.weight(1f), ButtonKind.Outline) {
                model.show(Screen.Print(Screen.Who))
            }
            Button(stringResource(Res.string.who_names), Modifier.weight(1f), ButtonKind.Outline) { model.openNames() }
        }
        Button(
            if (players < Table.MIN_PLAYERS) stringResource(Res.string.who_too_few)
            else pluralStringResource(Res.plurals.who_continue, players, players),
            enabled = players >= Table.MIN_PLAYERS,
        ) { model.show(Screen.Seats(0)) }
    },
) {
    Text(stringResource(Res.string.who_text))
    Spacer(Modifier.weight(1f))
    TokenGrid(columns = 4, spacing = 12.dp) { token ->
        val selected = token in model.table.players
        Column(
            Modifier
                .toggleable(selected, role = Role.Checkbox) { model.editTable { it.toggle(token) } }
                .alpha(if (selected) 1f else .28f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TokenImage(token, Modifier.fillMaxWidth())
            Text(playerName(token, model.table.names), style = Label.copy(fontSize = 14.sp), maxLines = 1)
        }
    }
    Spacer(Modifier.weight(1f))
}

@Composable
fun TokenGrid(columns: Int, spacing: androidx.compose.ui.unit.Dp, cell: @Composable (Token) -> Unit) =
    Column(verticalArrangement = Arrangement.spacedBy(spacing * .8f)) {
        Token.entries.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                row.forEach { Box(Modifier.weight(1f)) { cell(it) } }
            }
        }
    }

@Composable
fun NamesScreen(model: AppModel, inGame: Boolean) = Page(
    stringResource(Res.string.names_title),
    modifier = Modifier.imePadding(),
    onBack = if (inGame) null else model::back,
    buttons = {
        if (inGame) {
            Button(stringResource(Res.string.back_to_game)) { model.back() }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (model.table.players.size < Token.entries.size) {
                    Button(stringResource(Res.string.names_add), Modifier.weight(1f), ButtonKind.Outline) {
                        model.editTable(Table::addPlayer)
                    }
                }
                Button(stringResource(Res.string.continue_button), Modifier.weight(1f)) { model.show(Screen.Seats(0)) }
            }
        }
    },
) {
    Text(stringResource(Res.string.names_text))
    model.table.players.forEach { token ->
        key(token) { NameField(model, token, isLast = token == model.table.players.last()) }
    }
}

@Composable
private fun NameField(model: AppModel, token: Token, isLast: Boolean) {
    val symbolName = tokenName(token)
    val description = stringResource(Res.string.names_field, symbolName)
    val field = rememberTextFieldState(model.table.names[token].orEmpty())
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }.collect { text -> model.editTable { it.rename(token, text) } }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TokenImage(token, Modifier.width(48.dp))
        BasicTextField(
            field,
            Modifier.weight(1f).semantics { contentDescription = description },
            inputTransformation = InputTransformation.maxLengthTrim(Table.MAX_NAME_LENGTH),
            textStyle = Label.copy(fontSize = 18.sp, lineHeight = 22.sp, color = Black),
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next,
            ),
            decorator = { innerField ->
                Box(
                    Modifier.border(2.dp, Black, RoundedCornerShape(11.dp)).heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    Alignment.CenterStart,
                ) {
                    if (field.text.isEmpty()) Text(symbolName, style = Label.copy(fontSize = 18.sp), color = Muted)
                    innerField()
                }
            },
        )
    }
}

@Composable
fun SeatsScreen(model: AppModel, index: Int) = BoxWithConstraints(
    Modifier.fillMaxSize().background(Black).displayCutoutPadding(),
) {
    val map = remember(maxWidth, maxHeight) { SeatMap(Size(maxWidth.value, maxHeight.value)) }
    val table = model.table
    val player = table.players.getOrNull(index)
    val seated = table.players.take(index)
    Box(
        Modifier.fillMaxSize().pointerInput(index) {
            detectTapGestures { tap ->
                val point = Offset(tap.x.toDp().value, tap.y.toDp().value)
                // The direction of a tap near the center is not clear.
                if (map.distanceFromCenter(point) > 100) model.placeSeat(map.direction(point))
            }
        },
    )
    val places = map.places(seated.associateWith { table.seats[it] ?: 0f })
    places.forEach { (token, place) ->
        EdgeToken(token, place, table.seats[token] ?: 0f, table.names[token], White, players = table.players.size)
    }
    BackButton(Modifier.align(AbsoluteAlignment.TopLeft).padding(12.dp), onClick = model::back)
    Column(
        Modifier.align(Alignment.Center).width(212.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val center = TextAlign.Center
        if (player != null) TokenImage(player, Modifier.width(150.dp).padding(bottom = 14.dp))
        Text(
            if (player == null) stringResource(Res.string.seats_done)
            else stringResource(Res.string.seats_question, playerName(player, table.names)),
            style = Title.copy(fontSize = 28.sp, lineHeight = 31.sp, textAlign = center),
            color = White,
        )
        Text(
            stringResource(if (player == null) Res.string.seats_done_hint else Res.string.seats_hint),
            Modifier.padding(top = 10.dp, bottom = 18.dp),
            style = Body.copy(textAlign = center),
            color = White,
        )
        if (player == null) {
            Button(stringResource(Res.string.continue_button), kind = ButtonKind.Accent) { model.show(Screen.Style) }
            Spacer(Modifier.height(10.dp))
            Button(stringResource(Res.string.seats_again), kind = ButtonKind.Outline, content = White) {
                model.show(Screen.Seats(0))
            }
        } else {
            Button(stringResource(Res.string.seats_even), kind = ButtonKind.Outline, content = White) {
                model.placeAllSeats(map.spreadEvenly(table.players))
            }
        }
    }
}

/** A token at the screen edge, upright for its player. The label is on the side of the screen center. */
@Composable
fun EdgeToken(
    token: Token,
    place: Offset,
    seat: Float,
    label: String?,
    labelColor: Color,
    players: Int,
    modifier: Modifier = Modifier,
    labelGap: Float = 7f,
    image: @Composable () -> Unit = { TokenImage(token, Modifier.fillMaxSize()) },
) = Box(
    Modifier
        .absoluteOffset((place.x - EDGE_WIDTH / 2).dp, (place.y - EDGE_HEIGHT / 2).dp)
        .size(EDGE_WIDTH.dp, EDGE_HEIGHT.dp)
        .rotate(seat - 180)
        .then(modifier),
) {
    image()
    if (label != null) {
        val width = if (players > 8) 78.dp else 118.dp
        Text(
            label,
            Modifier.align(Alignment.TopCenter).unboundedLabel(width, labelGap.dp),
            style = Strong.copy(fontSize = 15.sp, lineHeight = 18.sp, textAlign = TextAlign.Center),
            color = labelColor,
            maxLines = 1,
        )
    }
}

const val EDGE_WIDTH = 60f
const val EDGE_HEIGHT = 54f

@Composable
fun GameStyle.title(): String = stringResource(
    when (this) {
        GameStyle.SeatOrder -> Res.string.style_seat
        GameStyle.Drift -> Res.string.style_drift
        GameStyle.Bluff -> Res.string.style_bluff
        GameStyle.Strategy -> Res.string.style_strategy
        GameStyle.Storm -> Res.string.style_storm
        GameStyle.Stream -> Res.string.style_stream
    },
)

@Composable
private fun GameStyle.text(): String = stringResource(
    when (this) {
        GameStyle.SeatOrder -> Res.string.style_seat_text
        GameStyle.Drift -> Res.string.style_drift_text
        GameStyle.Bluff -> Res.string.style_bluff_text
        GameStyle.Strategy -> Res.string.style_strategy_text
        GameStyle.Storm -> Res.string.style_storm_text
        GameStyle.Stream -> Res.string.style_stream_text
    },
)

@Composable
fun StyleScreen(model: AppModel) = Page(
    stringResource(Res.string.style_title),
    onBack = model::back,
    buttons = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(stringResource(Res.string.style_adjust), Modifier.weight(1f), ButtonKind.Outline) { model.show(Screen.Adjust) }
            Button(stringResource(Res.string.style_start), Modifier.weight(1f)) { model.startGame() }
        }
    },
) {
    val current = GameStyle.of(model.table.options)
    GameStyle.entries.forEach { style ->
        val on = style == current
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .selectable(on, role = Role.RadioButton) { model.setOptions(style::applyTo) }
                .background(if (on) Blue else Soft)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StylePicture(style, if (on) White else Black)
            Column {
                Text(style.title(), style = Strong.copy(fontSize = 18.sp), color = if (on) White else Black)
                Text(style.text(), style = Body.copy(fontSize = 14.sp, lineHeight = 18.sp), color = if (on) White else Black)
            }
        }
    }
}

/** For each player, the places in four rounds. The orange line is one player. */
private val stylePlaces = mapOf(
    GameStyle.SeatOrder to listOf("0000", "1111", "2222"),
    GameStyle.Drift to listOf("0110", "1001", "2222"),
    GameStyle.Bluff to listOf("0120", "1201", "2012"),
    GameStyle.Strategy to listOf("0212", "1020", "2101"),
    GameStyle.Storm to listOf("0202", "1120", "2011"),
    GameStyle.Stream to listOf("0210"),
)

@Composable
private fun StylePicture(style: GameStyle, color: Color) = Canvas(Modifier.size(58.dp, 39.dp)) {
    val unit = size.width / 60
    stylePlaces.getValue(style).withIndex().reversed().forEach { (player, places) ->
        val path = Path()
        places.forEachIndexed { round, place ->
            val x = (5 + round * 16.6f) * unit
            val y = (6 + place.digitToInt() * 14) * unit
            if (round == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val dots = if (style == GameStyle.Stream) PathEffect.dashPathEffect(floatArrayOf(unit, 8 * unit)) else null
        drawPath(
            path,
            if (player == 0) Orange else color,
            style = Stroke(4 * unit, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dots),
        )
    }
}

@Composable
fun AdjustScreen(model: AppModel) = Page(
    stringResource(Res.string.adjust_title),
    buttons = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(stringResource(Res.string.adjust_styles), Modifier.weight(1f), ButtonKind.Outline) { model.show(Screen.Style) }
            Button(stringResource(Res.string.style_start), Modifier.weight(1f)) { model.startGame() }
        }
    },
) {
    val options = model.table.options
    val rounds = options.form == Form.Rounds
    val mixed = rounds && options.mix != Mix.Same
    val onOff = listOf(false to stringResource(Res.string.off), true to stringResource(Res.string.on))

    Choice(
        stringResource(Res.string.adjust_form),
        listOf(
            Form.Rounds to stringResource(Res.string.adjust_form_rounds),
            Form.Stream to stringResource(Res.string.adjust_form_stream),
        ),
        options.form,
    ) { form ->
        model.setOptions {
            // Without rounds, there is no full round to show.
            val preview = if (form == Form.Stream && it.preview == Preview.Round) Preview.Next else it.preview
            it.copy(form = form, preview = preview)
        }
    }
    Choice(
        stringResource(Res.string.adjust_mix),
        listOf(
            Mix.Same to stringResource(Res.string.adjust_mix_same),
            Mix.Stir to stringResource(Res.string.adjust_mix_stir),
            Mix.Shake to stringResource(Res.string.adjust_mix_shake),
            Mix.Storm to stringResource(Res.string.adjust_mix_storm),
        ),
        options.mix,
    ) { mix -> model.setOptions { it.copy(mix = mix) } }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Choice(
            stringResource(Res.string.adjust_fair_start), onOff, options.fairStart, Modifier.weight(1f), { mixed },
        ) { on -> model.setOptions { it.copy(fairStart = on) } }
        Choice(
            stringResource(Res.string.adjust_new_neighbors), onOff, options.newNeighbors, Modifier.weight(1f), { mixed },
        ) { on -> model.setOptions { it.copy(newNeighbors = on) } }
    }
    Choice(
        stringResource(Res.string.adjust_preview),
        listOf(
            Preview.Round to stringResource(Res.string.adjust_preview_round),
            Preview.Next to stringResource(Res.string.adjust_preview_next),
            Preview.None to stringResource(Res.string.adjust_preview_none),
        ),
        options.preview,
        enabled = { rounds || it != Preview.Round },
    ) { preview -> model.setOptions { it.copy(preview = preview) } }
    Choice(
        stringResource(Res.string.adjust_after_round),
        listOf(false to stringResource(Res.string.adjust_go_on), true to stringResource(Res.string.adjust_pause)),
        options.pause,
        enabled = { rounds },
    ) { pause -> model.setOptions { it.copy(pause = pause) } }
    Choice(
        stringResource(Res.string.adjust_leave),
        listOf(
            LeaveTime.Now to stringResource(Res.string.adjust_leave_now),
            LeaveTime.AfterRound to stringResource(Res.string.adjust_leave_round),
        ),
        options.leave,
        enabled = { rounds },
    ) { leave -> model.setOptions { it.copy(leave = leave) } }
    Choice(
        stringResource(Res.string.adjust_end),
        listOf(
            GameEnd.OneLeft to stringResource(Res.string.adjust_end_left),
            GameEnd.OneOut to stringResource(Res.string.adjust_end_out),
        ),
        options.end,
    ) { end -> model.setOptions { it.copy(end = end) } }
}
