import XCTest

/// Plays with the real app. With the environment variable SCREENSHOTS, it saves pictures in this folder.
@MainActor
final class PlayTest: XCTestCase {
    private let app = XCUIApplication()

    override func setUp() async throws {
        continueAfterFailure = false
    }

    override func tearDown() async throws {
        if let run = testRun, run.totalFailureCount > 0 {
            picture("failure-\(name.filter(\.isLetter))")
            print(app.debugDescription)
        }
    }

    func testShortGame() throws {
        openNewApp()
        picture("start")
        tap("New table")
        for token in ["Moon", "Duck", "Key", "Umbrella", "Cactus"] { tap(token) }
        picture("who-plays")
        tap("5 players. Continue")
        find("Where is Moon.")
        picture("seats")
        tap("Spread evenly")
        tap("Continue")
        find("Bluff.*")
        picture("game-style")
        tap("Start")

        let first = activePlayer()
        picture("turn")
        at(0.5, 0.75).tap()
        let second = activePlayer(after: first)

        at(0.5, 0.5).press(forDuration: 1)
        find("Out of the game")
        picture("player-menu")
        tap("Out of the game")
        let third = activePlayer(after: second)
        XCTAssertNotEqual(third, first, "\(third) is the wrong player after \(second) is out")

        app.terminate()
        app.launchArguments.removeAll { $0 == "-state" || $0.isEmpty }
        app.launch()
        tap("Continue the game")
        XCTAssertEqual(activePlayer(), third, "The game is lost after a restart")
        tap("Menu")
        find(".*4 players in the game")
        picture("table-menu")
        tap("End the game")
        find("Order of leaving")
        picture("result")
    }

    func testSeatsAtTheScreenEdge() throws {
        openNewApp()
        tap("New table")
        for token in ["Moon", "Duck", "Key"] { tap(token) }
        tap("Names")
        let field = find("Name for Duck.*")
        field.tap()
        field.typeText("Ben")
        picture("names")
        tap("Continue")
        find("Where is Moon.")
        at(0.5, 0.985).tap()
        find("Where is Ben.")
        at(0.015, 0.4).tap()
        find("Where is Key.")
        picture("seats-edge")
        tap("Back")
        find("Where is Ben.")
        at(0.015, 0.4).tap()
        find("Where is Key.")
        at(0.985, 0.4).tap()
        find("All players have a seat")
        tap("Continue")
        find("Game style")

        // The gesture from the left edge is the usual way back on the iPhone.
        at(0, 0.5).press(forDuration: 0.05, thenDragTo: at(0.8, 0.5))
        find("Where is Moon.")
        tap("Back")
        find("Who plays.")
        tap("Back")
        find("A new turn order in each round")
    }

    func testPrintFiles() throws {
        openNewApp()
        tap("Print your tokens")
        find("Your slicer")
        picture("print")
        tap("Share")
        let sheet = app.otherElements["ActivityListView"]
        XCTAssertTrue(sheet.waitForExistence(timeout: 20), "No share sheet")
        picture("print-share")
        at(0.5, 0.1).tap()
        XCTAssertTrue(sheet.waitForNonExistence(timeout: 20), "The share sheet does not close")
        tap("Save file")
        let save = app.navigationBars.buttons["Save"]
        XCTAssertTrue(save.waitForExistence(timeout: 30), "No folder selection")
        picture("print-save")
        save.tap()
        find("The file is saved.")
    }

    func testGerman() throws {
        openNewApp(language: "de")
        tap("Neuer Tisch")
        for token in ["Mond", "Ente", "Schlüssel"] { tap(token) }
        picture("de-who-plays")
        tap("3 Spieler. Weiter")
        tap("Gleichmäßig verteilen")
        tap("Weiter")
        picture("de-game-style")
        tap("Start")
        find(".* ist am Zug. Tippen für den nächsten Zug.")
        picture("de-turn")
    }

    // MARK: -

    /// The argument "-state" hides the saved data of an earlier test.
    private func openNewApp(language: String = "en") {
        app.launchArguments = ["-AppleLanguages", "(\(language))", "-AppleLocale", language, "-state", ""]
        app.launch()
    }

    /// Waits for an element of the app with a label that is equal to the regular expression.
    /// The keyboard has its own window. On a new iPhone, it shows a tip that also has a button "Continue".
    @discardableResult
    private func find(_ pattern: String, file: StaticString = #filePath, line: UInt = #line) -> XCUIElement {
        let element = app.windows.element(boundBy: 0).descendants(matching: .any)
            .matching(NSPredicate(format: "label MATCHES %@", pattern)).firstMatch
        XCTAssertTrue(element.waitForExistence(timeout: 20), "Not on the screen: \(pattern)", file: file, line: line)
        return element
    }

    private func tap(_ label: String, file: StaticString = #filePath, line: UInt = #line) {
        find(NSRegularExpression.escapedPattern(for: label), file: file, line: line).tap()
    }

    /// A place on the screen. The values go from 0 to 1.
    private func at(_ x: CGFloat, _ y: CGFloat) -> XCUICoordinate {
        app.coordinate(withNormalizedOffset: CGVector(dx: x, dy: y))
    }

    private func activePlayer(after previous: String? = nil, file: StaticString = #filePath, line: UInt = #line) -> String {
        let others = previous.map { "(?!\($0) )" } ?? ""
        let label = find(others + ".* plays\\. Tap for the next turn\\.", file: file, line: line).label
        // The app ignores taps directly after each turn.
        Thread.sleep(forTimeInterval: 1)
        return label.components(separatedBy: " plays")[0]
    }

    private func picture(_ name: String) {
        guard let folder = ProcessInfo.processInfo.environment["SCREENSHOTS"] else { return }
        Thread.sleep(forTimeInterval: 1)
        let file = URL(fileURLWithPath: folder).appendingPathComponent("\(name).png")
        try? XCUIScreen.main.screenshot().pngRepresentation.write(to: file)
    }
}
