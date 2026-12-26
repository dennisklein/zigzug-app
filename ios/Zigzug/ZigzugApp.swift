import Shared
import SwiftUI

@main
struct ZigzugApp: App {
    @State private var isImmersive = false
    @State private var isLight = true

    var body: some Scene {
        WindowGroup {
            GameView { immersive, light in
                isImmersive = immersive
                isLight = light
            }
            .ignoresSafeArea()
            // The people around the table do not need the system bars. A single swipe must not close the app.
            .statusBarHidden(isImmersive)
            .persistentSystemOverlays(isImmersive ? .hidden : .automatic)
            .defersSystemGestures(on: isImmersive ? .all : [])
            // This sets the color of the status bar. The app itself has only one color scheme.
            .preferredColorScheme(isLight ? .light : .dark)
        }
    }
}

/// The screens of the shared Kotlin code.
private struct GameView: UIViewControllerRepresentable {
    let onScreen: (_ immersive: Bool, _ light: Bool) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController { onScreen($0.boolValue, $1.boolValue) }
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
