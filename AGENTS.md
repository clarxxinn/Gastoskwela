# Repository Guidelines

## Project structure

Gastoskwela is an offline Android app with one Gradle module, `:app`. Kotlin sources live in `app/src/main/java/com/clarxxinn/gastoskwela/`. Activities sit at the package root.

- `fragments/` contains Home, Expenses, Allowance, and Reports. Custom charts live in `views/`.
- `data/` holds Room entities, DAOs, and `GastoskwelaDatabase`.
- `utils/` contains `FinanceCalculator` for totals and `MoneyUtils` for parsing and formatting pesos.

Keep layouts, drawables, fonts, and strings in `app/src/main/res/`. Use `screenshots/` for app previews and `documentation/` for project documents.

## Build, run, and check

Install Android SDK Platform 37. The Gradle daemon uses JDK 25. Run these commands from the repository root in PowerShell. On macOS or Linux, replace `.\gradlew.bat` with `./gradlew`.

| Command | Purpose |
| --- | --- |
| `.\gradlew.bat :app:assembleDebug` | Build `app/build/outputs/apk/debug/app-debug.apk`. |
| `.\gradlew.bat :app:installDebug` | Install on a connected device or emulator (API 26+). Launch Gastoskwela from the app drawer. |
| `.\gradlew.bat :app:lintDebug` | Run Android Lint. |
| `.\gradlew.bat :app:testDebugUnitTest` | Run local JVM tests. |
| `.\gradlew.bat :app:connectedDebugAndroidTest` | Run instrumented tests on a device or emulator. |

## Coding style and naming

Follow official Kotlin style with four-space indentation. Use PascalCase for classes, camelCase for functions and properties, and snake_case for resource filenames such as `fragment_expenses.xml` and `ic_expense_food.xml`. Reformat edited code in Android Studio.

Store and calculate amounts as `Long` centavos. Use `MoneyUtils.parseCentavos()` for input and `MoneyUtils.format()` for display.

## Testing guidelines

Put JUnit 4 tests in `app/src/test/java/` and AndroidX JUnit or Espresso tests in `app/src/androidTest/java/`. Mirror the production package. Follow `FinanceCalculatorTest` and name methods after expected behavior, such as `expensesReduceAvailableBalance()`.

No minimum coverage is configured. Add regression tests for balance changes. For Room changes, verify that records survive an app restart.

## Commits and pull requests

Use short, imperative commit subjects like `Fix release link in README.md`. Keep each commit focused on one change.

In the pull request, describe the change and its purpose, link related issues, and list checks run. Include before-and-after screenshots for UI changes and explain how database upgrades preserve existing records.
