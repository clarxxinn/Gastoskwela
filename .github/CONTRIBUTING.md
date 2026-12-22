# Contributing to Gastoskwela

[Download the app](https://clarxxinn.github.io/Gastoskwela/) · [Browse issues](https://github.com/clarxxinn/Gastoskwela/issues) · [View screenshots](../screenshots/README.md)

## Report a problem

Check existing issues first. Include your app version, Android version, and the steps that reproduce the problem. Use fictional amounts and descriptions. Keep personal financial records, device identifiers, and signing files out of public issues and pull requests.

## Build and test

Gastoskwela uses Kotlin, XML layouts, Material Components, Room, coroutines, and Flow. Install Android SDK Platform 37 and use JDK 25 for the [Gradle daemon](../gradle/gradle-daemon-jvm.properties).

```sh
git clone https://github.com/clarxxinn/Gastoskwela.git
cd Gastoskwela
```

Open the repository in Android Studio or run the Gradle wrapper from the repository root.

| Task | Linux or macOS | Windows PowerShell |
| --- | --- | --- |
| Build a debug APK | `./gradlew :app:assembleDebug` | `.\gradlew.bat :app:assembleDebug` |
| Run unit tests and lint | `./gradlew :app:testDebugUnitTest :app:lintDebug` | `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug` |
| Run tests on a device or emulator | `./gradlew :app:connectedDebugAndroidTest` | `.\gradlew.bat :app:connectedDebugAndroidTest` |

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Local builds can use a different signing key from the downloadable APK. Use a test device or emulator to avoid losing existing records.

## Make a change

- Keep changes focused. For a bug fix, add a regression test when possible.
- Run the relevant tests and lint. Describe what you tested in the pull request.
- For UI changes, check both regular and compact phones. Follow the [screenshot guide](../screenshots/README.md#regenerate-the-screenshots) to refresh affected images.
- Keep Android Studio settings, generated builds, and signing keys local.

## Website and downloads

GitHub Pages publishes [docs/](../docs/) from `main`. Preview it locally with `python3 -m http.server 8000 --directory docs` and open [localhost](http://localhost:8000/).

The [download script](../docs/site.js) checks the latest GitHub release for an asset named `Gastoskwela-vX.Y.Z.apk`, then checks the same filename in the tag’s `apk/` directory. Keep the direct download links, version, size, checksum, and signing information in the website and READMEs consistent with the published file. Verify the download without signing in.

Release builds should use a dedicated signing key. Before changing certificates, plan how people using existing builds can keep their records. Never commit a private key or password.
