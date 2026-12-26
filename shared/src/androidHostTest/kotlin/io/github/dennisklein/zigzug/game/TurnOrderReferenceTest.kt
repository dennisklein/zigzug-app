package io.github.dennisklein.zigzug.game

import kotlin.test.Test
import kotlin.test.assertEquals

class TurnOrderReferenceTest {
    /** The file comes from the reference rules of the design (JavaScript), with the same random numbers. */
    @Test
    fun `gives the same orders as the reference rules`() {
        val lines = javaClass.getResource("/turn-order-reference.csv")!!.readText().trim().lines()
        for (line in lines) {
            val (kind, mixId, fair, fresh, seed) = line.split(';')
            val (players, previous, pairs, numbers, expected) = line.split(';').drop(5)
            val mix = Mix.valueOf(mixId.replaceFirstChar(Char::uppercase))
            var state = seed.toLong()
            val reference = {
                state = state * 48271 % 2147483647
                state / 2147483647.0
            }
            val counts = numbers.items().associate { it.substringBefore('=').token() to it.substringAfter('=').toInt() }
            val actual = if (kind == "stream") {
                listOf(nextInStream(players.tokens(), counts, mix, reference))
            } else {
                nextRound(
                    players.tokens(),
                    previous.tokens(),
                    pairs.items().map { it.substringBefore('>').token() to it.substringAfter('>').token() }.toSet(),
                    counts,
                    Options(mix = mix, fairStart = fair == "1", newNeighbors = fresh == "1"),
                    reference,
                )
            }
            assertEquals(expected.tokens(), actual, line)
        }
    }

    private fun String.items() = split(',').filter { it.isNotEmpty() }
    private fun String.token() = Token.valueOf(replaceFirstChar(Char::uppercase))
    private fun String.tokens() = items().map { it.token() }
}
