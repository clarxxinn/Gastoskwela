<p align="center">
  <a href="https://clarxxinn.github.io/Gastoskwela/"><img src="docs/assets/gastoskwela-logo.png" width="96" height="96" alt="Gastoskwela kitten wearing a graduation cap"></a>
</p>

<h1 align="center">Gastoskwela</h1>

<p align="center">
  A free, offline Android budget tracker for Filipino students.<br>
  Track your baon, log expenses, and see how many pesos you have left.
</p>

<p align="center">
  <strong><a href="https://github.com/clarxxinn/Gastoskwela/raw/refs/tags/v1.3.3/apk/Gastoskwela-v1.3.3.apk">Download APK</a></strong> ·
  <a href="https://clarxxinn.github.io/Gastoskwela/">Website</a> ·
  <a href="https://github.com/clarxxinn/Gastoskwela/releases/latest">Release notes</a> ·
  <a href="screenshots/README.md">All screenshots</a>
</p>

<p align="center">v1.3.3 · Android 8.0+ · 7.8 MiB · No account required</p>

| Home | Add expense | Reports |
| :---: | :---: | :---: |
| [![Home screen with the remaining balance and recent purchases](screenshots/07-home.png)](screenshots/07-home.png) | [![Add an expense with a category and payment method](screenshots/09-add-expense.png)](screenshots/09-add-expense.png) | [![Daily spending chart and category totals](screenshots/15-reports.png)](screenshots/15-reports.png) |

## Track your baon

Start with ₱200, spend ₱85 on lunch and ₱20 on a jeepney ride, and Home shows **₱95 left**.

- **Record allowances.** Choose a preset or enter your own amount. Add a new allowance each time you receive money.
- **Log purchases.** Use Quick add for Pagkain, Pamasahe, School, or Load. Search past expenses to correct an entry.
- **Check your balance.** Review money received and spent in [History](screenshots/14-history.png). Scheduled entries count when their date arrives.
- **Compare spending.** Choose Today, 7 days, 30 days, or Year in Reports. Tap a category to see individual purchases.

## Install or update

1. Download [Gastoskwela v1.3.3](https://github.com/clarxxinn/Gastoskwela/raw/refs/tags/v1.3.3/apk/Gastoskwela-v1.3.3.apk) on your Android device.
2. Open the file from Downloads. If prompted, allow your browser or file manager to install apps.
3. Choose **Install** or **Update**. You can turn the installation permission off afterward.

The GitHub APK is **debug-signed**. Versions 1.2.1 and 1.3.0 through 1.3.2 share its signing certificate. Version 1.2.0 used a different key. **Uninstalling can erase your records.**

<details>
<summary>Verify the v1.3.3 APK</summary>

Compare the SHA-256 of the downloaded file with this value.

```text
409637848292884ca2467afa517841eb3aed634c603eca32d8c12252ca324348
```

| System | Command |
| --- | --- |
| Linux | `sha256sum Gastoskwela-v1.3.3.apk` |
| macOS | `shasum -a 256 Gastoskwela-v1.3.3.apk` |
| PowerShell | `Get-FileHash .\Gastoskwela-v1.3.3.apk -Algorithm SHA256` |

</details>

## Privacy

Gastoskwela stores your records on your phone and works offline. The app [allows Android backups](app/src/main/AndroidManifest.xml), so your device’s backup settings apply. Tap the eye on Home or Allowance to hide amounts across the main screens.

## Support and development

[Report a bug or suggest a feature](https://github.com/clarxxinn/Gastoskwela/issues/new/choose) · [Build and test](.github/CONTRIBUTING.md) · [Watch the app demo](video/Gastoskwela-Showcase-1080p.mp4)

GitHub issues are public. Use sample amounts and remove personal information from screenshots.

<details>
<summary>Credits and third-party licenses</summary>

Created by [Rainier James Rodiel](https://github.com/clarxxinn), [Raeven Perez](https://github.com/raemprz), John Erick Eugenio, Catherine Talucud, and Maxwell Alfaro. [View contributors](https://github.com/clarxxinn/Gastoskwela/graphs/contributors).

Gastoskwela uses [Nunito](app/src/main/assets/licenses/Nunito.txt) and [Lucide icons](app/src/main/assets/licenses/Lucide.txt).

</details>
