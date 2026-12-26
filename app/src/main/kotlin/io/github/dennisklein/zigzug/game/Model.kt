package io.github.dennisklein.zigzug.game

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The 12 player tokens. The names are the ids in the design files and in the saved data. */
@Serializable
enum class Token {
    @SerialName("anchor") Anchor,
    @SerialName("bolt") Bolt,
    @SerialName("cactus") Cactus,
    @SerialName("duck") Duck,
    @SerialName("fish") Fish,
    @SerialName("house") House,
    @SerialName("key") Key,
    @SerialName("moon") Moon,
    @SerialName("paw") Paw,
    @SerialName("rocket") Rocket,
    @SerialName("sun") Sun,
    @SerialName("umbrella") Umbrella,
}

/** How far a player can move from one round to the next. See [reach]. */
@Serializable
enum class Mix { Same, Stir, Shake, Storm }

@Serializable
enum class Form { Rounds, Stream }

/** How much of the future order the screen shows. */
@Serializable
enum class Preview { Round, Next, None }

@Serializable
enum class LeaveTime { Now, AfterRound }

@Serializable
enum class GameEnd { OneLeft, OneOut }

@Serializable
data class Options(
    val form: Form = Form.Rounds,
    val mix: Mix = Mix.Shake,
    val fairStart: Boolean = false,
    val newNeighbors: Boolean = false,
    val preview: Preview = Preview.Next,
    val pause: Boolean = false,
    val leave: LeaveTime = LeaveTime.Now,
    val end: GameEnd = GameEnd.OneLeft,
)

/** The ready game styles. A style does not touch [Options.leave] and [Options.end]. */
enum class GameStyle(private val options: Options) {
    SeatOrder(Options(mix = Mix.Same)),
    Drift(Options(mix = Mix.Stir, preview = Preview.Round)),
    Bluff(Options(mix = Mix.Shake, fairStart = true, newNeighbors = true)),
    Strategy(Options(mix = Mix.Shake, fairStart = true, preview = Preview.Round, pause = true)),
    Storm(Options(mix = Mix.Storm, preview = Preview.None)),
    Stream(Options(form = Form.Stream, mix = Mix.Shake, preview = Preview.None)),
    ;

    fun applyTo(current: Options) = options.copy(leave = current.leave, end = current.end)

    companion object {
        /** The style with these options, or null for an own style. */
        fun of(options: Options): GameStyle? = entries.find { it.applyTo(options) == options }
    }
}

/** The people around the phone. */
@Serializable
data class Table(
    val players: List<Token> = emptyList(),
    /** Direction of each seat, seen from the phone: 0 is the top of the screen, 90 is right. */
    val seats: Map<Token, Float> = emptyMap(),
    val names: Map<Token, String> = emptyMap(),
    val options: Options = GameStyle.Bluff.applyTo(Options()),
) {
    val clockwise: List<Token> get() = players.sortedBy { seats[it] ?: 0f }

    fun toggle(token: Token) = copy(players = if (token in players) players - token else players + token)

    fun addPlayer(): Table =
        (QUICK_ORDER - players.toSet()).firstOrNull()?.let { copy(players = players + it) } ?: this

    fun rename(token: Token, name: String): Table {
        val clean = name.take(MAX_NAME_LENGTH)
        return copy(names = if (clean.isBlank()) names - token else names + (token to clean))
    }

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_NAME_LENGTH = 12

        /** The tokens that differ most from each other come first. */
        val QUICK_ORDER = listOf(
            Token.Moon, Token.Duck, Token.Key, Token.Umbrella, Token.Cactus, Token.Rocket,
            Token.Fish, Token.House, Token.Bolt, Token.Paw, Token.Sun, Token.Anchor,
        )
    }
}
