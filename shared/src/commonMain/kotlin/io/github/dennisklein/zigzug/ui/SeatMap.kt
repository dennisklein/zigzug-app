package io.github.dennisklein.zigzug.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.dennisklein.zigzug.game.Token
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Finds the place of each token at the screen edge. All values are in design units.
 *
 * A token is at the direction of its seat. If seats are too close to each other, the tokens move
 * along the edge until they do not overlap. The corners stay free for the buttons.
 */
class SeatMap(private val screen: Size) {
    private val center = Offset(screen.width / 2, screen.height / 2)

    // Half of the sides of the rectangle on which the token centers are.
    private val halfWidth = screen.width / 2 - 40
    private val halfHeight = screen.height / 2 - 45

    // How far a token can go from the middle of a side.
    private val reachX = screen.width / 2 - 104
    private val reachY = screen.height / 2 - 112

    private val length = 4 * (reachX + reachY)

    fun places(seats: Map<Token, Float>): Map<Token, Offset> {
        val tokens = seats.keys.sortedBy { seats.getValue(it) }
        val along = tokens.map { toEdge(seats.getValue(it)) }.toFloatArray()
        spread(along)
        return tokens.indices.associate { tokens[it] to fromEdge(along[it]) }
    }

    /** Directions with equal distances along the edge. The first player sits at the bottom. */
    fun spreadEvenly(players: List<Token>): Map<Token, Float> = players.withIndex().associate { (index, player) ->
        player to direction(fromEdge(length / 2 + length * index / players.size))
    }

    /** The direction of a point on the screen: 0 is the top, 90 is right. */
    fun direction(point: Offset): Float {
        val degrees = atan2(point.x - center.x, center.y - point.y) * 180 / PI.toFloat()
        return (degrees + 360) % 360
    }

    fun distanceFromCenter(point: Offset): Float = (point - center).getDistance()

    /** Moves close neighbors apart, half of the missing distance each. */
    private fun spread(along: FloatArray) {
        val n = along.size
        if (n < 2) return
        val gap = minOf(MIN_GAP, length / n)
        repeat(200) {
            var moved = false
            for (i in 0 until n) {
                val next = (i + 1) % n
                val turn = if (next == 0) length else 0f
                val missing = gap - (along[next] + turn - along[i])
                if (missing > .01f) {
                    along[i] -= missing / 2
                    along[next] += missing / 2
                    moved = true
                }
            }
            if (!moved) return
        }
    }

    /** The edge is one line that starts at the middle of the top side and goes clockwise. */
    private fun toEdge(degrees: Float): Float {
        val radians = degrees * PI.toFloat() / 180
        val dx = sin(radians)
        val dy = -cos(radians)
        val scale = minOf(halfWidth / maxOf(1e-6f, abs(dx)), halfHeight / maxOf(1e-6f, abs(dy)))
        val x = dx * scale
        val y = dy * scale
        val onTopOrBottom = abs(y) >= halfHeight - .5f
        val alongX = x.coerceIn(-reachX, reachX)
        val alongY = y.coerceIn(-reachY, reachY)
        val fromCorner = when {
            onTopOrBottom && y < 0 -> alongX + reachX
            !onTopOrBottom && x > 0 -> 2 * reachX + reachY + alongY
            onTopOrBottom -> 3 * reachX + 2 * reachY - alongX
            else -> 4 * reachX + 3 * reachY - alongY
        }
        return (fromCorner - reachX + length) % length
    }

    private fun fromEdge(along: Float): Offset {
        val s = ((along + reachX) % length + length) % length
        return center + when {
            s < 2 * reachX -> Offset(s - reachX, -halfHeight)
            s < 2 * reachX + 2 * reachY -> Offset(halfWidth, s - 2 * reachX - reachY)
            s < 4 * reachX + 2 * reachY -> Offset(3 * reachX + 2 * reachY - s, halfHeight)
            else -> Offset(-halfWidth, 4 * reachX + 3 * reachY - s)
        }
    }

    companion object {
        const val MIN_GAP = 68f
    }
}
