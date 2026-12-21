# 🎓 Gastoskwela 1.2.1

*Track your gastos, manage your allowance.*

Gastoskwela is an offline Android budget tracker for students. Record your baon and expenses in Philippine pesos (₱), check your remaining balance, and compare spending across days, weeks, months, or years. Room stores your records on the device.

**Android 8.0+ (API 26) · Version 1.2.1 · Version code 4**

[Download the 1.2.1 debug APK](https://github.com/clarxxinn/Gastoskwela/raw/refs/heads/main/apk/Gastoskwela-v1.2.1-debug.apk) · [Previous tagged release (1.2.0)](https://github.com/clarxxinn/Gastoskwela/releases/tag/v1.2.0)

## Install the debug build

> **Already using Gastoskwela?** This APK uses a different signing key from the previous 1.2.0 debug APK. Android will block an in-place update between them. Use a separate device or emulator to try this build. Uninstalling your current app can erase your records.

1. Download [Gastoskwela-v1.2.1-debug.apk](apk/Gastoskwela-v1.2.1-debug.apk) on an Android device.
2. Open the file. If prompted, allow installation from the app you used to open it.
3. Launch Gastoskwela and choose an allowance preset or enter a custom amount and source.

The APK was built from [`977e55a`](https://github.com/clarxxinn/Gastoskwela/commit/977e55af69c3796132fa71f396a7a8c93a0ee23b). To verify your download, compare its SHA-256 checksum with the value below.

```text
3482e070dea5b590016947a0c3078df98b4851f799935fd4bb80e4e464936680
```

## What changed in 1.2.1

- **Setup retries are safe.** Room saves the first allowance and setup completion together. The database migration preserves existing records and recognizes earlier setup entries.
- **Scheduled entries stay separate.** Future expenses and allowances are marked **Scheduled** in the record lists. Home, History, and Reports count them when their date arrives.
- **Balances refresh at midnight.** The app also responds to clock and time zone changes. If you selected a past period, it stays selected.
- **Totals stay accurate.** Balances, period summaries, and charts add centavos exactly, even when the total exceeds the storage limit of a single record.
- **Long lists reuse rows.** Expenses, Allowance, and History use RecyclerView. Expense searches run in the background.
- **Categories agree across screens.** Older names such as Food and Pagkain count toward one category in filters and reports.
- **Setup transitions use the AndroidX animation API.** The build also uses Gradle 9.9.4.

## Using Gastoskwela

| Screen | What you can do |
| --- | --- |
| Home | Check your remaining balance, today’s spending, budget progress, and recent purchases. Open the add forms from Quick Actions. |
| Expenses | Search by description, payment method, notes, category, or date. Filter by category, tap a record to edit it, or long-press to delete it. |
| Allowance | Record money received and review opening balances, income, expenses, and remaining funds in History. |
| Reports | Select a date and period to compare spending with the previous period, see category shares, and explore trends. |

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

### Verification for 1.2.1

| Check | Result |
| --- | --- |
| Clean debug build | Passed |
| Local tests | 20 passed, including Robolectric tests on API 35 |
| Android lint | No issues found |
| Instrumented tests | Test APK built. The eight device tests still need a device or emulator. |

The local suite covers setup retries, database migration, date changes, balance calculations, peso input, category aliases, expense editing, draft restoration, and scrolling through 5,000 expenses. The device suite also checks the splash icon mask and layouts on compact phones, landscape windows, and tablets.

## Screenshots

The [screenshot gallery](screenshots/) shows an earlier build. The launch screen and some layouts have since changed.

<details>
<summary>View the original ten-screen overview</summary>

![Onboarding, allowance setup, dashboard, expenses, allowance history, and reports](screenshots/Gastoskwela%20Mobile%20App%20UI%20Screenshots.png)

</details>

## Project structure

| Path | Contents |
| --- | --- |
| [apk](apk/) | Versioned debug builds |
| [app/src/main](app/src/main/) | Kotlin source, Android manifest, layouts, icons, and strings |
| [app/src/test](app/src/test/) | Local JVM and Robolectric tests |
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
