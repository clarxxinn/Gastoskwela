<img src="documentation/baon-club-logo.png" width="80" alt="Gray-and-white Baon Club kitten wearing a graduation cap">

# Gastoskwela · Baon Club

Gastoskwela is an offline Android budget tracker for students. Record your baon, log a jeepney ride or lunch, and see how much you have left in Philippine pesos (₱). Your records stay on your device in a Room database.

**Version 1.3.2 · Build 7 · Android 8.0+ (API 26)**

[Download the 1.3.2 debug APK](apk/Gastoskwela-v1.3.2-debug.apk?raw=true) · [Browse all 15 screens](screenshots/README.md) · [Previous release](https://github.com/clarxxinn/Gastoskwela/releases/tag/v1.2.1)

| Home | Add expense | Reports |
| :---: | :---: | :---: |
| [![Balance, quick add shortcuts, today’s spending, and recent purchases](screenshots/07-home.png)](screenshots/07-home.png) | [![Expense form with eight categories and a payment picker](screenshots/09-add-expense.png)](screenshots/09-add-expense.png) | [![Seven-day spending chart and category shares](screenshots/15-reports.png)](screenshots/15-reports.png) |

*Rendered from the Android app with sample transactions.*

## What’s new in 1.3.2

The new [Baon Club icon](documentation/baon-club-logo.png) features a gray-and-white kitten wearing a purple graduation cap. The kitten greets you on the [splash screen](screenshots/01-splash.png), changes expression during [onboarding](screenshots/02-track-expenses.png), and appears beside your balance on [Home](screenshots/07-home.png) and [Allowance](screenshots/11-allowance.png). Your Android launcher controls the outer shape of the app icon.

All 15 screens use the light theme, even when your phone is in dark mode. The cream background, dark text, yellow balance card, and purple buttons stay consistent throughout the app.

## What you can do

- **Set up your baon.** Pick a daily, weekly, or monthly preset, enter a custom amount with its source and date, or skip setup. A preset records one initial allowance.
- **Log a purchase quickly.** Tap Pagkain, Pamasahe, School, or Load on Home to open a form with the category selected. The full picker also includes Groceries, Projects, Subs, and Others.
- **Check your balance privately.** Tap the eye on Home or Allowance to hide amounts across the main screens. Tap it again to reveal them.
- **Find and edit records.** The Expenses screen groups purchases by day and shows daily totals. Filter by category or search descriptions, payment methods, notes, and dates. Tap a record to edit or delete it.
- **Compare spending.** History and Reports share Today, 7 days, 30 days, and Year controls. History shows opening and closing balances. Tap a category in Reports to see its expenses.

Future-dated records appear as **Scheduled** in the lists. They count toward balances and reports when their date arrives.

## Install or update

1. Download [Gastoskwela-v1.3.2-debug.apk](apk/Gastoskwela-v1.3.2-debug.apk?raw=true) on your Android device.
2. Open the APK. If Android asks, allow installation from the app you used to open it.
3. Choose **Update** if you have the repository’s 1.3.1, 1.3.0, or 1.2.1 build, or **Install** for a new installation.

The 1.3.2, 1.3.1, 1.3.0, and 1.2.1 APKs in this repository use the same signing certificate. The 1.2.0 APK uses a different certificate. If Android reports a signature conflict, use a separate device or emulator to try Baon Club. **Uninstalling Gastoskwela can erase your local records.**

### Verify the APK

Compare your download’s SHA-256 checksum with the value below.

```text
fbf9470904f061d93b54dec5681db30dbff400cd674325713136b72b56d0b961
```

## Build and test

The app uses Kotlin, XML layouts, Material Components, Room, and coroutines with Flow. Install Android SDK Platform 37 and use JDK 25 for the Gradle daemon. Open the project in Android Studio or run the wrapper from the repository root.

```sh
git clone https://github.com/clarxxinn/Gastoskwela.git
cd Gastoskwela
sh gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On Windows PowerShell, run the following inside the cloned repository.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. To run the instrumented tests, start an Android emulator or connect a test device and run `sh gradlew :app:connectedDebugAndroidTest` or `.\gradlew.bat :app:connectedDebugAndroidTest`.

### Verification for 1.3.2

| Check | Result |
| --- | --- |
| Debug APK | Built and signature verified |
| Local tests | 24 passed, including Robolectric tests on API 35 |
| Android lint | No issues found |
| Screenshot coverage | [15 screens and two compact phone views](screenshots/README.md) |
| Instrumented tests | Test APK built. Device and emulator tests have not been run for this build. |

The local suite checks that the mascot fits within Android’s adaptive icon and splash screen boundaries. It also covers setup retries, database migration, date changes, peso calculations, draft restoration, quick add, report filters, and scrolling through 5,000 expenses.

## Project structure

| Path | Contents |
| --- | --- |
| [apk](apk/) | Versioned debug builds |
| [screenshots](screenshots/README.md) | Baon Club gallery and instructions for regenerating the images |
| [app/src/main](app/src/main/) | Kotlin source, Android manifest, XML layouts, and design resources |
| [app/src/test](app/src/test/) | Local JVM and Robolectric tests |
| [app/src/androidTest](app/src/androidTest/) | Device and emulator tests |
| [gradle](gradle/) | Gradle wrapper and dependency versions |
| [documentation](documentation/) | Project documentation and original wireframe |

The app bundles [Nunito](app/src/main/assets/licenses/Nunito.txt) under the SIL Open Font License and [Lucide icons](app/src/main/assets/licenses/Lucide.txt) under the licenses included with the icon set.

## Project team

Gastoskwela is a group final project for Mobile Application Development.

| Team Member | GitHub Account |
|---|---|
| Rainier James Rodiel | [@clarxxinn](https://github.com/clarxxinn) |
| Raeven Perez | [@raemprz](https://github.com/raemprz) |
| John Erick Eugenio | — |
| Catherine Talucud | — |
| Maxwell Alfaro | — |

### GitHub Contributors

- [Rainier James Rodiel (@clarxxinn)](https://github.com/clarxxinn)
- [Raeven Perez (@raemprz)](https://github.com/raemprz)
