# Zigzug

Zigzug gives a card game a new turn order in each round. The phone lies in the middle of the table and shows whose turn it is. A tap anywhere gives the turn to the next player.

**[Homepage with video and user guide](https://dennisklein.github.io/zigzug-app/)** · **[Download the app](https://github.com/dennisklein/zigzug-app/releases/latest/download/zigzug.apk)** (Android 8.0 or later)

There is also an [app for the iPhone](#sign-the-iphone-file-of-a-release) (iOS 16 or later), but not in the App Store.

- 2 to 12 players, with 3D printed tokens or with names
- Six game styles, from the usual seat order to pure luck, and eight parameters for your own style
- Hold a symbol to take a player out, to skip a turn, or to bring a player forward
- Undo for each step
- Print files for the tokens, for 3D printers with 4 colors
- English and German, without ads, accounts, internet access or permissions

## Folders

| Folder | Content |
|---|---|
| `shared/` | The rules, the screens and the texts of both apps (Kotlin, Compose Multiplatform) |
| `app/` | The Android app: start, sounds, saved data and the app icon |
| `ios/` | The iPhone app: the Xcode project and a test that plays with the app |
| `tokens/print/` | The print files, which the apps also contain |
| `site/` | The homepage, plain HTML without a build step. The workflow `pages.yml` publishes it |
| `ci/` | Scripts that play a short game with the real APK and build the iPhone file |

The rules of the turn order are in [`TurnOrder.kt`](shared/src/commonMain/kotlin/io/github/dennisklein/zigzug/game/TurnOrder.kt), and the events of a game are in [`Game.kt`](shared/src/commonMain/kotlin/io/github/dennisklein/zigzug/game/Game.kt).

## Build the Android app

You need JDK 17 or later and the Android SDK.

```sh
./gradlew :app:installDebug            # install on the connected phone
./gradlew :shared:testAndroidHostTest  # test the rules
./gradlew :app:testDebugUnitTest       # test the screens, without a phone
./gradlew :app:testDebugUnitTest -Pscreenshots=/tmp/zigzug   # also write pictures of the screens
```

## Build the iPhone app

You need a Mac with Xcode 26 and JDK 17 or later. Open `ios/Zigzug.xcodeproj` and start the scheme Zigzug. Xcode also compiles the shared code. For a real iPhone, select your team in "Signing & Capabilities".

```sh
./gradlew :shared:iosSimulatorArm64Test    # test the rules
xcodebuild test -project ios/Zigzug.xcodeproj -scheme Zigzug -destination "platform=iOS Simulator,name=iPhone 17"
```

Without a Mac, `./gradlew :shared:compileKotlinIosArm64` finds errors in the shared code. The workflow `ios.yml` does the rest: it plays with the app on two simulators and builds an app file without a signature.

## Sign the iPhone file of a release

Zigzug is not in the App Store. The file `zigzug-unsigned.ipa` of a release is for people who sign apps with their own Apple Account, for example with [Sideloadly](https://sideloadly.io) on a computer. With a free account, the app works for 7 days. Then you must sign it again.

## Publish a release

1. Increase `versionCode` and `versionName` in `app/build.gradle.kts`. The iPhone app gets the same version.
2. Merge the change to `main`. The release workflow builds both apps, signs the APK and publishes the files.

The workflow needs two repository secrets: `ZIGZUG_KEYSTORE_BASE64` (a PKCS12 file with the key `zigzug`) and `ZIGZUG_KEYSTORE_PASSWORD`. Always use the same key, because Android refuses an update with a different key.

## License

[MIT](LICENSE). The font [Rubik](https://github.com/googlefonts/rubik) has the [SIL Open Font License](shared/src/commonMain/composeResources/files/rubik-font-license.txt).
