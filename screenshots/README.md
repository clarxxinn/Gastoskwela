<img src="../docs/assets/gastoskwela-logo.png" width="80" alt="Gastoskwela kitten wearing a graduation cap">

# Gastoskwela screenshots · 1.3.3

[Back to Gastoskwela](../README.md) · [View the full-size logo](../docs/assets/gastoskwela-logo.png) · [Download v1.3.3 APK](https://github.com/clarxxinn/Gastoskwela/raw/refs/tags/v1.3.3/apk/Gastoskwela-v1.3.3.apk)

Select a screen to see it at full size. These Android renders show sample records. The same ₱2,000 in allowances and ₱760 in spending leave ₱1,240 on Home, Allowance, and History.

## First launch and setup

| Splash | Track expenses | Check balance |
| :---: | :---: | :---: |
| [![Kitten in a graduation cap above the Gastoskwela name on a purple background](01-splash.png)](01-splash.png) | [![Onboarding for recording food, fares, and school supplies](02-track-expenses.png)](02-track-expenses.png) | [![Onboarding for checking the available balance](03-check-balance.png)](03-check-balance.png) |

| Spending insights | Set up baon | Custom allowance |
| :---: | :---: | :---: |
| [![Onboarding for reviewing spending by day and category](04-spending-insights.png)](04-spending-insights.png) | [![Daily, weekly, monthly, and custom allowance choices](05-set-up-baon.png)](05-set-up-baon.png) | [![Custom allowance amount, source, and date](06-custom-allowance.png)](06-custom-allowance.png) |

## Daily spending

| Home | Expenses | Add expense |
| :---: | :---: | :---: |
| [![Balance, quick add shortcuts, today’s spending, and recent purchases](07-home.png)](07-home.png) | [![Search and category filters above expenses grouped by date](08-expenses.png)](08-expenses.png) | [![Expense form with eight categories and a payment picker](09-add-expense.png)](09-add-expense.png) |

## Editing and allowance

| Edit expense | Allowance | Add allowance |
| :---: | :---: | :---: |
| [![Editing an ₱85 canteen lunch](10-edit-expense.png)](10-edit-expense.png) | [![Available balance, totals received and spent, and allowance records](11-allowance.png)](11-allowance.png) | [![New allowance form with source, date, and optional notes](12-add-allowance.png)](12-add-allowance.png) |

## Records and reports

| Edit allowance | History | Reports |
| :---: | :---: | :---: |
| [![Editing the ₱1,500 weekly baon](13-edit-allowance.png)](13-edit-allowance.png) | [![Opening and closing balances with the transaction list](14-history.png)](14-history.png) | [![Seven-day spending chart and category shares](15-reports.png)](15-reports.png) |

## Compact phones

| Home | Quick add |
| :---: | :---: |
| [![Home on a narrow phone](16-compact-home.png)](16-compact-home.png) | [![Add expense on a narrow phone with School preselected](17-compact-quick-add.png)](17-compact-quick-add.png) |

## Regenerate the screenshots

[GastoskwelaScreensTest](../app/src/test/java/com/clarxxinn/gastoskwela/GastoskwelaScreensTest.kt) uses Robolectric’s native graphics mode on API 35. It draws the launch artwork on the splash background and captures the Android views without system bars. The main screens measure 380 × 818 pixels. The compact views measure 320 × 640 pixels.

Run this command from the repository root to refresh the renders locally.

```sh
./gradlew :app:testDebugUnitTest --tests '*GastoskwelaScreensTest' --rerun-tasks
```

The test writes `01.png` through `15.png`, `compact.png`, and `school.png` to `app/build/gastoskwela/`. The last two correspond to gallery images 16 and 17. Dates follow the test device’s calendar.

The same command renders `gastoskwela-logo.png` from the app’s [header icon](../app/src/main/res/drawable/ic_brand.xml). Copy it from `app/build/gastoskwela/` to `docs/assets/` to refresh the logo on the website and in both READMEs. The 512 × 512 PNG has transparent corners and no outer margin.

When a screenshot changes, replace its numbered PNG here and the matching file in `docs/assets/` if the website uses it. Review each image for personal data before publishing.
