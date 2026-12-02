<div align="center">

# 💸 Kharcha

**Your spending, captured automatically from bank SMS.**
Kharcha reads your debit alerts, asks what each payment was for, and helps you plan with budgets, Needs & Wants, fixed expenses and splits, all on your phone.

![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white)
![Local first](https://img.shields.io/badge/data-on--device-0B0F1A)
![Version](https://img.shields.io/badge/version-1.8-7C9CFF)

</div>

> The screens below are illustrative mock-ups with sample data, not real personal finances.

## 📱 Screens

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/overview.png" width="300" alt="Overview"><br><sub><b>Overview</b> · totals, payment method and card split, budgets, fixed expenses</sub></td>
    <td align="center"><img src="docs/screenshots/activity.png" width="300" alt="Activity"><br><sub><b>Activity</b> · every payment, split badges, card colours, Need / Want filters</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/plan.png" width="300" alt="Needs and Wants"><br><sub><b>Needs/Wants tab</b> · percentage split of your income, live amounts, alert at any % or off</sub></td>
    <td align="center"><img src="docs/screenshots/split.png" width="300" alt="Split payment"><br><sub><b>Split</b> · equal, by % or by ₹ with a live balance</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/trends.png" width="300" alt="Trends"><br><sub><b>Trends</b> · weekly and monthly by category</sub></td>
    <td align="center"><img src="docs/screenshots/updates.png" width="300" alt="Updates"><br><sub><b>Updates</b> · in Customize → Updates; install new versions in-app, data kept</sub></td>
  </tr>
</table>

## 🧭 Navigation

The bottom bar has six tabs: **Overview**, **Activity**, **Needs/Wants**, **Owes**, **Trends** and **Pending** (payments waiting for a category). Categories, budgets, cards and **Updates** live under **⚙ Customize** on the Overview.

## ✨ Features

| | |
| --- | --- |
| **📩 Automatic capture** | Parses debit SMS from HDFC, Axis, SBI and ICICI, plus a generic parser for most other banks. Credits, OTPs and personal texts are ignored. |
| **📧 Email capture (Gmail)** | Sign in with Google (read-only). Reads only bank alert emails from the allowlisted senders, every 15 minutes or on *Sync now*. Signing in starts from that moment, so old bank mails are not imported. Each payment uses the same UPI reference as its SMS, so a payment seen by both is saved once. |
| **🔀 Capture switches** | Customize → *Capture sources* turns SMS and email capture on or off separately. |
| **🏷️ One-tap categorising** | A popup asks what each new payment was for, with *Save*, *Later* or *Ignore*. It only ever shows the payment you were notified about. |
| **🛡️ Needs, Wants & Savings** | Tag any payment as a *Need*, *Want* or *Saving*. This is separate from its category, so "Food" can be a need (groceries) or a want (dining out). |
| **🧮 Percentage split** | Enter your income and set the percentage for Needs and Wants. Savings is whatever is left. The rupee amounts are calculated for you. Presets for 50/30/20, 60/20/20 and 40/30/30. |
| **🔔 Alerts, your way** | For Needs, Wants and Savings choose *Off*, 50, 60, 70, 80, 90 or 100%. Off means no notification at all. Each level notifies once per month. |
| **💰 Category budgets** | Set a monthly limit per category in Customize. Overview shows progress that turns amber at 80% and red at 100%, with notifications. |
| **🔁 Fixed expenses** | Kharcha spots payments that repeat every month with a steady amount, and offers *Mark as fixed*. The *Fixed this month* list shows paid, partly paid, upcoming or not yet paid. |
| **👥 Splits** | Split equally, by percentage or by exact amount. Add people from your contacts or type a name. Your expense always counts only your own share. |
| **🤝 Who owes you** | The *Owes* tab lists what each person owes, with per-payment or bulk *Settled*. |
| **💳 Cards & methods** | Every card and payment method gets its own colour and name. Filter Overview and Activity by card. |
| **🎨 Customise** | Add, rename, recolour and delete categories. Pick any emoji for a category (60+ choices, including healthy food, or type your own). Set budgets, method colours and card names. |
| **📊 Trends** | Weekly and monthly category bars with change against the previous period. |
| **📤 Excel export** | Export any date range to a formatted `.xlsx` with split, card and category columns and totals. |
| **🔄 In-app updates** | Checks this repo for new versions, backs up your data, then downloads and installs the update. |

## 🔐 Privacy

- Transactions live **only on your phone** (Room database).
- Nothing is uploaded: no SMS, contacts or expenses leave the device.
- The only network calls go to GitHub (updates) and to Gmail (email capture, read-only, only when you sign in).
- Contacts are read only when you search them while splitting.

## 🛡️ Data safety policy

Your payment history is the most important thing in the app, so every release is built to keep it:

- **Incremental migrations only.** A database change is a new step that adds columns or tables (`ALTER TABLE … ADD COLUMN`, `CREATE TABLE IF NOT EXISTS`). Nothing drops or rewrites existing rows. The app never uses destructive fallback migrations.
- **Backup before every update.** Before an in-app update installs, the database is copied to private storage. The three newest copies are kept.
- **Same-key installs.** Updates install over the existing app, so your data stays where it is.
- **Version checks.** The publish script refuses a version code that is not higher than the published one, so installed copies always see the update.

| Schema | Added |
| --- | --- |
| v1 | Transactions table |
| v2 | Splits, cards, categories, settings |
| v3 | Fixed-expense rules table |
| v4 | Need / Want / Saving tag on each payment (new, empty column) |

## 🛠️ Tech stack

| Area | Choice |
| --- | --- |
| UI | Kotlin, Jetpack Compose, Material 3 |
| Storage | Room (SQLite), schema v4 with incremental migrations |
| SMS | `BroadcastReceiver` on `SMS_RECEIVED`, limited to alphanumeric bank senders |
| Email | Gmail REST API (read-only, `gmail.readonly`), Google Sign-In, WorkManager 15-minute sync, allowlisted bank senders |
| Alerts | Notification channels for payment prompts and budgets |
| Export | Hand-built OOXML zip, shared through a `FileProvider` |
| Updates | GitHub API + raw files, system package installer |
| Tests | JUnit 4: SMS parsing, split maths, recurring detection, plan alerts, version comparison |

## 🚀 Getting started

**You need:** Android Studio (or the Android SDK), JDK 17, and an Android 8.0+ phone or emulator.

```powershell
.\gradlew.bat testDebugUnitTest   # run unit tests
.\gradlew.bat installDebug        # install on a connected phone
```

On first launch, allow SMS and notification access. Contacts access is optional.

### 📧 Email capture setup

Email capture reads bank alert mail through Gmail, read-only. It is off until you sign in.

**Current limit:** the app is in Google testing mode, so only Gmail accounts on the developer's test-user list can sign in. To enable email capture for a new Gmail, contact the developer ([@aayushparikh22](https://github.com/aayushparikh22)) to add it. Access then works for the listed account until the developer changes the list. Publishing the app would remove this step, but needs Google's verification review.

Steps once you are on the list:

1. Customize → **Capture sources** → **Sign in with Google** → pick your Gmail → approve read-only access.
2. Turn on **Email alerts (Gmail)**. The app checks every 15 minutes, or tap **Sync now**.
3. Sign-in starts from that moment, so old bank mail is not imported. Only new payments arrive.

Notes:
- Only mail from the allowlisted bank senders is read. Other mail is ignored.
- A payment seen by both SMS and email is saved once, since both use the same UPI reference.
- Turn off a source at any time with its switch. Sign out removes the stored sign-in.

Regenerate the README mock-ups with `python scripts\make_screenshots.py` (requires Pillow). They are drawn at 2× so they stay sharp.

## 🧭 Project layout

```
app/src/main/java/com/spendcalci/
  MainActivity.kt            tabs, edit sheet, app shell and page routing
  CategoryPopupActivity.kt   popup for a new payment
  SmsReceiver.kt             receives bank SMS
  EmailSync.kt               reads bank alert mail from Gmail (read-only)
  SmsParser.kt               bank-specific and generic parsing
  Db.kt · Store.kt           Room schema, migrations, customisation store
  Kinds.kt                   Need / Want / Saving and plan maths
  Plan.kt                    Needs/Wants tab: this month, percentage split, alert choices
  Budgets.kt                 budget and plan alerts
  Recurring.kt · Planner.kt  fixed-expense detection and budget/fixed UI
  Split.kt · SplitPicker.kt  split model and editor
  OverviewScreen.kt          totals, method/card breakdown, plan card
  TransactionsScreen.kt      activity list, filters, export
  DebtsScreen.kt             Owes tab
  TrendsScreen.kt            weekly and monthly trends
  CustomizeScreen.kt         categories, emoji, budgets, colours, card names
  AddSheet.kt                manual expense entry
  Export.kt                  Excel writer
  Updater.kt · UpdatesScreen.kt  in-app updates
scripts/
  publish-update.ps1         build, publish and push an update
  make_screenshots.py        regenerate README mock-ups (2x)
updates/                     latest APK and latest.json
docs/screenshots/            README images
```

## 📦 Releases and in-app updates

Installed copies check this repository for updates on launch and from the **Updates** tab.

1. The app asks GitHub for the latest commit on `main`.
2. It reads `updates/latest.json` from that exact commit:
   ```json
   { "versionName": "1.8", "versionCode": 9, "notes": "What changed", "apk": "updates/Kharcha-1.8.apk" }
   ```
3. If `versionName` is newer than the installed version, the tab shows it and a badge appears. **Download & install** backs up your database, then opens Android's installer.

**To publish a release:**

1. Bump `versionName` and `versionCode` in `app/build.gradle.kts`.
2. If the database changes, add a new migration step (see the data safety policy). Never drop or rewrite tables.
3. Commit and push your source, then run:
   ```powershell
   .\scripts\publish-update.ps1 -Notes "What changed"
   ```

**Things to know:**

- **Keep the signing key the same.** Android only installs an update signed with the same key as the installed app. Publish from the machine that made the original install.
- Each release adds about 9 MB to git history. Move APKs to GitHub Releases if that grows.
- The repository must stay **public** for the app to read updates without a token.

## 🗺️ Roadmap

- Monthly summary email or notification on the 1st
- Backup and restore to a file you choose
- Multi-currency and foreign-card support
- Home-screen widget with Needs / Wants totals

## 📄 Licence

Personal project. All rights reserved unless a licence is added.
