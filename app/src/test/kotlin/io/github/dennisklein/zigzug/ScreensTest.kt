package io.github.dennisklein.zigzug

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import io.github.dennisklein.zigzug.game.GameRules
import io.github.dennisklein.zigzug.game.GameStyle
import io.github.dennisklein.zigzug.game.LeaveTime
import io.github.dennisklein.zigzug.game.Table
import io.github.dennisklein.zigzug.game.Token
import io.github.dennisklein.zigzug.ui.App
import io.github.dennisklein.zigzug.ui.SeatMap
import java.io.File
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Uses the real screens. With -Pscreenshots=DIR, each test also writes pictures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class ScreensTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var now = 0L
    private var saved = SavedState()
    private val storage = object : Storage {
        override fun load() = saved
        override fun save(state: SavedState) {
            saved = state
        }
    }
    private val generator = Random(11)
    private lateinit var model: AppModel
    private val five = table(listOf(Token.Moon, Token.Duck, Token.Key, Token.Umbrella, Token.Cactus))
    private val names = mapOf(
        Token.Moon to "Mia", Token.Duck to "Jonas", Token.Key to "Oma", Token.Umbrella to "Ben", Token.Cactus to "Lea",
    )

    private fun table(players: List<Token>) = Table(players, SeatMap(Size(360f, 780f)).spreadEvenly(players))

    private fun open(state: SavedState = SavedState(), then: AppModel.() -> Unit = {}) {
        saved = state
        model = AppModel(storage, GameRules { generator.nextDouble() }) { now }
        model.then()
        rule.setContent { App(model) }
        rule.waitForIdle()
    }

    private fun play(turns: Int) {
        startGame()
        model.beginRound()
        repeat(turns) {
            now += 1000
            model.advance()
            if (model.screen == Screen.Round) model.beginRound()
        }
        now += 1000
    }

    private fun startGame() = model.startGame()
    private fun text(text: String) = rule.onNodeWithText(text, substring = true)

    private fun picture(name: String) {
        val folder = System.getProperty("zigzug.screenshots").orEmpty().ifEmpty { return }
        rule.waitForIdle()
        val view = rule.activity.findViewById<View>(android.R.id.content)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        File(folder).mkdirs()
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun `a new table goes from the start screen to the first turn`() {
        open()
        picture("01-first-start")
        text("New table").performClick()
        text("Select 2 or more").assertIsNotEnabled()
        for (token in listOf("Moon", "Duck", "Key")) text(token).performClick()
        text("Names").performClick()
        rule.onNodeWithContentDescription("Name for Duck").performTextInput("Ben")
        text("Continue").performClick()
        text("Where is Moon?").assertIsDisplayed()
        rule.onNodeWithContentDescription("Undo").assertDoesNotExist()
        for ((x, y) in listOf(.5f to .97f, .03f to .4f)) tapAt(x, y)
        text("Where is Key?").assertIsDisplayed()
        picture("02-seats")
        tapAt(.97f, .4f)
        text("Continue").performClick()
        picture("03-style")
        text("Adjust").performClick()
        picture("04-adjust")
        text("Styles").performClick()
        text("Seat order").performClick()
        text("Start").performClick()
        text("Round").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1500)
        rule.waitForIdle()
        assertEquals(Screen.Turn, model.screen)
        assertEquals(listOf(Token.Key, Token.Moon, Token.Duck), model.game!!.order)
        now += 1000
        rule.onNodeWithContentDescription("Key plays", substring = true).performClick()
        assertEquals(Token.Moon, model.game!!.active)
        picture("05-turn-three")
    }

    private fun tapAt(x: Float, y: Float) {
        rule.onNodeWithText("Where is", substring = true).performTouchInput {
            val root = rule.activity.window.decorView
            val box = this
            // Converts from the full screen to this text.
            val bounds = rule.onNodeWithText("Where is", substring = true).fetchSemanticsNode().boundsInRoot
            down(Offset(root.width * x - bounds.left, root.height * y - bounds.top))
            box.up()
        }
        rule.waitForIdle()
    }

    @Test
    fun `the back key goes to the screen before`() {
        open(SavedState(five))
        text("New table").performClick()
        text("5 players. Continue").performClick()
        for (screen in listOf(Screen.Who, Screen.Start)) {
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
            assertEquals(screen, model.screen)
        }
        rule.runOnUiThread { play(1) }
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertEquals(Screen.Menu, model.screen)
        rule.runOnUiThread { model.show(Screen.Start) }
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        assertTrue(rule.activity.isFinishing)
    }

    @Test
    fun `a hold opens the player menu and the player goes out`() {
        open(SavedState(five)) { play(turns = 1) }
        picture("10-turn")
        val player = model.game!!.active
        rule.onNodeWithContentDescription("plays", substring = true).performTouchInput { longClick(durationMillis = 900) }
        rule.waitForIdle()
        assertEquals(Screen.Player(player), model.screen)
        picture("11-player-menu")
        text("Out of the game").performClick()
        assertEquals(listOf(player), model.game!!.out)
        rule.onNodeWithContentDescription("Menu").performClick()
        picture("12-table-menu")
        text("Out. Tap to bring back.").assertIsDisplayed()
        text(player.name).performClick()
        assertTrue(model.game!!.out.isEmpty())
    }

    @Test
    fun `the result shows the order of leaving`() {
        open(SavedState(five.copy(names = names))) {
            play(turns = 7)
            repeat(4) { leave(game!!.active) }
        }
        text("In Bluff, the first player out wins.").assertIsDisplayed()
        text("(still in)").assertIsDisplayed()
        picture("13-result")
        text("Undo").performClick()
        assertEquals(Screen.Turn, model.screen)
    }

    @Test
    fun `names are visible in the game`() {
        open(SavedState(five.copy(names = names))) { play(turns = 7) }
        text("Next: ").assertIsDisplayed()
        picture("14-turn-names")
        rule.runOnUiThread { model.show(Screen.Names(inGame = false)) }
        picture("15-names")
    }

    @Test
    fun `twelve players fit on the screen`() {
        val table = table(Token.entries).copy(options = GameStyle.Strategy.applyTo(Table().options))
        open(SavedState(table)) { play(turns = 14) }
        picture("16-turn-twelve")
        rule.runOnUiThread { model.editTable { it.copy(names = Token.entries.associateWith { t -> "Wilhelm " + t.name.take(4) }) } }
        picture("17-turn-twelve-names")
        rule.runOnUiThread { startGame() }
        text("Tap to start").assertIsDisplayed()
        rule.mainClock.advanceTimeBy(1500)
        picture("18-round-twelve")
        rule.runOnUiThread { model.finish() }
        picture("19-result-twelve")
        rule.runOnUiThread { model.show(Screen.Names(inGame = false)) }
        picture("20-names-twelve")
    }

    @Test
    fun `a player that leaves after the round can stay`() {
        val table = five.copy(options = five.options.copy(leave = LeaveTime.AfterRound))
        open(SavedState(table)) {
            play(turns = 1)
            show(Screen.Player(Token.Duck))
        }
        text("Out after this round").performClick()
        rule.runOnUiThread { model.show(Screen.Player(Token.Duck)) }
        text("Stay in the game").performClick()
        assertTrue(model.game!!.leaving.isEmpty())
    }

    @Test
    fun `the print files are in the app`() {
        open(SavedState(five))
        picture("21-start")
        text("Print your tokens").performClick()
        picture("22-print")
        val files = rule.activity.assets.list("print")!!.toSet()
        assertEquals(
            setOf("test-bambu-orca.3mf", "test-prusaslicer.3mf", "tokens-bambu-orca.3mf", "tokens-prusaslicer.3mf", "tokens-stl.zip"),
            files,
        )
        text("Other").performClick()
        text("The ZIP file has").assertIsDisplayed()
        text("Back").performClick()
        text("New table").performClick()
        picture("23-who")
    }

    @Test
    @Config(qualifiers = "de-w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun `a small phone with German and large text`() {
        open(SavedState(five))
        picture("30-de-start")
        for ((name, screen) in listOf(
            "31-de-who" to Screen.Who, "32-de-style" to Screen.Style, "33-de-adjust" to Screen.Adjust,
            "34-de-print" to Screen.Print(Screen.Start), "35-de-seats" to Screen.Seats(5),
        )) {
            rule.runOnUiThread { model.show(screen) }
            picture(name)
        }
        rule.runOnUiThread { play(1) }
        picture("36-de-turn")
        rule.runOnUiThread { model.show(Screen.Menu) }
        picture("37-de-menu")
        rule.runOnUiThread { model.show(Screen.Player(Token.Umbrella)) }
        picture("38-de-player")
    }
}
