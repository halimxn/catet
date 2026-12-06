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

The visual style is "Biru Cerah", in the manner of a mobile banking app: a very light blue-grey background, white cards, one bright blue main card per screen, yellow accents, a 4-column menu grid, upper-case section titles and line icons with a pale yellow patch. The flows (ledgers, subcategories, reimburse, bookmarks, budgets, recurring bills) follow the Meow Expense app.

## Screenshots

Screenshots of the current Biru Cerah design are added after device testing. The approved mockup is [`desain/redesain-biru/mockup.html`](desain/redesain-biru/mockup.html). Screenshots of the previous R89 style are kept in [`desain/arsip/screenshots/`](desain/arsip/screenshots/).

The app adapts to tablets: from 600dp wide it shows a side rail instead of the bottom bar, Beranda in two columns and other screens at a readable width, in portrait or landscape. Phones stay in portrait.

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

**Budget rollover**
- Carry a budget's unspent amount into the next period, and optionally its overspending too.

**Investments**
- Stocks (IDX), gold, bonds and mutual funds, kept apart from cash on the Aset screen and hideable with one switch.
- Every buy is recorded; the weighted average price, gain and dividends are calculated automatically.
- Delayed IDX prices from Yahoo Finance, fetched only when you tap refresh. Other kinds use a manual price.

**Debts and splitting bills**
- Track money lent (piutang) and borrowed (utang) per person, with optional monthly installments and overdue status.
- Send a polite reminder through WhatsApp with one tap (you press send).
- Patungan: split any spending record between friends; your share stays as spending, theirs become receivables.

**Monthly PDF report**
- Summary vs last month, automatic insights, daily chart, budgets, income sources, account balances, net worth and the transaction list, saved or shared as an A4 PDF.

**Home screen widgets**
- Seven widgets that follow the phone's light/dark mode: Catat cepat (4×1), Anggaran & catat (4×2), Sisa bulan ini, Jatah harian and Streak (2×2), Catat and Menunggu dicatat (2×1).

**Automatic detection from notifications**
- Reads payment and transfer notifications from supported bank and e-wallet apps (BCA, Mandiri, BRI, BNI, GoPay, OVO, DANA, ShopeePay and more) into waiting records with a guessed category and account. Save, review or skip from Beranda or the notification itself. Runs entirely on the device; OTPs and promos are ignored and notification text is not stored.

**Dark mode**
- A dim night theme: every colour token has a night pair. Choose light, dark or follow the phone, and optionally switch to dark automatically from 18.00 to 06.00.

**Streaks and badges**
- A small flame on Beranda counts days in a row with at least one record. The Pencapaian screen shows the month at a glance and nine badges earned from everyday habits, with no mascot.

**Zakat and sedekah**
- Zakat maal against the 85 g gold nisab (gold price fetched online), monthly zakat on income, and a sedekah target with history.

**Assets and goals**
- Cash and e-wallets, banks, credit cards and debts, with net worth.
- Savings goals with progress.

**Account and sync (optional)**
- Build with a Supabase project (`supabase.url` and `supabase.anonKey` in `local.properties`) and catet asks for an email login, then keeps the same data on phone, tablet and web. Records are still saved on the phone first and sent when online; row level security keeps each account's rows private. Setup: [`supabase/README.md`](supabase/README.md). Without these keys the app works offline with no account, as before.

**Privacy and data**
- No analytics or tracking. Apart from your own Supabase project (when configured), the app only goes online when you refresh prices or open Zakat: it sends a stock ticker (e.g. BBCA.JK) to Yahoo Finance and reads the public gold (Galeri24) and bond (IBPA) price pages. Notification detection runs entirely on the phone.
- PIN lock, automatic backups through the Storage Access Framework, JSON and CSV export/import.

## Design system

| Token | Hex | Used for |
| :--- | :---: | :--- |
| `K.Bg` / `K.Sheet` | `#F1F8FD` | Screen and sheet background |
| `K.Card` | `#FFFFFF` | White cards, always with the soft shadow |
| `K.Field` | `#E6F5FC` | Inputs, keypad, menu grid panel |
| `K.Hero` | `#1FA3E6` | The one bright blue main card per screen (white text) |
| `K.Green` | `#1FA3E6` | Primary buttons, selection, chart bars (legacy name) |
| `K.Navy` | `#0B4F8A` | Links, amounts on white cards, UI glyphs |
| `K.Sun` | `#FFD43B` | Yellow accents: selected category, ring, hero blobs |
| `K.Ink` / `K.Muted` | `#1E2B3A` / `#5E6977` | Body text / captions |
| `K.Label` | `#505E70` | Menu grid labels |
| `K.Danger` | `#D2453B` | Over budget, debts, delete |

- Font: Nunito (variable).
- Icons: line icons on a 24 grid (blue line, one teal detail, a pale yellow patch). One source, [`desain/redesain-biru/ikon/icons.py`](desain/redesain-biru/ikon/icons.py), draws them for both the mockup and the app (`IconPaths.kt`, drawn by `CatIcon`).
- The full rules for layout and components are in [AGENTS.md](AGENTS.md).

## Project structure

```
id.catet.app
├── MainActivity.kt          Single activity, density scaled to a 390dp layout
├── data/
│   ├── Model.kt             Room entities, DAOs, migrations
│   ├── AppViewModel.kt      App state and calculations
│   ├── Prefs.kt             Preferences as Compose state
│   ├── AutoBackup.kt        SAF backup and restore
│   ├── Format.kt            Rupiah and date formatting
│   └── ViewPeriod.kt        Month shared by Beranda and Laporan
└── ui/
    ├── CatetApp.kt          Navigation and floating bottom bar
    ├── theme/Theme.kt       Design tokens (K) and typography
    ├── components/          Cards, sheets, charts, icons, pickers
    └── screens/             Beranda, Tambah, Laporan, Aset, Saya and sub-screens
```

The application ID is `id.catet.app` (since 3.8.0; earlier builds were `id.kantong.app`). Moving from an old install: Cadangkan in the old app, install the new one, then Pulihkan. Backup files keep `"app": "kantong"` so old backups still restore.

## Build

Requirements: JDK 17, Android SDK 35, a device or emulator on Android 8.0 or newer.

```bash
git clone https://github.com/halimxn/catet.git
cd catet
echo "sdk.dir=/path/to/android/sdk" > local.properties
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

## Roadmap

- [ ] Receipt photos with on-device OCR
- [x] Transaction detection from notifications (on-device)
- [x] Logging streaks and badges
- [x] Dark mode

## License

MIT. See [LICENSE](LICENSE).

Made by [Abdul Halim](https://github.com/halimxn).
