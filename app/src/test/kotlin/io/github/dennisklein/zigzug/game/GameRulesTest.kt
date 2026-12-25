package io.github.dennisklein.zigzug.game

import io.github.dennisklein.zigzug.game.Token.Cactus
import io.github.dennisklein.zigzug.game.Token.Duck
import io.github.dennisklein.zigzug.game.Token.Key
import io.github.dennisklein.zigzug.game.Token.Moon
import io.github.dennisklein.zigzug.game.Token.Umbrella
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesTest {
    private val generator = Random(7)
    private val rules = GameRules { generator.nextDouble() }
    private val five = listOf(Moon, Duck, Key, Umbrella, Cactus).let { Table(it, seatsFor(it)) }

    private fun game(options: Options = five.options) = rules.start(five.copy(options = options))

    @Test
    fun `each player has one turn in each round`() {
        var game = game()
        repeat(10) { round ->
            assertEquals(round + 1, game.round)
            assertEquals(five.players.toSet(), game.order.toSet())
            repeat(5) { game = rules.advance(game) }
        }
    }

    @Test
    fun `the turn goes to the next player when the active player leaves`() {
        val game = rules.advance(game())
        val after = rules.leave(game, game.active)
        assertEquals(game.next, after.active)
        assertEquals(listOf(game.active), after.out)
        assertEquals(4, after.order.size)
    }

    @Test
    fun `a new round starts when the last player of a round leaves`() {
        var game = game()
        repeat(4) { game = rules.advance(game) }
        val after = rules.leave(game, game.active)
        assertEquals(2, after.round)
        assertFalse(game.active in after.order)
    }

    @Test
    fun `a player that had the turn can leave without a change of the turn`() {
        val game = rules.advance(rules.advance(game()))
        val after = rules.leave(game, game.order[0])
        assertEquals(game.active, after.active)
        assertEquals(game.coming, after.coming)
    }

    @Test
    fun `the game ends when one player is left`() {
        var game = game()
        repeat(4) {
            assertFalse(game.finished)
            game = rules.leave(game, game.active)
        }
        assertTrue(game.finished)
        assertEquals(1, game.players.size)
    }

    @Test
    fun `the game can end when the first player is out`() {
        for (leave in LeaveTime.entries) {
            var game = game(Options(end = GameEnd.OneOut, leave = leave))
            game = rules.leave(game, game.order[2])
            if (leave == LeaveTime.AfterRound) {
                assertFalse(game.finished)
                repeat(5) { game = rules.advance(game) }
            }
            assertTrue("$leave", game.finished)
        }
    }

    @Test
    fun `a player can leave after the round and can change this`() {
        val options = Options(leave = LeaveTime.AfterRound)
        var game = game(options)
        val (first, second) = game.order
        game = rules.stay(rules.leave(rules.leave(game, first), second), second)
        repeat(4) { game = rules.advance(game) }
        assertTrue(first in game.players)
        game = rules.advance(game)
        assertEquals(listOf(first), game.out)
        assertTrue(second in game.order)
    }

    @Test
    fun `all players can leave after the same round`() {
        var game = game(Options(leave = LeaveTime.AfterRound))
        five.players.forEach { game = rules.leave(game, it) }
        repeat(5) { game = rules.advance(game) }
        assertTrue(game.finished)
        assertEquals(5, game.out.size)
    }

    @Test
    fun `skip takes only the turn in this round`() {
        val game = game()
        val skipped = game.order[3]
        var after = rules.skip(game, skipped)
        assertFalse(skipped in after.order)
        repeat(4) { after = rules.advance(after) }
        assertEquals(2, after.round)
        assertTrue(skipped in after.order)
        assertFalse(rules.canSkip(rules.advance(game), game.active))
    }

    @Test
    fun `goes next moves a player forward`() {
        val game = game()
        val after = rules.goNext(game, game.order[3])
        assertEquals(listOf(0, 3, 1, 2, 4).map { game.order[it] }, after.order)
    }

    @Test
    fun `a second turn in one round does not break the next round`() {
        var game = game()
        val first = game.active
        game = rules.goNext(rules.advance(game), first)
        assertEquals(6, game.order.size)
        repeat(5) { game = rules.advance(game) }
        assertEquals(2, game.round)
        assertEquals(five.players.toSet(), game.order.toSet())
        assertEquals(5, game.lastRound.size)
    }

    @Test
    fun `a player that comes back sits at the same place and plays in the next round`() {
        val start = game()
        val player = start.order[2]
        var game = rules.bringBack(rules.leave(start, player), player)
        assertEquals(start.players, game.players)
        assertFalse(player in game.order)
        repeat(4) { game = rules.advance(game) }
        assertTrue(player in game.order)
    }

    @Test
    fun `the stream shows the player that really comes next`() {
        var game = game(GameStyle.Stream.applyTo(Options()))
        repeat(200) {
            val next = game.next
            game = rules.advance(game)
            assertEquals(next, game.active)
            assertNotEquals(game.active, game.next)
        }
        val next = game.next!!
        assertNotEquals(next, rules.skip(game, next).next)
        assertEquals(next, rules.leave(game, game.active).active)
        val other = game.players.first { it != game.active && it != next }
        assertEquals(other, rules.goNext(game, other).next)
        assertEquals(next, rules.leave(game, other).next)
    }

    @Test
    fun `random events never break a game`() {
        val random = Random(42)
        repeat(300) {
            val table = Token.entries.shuffled(random).take(random.nextInt(2, 13)).let { Table(it, seatsFor(it)) }
            val options = Options(
                form = Form.entries.random(random),
                mix = Mix.entries.random(random),
                fairStart = random.nextBoolean(),
                newNeighbors = random.nextBoolean(),
                leave = LeaveTime.entries.random(random),
            )
            var game = rules.start(table.copy(options = options))
            repeat(60) {
                if (game.finished) return@repeat
                val player = game.players.random(random)
                val event = random.nextInt(12)
                game = when (event) {
                    0 -> rules.leave(game, player)
                    1 -> rules.skip(game, player)
                    2 -> rules.goNext(game, player)
                    3 -> game.out.randomOrNull(random)?.let { rules.bringBack(game, it) } ?: game
                    else -> rules.advance(game)
                }
                if (!game.finished) {
                    assertTrue(game.active in game.players)
                    assertTrue(game.coming.all { it in game.players })
                    assertEquals(table.players.toSet(), (game.players + game.out).toSet())
                }
            }
        }
    }
}
