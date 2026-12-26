package io.github.dennisklein.zigzug.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import io.github.dennisklein.zigzug.game.Token
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeatMapTest {
    private val screens = listOf(Size(360f, 780f), Size(394f, 700f), Size(360f, 860f), Size(560f, 700f))

    @Test
    fun `a tap at the edge puts the token there`() {
        val map = SeatMap(Size(360f, 780f))
        val tap = Offset(320f, 200f)
        val place = map.places(mapOf(Token.Duck to map.direction(tap))).getValue(Token.Duck)
        assertEquals(tap.x, place.x, 1f)
        assertEquals(tap.y, place.y, 1f)
        assertEquals(180f, map.direction(Offset(180f, 700f)), .01f)
        assertEquals(270f, map.direction(Offset(0f, 390f)), .01f)
    }

    @Test
    fun `tokens never overlap and never touch the corner buttons`() {
        val random = Random(3)
        for (screen in screens) repeat(200) { step ->
            val players = Token.entries.take(random.nextInt(2, 13))
            val seats = if (step == 0) {
                SeatMap(screen).spreadEvenly(Token.entries)
            } else {
                val width = listOf(1f, 40f, 360f).random(random)
                players.associateWith { (random.nextFloat() * width + step * 7) % 360 }
            }
            val places = SeatMap(screen).places(seats)
            val all = places.values.toList()
            for (i in all.indices) for (j in 0 until i) {
                assertTrue("$screen $seats", (all[i] - all[j]).getDistance() >= 60)
            }
            for (corner in listOf(Offset(39f, 39f), Offset(screen.width - 39, screen.height - 39))) {
                assertTrue("$screen $seats", all.all { (it - corner).getDistance() > 27 + 37 })
            }
        }
    }

    @Test
    fun `tokens keep the clockwise order of the seats`() {
        val random = Random(4)
        val map = SeatMap(screens.first())
        repeat(200) {
            val seats = Token.entries.associateWith { random.nextFloat() * 360 }
            val clockwise = seats.keys.sortedBy { seats.getValue(it) }
            val places = map.places(seats)
            val shown = places.keys.sortedBy { map.direction(places.getValue(it)) }
            val start = shown.indexOf(clockwise.first())
            assertEquals(clockwise, shown.drop(start) + shown.take(start))
        }
    }
}
