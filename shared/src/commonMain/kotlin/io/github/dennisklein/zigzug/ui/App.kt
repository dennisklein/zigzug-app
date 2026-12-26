package io.github.dennisklein.zigzug.ui

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import io.github.dennisklein.zigzug.AppModel
import io.github.dennisklein.zigzug.Screen

/** The game screens use the full display. The people around the table do not need the system bars. */
val Screen.isImmersive: Boolean
    get() = this is Screen.Seats || this == Screen.Round || this == Screen.Turn || this is Screen.Player

/** The system bars need dark icons on these screens. */
val Screen.isLight: Boolean
    get() = this !is Screen.Print && this != Screen.Result

@Composable
fun App(model: AppModel) {
    val screen = model.screen
    // Without a back key, the gesture starts at the screen edge. There, it would catch the taps on the tokens.
    NavigationBackHandler(
        rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = screen != Screen.Start && (hasBackKey || !screen.isImmersive),
        onBackCompleted = model::back,
    )
    DesignScale(maxFontScale = if (screen.isImmersive) 1f else 1.2f) {
        when (screen) {
            Screen.Start -> StartScreen(model)
            Screen.Who -> WhoScreen(model)
            is Screen.Names -> NamesScreen(model, screen.inGame)
            is Screen.Seats -> SeatsScreen(model, screen.index)
            Screen.Style -> StyleScreen(model)
            Screen.Adjust -> AdjustScreen(model)
            Screen.Round, Screen.Turn -> GameScreen(model, isRound = screen == Screen.Round)
            is Screen.Player -> PlayerScreen(model, screen.token)
            Screen.Menu -> MenuScreen(model)
            Screen.Result -> ResultScreen(model)
            is Screen.Print -> PrintScreen(model)
        }
    }
}
