package io.github.dennisklein.zigzug.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dennisklein.zigzug.AppModel
import io.github.dennisklein.zigzug.Screen
import io.github.dennisklein.zigzug.game.Game
import io.github.dennisklein.zigzug.game.Preview
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.resources.*
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val HOLD_MS = 700
private const val TURN_CHANGE_MS = 320
private const val ROUND_FLIGHT_MS = 1000
private const val ROUND_REVEAL_MS = 1250L
private const val PLAYER_OUT_MS = 400

/** A round reveal or a turn. The old picture stays below the new one during the change. */
private data class Picture(val isRound: Boolean, val game: Game) {
    fun changesTurnFrom(old: Picture) = !isRound &&
        (old.isRound || old.game.active != game.active || old.game.turnCount != game.turnCount)
}

@Composable
fun GameScreen(model: AppModel, isRound: Boolean) {
    val target = Picture(isRound, model.game ?: return)
    var above by remember { mutableStateOf(target) }
    var below by remember { mutableStateOf<Picture?>(null) }
    val reveal = remember { Animatable(1f) }

    LaunchedEffect(target) {
        val old = above
        if (target.changesTurnFrom(old)) {
            reveal.snapTo(0f)
            below = old
            above = target
            reveal.animateTo(1f, tween(TURN_CHANGE_MS, easing = LinearOutSlowInEasing))
        } else {
            above = target
        }
        below = null
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        below?.let { PictureView(model, it, enabled = false) { 1f } }
        val seat = model.table.seats[above.game.active] ?: 180f
        val screen = Size(maxWidth.value, maxHeight.value)
        val start = remember(screen, seat) { SeatMap(screen).places(mapOf(above.game.active to seat)).values.first() }
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                if (reveal.value < 1f) {
                    clip = true
                    shape = CircleReveal(start, reveal.value)
                }
            },
        ) { PictureView(model, above, enabled = below == null) { reveal.value } }
    }
}

/** A circle that grows from [center] (in dp) until it covers the full screen. */
private class CircleReveal(private val center: Offset, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val middle = center * density.density
        val small = EDGE_WIDTH / 2 * density.density
        val full = hypot(maxOf(middle.x, size.width - middle.x), maxOf(middle.y, size.height - middle.y))
        return Outline.Generic(Path().apply { addOval(Rect(middle, small + (full - small) * progress)) })
    }
}

@Composable
private fun PictureView(model: AppModel, picture: Picture, enabled: Boolean, growth: () -> Float) =
    if (picture.isRound) RoundView(model, picture.game) else TurnView(model, picture.game, enabled, growth)

