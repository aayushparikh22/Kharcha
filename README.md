<div align="center">

# 💸 Kharcha

**Your spending, captured automatically from bank SMS.**
Kharcha reads your debit alerts, asks what each payment was for, and turns it into clear budgets, Splitwise-style splits and trends, all on your phone.

![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?logo=kotlin&logoColor=white)
![Local first](https://img.shields.io/badge/data-on--device-0B0F1A)
![Version](https://img.shields.io/badge/version-1.4-7C9CFF)

</div>

> The screens below are illustrative mock-ups with sample data, not real personal finances.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/overview.png" width="260" alt="Overview"><br><sub><b>Overview</b> · totals, payment method and card split</sub></td>
    <td align="center"><img src="docs/screenshots/activity.png" width="260" alt="Activity"><br><sub><b>Activity</b> · every payment, split badges, card colours</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/split.png" width="260" alt="Split payment"><br><sub><b>Split</b> · equal, by % or by ₹ with a live balance</sub></td>
    <td align="center"><img src="docs/screenshots/trends.png" width="260" alt="Trends"><br><sub><b>Trends</b> · weekly and monthly by category</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/screenshots/updates.png" width="260" alt="Updates"><br><sub><b>Updates</b> · install new versions in-app, data kept</sub></td>
  </tr>
</table>

## ✨ Features

| | |
| --- | --- |
| **📩 Automatic capture** | Parses debit SMS from HDFC, Axis, SBI and ICICI, plus a generic parser for most other banks. Credits, OTPs and personal texts are ignored. |
| **🏷️ One-tap categorising** | A popup asks what each new payment was for, with *Save*, *Later* or *Ignore*. It only ever shows the payment you were notified about. |
| **👥 Splits** | Split equally, by percentage or by exact amount. Add people from your contacts or type a name. Your expense always counts only your own share. |
| **🤝 Who owes you** | The *Owes* tab lists what each person owes, with per-payment or bulk *Settled*. |
| **💳 Cards & methods** | Every card and payment method gets its own colour and name. Filter Overview and Activity by card. |
| **🎨 Customise** | Add, rename, recolour and delete categories, set method colours and name your cards. |
| **📊 Trends** | Weekly and monthly category bars with change against the previous period. |
| **📤 Excel export** | Export any date range to a formatted `.xlsx` with split and card columns and totals. |
| **🔄 In-app updates** | Checks this repo for new versions, downloads and installs them. Your data is backed up first. |

## 🔐 Privacy

- Transactions live **only on your phone** (Room database).
- Nothing is uploaded: no SMS, contacts or expenses leave the device.
- The only network calls go to GitHub, and only to check for and download updates.
- Contacts are read only when you search them while splitting.

## 🛠️ Tech stack

| Area | Choice |
| --- | --- |
| UI | Kotlin, Jetpack Compose, Material 3 |
| Storage | Room (SQLite), with a schema migration |
| SMS | `BroadcastReceiver` on `SMS_RECEIVED`, limited to alphanumeric bank senders |
| Export | Hand-built OOXML zip, shared through a `FileProvider` |
| Updates | GitHub API + raw files, system package installer |
| Tests | JUnit 4: SMS parsing, split maths, version comparison |

## 🚀 Getting started

**You need:** Android Studio (or the Android SDK), JDK 17, and an Android 8.0+ phone or emulator.

```powershell
.\gradlew.bat testDebugUnitTest   # run unit tests
.\gradlew.bat installDebug        # install on a connected phone
```

On first launch, allow SMS and notification access. Contacts access is optional.

Regenerate the README mock-ups any time with `python scripts\make_screenshots.py` (requires Pillow).

## 🧭 Project layout

```
app/src/main/java/com/spendcalci/
  MainActivity.kt            tabs, edit sheet, app shell
  CategoryPopupActivity.kt   popup for a new payment
  SmsReceiver.kt             receives bank SMS
  SmsParser.kt               bank-specific and generic parsing
  Db.kt · Store.kt           Room schema and customisation store
  Split.kt · SplitPicker.kt  split model and editor
  OverviewScreen.kt          totals, method/card breakdown
  TransactionsScreen.kt      activity list, filters, export
  DebtsScreen.kt             Owes tab
  TrendsScreen.kt            weekly and monthly trends
  CustomizeScreen.kt         categories, colours, card names
  AddSheet.kt                manual expense entry
  Export.kt                  Excel writer
  Updater.kt · UpdatesScreen.kt  in-app updates
scripts/
  publish-update.ps1         build, publish and push an update
  make_screenshots.py        regenerate README mock-ups
updates/                     latest APK and latest.json
docs/screenshots/            README images
```

## 📦 Releases and in-app updates

Installed copies check this repository for updates on launch and from the **Updates** tab.

1. The app asks GitHub for the latest commit on `main`.
2. It reads `updates/latest.json` from that exact commit:
   ```json
   { "versionName": "1.5", "versionCode": 6, "notes": "What changed", "apk": "updates/Kharcha-1.5.apk" }
   ```
3. If `versionName` is newer than the installed version, the tab shows it and a badge appears. **Download & install** fetches the APK, backs up your database, and opens Android's installer.

**To publish a release:**

1. Bump `versionName` and `versionCode` in `app/build.gradle.kts`. The script refuses a `versionCode` that is not higher than the published one.
2. Commit and push your source.
3. Run:
   ```powershell
   .\scripts\publish-update.ps1 -Notes "What changed"
   ```

**Things to know:**

- **Keep the signing key the same.** Android only installs an update signed with the same key as the installed app. Publish from the machine that made the original install.
- **Your data is protected.** Before each update, the app copies the database to private storage and keeps the three most recent copies. Updates also install over the existing app, so data is kept.
- **Each release adds about 9 MB** to git history. Move APKs to GitHub Releases if that grows.
- The repository must stay **public** for the app to read updates without a token.

## 🗺️ Roadmap

- Monthly budgets with alerts when a category goes over
- Recurring-payment detection (subscriptions, SIPs)
- Backup and restore to a file you choose
- Multi-currency and foreign-card support
- Home-screen widget with weekly figures

## 📄 Licence

Personal project. All rights reserved unless a licence is added.
