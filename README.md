<div align="center">

# catet

*Catet dulu, aman kemudian.*

A calm, bright-blue personal finance tracker for Android, built with Jetpack Compose and Room. Works offline; optionally syncs to your own Supabase account.

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84.svg?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF.svg?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Compose%20BOM-2024.12.01-4285F4.svg?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-26-informational.svg?style=flat-square)](https://developer.android.com/about/versions/oreo)
[![License](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](LICENSE)

<br/>


</div>

---

## Overview

catet is a daily expense tracker for Indonesian users (Rupiah, Bahasa Indonesia). It answers three questions at a glance:

1. How much money is left this month?
2. How much can I safely spend today?
3. Where did my money go?

The visual style is "Biru Cerah": a light blue-grey background, white cards, one bright blue main card per screen with yellow accents (a ringed yellow coin on Beranda), a 4-column menu grid, and catet's own line icons: a blue line broken by a gap and a dot, one teal detail and a pale yellow patch. The core flows are ledgers, subcategories, reimburse, bookmarks, budgets and recurring bills.

## Screenshots

<table>
  <tr>
    <td align="center" width="33%"><img src="desain/redesain-biru/screens/beranda.png" width="240" alt="Beranda"><br/><sub>Beranda</sub></td>
    <td align="center" width="33%"><img src="desain/redesain-biru/screens/semua-menu.png" width="240" alt="Semua menu"><br/><sub>Semua menu</sub></td>
    <td align="center" width="33%"><img src="desain/redesain-biru/screens/saya.png" width="240" alt="Saya"><br/><sub>Saya</sub></td>
  </tr>
  <tr>
    <td align="center" width="33%"><img src="desain/redesain-biru/screens/akun.png" width="240" alt="Akun and sync"><br/><sub>Akun &amp; sinkron</sub></td>
    <td align="center" width="33%"><img src="desain/redesain-biru/screens/masuk.png" width="240" alt="Masuk"><br/><sub>Masuk</sub></td>
    <td width="33%"></td>
  </tr>
</table>

These are design renders with sample data, not device captures. The approved mockup is [`desain/redesain-biru/mockup-r7.html`](desain/redesain-biru/mockup-r7.html). Screenshots of the previous cream style are in [`desain/arsip/screenshots/`](desain/arsip/screenshots/).

The app adapts to tablets. From 600dp wide it shows a side rail instead of the bottom bar, Beranda in two columns, and other screens at a readable width. This works in portrait and landscape. Phones stay in portrait.

## Features

**Budget and daily allowance**
- Daily allowance (`safePerDay`) from the remaining monthly budget and days left.
- Budget ring on the home card, per-category budgets with over-budget warnings.
- 7-day strip comparing each day's spending with the allowance.

**Fast entry**
- Calculator keypad (`15000 + 4000`), subcategories, transfers with fees.
- Reimburse flag, bookmarks, multiple ledgers, recurring bills recorded with one tap.
- Date picker tinted by spending, scroll-wheel time picker.

**Reports**
- Cash flow card, 6-month income vs spending bars.
- Daily spending line with budget limit, category donut, spending heatmap.
- Period ranges: 7 or 30 days, 3, 6 or 12 months, this year, or two custom dates.

**Budget rollover**
- Carry a budget's unspent amount into the next period, and optionally its overspending too.

**Investments**
- Stocks (IDX), gold, bonds and mutual funds, kept apart from cash on the Aset screen and hideable with one switch.
- Every buy is recorded; the weighted average price, gain and dividends are calculated automatically.
- Delayed IDX prices from Yahoo Finance, fetched only when you tap refresh. Gold prices come from Galeri24. Other kinds use a manual price.

**Debts and splitting bills**
- Track money lent (piutang) and borrowed (utang) per person, with optional monthly installments and overdue status.
- Send a polite reminder through WhatsApp with one tap (you press send).
- Patungan: split any spending record between friends. Your share stays as spending; theirs become receivables.

**Monthly PDF report**
- Summary vs last month, automatic insights, daily chart, budgets, income sources, account balances, net worth and the transaction list. Save or share it as an A4 PDF.

**Home screen widgets**
- Seven widgets that follow the phone's light or dark mode: Catat cepat (4×1), Anggaran & catat (4×2), Sisa bulan ini, Jatah harian and Streak (2×2), Catat and Menunggu dicatat (2×1).

**Automatic detection from notifications**
- Reads payment and transfer notifications from supported bank and e-wallet apps (BCA, Mandiri, BRI, BNI, GoPay, OVO, DANA, ShopeePay and more) into waiting records with a guessed category and account. Save, review or skip from Beranda or from the notification itself.
- Runs entirely on the device. OTPs and promos are ignored, and notification text is not stored.

**Dark mode**
- A dim night theme: every colour token has a night pair. Choose light, dark or follow the phone, and optionally switch to dark automatically from 18.00 to 06.00.

**Streaks and badges**
- Beranda shows a streak chip that counts days in a row with at least one record.
- The Pencapaian screen shows your current and best streak, this month's calendar, and the next badge with its progress.
- Nine badges in two groups (recording habit and money). Each badge shows its state in words and a glyph, not colour alone: earned with a date, in progress as "23/30", or not started with a lock. Tap one to see how to earn it. There are no points, leaderboards or mascot.

**Zakat and sedekah**
- Zakat maal against the 85 g gold nisab (gold price fetched online), monthly zakat on income, and a sedekah target with history.

**Assets and goals**
- Cash and e-wallets, banks, credit cards and debts, with net worth.
- Savings goals with progress.

**Account and sync (optional)**
- Sign in with email and keep your data in your own Supabase project. See [Account and sync](#account-and-sync-optional).

**Data and security**
- PIN lock, automatic backups through the Storage Access Framework, and JSON and CSV export and import.

## Account and sync (optional)

catet can keep your data in your own Supabase project. Without the keys described in [Build](#build), the app runs offline with no account, as before.

- **Offline first.** Records are saved on the phone (Room) first. Changes wait in a queue and are sent when the phone is online: when the app opens, a few seconds after a change, or with **Sinkron sekarang** in Saya › Akun.
- **Email login.** Sign up, log in, or reset your password by email. When the build has Supabase settings, the login screen appears before the app.
- **First sign in.** If the account is empty, phone data is uploaded. If the phone is empty, account data is downloaded. If both have data, you choose to merge them or to use the account's data.
- **Private rows.** Every row stores its owner's `user_id`, and row level security lets each account read and write only its own rows. One Supabase project can hold many accounts.
- **Deletes.** Deleted records are marked as deleted rather than removed, so other devices delete them too. A late change from an offline device cannot bring them back.
- **Log out.** Pending changes are sent first, then the phone is cleared. The data stays in the account.
- **Email links.** Confirmation and password-reset links open the app through `catet://auth`. Add that URL to **Redirect URLs** in the Supabase dashboard (Authentication › URL Configuration). Without it, the links stop at the Site URL.
- **Free projects pause.** A free Supabase project pauses after about a week without activity. Your data stays safe. Resume the project in the Supabase dashboard.
- **Email limits.** Supabase's built-in email sender allows only a few emails per hour. For more users, set up custom SMTP.
- **Not synced:** notification detection (it stays on that phone), PIN, theme and display settings. Payday, zakat, the sedekah target, the broker and the investment switch do sync.

Setup steps are in [`supabase/README.md`](supabase/README.md).

## Privacy

- No analytics or tracking.
- Apart from your own Supabase project (when configured), the app goes online only when you refresh prices, open an investment's detail, or open Zakat. It sends a stock ticker (for example BBCA.JK) to Yahoo Finance and reads the public gold (Galeri24) and bond (IBPA) price pages.
- Notification detection runs entirely on the phone.

## Design system

Biru Cerah r7:

- One bright blue hero card per screen, with a soft blue shadow and a thin card peeking out below it.
- White cards with a soft navy shadow.
- A light blue band behind the top of each screen.
- Menu grids are white cards with light blue icon tiles.
- Inputs are light blue fields that outline in blue on focus.
- The bottom bar is raised, with a light blue pill behind the active tab.

| Token | Hex | Used for |
| :--- | :---: | :--- |
| `K.Bg` / `K.Sheet` | `#F1F8FD` | Screen and sheet background |
| `K.Band` | `#D9EFFB` | Light blue band behind the top of each screen |
| `K.Card` | `#FFFFFF` | White cards, always with the soft navy shadow |
| `K.Field` | `#E6F5FC` | Inputs, keypad keys, boxes inside white cards |
| `K.Hero` | `#1FA3E6` | The one bright blue main card per screen (white text) |
| `K.Green` | `#1FA3E6` | Primary buttons, selection, chart bars (legacy name) |
| `K.Navy` | `#0B4F8A` | Links, amounts on white cards, UI glyphs |
| `K.Sun` | `#FFD43B` | Yellow accents: selected category, ring, hero blobs |
| `K.SunSoft` | `#FFF0B8` | Soft yellow chips |
| `K.Ink` / `K.Muted` | `#1E2B3A` / `#5E6977` | Body text / captions |
| `K.Label` | `#505E70` | Menu grid labels |
| `K.Danger` | `#D2453B` | Over budget, debts, delete |

- Font: Nunito (variable).
- Icons: line icons on a 24 grid (blue line with a gap and a dot, one teal detail, a pale yellow patch). One source, [`desain/redesain-biru/ikon/icons.py`](desain/redesain-biru/ikon/icons.py), draws them for both the mockup and the app (`IconPaths.kt`, drawn by `CatIcon`).
- Layout and component rules are in [AGENTS.md](AGENTS.md) (in Indonesian).

## Roadmap

- [x] Supabase account and offline-first sync
- [x] Notification detection (on-device)
- [x] Streaks and badges
- [x] Dark mode
- [x] Tablet layout
- [ ] Web version (PWA) on the same Supabase tables (planned)
- [ ] Receipt photos (postponed)

## Project structure

```
app/src/main/java/id/catet/app
├── MainActivity.kt          Single activity, density scaled to a 390dp layout, handles catet://auth links
├── data/
│   ├── Model.kt             Room entities, DAOs, migrations (database version 8)
│   ├── AppViewModel.kt      App state and calculations
│   ├── Prefs.kt             Preferences as Compose state
│   ├── Format.kt            Rupiah, dates, payday cycle
│   ├── ViewPeriod.kt        Month shared by Beranda and Laporan
│   ├── Backup.kt            One JSON backup format for manual and automatic backups
│   ├── AutoBackup.kt        Automatic backup through the Storage Access Framework
│   ├── Cloud.kt             Supabase auth and REST over HttpURLConnection (no SDK)
│   ├── Sync.kt              Offline-first sync queue
│   ├── Invest.kt            Holdings, prices and average cost
│   ├── Debts.kt             Receivables, debts and installments
│   ├── NotifParser.kt       Reads notification text (no Android dependencies)
│   ├── Detector.kt          Turns parsed notifications into waiting records
│   ├── PdfReport.kt         Monthly PDF report
│   ├── Reminder.kt          Daily reminder alarm
│   └── Seed.kt              Sample data for first run (not used with an account)
├── widget/
│   └── CatetWidgets.kt      Home screen widgets (Jetpack Glance)
└── ui/
    ├── CatetApp.kt          Navigation, bottom bar, tablet side rail
    ├── theme/Theme.kt       Design tokens (K), night pairs, typography
    ├── components/          Cards, sheets, charts, icons, pickers
    └── screens/             Beranda, Tambah, Laporan, Aset, Saya and sub-screens
```

Top-level folders:

- `supabase/`: SQL schema (`migrations/`) and the setup guide.
- `desain/`: mockups, screen renders and the icon source (`redesain-biru/ikon/icons.py`).
- `rilis/`: the last three release APKs. APK files are not tracked in git.

Unit tests are in `app/src/test/`: `CycleTest`, `MoneyTest`, `NotifParserTest` and `RulesTest`.

## Build

Requirements:

- JDK 17
- Android SDK with platform 35 (`compileSdk` and `targetSdk` 35, `minSdk` 26)
- Gradle 8.9 installed locally. The project has no Gradle wrapper, so `./gradlew` does not exist. The build uses Android Gradle Plugin 8.7.3 and Kotlin 2.0.21.
- A device or emulator on Android 8.0 or newer

Steps:

1. Clone the repository.

   ```bash
   git clone https://github.com/halimxn/catet.git
   cd catet
   ```

2. Create `local.properties` in the project root. Git ignores this file.

   ```properties
   sdk.dir=/path/to/android/sdk
   ```

   Optional, for the account feature:

   ```properties
   supabase.url=https://<project>.supabase.co
   supabase.anonKey=<anon or publishable key>
   ```

   Use only the anon or publishable key. The build fails if the key is a `service_role` or `sb_secret_` key, because it would bypass row level security. A URL that is not `https://` turns the account feature off, and the app runs offline. Setup is in [`supabase/README.md`](supabase/README.md).

3. Build the release APK.

   ```bash
   gradle assembleRelease
   ```

   Optionally, run the JVM unit tests:

   ```bash
   gradle testReleaseUnitTest
   ```

4. Install on a connected device.

   ```bash
   adb install -r app/build/outputs/apk/release/app-release.apk
   ```

Release builds are signed with the debug key, so they install for testing. Replace the signing config before you publish.

## Notes

- The application ID is `id.catet.app`, used since 3.8.0. Earlier builds used `id.kantong.app`. A new app ID installs as a separate app, so data does not move on its own. To move data from an old install, tap Cadangkan in the old app, install the new one, then tap Pulihkan.
- Backup files keep `"app": "kantong"`, so old backups still restore.

## License

MIT. See [LICENSE](LICENSE).

Made by [Abdul Halim](https://github.com/halimxn).
