<p align="center">
  <img src="documentation/gastoskwela-logo.png" width="104" height="104" alt="Gastoskwela’s gray-and-white kitten wearing a purple graduation cap">
</p>

<h1 align="center">Gastoskwela</h1>

<p align="center">
  An offline Android budget tracker for students in the Philippines.<br>
  Record your baon, track everyday expenses, and see how many pesos you have left.
</p>

<p align="center">
  <strong><a href="apk/Gastoskwela-v1.3.2-debug.apk?raw=true">Download v1.3.2 debug APK</a></strong> ·
  <a href="screenshots/README.md">View all 15 screens</a> ·
  <a href="#build-and-test">Build and test</a>
</p>

<p align="center">Android 8.0+ (API 26) · Build 7 · 7.8 MiB · No account required</p>

| Home | Add expense | Reports |
| :---: | :---: | :---: |
| [![Home showing ₱1,240 left and ₱120 spent today](screenshots/07-home.png)](screenshots/07-home.png) | [![Expense form with eight categories, date, payment method, and notes](screenshots/09-add-expense.png)](screenshots/09-add-expense.png) | [![Seven-day report showing ₱760 spent across six categories](screenshots/15-reports.png)](screenshots/15-reports.png) |

The screenshots use sample records. With **₱2,000 received** and **₱760 spent**, Home shows **₱1,240 left**. The ₱120 spent today is already included in that ₱760. Tap a screenshot to see it at full size.

## What’s new in v1.3.2

A gray-and-white kitten in a graduation cap replaces the coin mascot on the [app icon](documentation/gastoskwela-logo.png), [splash screen](screenshots/01-splash.png), and balance cards. Watch the kitten [smile](screenshots/03-check-balance.png) and [wink](screenshots/04-spending-insights.png) during setup. The app keeps its light theme even when your phone uses dark mode.

## Install or update

1. Download [Gastoskwela-v1.3.2-debug.apk](apk/Gastoskwela-v1.3.2-debug.apk?raw=true) on your Android device.
2. Open the file. If Android prompts you, allow the browser or file manager you used to install the APK.
3. Choose **Install** for a new installation or **Update** if you have the repository’s v1.2.1, v1.3.0, or v1.3.1 build. These builds share the v1.3.2 signing certificate.

**Upgrading from v1.2.0?** That APK uses a different signing certificate. Try v1.3.2 on a separate device or emulator if you need to keep your existing records. Uninstalling Gastoskwela can erase them.

<details>
<summary>Verify the v1.3.2 APK download</summary>

Run the command for your system from the folder containing the downloaded file.

| System | Command |
| --- | --- |
| Linux | `sha256sum Gastoskwela-v1.3.2-debug.apk` |
| macOS | `shasum -a 256 Gastoskwela-v1.3.2-debug.apk` |
| Windows PowerShell | `Get-FileHash .\Gastoskwela-v1.3.2-debug.apk -Algorithm SHA256` |

The SHA-256 value should match the following checksum, ignoring letter case.

```text
fbf9470904f061d93b54dec5681db30dbff400cd674325713136b72b56d0b961
```

</details>

## Track your first day

1. **Set up your baon.** On the [setup screen](screenshots/05-set-up-baon.png), choose **Daily** (₱200), **Weekly** (₱1,000), **Monthly** (₱4,000), or [Custom](screenshots/06-custom-allowance.png). Each preset records one allowance. Use **Add allowance** whenever you receive more money. You can also choose **Skip for now**.
2. **Log lunch.** On Home, tap **Pagkain** under **Quick add**. Enter ₱85, add “Lunch at the canteen” as the description, check the date and payment method, then tap **Save expense**.
3. **Record your ride.** Tap **Pamasahe** and save a ₱20 jeepney ride. If you started with ₱200, Home now shows **₱95 left**.
4. **Review your spending.** Open [Reports](screenshots/15-reports.png) and choose **Today**. Tap a category to see the purchases behind its total.

## Find your records

