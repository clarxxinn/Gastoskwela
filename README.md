# 🎓 Gastoskwela 1.2.0

*Track your gastos, manage your allowance.*

Gastoskwela is an offline Android budget tracker for students. Record your baon and daily expenses in Philippine pesos (₱), check how much you have left, and compare spending across days, weeks, months, or years. Room stores your records on the device.

**Android 8.0+ (API 26) · Version 1.2.0 · Version code 3**

[Download the 1.2.0 debug APK](https://github.com/clarxxinn/Gastoskwela/raw/refs/heads/main/apk/Gastoskwela-v1.2.0-debug.apk) · [Tagged 1.2.0 release](https://github.com/clarxxinn/Gastoskwela/releases/tag/v1.2.0)

## Install the current build

1. Download the [debug APK](apk/Gastoskwela-v1.2.0-debug.apk) from `main` on an Android device.
2. Open the downloaded file. If prompted, allow installation from the app you used to open it.
3. Launch Gastoskwela and choose an allowance preset or enter a custom amount and source.

The debug APK includes changes made after the 1.2.0 tag. It uses a different signing key from the release APK, so Android will block an in-place update over the release. Use a separate device or emulator for testing. Uninstalling Gastoskwela can erase your local records.

The APK was built from [`03c2da7`](https://github.com/clarxxinn/Gastoskwela/commit/03c2da72623febe07efa4773c675ca5a156e3d3e). Its SHA-256 checksum is

```text
5acd451c564bbfcdceb7a58ca7ab85adc231b54ed46f40057230c94525c4c993
```

## Using Gastoskwela

| Screen | What you can do |
| --- | --- |
| Home | Check your remaining balance, today’s spending, budget progress, and recent purchases. Open the add forms from Quick Actions. |
| Expenses | Search by description, payment method, notes, category, or date. Filter by category, tap a record to edit it, or long-press to delete it. |
| Allowance | Record money received and review opening balances, income, expenses, and remaining funds in History. |
| Reports | Select a date and period to compare spending with the previous period, see category shares, and explore trends. |

## Changes on main

- Home and Allowance use the same balance calculation. Future-dated entries count only when their date arrives.
- Saving an expense records its payment method, and editing the expense preserves it. The expense list shows payment details. Descriptions remain editable and searchable.
- The spending calculator has been removed from Home.
- Cards and filters stack on narrow screens. Layouts support landscape, larger text, and scrolling around the keyboard. Expense and allowance drafts survive activity recreation.
- Android’s system splash screen opens onboarding, allowance setup, or Home based on your setup progress.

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

The test suite includes seven JVM tests and seven instrumented tests. It covers balance calculations, peso input, launch routing, expense editing, draft restoration, navigation, and layout measurements for compact, landscape, and tablet-sized windows.

## Screenshots

The [screenshot gallery](screenshots/) shows an earlier build. The launch screen and some layouts have since changed.

<details>
<summary>View the original ten-screen overview</summary>

![Onboarding, allowance setup, dashboard, expenses, allowance history, and reports](screenshots/Gastoskwela%20Mobile%20App%20UI%20Screenshots.png)

</details>

## Project structure

| Path | Contents |
| --- | --- |
| [app/src/main](app/src/main/) | Kotlin source, Android manifest, layouts, icons, and strings |
| [app/src/test](app/src/test/) | Local JVM tests |
| [app/src/androidTest](app/src/androidTest/) | Device and emulator tests |
| [gradle](gradle/) | Gradle wrapper configuration and dependency versions |
| [documentation](documentation/) | Mobile Application Development project documentation |

## 👨‍💻 Project Team Members

Gastoskwela is a group final project for Mobile Application Development.

| Team Member | GitHub Account |
|---|---|
| Rainier James Rodiel | [@clarxxinn](https://github.com/clarxxinn) |
| Raeven Perez | [@raemprz](https://github.com/raemprz) |
| John Erick Eugenio | — |
| Catherine Talucud | — |
| Maxwell Alfaro | — |

### GitHub Contributors

The following team members have recorded contributions in the repository's Git history:

- [Rainier James Rodiel (@clarxxinn)](https://github.com/clarxxinn)
- [Raeven Perez (@raemprz)](https://github.com/raemprz)
