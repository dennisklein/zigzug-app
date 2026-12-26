package io.github.dennisklein.zigzug.game

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TurnOrderTest {
    private val generator = Random(1)
    private val random: () -> Double = { generator.nextDouble() }

    @Test
    fun `all permitted orders have the same probability`() {
        val players = Token.entries.take(5)
        val permitted = players.permutations().filter { order ->
            order.withIndex().all { (place, token) -> abs(place - players.indexOf(token)) <= reach(Mix.Stir, 5) }
        }
        val draws = 40_000
        val seen = List(draws) {
            nextRound(players, players, emptySet(), emptyMap(), Options(mix = Mix.Stir), random)
        }.groupingBy { it }.eachCount()

        assertEquals(permitted.toSet(), seen.keys)
        val expected = draws.toDouble() / permitted.size
        seen.forEach { (order, count) -> assertEquals(expected, count.toDouble(), expected * 0.15, "$order") }
    }

    @Test
    fun `the wait stays in the limits of the mix`() {
        for (n in 2..12) for (mix in listOf(Mix.Stir, Mix.Shake)) for (style in listOf(false, true)) {
            val players = Token.entries.take(n)
            val options = Options(mix = mix, fairStart = style, newNeighbors = style)
            val turns = rounds(players, options, 20).flatten()
            val limits = (n - 1 - reach(mix, n))..(n - 1 + reach(mix, n))
            for (player in players) {
                turns.withIndex().filter { it.value == player }.zipWithNext { a, b -> b.index - a.index - 1 }
                    .forEach { assertTrue(it in limits, "$n $mix waited $it, not in $limits") }
            }
        }
    }

    @Test
    fun `fair start gives each player the same number of starts`() {
        for (n in 4..12) {
            val players = Token.entries.take(n)
            val starts = rounds(players, Options(fairStart = true, newNeighbors = true), 3 * n + 1).map { it.first() }
            val counts = players.map { p -> starts.count { it == p } }
            assertTrue(counts.max() - counts.min() <= 1, "$n players: $counts")
        }
    }

    @Test
    fun `new neighbors does not repeat a pair of the last round`() {
        for (n in 5..12) {
            rounds(Token.entries.take(n), Options(newNeighbors = true), 20).zipWithNext().forEach { (a, b) ->
                val repeated = neighborsOf(null, a) intersect neighborsOf(a.last(), b)
                assertTrue(repeated.isEmpty(), "$n players: $repeated")
            }
        }
    }

    @Test
    fun `seat order stays the seat order`() {
        val players = Token.entries.take(6)
        assertEquals(List(3) { players }, rounds(players, Options(mix = Mix.Same), 3))
    }

    private fun rounds(players: List<Token>, options: Options, count: Int): List<List<Token>> {
        var game = GameRules(random).start(Table(players, seatsFor(players), options = options))
        return List(count) {
            game.order.also { repeat(game.order.size) { game = GameRules(random).advance(game) } }
        }
    }

    private fun <T> List<T>.permutations(): List<List<T>> =
        if (isEmpty()) listOf(emptyList()) else flatMap { first -> (this - first).permutations().map { listOf(first) + it } }
}

/** Seats in the order of the list, clockwise from the top. */
fun seatsFor(players: List<Token>): Map<Token, Float> =
    players.withIndex().associate { (index, player) -> player to 360f * index / players.size }
