# Baon Club screenshots

[Back to Gastoskwela](../README.md) · [Download the 1.3.0 debug APK](https://github.com/clarxxinn/Gastoskwela/raw/refs/heads/main/apk/Gastoskwela-v1.3.0-debug.apk)

Select a screen to see it at full size. These Android renders show sample records. The same ₱2,000 in allowances and ₱760 in spending leave ₱1,240 on Home, Allowance, and History.

## First launch and setup

| Splash | Track expenses | Check balance |
| :---: | :---: | :---: |
| [![Gastoskwela’s smiling coin mascot on a purple background](01-splash.png)](01-splash.png) | [![Onboarding for recording food, fares, and school supplies](02-track-expenses.png)](02-track-expenses.png) | [![Onboarding for checking the available balance](03-check-balance.png)](03-check-balance.png) |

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

## Compact phones in dark mode

| Home in dark mode | Quick add in dark mode |
| :---: | :---: |
| [![Home on a narrow phone with the dark palette](16-home-in-dark-mode.png)](16-home-in-dark-mode.png) | [![Add expense on a narrow phone with School preselected](17-quick-add-in-dark-mode.png)](17-quick-add-in-dark-mode.png) |

## Regenerate the screenshots

[BaonClubTest](../app/src/test/java/com/clarxxinn/gastoskwela/BaonClubTest.kt) uses Robolectric’s native graphics mode on API 35. It draws the launch artwork on the splash background and captures the Android views without system bars. The main screens measure 380 × 818 pixels. The compact views measure 320 × 640 pixels.

Run this command from the repository root to refresh the renders locally.

```sh
sh gradlew :app:testDebugUnitTest --tests '*BaonClubTest' --rerun-tasks
```

The test writes `01.png` through `15.png`, `night.png`, and `school.png` to `app/build/baon-club/`. The last two correspond to gallery images 16 and 17. Dates follow the test device’s calendar.
