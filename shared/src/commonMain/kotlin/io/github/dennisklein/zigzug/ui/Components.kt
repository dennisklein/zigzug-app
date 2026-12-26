package io.github.dennisklein.zigzug.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Body,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) = BasicText(text, modifier, style.merge(color = color), overflow = TextOverflow.Ellipsis, maxLines = maxLines)

// The token outlines from the design, in mm. The straight edge points to the owner.
private const val TOKEN_WIDTH = 50f
private const val TOKEN_HEIGHT = 45f
const val TOKEN_RATIO = TOKEN_WIDTH / TOKEN_HEIGHT
private val body = PathParser().parsePathString("M10 45A25 25 0 1 1 40 45Z").toPath()
private val face = PathParser().parsePathString("M10.7 43.8A23.8 23.8 0 1 1 39.3 43.8Z").toPath()
private val ring = PathParser().parsePathString("M11.8 41.9A21.4 21.4 0 1 1 38.2 41.9Z").toPath()

/** A token, the same as the printed one: color face up, or turned over with the black back up. */
@Composable
fun TokenImage(token: Token, modifier: Modifier = Modifier, turnedOver: Boolean = false) {
    val symbol = painterResource(token.look.symbol)
    Spacer(
        modifier.aspectRatio(TOKEN_RATIO).drawWithCache {
            val unit = size.width / TOKEN_WIDTH
            val bodyShape = body.scaled(unit)
            val faceShape = face.scaled(unit)
            val ringShape = ring.scaled(unit)
            val symbolColor = ColorFilter.tint(if (turnedOver) Muted else token.look.ink)
            onDrawBehind {
                drawPath(bodyShape, Black)
                if (turnedOver) {
                    drawPath(bodyShape, Muted, style = Stroke(.6f * unit))
                } else {
                    drawPath(faceShape, token.look.ground)
                    drawPath(ringShape, token.look.ink, style = Stroke(1.5f * unit))
                }
                translate(8 * unit, 6 * unit) {
                    with(symbol) { draw(Size(34 * unit, 34 * unit), colorFilter = symbolColor) }
                }
            }
        },
    )
}

/** Android 8 shows blurred shapes if the canvas is scaled. Thus the path itself gets the final size. */
fun Path.scaled(factor: Float): Path = Path().also {
    it.addPath(this)
    it.transform(Matrix().apply { scale(factor, factor) })
}

@Composable
fun Symbol(token: Token, color: Color, modifier: Modifier = Modifier) = Image(
    painterResource(token.look.symbol),
    contentDescription = null,
    modifier = modifier.aspectRatio(1f),
    colorFilter = ColorFilter.tint(color),
)

enum class ButtonKind { Dark, Light, Outline, Accent }

@Composable
fun Button(
    text: String,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Dark,
    content: Color = Black,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val (background, foreground, border) = when (kind) {
        ButtonKind.Dark -> Triple(Black, White, if (content == Black) Color.Transparent else White)
        ButtonKind.Light -> Triple(White, Black, Black)
        ButtonKind.Outline -> Triple(Color.Transparent, content, content)
        ButtonKind.Accent -> Triple(Orange, Black, Color.Transparent)
    }
    Box(
        modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else .3f)
            .clip(shape)
            .background(background)
            .border(BorderStroke(2.5.dp, border), shape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 58.dp)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Strong.copy(fontSize = 19.sp, lineHeight = 23.sp, textAlign = TextAlign.Center), color = foreground)
    }
}

/** A circle with an [icon] of 24 x 24 units. */
@Composable
fun RoundButton(
    label: StringResource,
    icon: Path,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val description = stringResource(label)
    Box(
        modifier
            .alpha(if (enabled) 1f else .35f)
            .size(size)
            .clip(CircleShape)
            .background(White)
            .border(2.5.dp, Black, CircleShape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(size * (30f / 54))) {
            val unit = this.size.width / 24
            drawPath(icon.scaled(unit), Black, style = Stroke(3 * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private val BACK_ICON = PathParser().parsePathString("M20 12H4M10 6 4 12l6 6").toPath()

/** Shows nothing if the phone has a back key. */
@Composable
fun BackButton(modifier: Modifier = Modifier, size: Dp = 54.dp, onClick: () -> Unit) {
    if (!hasBackKey) RoundButton(Res.string.back, BACK_ICON, modifier, size, onClick = onClick)
}

/** One of several values. [accent] is the color of the selected value. */
@Composable
fun <T> Choice(
    label: String,
    values: List<Pair<T, String>>,
    selected: T?,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    accent: Color = Blue,
    labelColor: Color = Black,
    onSelect: (T) -> Unit,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Text(label, Modifier.alpha(if (values.any { enabled(it.first) }) 1f else .4f), style = Label, color = labelColor)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Soft)
            .selectableGroup(),
    ) {
        for ((value, name) in values) {
            val active = enabled(value)
            val on = value == selected && active
            Box(
                Modifier
                    .weight(1f)
                    .selectable(on, active, Role.RadioButton) { onSelect(value) }
                    .background(if (on) accent else Color.Transparent)
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    name,
                    Modifier.alpha(if (active) 1f else .35f),
                    style = (if (on) Strong else Body).copy(fontSize = 14.sp, lineHeight = 17.sp, textAlign = TextAlign.Center),
                    color = if (on) White else Black,
                )
            }
        }
    }
}

/**
 * A screen with a title, content that scrolls if necessary, and buttons that always stay visible.
 *
 * @param onBack for a screen that has no other button to go back
 */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    background: Color = White,
    content: Color = Black,
    centered: Boolean = false,
    onBack: (() -> Unit)? = null,
    buttons: @Composable ColumnScope.() -> Unit,
    body: @Composable ColumnScope.() -> Unit,
) = Box(Modifier.fillMaxSize().background(background).safeDrawingPadding(), Alignment.TopCenter) {
    Column(
        modifier.widthIn(max = 480.dp).fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onBack != null) BackButton(size = 44.dp, onClick = onBack)
            Text(title, Modifier.semantics { heading() }, style = Title, color = content)
        }
        BoxWithMinHeight(Modifier.weight(1f)) { minHeight ->
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = minHeight),
                verticalArrangement = Arrangement.spacedBy(12.dp, if (centered) Alignment.CenterVertically else Alignment.Top),
                content = body,
            )
        }
        buttons()
    }
}

@Composable
private fun BoxWithMinHeight(modifier: Modifier, content: @Composable (Dp) -> Unit) =
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) { content(maxHeight) }

@Composable
fun tokenName(token: Token): String = stringResource(token.look.name)

/** The name of the player, or the name of the symbol for a player without a name. */
@Composable
fun playerName(token: Token, names: Map<Token, String>): String = names[token]?.trim() ?: tokenName(token)

/**
 * Puts a label [gap] above its parent and centers it, also if the label is wider than the parent.
 * The parent does not change its size.
 */
fun Modifier.unboundedLabel(maxWidth: Dp, gap: Dp) = layout { measurable, _ ->
    val label = measurable.measure(Constraints(maxWidth = maxWidth.roundToPx()))
    layout(0, 0) { label.place(-label.width / 2, -label.height - gap.roundToPx()) }
}