@Composable
private fun TurnView(model: AppModel, game: Game, enabled: Boolean, growth: () -> Float) {
    val active = game.active
    val look = active.look
    val names = model.table.names
    val seats = game.seats.associateWith { model.table.seats[it] ?: 0f }
    val activeName = playerName(active, names)
    val description = stringResource(Res.string.turn_description, activeName)
    val nextTurn = stringResource(Res.string.turn_action)

    BoxWithConstraints(Modifier.fillMaxSize().background(look.ground).displayCutoutPadding()) {
        val map = remember(maxWidth, maxHeight) { SeatMap(Size(maxWidth.value, maxHeight.value)) }
        val places = remember(map, seats) { map.places(seats) }
        val center = Offset(maxWidth.value / 2, maxHeight.value / 2)
        val bigSize = when {
            active in names -> if (game.seats.size > 8) 120f else 150f
            game.players.any { it in names } -> 150f
            else -> 172f
        }
        var held by remember { mutableStateOf<Token?>(null) }

        // One gesture for the full screen: a tap is the next turn, a hold on a symbol is the player menu.
        val currentGame by rememberUpdatedState(game)
        Box(
            Modifier
                .fillMaxSize()
                .semantics {
                    contentDescription = description
                    onClick(nextTurn) { model.advance(); true }
                }
                .pointerInput(places, enabled) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        val point = Offset(down.position.x.toDp().value, down.position.y.toDp().value)
                        held = currentGame.players.find { player ->
                            if (player == currentGame.active) (point - center).getDistance() < bigSize / 2
                            else (point - places.getValue(player)).getDistance() < EDGE_WIDTH / 2 + 6
                        }
                        val slop = 24.dp.toPx()
                        var moved = false
                        suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.awaitUp() {
                            while (true) {
                                val change = awaitPointerEvent().changes.find { it.id == down.id } ?: return
                                if ((change.position - down.position).getDistance() > slop) moved = true
                                if (!change.pressed) return
                                if (moved) held = null
                            }
                        }
                        try {
                            if (held != null) withTimeout(HOLD_MS.toLong()) { awaitUp() } else awaitUp()
                            if (!moved) model.advance()
                        } catch (_: PointerEventTimeoutCancellationException) {
                            val player = held
                            if (player != null) model.show(Screen.Player(player)) else awaitUp()
                        } finally {
                            held = null
                        }
                    }
                },
        )

        val pointer = center + (places.getValue(active) - center) * 1.03f
        Canvas(Modifier.absoluteOffset(pointer.x.dp, pointer.y.dp).rotate(seats.getValue(active) - 180)) {
            val arrow = Path().apply {
                moveTo((-27).dp.toPx(), (-16).dp.toPx())
                lineTo(27.dp.toPx(), (-16).dp.toPx())
                lineTo(0f, 18.dp.toPx())
                close()
            }
            drawPath(arrow, look.ink)
        }

        Column(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    // The token of the new player grows from its place at the edge to the center.
                    val way = (places.getValue(active) - center) * (1 - growth()) * density
                    translationX = way.x
                    translationY = way.y
                    scaleX = .3f + .7f * growth()
                    scaleY = scaleX
                    rotationZ = seats.getValue(active) - 180
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Symbol(active, look.ink, Modifier.size(bigSize.dp))
                if (held == active) HoldRing(Modifier.requiredSize((bigSize + 24).dp), look.text)
            }
            Text(activeName, Modifier.wrapContentWidth(unbounded = true), bigNameStyle(names[active], game.seats.size, bigSize), look.text, 1)
        }

        val preview = game.options.preview
        val coming = game.coming
        for (player in game.players) {
            if (player == active) continue
            val position = coming.indexOf(player)
            val isNext = position == 0 && preview != Preview.None
            val done = !game.isStream && position < 0 && preview != Preview.None
            val name = names[player]?.trim()
            val nextLabel = isNext && preview == Preview.Next
            val label = when {
                nextLabel && name != null -> stringResource(Res.string.turn_next_name, name)
                nextLabel -> stringResource(Res.string.turn_next)
                else -> name
            }
            val menu = stringResource(Res.string.turn_player_menu)
            val playerName = playerName(player, names)
            EdgeToken(
                player, places.getValue(player), seats.getValue(player), label, look.text, game.seats.size,
                Modifier
                    .alpha(if (done) .32f else 1f)
                    .semantics {
                        contentDescription = playerName
                        onLongClick(menu) { model.show(Screen.Player(player)); true }
                    },
                labelGap = if (isNext) 11f else 7f,
            ) {
                if (isNext) NextRing(look.text)
                TokenImage(player, Modifier.fillMaxSize())
                if (held == player) HoldRing(Modifier.align(Alignment.Center).requiredSize(82.dp), look.text)
                if (preview == Preview.Round && position >= 0 && !game.isStream) NumberBadge(position + 1)
            }
        }
        model.justOut?.let { player ->
            if (player in places) LeavingToken(player, places.getValue(player), seats.getValue(player))
        }

        CornerButton(Res.string.turn_undo, Modifier.align(AbsoluteAlignment.TopLeft), UNDO_ICON, model.canUndo) { model.undo() }
        CornerButton(Res.string.turn_menu, Modifier.align(AbsoluteAlignment.BottomRight), MENU_ICON) { model.show(Screen.Menu) }
    }
}

@Composable
private fun bigNameStyle(name: String?, players: Int, symbol: Float): TextStyle {
    val size = if (name == null) symbol * .13f
    else min(48f, (if (players > 8) 120 else 160) / (.62f * name.trim().length))
    return Title.copy(fontSize = size.sp, lineHeight = (size * 1.1f).sp, textAlign = TextAlign.Center)
}

@Composable
private fun BoxScope.NextRing(color: Color) =
    Box(Modifier.align(Alignment.Center).requiredSize(76.dp, 72.dp).border(4.dp, color, CircleShape))

