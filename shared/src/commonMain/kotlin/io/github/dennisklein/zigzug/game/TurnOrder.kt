package io.github.dennisklein.zigzug.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** [second] had the turn directly after [first]. */
typealias Neighbors = Pair<Token, Token>

/**
 * The largest number of places that a player can move between two rounds.
 *
 * With n players, each player waits at least n-1-reach and at most n-1+reach turns of other
 * players between two own turns.
 */
fun reach(mix: Mix, players: Int): Int = when {
    players < 2 -> 0
    mix == Mix.Same -> 0
    mix == Mix.Storm -> players - 1
    mix == Mix.Shake -> players - 2
    else -> min(players - 2, max(1, players / 3))
}

/**
 * Selects the order of the next round. All orders that obey the rules have equal probability.
 *
 * There is no retry loop: the function counts the possible endings for each set of placed players
 * and last player, and then walks forward with these counts as weights.
 *
 * If the rules conflict, the mix has priority, then the fair start, then the new neighbors.
 *
 * @param players the players in the game, clockwise
 * @param previous the order of the last round, empty for the first round
 * @param neighbors the pairs that the new neighbors rule must not repeat
 * @param starts how many rounds each player started
 * @param random gives numbers from 0 (included) to 1 (not included)
 */
fun nextRound(
    players: List<Token>,
    previous: List<Token>,
    neighbors: Set<Neighbors>,
    starts: Map<Token, Int>,
    options: Options,
    random: () -> Double,
): List<Token> {
    if (options.mix == Mix.Same || players.size < 2) return players

    val fewestStarts = players.map { starts[it] ?: 0 }.distinct().sorted()
    val starterGroups: List<List<Token>?> = buildList {
        if (options.fairStart) {
            fewestStarts.forEach { count -> add(players.filter { (starts[it] ?: 0) == count }) }
        }
        add(null)
    }
    val due = if (options.fairStart) starterGroups.first().orEmpty() else emptyList()
    // With 3 players or fewer, only two circles exist. The new neighbors rule has no meaning there.
    val fresh = options.newNeighbors && players.size > 3

    for ((index, starters) in starterGroups.withIndex()) {
        // The next starter must not be last now: a last player cannot start the next round.
        val keepFromLast = if (due.size == 1 || (due.size == 2 && index == 0)) due else emptyList()
        fun draw(avoid: Set<Neighbors>, notLast: List<Token>) =
            RoundDraw(players, previous, starters, avoid, notLast, options.mix).draw(random)

        val order = (if (fresh) draw(neighbors, keepFromLast) else null)
            ?: draw(emptySet(), keepFromLast)
            ?: draw(emptySet(), emptyList())
        if (order != null) return order
    }
    return players
}

/** One set of rules for one round: counts the permitted orders and draws one of them. */
private class RoundDraw(
    private val players: List<Token>,
    previous: List<Token>,
    private val starters: List<Token>?,
    private val avoid: Set<Neighbors>,
    private val notLast: List<Token>,
    mix: Mix,
) {
    private val n = players.size
    private val full = (1 shl n) - 1
    private val stay = previous.filter { it in players }
    private val rank = IntArray(n) { stay.indexOf(players[it]) }

    // Players without an old place can go anywhere. Thus the others need more room.
    private val limit = reach(mix, n) + (n - stay.size)
    private val counts = LongArray((full + 1) * (n + 1)) { -1 }

    fun draw(random: () -> Double): List<Token>? {
        if (count(0, NOBODY, 0) == 0L) return null
        var placed = 0
        var last = NOBODY
        return List(n) { position ->
            var rest = random() * count(placed, last, position)
            var pick = NOBODY
            for (i in 0 until n) {
                val weight = weight(placed, last, position, i)
                if (weight == 0L) continue
                pick = i
                rest -= weight
                if (rest < 0) break
            }
            placed = placed or (1 shl pick)
            last = pick
            players[pick]
        }
    }

    private fun count(placed: Int, last: Int, position: Int): Long {
        if (placed == full) return 1
        val key = placed * (n + 1) + last + 1
        if (counts[key] < 0) counts[key] = (0 until n).sumOf { weight(placed, last, position, it) }
        return counts[key]
    }

    private fun weight(placed: Int, last: Int, position: Int, candidate: Int): Long {
        val token = players[candidate]
        val before = if (last == NOBODY) stay.lastOrNull() else players[last]
        return when {
            placed and (1 shl candidate) != 0 -> 0
            rank[candidate] >= 0 && abs(position - rank[candidate]) > limit -> 0
            position == 0 && starters != null && token !in starters -> 0
            position == n - 1 && token in notLast -> 0
            before != null && (before to token) in avoid -> 0
            else -> count(placed or (1 shl candidate), candidate, position + 1)
        }
    }

    private companion object {
        const val NOBODY = -1
    }
}

/** The pairs of one round. The step from the last player of the round before also counts. */
fun neighborsOf(lastBefore: Token?, order: List<Token>): Set<Neighbors> =
    (listOfNotNull(lastBefore) + order).zipWithNext().toSet()

/**
 * Selects the next player when there are no rounds. The shortest and the longest wait are the same
 * as in the form with rounds. In these limits, a longer wait gives a higher probability.
 *
 * @param waited turns of other players since the last own turn, no entry before the first turn
 */
fun nextInStream(players: List<Token>, waited: Map<Token, Int>, mix: Mix, random: () -> Double): Token {
    val n = players.size
    val shortest = n - 1 - reach(mix, n)
    val longest = n - 1 + reach(mix, n)
    fun wait(token: Token) = waited[token] ?: (n - 1)

    if (longest > 0) players.filter { wait(it) >= longest }.maxByOrNull(::wait)?.let { return it }
    val pool = players.filter { wait(it) >= shortest }.ifEmpty { players }
    var rest = random() * pool.sumOf { wait(it) + 1 }
    for (token in pool) {
        rest -= wait(token) + 1
        if (rest < 0) return token
    }
    return pool.last()
}