| To do this | Go here |
| --- | --- |
| Add a purchase | **Home → Add expense** offers Pagkain, Pamasahe, School, Load, Groceries, Projects, Subs, and Others. The first four also have Quick add shortcuts. |
| Find or correct an expense | [Expenses](screenshots/08-expenses.png) groups purchases by day. Filter by category or search by description, notes, payment method, or date. Tap a record to [edit or delete it](screenshots/10-edit-expense.png). |
| Review money received | [Allowance → Overview](screenshots/11-allowance.png) lists your allowances. Tap one to [edit its amount, source, or date](screenshots/13-edit-allowance.png). |
| Check where a balance came from | [Allowance → History](screenshots/14-history.png) shows your opening balance, money received, spending, and closing balance. |
| Compare periods | **History** and **Reports** offer Today, 7 days, 30 days, and Year. Use the arrows to move between periods or tap the date to choose one. |

**Future dates.** Entries marked **Scheduled** appear in the lists immediately. They affect the balance and reports when their date arrives.

**Privacy and storage.** Tap the eye on Home or Allowance to hide amounts across the main screens. Gastoskwela stores records locally in Room and works without an internet connection. The [Android manifest](app/src/main/AndroidManifest.xml) allows system backups, so your device’s backup settings may also apply.

## Build and test

The app uses Kotlin, XML layouts, Material Components, Room, coroutines, and Flow. Install Android SDK Platform 37 and use JDK 25 for the [Gradle daemon](gradle/gradle-daemon-jvm.properties).

```sh
git clone https://github.com/clarxxinn/Gastoskwela.git
cd Gastoskwela
```

Open the project in Android Studio or run the included Gradle wrapper from the repository root.

| Task | macOS or Linux | Windows PowerShell |
| --- | --- | --- |
| Build the debug APK | `sh gradlew :app:assembleDebug` | `.\gradlew.bat :app:assembleDebug` |
| Run local tests and lint | `sh gradlew :app:testDebugUnitTest :app:lintDebug` | `.\gradlew.bat :app:testDebugUnitTest :app:lintDebug` |
| Run tests on a connected device or emulator | `sh gradlew :app:connectedDebugAndroidTest` | `.\gradlew.bat :app:connectedDebugAndroidTest` |

The wrapper writes the debug APK to `app/build/outputs/apk/debug/app-debug.apk`. To refresh the gallery, follow the [screenshot instructions](screenshots/README.md#regenerate-the-screenshots).

### Verification for v1.3.2

| Check | Result |
| --- | --- |
| Debug APK | Built and signature verified |
| Local tests | 25 passed, including Robolectric tests on API 35 |
| Android lint | No issues found |
| Screenshots | [15 screens and two compact phone views](screenshots/README.md) |
| Instrumented tests | Test APK built. Device and emulator tests have not been run for this build. |

The local tests cover setup retries, database migration, date changes, peso calculations, draft restoration, quick add, report filters, and scrolling through 5,000 expenses. They also check the launcher artwork, splash screen, and kitten on each onboarding page.

## Project files

| Path | Contents |
| --- | --- |
| [apk](apk/) | Versioned debug builds |
| [app/src/main](app/src/main/) | Kotlin source, Android manifest, XML layouts, and artwork |
| [app/src/test](app/src/test/) | Local JVM and Robolectric tests |
| [app/src/androidTest](app/src/androidTest/) | Device and emulator tests |
| [gradle](gradle/) | Gradle wrapper and dependency versions |
| [documentation](documentation/) | Project documentation, original wireframe, and kitten logo |

The app bundles [Nunito](app/src/main/assets/licenses/Nunito.txt) under the SIL Open Font License and [Lucide icons](app/src/main/assets/licenses/Lucide.txt) under the licenses included with the icon set.

## Project team

Gastoskwela is a group final project for Mobile Application Development.

| Team member | GitHub account |
| --- | --- |
| Rainier James Rodiel | [@clarxxinn](https://github.com/clarxxinn) |
| Raeven Perez | [@raemprz](https://github.com/raemprz) |
| John Erick Eugenio | — |
| Catherine Talucud | — |
| Maxwell Alfaro | — |

[View GitHub contributors](https://github.com/clarxxinn/Gastoskwela/graphs/contributors)
