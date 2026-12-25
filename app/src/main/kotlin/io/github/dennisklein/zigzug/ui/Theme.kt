package io.github.dennisklein.zigzug.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.dennisklein.zigzug.R
import io.github.dennisklein.zigzug.game.Token

val White = Color(0xFFFFFFFF)
val Orange = Color(0xFFFF6A13)
val Blue = Color(0xFF0056B8)
val Black = Color(0xFF0A0A0C)
val Soft = Color(0xFFECECE8)
val Muted = Color(0xFF6A6A72)

class TokenLook(
    @param:StringRes val name: Int,
    @param:DrawableRes val symbol: Int,
    val ground: Color,
    val ink: Color,
) {
    /** The text color with the higher contrast on the ground. */
    val text: Color get() = if (ground == White || ground == Orange) Black else White
}

private val looks = mapOf(
    Token.Anchor to TokenLook(R.string.token_anchor, R.drawable.symbol_anchor, White, Blue),
    Token.Bolt to TokenLook(R.string.token_bolt, R.drawable.symbol_bolt, White, Orange),
    Token.Cactus to TokenLook(R.string.token_cactus, R.drawable.symbol_cactus, Orange, Black),
    Token.Duck to TokenLook(R.string.token_duck, R.drawable.symbol_duck, Blue, Orange),
    Token.Fish to TokenLook(R.string.token_fish, R.drawable.symbol_fish, Blue, White),
    Token.House to TokenLook(R.string.token_house, R.drawable.symbol_house, Orange, White),
    Token.Key to TokenLook(R.string.token_key, R.drawable.symbol_key, Orange, Blue),
    Token.Moon to TokenLook(R.string.token_moon, R.drawable.symbol_moon, Black, White),
    Token.Paw to TokenLook(R.string.token_paw, R.drawable.symbol_paw, Blue, Black),
    Token.Rocket to TokenLook(R.string.token_rocket, R.drawable.symbol_rocket, Black, Blue),
    Token.Sun to TokenLook(R.string.token_sun, R.drawable.symbol_sun, Black, Orange),
    Token.Umbrella to TokenLook(R.string.token_umbrella, R.drawable.symbol_umbrella, White, Black),
)

val Token.look: TokenLook get() = looks.getValue(this)

@OptIn(ExperimentalTextApi::class)
private fun rubik(weight: FontWeight) =
    Font(R.font.rubik, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

private val Rubik = FontFamily(
    rubik(FontWeight.Normal),
    rubik(FontWeight.Medium),
    rubik(FontWeight.Bold),
    rubik(FontWeight.Black),
)

val Body = TextStyle(fontFamily = Rubik, fontSize = 16.sp, lineHeight = 21.sp)
val Strong = Body.copy(fontWeight = FontWeight.Bold)
val Label = Body.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 19.sp)
val Title = Body.copy(fontWeight = FontWeight.Black, fontSize = 33.sp, lineHeight = 35.sp, letterSpacing = (-0.3).sp)

/**
 * The design is for 360 x 780 units. One unit becomes larger or smaller, so that the design fills
 * each phone. The font size setting of the user has an effect up to a limit, because the layout
 * must stay readable from all sides of the table.
 */
@Composable
fun DesignScale(maxFontScale: Float, content: @Composable () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val unit = minOf(width / 360f, height / 700f)
        val fontScale = LocalDensity.current.fontScale.coerceIn(1f, maxFontScale)
        CompositionLocalProvider(LocalDensity provides Density(unit, fontScale)) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}
