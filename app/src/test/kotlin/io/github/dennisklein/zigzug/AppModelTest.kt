package io.github.dennisklein.zigzug

import io.github.dennisklein.zigzug.game.GameRules
import io.github.dennisklein.zigzug.game.GameStyle
import io.github.dennisklein.zigzug.game.Table
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.game.seatsFor
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppModelTest {
    private class MemoryStorage(var state: SavedState = SavedState()) : Storage {
        override fun load() = state
        override fun save(state: SavedState) {
            this.state = state
        }
    }

    private var now = 0L
    private val storage = MemoryStorage()
    private val generator = Random(5)
    private fun model() = AppModel(storage, GameRules { generator.nextDouble() }) { now }

    private fun playing() = model().apply {
        editTable { Token.entries.take(4).let { Table(it, seatsFor(it)) } }
        startGame()
        beginRound()
        now += 1000
    }

    private fun AppModel.tap() {
        advance()
        if (screen == Screen.Round) beginRound()
        now += 1000
    }

    @Test
    fun `a second tap that comes too quickly has no effect`() {
        val model = playing()
        val next = model.game!!.next
        model.advance()
        now += AppModel.TAP_LOCK_MS - 1
        model.advance()
        assertEquals(next, model.game!!.active)
        now += 1
        model.advance()
        assertEquals(2, model.game!!.turn)
    }

    @Test
    fun `undo goes back to the start of the game, also after the result`() {
        val model = playing()
        val start = model.game
        repeat(5) { model.tap() }
        repeat(3) { model.leave(model.game!!.active) }
        assertEquals(Screen.Result, model.screen)
        repeat(8) { model.undo() }
        assertEquals(Screen.Turn, model.screen)
        assertEquals(start, model.game)
        assertFalse(model.canUndo)
    }

    @Test
    fun `a game continues after a restart of the app`() {
        val model = playing()
        repeat(6) { model.tap() }
        val restarted = model()
        assertEquals(Screen.Start, restarted.screen)
        assertTrue(restarted.canContinue)
        assertEquals(model.game, restarted.game)
        assertEquals(model.table, restarted.table)
        restarted.beginRound()
        restarted.undo()
        assertEquals(2, restarted.game!!.round)
    }

    @Test
    fun `seats give the clockwise order`() {
        val model = model()
        model.editTable { it.toggle(Token.Moon).toggle(Token.Duck).toggle(Token.Key) }
        model.setOptions(GameStyle.SeatOrder::applyTo)
        model.show(Screen.Seats(0))
        listOf(200f, 10f, 90f).forEach(model::placeSeat)
        assertEquals(Screen.Seats(3), model.screen)
        model.startGame()
        assertEquals(listOf(Token.Duck, Token.Key, Token.Moon), model.game!!.order)
    }

    @Test
    fun `names are short and an empty name is no name`() {
        val table = Table().rename(Token.Fish, "Maximiliane-Sophie").rename(Token.Key, " ")
        assertEquals(mapOf(Token.Fish to "Maximiliane-"), table.names)
    }

    @Test
    fun `the back key never leaves a running game`() {
        val model = playing()
        val visited = List(6) { model.back(); model.screen }
        assertEquals(setOf(Screen.Menu, Screen.Turn), visited.toSet())
    }
}