/** Shows that the finger must stay on the symbol. */
@Composable
private fun HoldRing(modifier: Modifier, color: Color) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(HOLD_MS, easing = LinearEasing)) }
    Canvas(modifier) {
        val stroke = 7.dp.toPx()
        drawArc(
            color, -90f, 360 * progress.value, useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun BoxScope.NumberBadge(number: Int) = Box(
    Modifier
        .align(AbsoluteAlignment.TopRight)
        .absoluteOffset(5.dp, (-7).dp)
        .size(24.dp)
        .clip(CircleShape)
        .background(White)
        .border(2.dp, Black, CircleShape),
    Alignment.Center,
) {
    Text(number.toString(), style = Strong.copy(fontSize = 14.sp, lineHeight = 14.sp), color = Black)
}

/** The token turns over to its black back and fades, the same as on the table. */
@Composable
private fun LeavingToken(token: Token, place: Offset, seat: Float) {
    val progress = remember(token) { Animatable(0f) }
    LaunchedEffect(token) { progress.animateTo(1f, tween(PLAYER_OUT_MS)) }
    if (progress.value >= 1f) return
    val turned = progress.value > .4f
    EdgeToken(token, place, seat, null, White, 0) {
        TokenImage(
            token,
            Modifier.fillMaxSize().graphicsLayer {
                rotationY = min(1f, progress.value / .8f) * 180
                scaleX = if (turned) -1f else 1f
                alpha = 1f - maxOf(0f, progress.value - .8f) / .2f
            },
            turnedOver = turned,
        )
    }
}

private val UNDO_ICON = PathParser().parsePathString("M9 4 4 9l5 5M4 9h10a6 6 0 0 1 0 12h-3").toPath()
private val MENU_ICON = PathParser().parsePathString("M4 6h16M4 12h16M4 18h16").toPath()

@Composable
private fun CornerButton(label: StringResource, modifier: Modifier, icon: Path, enabled: Boolean = true, onClick: () -> Unit) {
    val description = stringResource(label)
    Box(
        modifier
            .padding(12.dp)
            .alpha(if (enabled) 1f else .35f)
            .size(54.dp)
            .clip(CircleShape)
            .background(White)
            .border(2.5.dp, Black, CircleShape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(30.dp)) {
            val unit = size.width / 24
            drawPath(icon.scaled(unit), Black, style = Stroke(3 * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private val flight = CubicBezierEasing(.3f, .1f, .2f, 1.2f)

/** All tokens mix in the center and fly to their seats. */
@Composable
private fun RoundView(model: AppModel, game: Game) {
    val pause = game.options.pause
    val names = model.table.names
    val seats = game.seats.associateWith { model.table.seats[it] ?: 0f }
    val progress = remember(game.round) { Animatable(0f) }
    LaunchedEffect(game.round) { progress.animateTo(1f, tween(ROUND_FLIGHT_MS, easing = LinearEasing)) }
    LaunchedEffect(game.round) {
        if (!pause) {
            delay(ROUND_REVEAL_MS)
            if (model.screen == Screen.Round) model.beginRound()
        }
    }
    val start = stringResource(Res.string.round_tap)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Black)
            .clickable(enabled = pause, onClickLabel = start, interactionSource = null, indication = null) {
                if (model.screen == Screen.Round) model.beginRound()
            }
            .displayCutoutPadding(),
    ) {
        val map = remember(maxWidth, maxHeight) { SeatMap(Size(maxWidth.value, maxHeight.value)) }
        val places = remember(map, seats) { map.places(seats) }
        val center = Offset(maxWidth.value / 2, maxHeight.value / 2)
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.round_label), style = Title.copy(fontSize = 30.sp), color = White)
            Text(game.round.toString(), style = Title.copy(fontSize = 150.sp, lineHeight = 150.sp), color = Orange)
            if (pause) Text(start, style = Label.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium), color = White)
        }
        game.order.distinct().forEachIndexed { index, player ->
            // The tokens stay in the center for the first part of the flight.
            val part = ((progress.value - .4f - index * .015f) / .4f).coerceIn(0f, 1f)
            val way = if (progress.value >= 1f) 1f else flight.transform(part)
            val spin = (1 - progress.value.coerceIn(0f, .8f) / .8f) * -260
            val place = center + (places.getValue(player) - center) * way
            EdgeToken(
                player, place, seats.getValue(player) + (spin * 10).roundToInt() / 10f, names[player]?.trim(), White, game.seats.size,
            ) {
                TokenImage(player, Modifier.fillMaxSize())
                if (game.options.preview == Preview.Round) NumberBadge(index + 1)
            }
        }
    }
}
