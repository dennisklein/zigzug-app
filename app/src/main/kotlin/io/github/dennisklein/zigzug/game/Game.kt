package io.github.dennisklein.zigzug.game

import kotlinx.serialization.Serializable

/**
 * One moment of a game. All changes go through [GameRules] and give a new object, so that undo
 * only needs the old objects.
 */
@Serializable
data class Game(
    val options: Options,
    /** All players of this game, clockwise. */
    val seats: List<Token>,
    /** Players that are out, in the order of leaving. */
    val out: List<Token> = emptyList(),
    /** Players that leave when the round ends. */
    val leaving: Set<Token> = emptySet(),
    /** The order of this round. In the stream form: only the active player. */
    val order: List<Token> = emptyList(),
    val turn: Int = 0,
    /** Number of finished turns. In the stream form, a player can have two turns in a row. */
    val turnCount: Int = 0,
    /** Number of the round, 0 in the stream form. */
    val round: Int = 0,
    val finished: Boolean = false,
    /** Players that had their turn in this round. */
    val played: List<Token> = emptyList(),
    val lastRound: List<Token> = emptyList(),
    val lastNeighbors: Set<Neighbors> = emptySet(),
    val starts: Map<Token, Int> = emptyMap(),
    /** Stream form: turns of others since the last own turn, up to and including the active turn. */
    val waited: Map<Token, Int> = emptyMap(),
    val streamNext: Token? = null,
) {
    /** Players in the game, clockwise. */
    val players: List<Token> get() = seats.filter { it !in out }
    val active: Token get() = order[turn]
    val isStream: Boolean get() = options.form == Form.Stream

    /** The next player, or null if a new round comes first. */
    val next: Token? get() = if (isStream) streamNext else order.getOrNull(turn + 1)

    /** The players that still have a turn in this round after the active player. */
    val coming: List<Token> get() = if (isStream) listOfNotNull(streamNext) else order.drop(turn + 1)
}

/** What a table can do in a game. */
class GameRules(private val random: () -> Double = { kotlin.random.Random.nextDouble() }) {

    fun start(table: Table): Game {
        val game = Game(options = table.options, seats = table.clockwise)
        return if (game.isStream) {
            game.streamTurn(nextInStream(game.players, emptyMap(), game.options.mix, random))
        } else {
            game.newRound()
        }
    }

    /** The active player has finished. */
    fun advance(game: Game): Game = when {
        game.finished -> game
        game.isStream -> game.copy(turnCount = game.turnCount + 1).streamTurn(game.streamNext ?: game.active)
        else -> game.copy(
            played = game.played + game.active,
            turn = game.turn + 1,
            turnCount = game.turnCount + 1,
        ).endRoundIfComplete()
    }

    /** The player goes out: immediately, or after the round if the options say so. */
    fun leave(game: Game, player: Token): Game = when {
        player !in game.players || game.finished -> game
        game.options.leave == LeaveTime.AfterRound && !game.isStream -> game.copy(leaving = game.leaving + player)
        else -> {
            val left = game.copy(
                out = game.out + player,
                leaving = game.leaving - player,
                waited = game.waited - player,
            )
            when {
                left.isOver() -> left.copy(finished = true)
                !game.isStream -> left.withoutTurnOf(player)
                player == game.active && player == game.streamNext -> left.planStream().let { it.streamTurn(it.streamNext!!) }
                player == game.active -> left.streamTurn(game.streamNext!!)
                player == game.streamNext -> left.planStream()
                else -> left
            }
        }
    }

    /** Takes back a [leave] that waits for the end of the round. */
    fun stay(game: Game, player: Token): Game = game.copy(leaving = game.leaving - player)

    /** The player loses the next turn: in this round, or the next one in the stream form. */
    fun skip(game: Game, player: Token): Game = when {
        !canSkip(game, player) -> game
        !game.isStream -> game.withoutTurnOf(player)
        player == game.active -> advance(game)
        else -> game.copy(waited = game.waited + (player to 0)).let {
            if (player == game.streamNext) it.planStream(except = player) else it
        }
    }

    fun canSkip(game: Game, player: Token): Boolean =
        game.isStream || player == game.active || player in game.coming

    /** The player gets the turn after the active player. All others keep their order. */
    fun goNext(game: Game, player: Token): Game = when {
        !canGoNext(game, player) -> game
        game.isStream -> game.copy(streamNext = player)
        else -> {
            val past = game.order.take(game.turn + 1)
            game.copy(order = past + player + (game.order.drop(game.turn + 1) - player))
        }
    }

    fun canGoNext(game: Game, player: Token): Boolean = player != game.active && player != game.next

    /** The player comes back. With rounds, the first turn is in the next round. */
    fun bringBack(game: Game, player: Token): Game = game.copy(out = game.out - player)

    fun finish(game: Game): Game = game.copy(finished = true)

    private fun Game.isOver() =
        players.size < Table.MIN_PLAYERS || (options.end == GameEnd.OneOut && out.isNotEmpty())

    private fun Game.withoutTurnOf(player: Token): Game {
        val past = order.take(turn)
        return copy(order = past + (order.drop(turn) - player)).endRoundIfComplete()
    }

    private fun Game.endRoundIfComplete(): Game {
        if (turn < order.size) return this
        // A player with "goes next" can have two turns in one round. Only the last one counts.
        val done = played.asReversed().distinct().asReversed()
        val closed = copy(
            out = out + seats.filter { it in leaving },
            leaving = emptySet(),
            lastNeighbors = neighborsOf(lastRound.lastOrNull(), done),
            lastRound = done,
        )
        // The turn stays in the order, because the result has no new round.
        return if (leaving.isNotEmpty() && closed.isOver()) {
            closed.copy(finished = true, turn = order.lastIndex.coerceAtLeast(0))
        } else {
            closed.newRound()
        }
    }

    private fun Game.newRound(): Game {
        val order = nextRound(players, lastRound, lastNeighbors, starts, options, random)
        return copy(
            order = order,
            turn = 0,
            round = round + 1,
            played = emptyList(),
            starts = starts + (order.first() to (starts[order.first()] ?: 0) + 1),
        )
    }

    private fun Game.streamTurn(player: Token): Game = copy(
        order = listOf(player),
        turn = 0,
        waited = waited.mapValues { it.value + 1 } + (player to 0),
    ).planStream()

    private fun Game.planStream(except: Token? = null): Game {
        val candidates = players.filter { it != except }.ifEmpty { players }
        return copy(streamNext = nextInStream(candidates, waited, options.mix, random))
    }
}
