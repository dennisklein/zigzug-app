package io.github.dennisklein.zigzug

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import io.github.dennisklein.zigzug.game.Game
import io.github.dennisklein.zigzug.game.GameRules
import io.github.dennisklein.zigzug.game.Options
import io.github.dennisklein.zigzug.game.Table
import io.github.dennisklein.zigzug.game.Token
import kotlin.time.TimeSource
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

sealed interface Screen {
    data object Start : Screen
    data object Who : Screen
    data class Names(val inGame: Boolean) : Screen

    /** [index] is the number of players that already have a seat. */
    data class Seats(val index: Int) : Screen
    data object Style : Screen
    data object Adjust : Screen
    data object Round : Screen
    data object Turn : Screen
    data class Player(val token: Token) : Screen
    data object Menu : Screen
    data object Result : Screen
    data class Print(val from: Screen) : Screen
}

enum class Signal { Turn, Round, Out }

private val appStart = TimeSource.Monotonic.markNow()

/** State and actions of the app, without the screens. */
class AppModel(
    private val storage: Storage,
    private val rules: GameRules = GameRules(),
    private val clock: () -> Long = { appStart.elapsedNow().inWholeMilliseconds },
) : ViewModel() {

    var state by mutableStateOf(storage.load())
        private set
    var screen: Screen by mutableStateOf(Screen.Start)
        private set

    /** The player that went out with the last action. The turn screen shows this once. */
    var justOut: Token? by mutableStateOf(null)
        private set

    /** What the table can hear and feel. */
    val signals: SharedFlow<Signal> field = MutableSharedFlow(extraBufferCapacity = 4)

    private var lockedUntil = 0L

    val table: Table get() = state.table
    val game: Game? get() = state.game
    val canContinue: Boolean get() = game?.finished == false
    val canUndo: Boolean get() = state.history.isNotEmpty()

    fun show(target: Screen) {
        if (target != Screen.Turn) justOut = null
        screen = target
    }

    /** The back key or gesture. */
    fun back() {
        when (val current = screen) {
            Screen.Start -> Unit
            Screen.Who, Screen.Result -> show(Screen.Start)
            is Screen.Names -> show(if (current.inGame) Screen.Turn else Screen.Who)
            is Screen.Seats -> show(if (current.index == 0) Screen.Who else Screen.Seats(current.index - 1))
            Screen.Style -> show(Screen.Seats(0))
            Screen.Adjust -> show(Screen.Style)
            Screen.Round -> show(Screen.Turn)
            Screen.Turn -> show(Screen.Menu)
            is Screen.Player, Screen.Menu -> show(Screen.Turn)
            is Screen.Print -> show(current.from)
        }
    }

    // Table

    fun editTable(change: (Table) -> Table) = update(state.copy(table = change(table)))

    fun setOptions(change: (Options) -> Options) = editTable { it.copy(options = change(it.options)) }

    fun openNames() {
        while (table.players.size < Table.MIN_PLAYERS) editTable(Table::addPlayer)
        show(Screen.Names(inGame = false))
    }

    fun placeSeat(angle: Float) {
        val index = (screen as? Screen.Seats)?.index ?: return
        val player = table.players.getOrNull(index) ?: return
        editTable { it.copy(seats = it.seats + (player to angle)) }
        show(Screen.Seats(index + 1))
    }

    fun placeAllSeats(seats: Map<Token, Float>) {
        editTable { it.copy(seats = seats) }
        show(Screen.Seats(table.players.size))
    }

    fun setSound(on: Boolean) = update(state.copy(sound = on))

    fun setVibration(on: Boolean) = update(state.copy(vibration = on))

    // Game

    fun startGame() {
        justOut = null
        update(state.copy(game = rules.start(table), history = emptyList()))
        lock()
        if (game!!.isStream) show(Screen.Turn) else announceRound()
    }

    /** The table has seen the new round. */
    fun beginRound() {
        lock()
        show(Screen.Turn)
    }

    /** A tap on the table. Taps that follow too quickly have no effect. */
    fun advance() {
        if (screen != Screen.Turn || clock() < lockedUntil) return
        change { rules.advance(it) }
    }

    fun leave(player: Token) = change { rules.leave(it, player) }

    fun stay(player: Token) = change { rules.stay(it, player) }

    fun skip(player: Token) = change { rules.skip(it, player) }

    fun goNext(player: Token) = change { rules.goNext(it, player) }

    fun bringBack(player: Token) = change { rules.bringBack(it, player) }

    fun finish() = change { rules.finish(it) }

    fun canSkip(player: Token) = game?.let { rules.canSkip(it, player) } == true

    fun canGoNext(player: Token) = game?.let { rules.canGoNext(it, player) } == true

    fun undo() {
        val previous = state.history.lastOrNull() ?: return
        justOut = null
        update(state.copy(game = previous, history = state.history.dropLast(1)))
        lock()
        show(Screen.Turn)
    }

    private fun change(action: (Game) -> Game) {
        val before = game ?: return
        val after = action(before)
        if (after != before) update(state.copy(game = after, history = (state.history + before).takeLast(MAX_UNDO)))
        justOut = (after.out - before.out.toSet()).lastOrNull()
        lock()
        when {
            after.finished -> {
                signals.tryEmit(Signal.Out)
                show(Screen.Result)
            }
            after.round > before.round -> announceRound()
            else -> {
                if (justOut != null) signals.tryEmit(Signal.Out)
                else if (after.active != before.active || after.turnCount != before.turnCount) signals.tryEmit(Signal.Turn)
                show(Screen.Turn)
            }
        }
    }

    private fun announceRound() {
        signals.tryEmit(Signal.Round)
        show(Screen.Round)
    }

    private fun lock() {
        lockedUntil = clock() + TAP_LOCK_MS
    }

    private fun update(new: SavedState) {
        state = new
        storage.save(new)
    }

    companion object {
        const val TAP_LOCK_MS = 600L

        /** More steps than a table can remember, but not without a limit, because each step is saved. */
        const val MAX_UNDO = 200
    }
}
