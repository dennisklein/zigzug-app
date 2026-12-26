package io.github.dennisklein.zigzug.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.StringResource

val White = Color(0xFFFFFFFF)
val Orange = Color(0xFFFF6A13)
val Blue = Color(0xFF0056B8)
val Black = Color(0xFF0A0A0C)
val Soft = Color(0xFFECECE8)
val Muted = Color(0xFF6A6A72)

class TokenLook(
    val name: StringResource,
    val symbol: DrawableResource,
    val ground: Color,
    val ink: Color,
) {
    /** The text color with the higher contrast on the ground. */
    val text: Color get() = if (ground == White || ground == Orange) Black else White
}

private val looks = mapOf(
    Token.Anchor to TokenLook(Res.string.token_anchor, Res.drawable.symbol_anchor, White, Blue),
    Token.Bolt to TokenLook(Res.string.token_bolt, Res.drawable.symbol_bolt, White, Orange),
    Token.Cactus to TokenLook(Res.string.token_cactus, Res.drawable.symbol_cactus, Orange, Black),
    Token.Duck to TokenLook(Res.string.token_duck, Res.drawable.symbol_duck, Blue, Orange),
    Token.Fish to TokenLook(Res.string.token_fish, Res.drawable.symbol_fish, Blue, White),
    Token.House to TokenLook(Res.string.token_house, Res.drawable.symbol_house, Orange, White),
    Token.Key to TokenLook(Res.string.token_key, Res.drawable.symbol_key, Orange, Blue),
    Token.Moon to TokenLook(Res.string.token_moon, Res.drawable.symbol_moon, Black, White),
    Token.Paw to TokenLook(Res.string.token_paw, Res.drawable.symbol_paw, Blue, Black),
    Token.Rocket to TokenLook(Res.string.token_rocket, Res.drawable.symbol_rocket, Black, Blue),
    Token.Sun to TokenLook(Res.string.token_sun, Res.drawable.symbol_sun, Black, Orange),
    Token.Umbrella to TokenLook(Res.string.token_umbrella, Res.drawable.symbol_umbrella, White, Black),
)

val Token.look: TokenLook get() = looks.getValue(this)

private val LocalRubik = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

@Composable
private fun rubik(): FontFamily {
    val fonts = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.Bold, FontWeight.Black).map {
        Font(Res.font.rubik, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    }
    return remember(fonts) { FontFamily(fonts) }
}

val Body: TextStyle
    @Composable @ReadOnlyComposable
    get() = TextStyle(fontFamily = LocalRubik.current, fontSize = 16.sp, lineHeight = 21.sp)
val Strong: TextStyle
    @Composable @ReadOnlyComposable
    get() = Body.copy(fontWeight = FontWeight.Bold)
val Label: TextStyle
    @Composable @ReadOnlyComposable
    get() = Body.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 19.sp)
val Title: TextStyle
    @Composable @ReadOnlyComposable
    get() = Body.copy(fontWeight = FontWeight.Black, fontSize = 33.sp, lineHeight = 35.sp, letterSpacing = (-0.3).sp)

/**
 * The design is for 360 x 780 units. One unit becomes larger or smaller, so that the design fills
 * each phone. The font size setting of the user has an effect up to a limit, because the layout
 * must stay readable from all sides of the table.
 */
@Composable
fun DesignScale(maxFontScale: Float, content: @Composable () -> Unit) {
    val rubik = rubik()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val unit = minOf(width / 360f, height / 700f)
        val fontScale = LocalDensity.current.fontScale.coerceIn(1f, maxFontScale)
        CompositionLocalProvider(LocalDensity provides Density(unit, fontScale), LocalRubik provides rubik) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}
