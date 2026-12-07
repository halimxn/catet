# catet: panduan untuk agen AI (Antigravity)

Baca file ini **sebelum mengubah apa pun**. Semua aturan di sini sudah disetujui pemilik aplikasi lewat banyak putaran desain. Jangan menafsirkan ulang gaya; ikuti token, komponen, dan aturan penempatan di bawah.

---

## 1. Ringkasan produk

- **Nama:** `catet` (selalu huruf kecil di wordmark). Slogan: "Catet dulu, aman kemudian."
- **Fungsi:** pencatat keuangan harian untuk pengguna Indonesia (Rupiah, bahasa Indonesia). Fokus utama: sisa uang bulan ini, jatah harian dari anggaran, dan riwayat yang mudah dibaca.
- **Platform:** Android, Kotlin + Jetpack Compose + Room. minSdk 26. Rilis R8, ditandatangani debug key.
- **ID aplikasi dan paket kode: `id.catet.app`** (sejak v3.8.0, sebelumnya `id.kantong.app`; diganti atas keputusan pemilik). JANGAN diganti lagi: mengganti ID membuat aplikasi terpasang sebagai aplikasi baru dan data tidak ikut pindah. File cadangan tetap memakai kunci `"app": "kantong"` supaya cadangan lama bisa dipulihkan; database `catet.db`, preferensi `catet_prefs`.
- **Desain utama (sejak redesain Desember 2026): "Biru Cerah"**: latar abu-biru sangat muda, kartu putih, satu kartu utama biru cerah per layar dengan teks putih, aksen kuning, grid menu 4 kolom, judul bagian huruf kapital, ikon garis biru tua dengan isian kuning. Mockup yang disetujui: `desain/redesain-biru/mockup-r7.html` (r7). Fitur intinya: buku kas, subkategori, reimburse, bookmark, anggaran per periode, dan tagihan rutin. Gaya lama (krem/hijau/pastel) sudah diganti; jangan dikembalikan.
- **Folder desain:**
  - `desain/gaya-catet/arah.html` (+ `arah.png`): usulan tiga arah gaya Beranda (A Titik Koin, B Buku Catatan, C Struk) dengan ikon baru (garis utuh + satu koin kuning). Tidak dipakai: pemilik memilih tetap memakai r7 (Desember 2026); disimpan sebagai arsip.
  - `desain/redesain-biru/mockup-r7.html`: mockup yang disetujui (r7): Beranda, lembar Semua menu, Saya dengan kartu akun, Akun & sinkron, Masuk.
  - `desain/redesain-biru/screens/*.png`: gambar mockup r7 (data contoh) untuk README. Jangan memakai tangkapan layar berisi data asli pengguna.
  - `desain/redesain-biru/ikon/icons.py`: **satu-satunya sumber ikon** (lihat aturan 6).
  - `desain/arsip/`: mockup gaya lama (`1-Beranda.png` … `5-Alur-navigasi.png`, hanya untuk alur dan isi, bukan warna), `mockup-r2.html`, dan tangkapan layar gaya lama (`screenshots/`).
- **APK rilis:** folder `rilis/` menyimpan tiga APK terakhir (`catet-X.Y.Z.apk`); hapus yang lebih lama. Jangan menaruh APK di akar proyek.

## 2. Aturan wajib (tidak boleh dilanggar)

1. **Tidak ada babi.** Tidak boleh ada gambar, ikon, ilustrasi, emoji, maupun kata yang berkaitan dengan babi, termasuk "celengan" atau "celeng", bahkan sebagai opsi yang ditolak. Untuk tabungan, pakai toples koin, kantong uang, atau target.
2. **Tidak ada maskot.** Sisa hamster Kanto (`Mascot.kt`) sudah dihapus di v3.9.0; jangan ditambahkan lagi.
3. **Bahasa Indonesia** yang singkat dan ramah. Nominal ditulis "Rp7.004.500": titik sebagai pemisah ribuan, tanpa desimal.
4. **Warna hanya dari token `K`** (lihat bagian 3). Jangan menulis warna heksa baru di layar; kalau butuh warna baru, tambahkan ke `Theme.kt` dulu.
5. **Biru cerah, putih, kuning.** Kartu utama biru cerah (`CHero`) hanya satu per layar, di bagian atas. Kartu lain putih dengan bayangan lembut (`soft`). Tidak ada gradasi mencolok, bayangan tebal, atau neon.
6. **Ikon memakai `CatIcon(key)`**: ikon garis di grid 24 (garis biru #105898 tebal 1,65, satu detail teal #2FB0AC, satu bidang kuning pucat #F4E77E yang sedikit bergeser dari garis, garis "terputus" dengan titik). Bentuknya hanya diubah di `desain/redesain-biru/ikon/icons.py`, lalu jalankan `python icons.py --kotlin ../../../app/src/main/java/id/catet/app/ui/components/IconPaths.kt` (dari folder `ikon/`). Jangan mengedit `IconPaths.kt` dengan tangan. Di atas lingkaran biru pakai `CatIcon(key, onBlue = true)` (garis putih). Jangan memakai ikon Material untuk kategori. Ikon Material hanya untuk glyph kecil UI (panah, cari, mata, centang, tutup).
7. **Jangan menghapus fitur yang sudah ada.** Fitur boleh dipindah ke tempat lain asal tetap bisa dijangkau.
8. **Data pengguna aman.** Perubahan skema Room wajib memakai Migration (lihat `MIGRATION_1_2` di `data/Model.kt`). Jangan memakai `fallbackToDestructiveMigration`.
9. **Selalu cek visual** di HP atau emulator pada lebar sekitar 360dp sebelum menyatakan selesai. Kalau mengubah tata letak, cek juga tablet (lebar ≥600dp, potret dan lanskap; pemilik memakai Huawei MatePad SE 11).

## 3. Sistem desain

### Token warna (`ui/theme/Theme.kt`, `object K`)

| Token | Nilai | Pakai untuk |
|---|---|---|
| `Bg`, `Sheet` | #F1F8FD | latar layar dan lembar |
| `Card` | #FFFFFF | kartu putih (daftar, jatah, grafik), selalu dengan `soft` |
| `Field` | #E6F5FC | input, tombol keypad, panel grid menu, pill netral |
| `Tile` | #FFFFFF | kotak di dalam kartu berwarna muda |
| `Hero` | #1FA3E6 | kartu utama biru cerah (teks putih); pakai `CHero` |
| `HeroBox` | navy 16% | kotak dan chip di atas `Hero` (`HeroBox()`) |
| `Primary` / `OnPrimary` | #1FA3E6 / putih | isian tombol utama, pilihan aktif, tab aktif, batang grafik / teks dan ikon di atasnya |
| `PrimaryTrack`, `PrimaryMid` | #BCE3F7, #A5DAF5 | tombol utama nonaktif dan jalur strip bulan / jalur cincin dan batang, "Lainnya" di grafik |
| `Navy` | #0B4F8A | teks tautan, nominal di kartu putih, ikon UI |
| `Sun` / `SunSoft` / `OnSun` | #FFD43B / #FFF0B8 / #7A5800 | aksen kuning: pilihan kategori, cincin, gumpalan hero / chip kuning lembut / teks di atasnya |
| `SunRim` | #7A5800 24% | cincin tepi yang membuat lingkaran kuning di kartu Beranda menjadi koin |
| `Wash` | #D2EDFA | lingkaran ikon biru muda (baris daftar, tombol operator) |
| `PrimarySoft` / `OnPrimarySoft` | #D6EFFB | kartu ringkasan di layar sekunder / label di atasnya |
| `DangerSoft`, `IncomeSoft` | #FDE9E6, #E4F5EC | kartu/chip perhatian dan positif di layar sekunder (label di atasnya: `OnDangerSoft`, `OnIncomeSoft`) |
| `Ink` / `Ink2` / `Muted` | #1E2B3A / #3E4C5E / #5E6977 | teks utama / label / keterangan |
| `Label` | #505E70 | label grid menu (abu-biru) |
| `Income` | #178A5A | nominal pemasukan (+) |
| `Expense` | = Ink | nominal pengeluaran (−) |
| `Danger` | #D2453B | lewat anggaran, utang, hapus |
| `Notch`, `Line`, `ShadowTint` | garis tipis, pemisah, warna bayangan (`ShadowTint` navy 70%: Android mengalikan alfa warna dengan alfa bayangan tema, jadi nilai kecil membuat bayangan hilang dan UI terlihat datar) |
| `HeroLight` / `HeroDeep` / `HeroShadow` / `HeroPeek` | gradasi halus kartu biru (kiri atas ke kanan bawah), bayangan biru, kartu tipis yang mengintip di bawahnya |
| `Band` | bidang biru muda di belakang kepala layar (`Modifier.screenBg()`) |
| `TileTop` / `TileBottom` / `TileRing` | kotak ikon grid menu (`CTile`) |
| `FieldLine` | garis tipis kolom isian; berubah `Primary` 1,6dp saat fokus |
| `NavPill` | pil biru muda di belakang ikon tab aktif |
| `Ok` | titik hijau status "Tersinkron" di atas kartu biru |
| `OnSunButton` | teks navy tetap di atas tombol/chip kuning (juga di mode gelap) |

**Warna grafik** (sudah diuji dengan validator palet buta warna):
- Pasangan masuk/keluar: `ChartIn` #1F9AD9 (biru) dan `ChartOut` #F29D38 (oranye). Selalu sertakan keterangan warna atau label nama.
- Kategori: `ChartCats`, lima warna dengan urutan tetap: biru, kuning, teal, ungu, koral. Kategori keenam dan seterusnya digabung menjadi "Lainnya". (Palet biru ini belum dicek ulang dengan validator buta warna.)
- Kalender: `Heat`, lima tingkat biru dari muda ke tua.

### Tipografi

- **Font:** Nunito (variable, `res/font/nunito.ttf`). Ketebalan dipetakan di `Theme.kt`: Normal 600, Medium 680, SemiBold 720, Bold 800, ExtraBold 850.

| Elemen | Ukuran (sp) | Ketebalan |
|---|---|---|
| Judul layar | 28 | ExtraBold |
| Judul bulan (Beranda) | 26 | ExtraBold |
| Judul bagian | 18, HURUF KAPITAL, spasi 0,4 | Bold (`CSection` otomatis kapital); tautan aksinya 14,5 SemiBold `Navy` |
| Judul kartu | 16 | Bold |
| Baris daftar | 15 | Bold; nominal daftar 15 ExtraBold |
| Label grid menu | 13,5 | Medium, warna `Label`, ikon 36dp |
| Label/nilai `HeroBox` | 12,5 Medium / 16 Bold | putih |
| Teks tombol | 15 | Bold |
| Keterangan | 13 | Normal, warna Muted |

- **Nominal besar:**
  - Kartu biru utama 40sp putih, Tambah 52sp putih, jatah harian 36sp `Navy`.
  - "Rp" ditulis 45% lebih kecil dan menempel di angka; gunakan komponen `Money()`.
  - Jangan pernah membuat "Rp" melayang (superscript).
- **Nominal di daftar:** tanpa "Rp", tebal, rata kanan. Pengeluaran "−24.000" berwarna ink; pemasukan "+1.250.000" berwarna hijau.

### Bentuk dan jarak

- Padding horizontal layar 20dp.
- Kartu biru utama (`CHero`, r7): radius 16dp, padding 18dp, gradasi halus `HeroLight`→`Hero`→`HeroDeep`, bayangan biru 12dp, dan kartu tipis `HeroPeek` 8dp di bawahnya (menambah 8dp tinggi). Aksen kuning: gumpalan kecil di pojok kanan bawah (bawaan, tidak menimpa kotak/tombol baris bawah), `dot` di kanan atas bila pojok bawah terpakai, atau koin besar bercincin `coin` di kanan atas, hanya di Beranda (panah berdiri sendiri di atas biru di pojok kanan bawah). Kartu putih (`CCard`, `CList`, timeline): radius 14dp, bayangan `soft` 5dp. Grid menu: kartu putih radius 16dp, kotak ikon `CTile` 54dp (radius 17) + label 13sp `Label`. Jarak antarkartu 12–14dp, antarbagian 24–28dp.
- Latar layar: `Modifier.screenBg()` (tab) atau `screenBg(K.Sheet)` (layar dorong), dipasang sebelum `verticalScroll` supaya bidang biru muda di atas tetap diam.
- Kolom isian: `CField` (latar `Field`, radius 15, tinggi 52dp atau 60dp untuk nominal besar, label 13sp di atasnya, contoh diawali "Contoh:"). Penjelasan/peringatan: `CNote` (kartu putih + ikon di lingkaran berwarna), bukan kartu hijau/merah muda/biru muda besar. Warna lembut hanya untuk chip status kecil.
- Baris daftar: tinggi sekitar 64dp, ikon dalam lingkaran `Wash` 42–44dp, garis tipis antarbaris (riwayat juga).
- Tombol utama: tinggi 46–56dp, radius 15–17dp, biru dengan teks putih. Tombol sekunder: outline 1,6dp `Navy` di atas putih. Di atas `CHero`: `HeroButton` (kuning `Sun` bertulisan `OnSunButton`, atau `primary = false` = outline putih).
- Tombol bulat (tutup, kembali, cari, tambah): 40–44dp.
- Tab layar butuh ruang kosong sekitar 100–120dp di akhir scroll, karena bar navigasi menimpa konten.

### Komponen (pakai ini, jangan membuat versi baru)

Nama komponen bersama memakai awalan `C` (catet). Token `K` dinamai menurut fungsinya (`Primary`, `DangerSoft`), bukan warnanya; nama lama `Green`/`Red`/`Yellow`/`Pink`/`SageCard`/`Gold`/`Cream` dan file `Meow.kt` sudah diganti, jangan dipakai lagi. Nama keluarga `Tone` (`MINT`, `PEACH`, ...) tetap karena tersimpan di database.

- **`ui/components/Catet.kt`:**
  - `CCard`, `CChip`, `CRoundButton`, `Modifier.soft(shape)`
  - `CHero` (kartu biru utama: lingkaran koin + gumpalan/bintik kuning), `HeroBox`, `HeroArrow`, `HeroButton`
  - `CMenuGrid` + `GridItem` (kartu putih berisi kotak ikon `CTile`, 4 kolom: Beranda, Semua menu, Saya › Kelola, Kategori)
  - `CField` (kolom isian), `CNote` + `NoteTone` (kartu penjelasan), `CPicker` + `SelOpt` (baris pilihan), `Modifier.screenBg()`
  - `Money`, `BudgetRing`, `CatetLogo`
  - `CTitle`, `CSection`, `CGroupLabel`
  - `CList`, `CListRow`, `CHandle`
- **`ui/components/Controls.kt`:**
  - `CSegmented` (pilihan aktif biru), `CToggle` (sakelar), `rememberTick` (getar keypad)
  - `CButton` (tombol utama biru), `COutlineButton` (outline navy), `CDangerButton` (Hapus; `filled = true` di dialog konfirmasi)
- **`ui/components/Overlays.kt`:**
  - Overlay dan lembar: `Overlay`, `SheetCard` (tampilan sama dengan `CatetSheet`: pegangan kecil, sudut 30), `FloatingCard` (dialog kecil, sudut 28, garis tipis `Line`, judul `DialogTitle`), `CDropdown` + `DropdownItem` (menu dropdown: kartu putih berbayang selebar isinya, 168dp sampai `width`; pilihan terpilih kuning lembut + centang; `danger = true` untuk Hapus), `Anchor` + `Modifier.anchor` (posisi menu)
- **`ui/components/Calendar.kt`:** `CalendarCard`, `PeriodCard`
- **`ui/components/Records.kt`:**
  - `RecordTimeline` (riwayat per hari), `CleanRow`, `DayHeader`
  - `RecordDetailCard` (lembar detail)
  - `StarMark`, `SmallChip`, `CatetSheet`, `SheetHeader`
- **Lainnya:**
  - `ui/components/PeriodSheet.kt`: pilih bulan berupa kartu bulan geser (HorizontalPager) + strip 2×6
  - `CalendarCard` (Calendar.kt): lembar "Pilih tanggal" bergaya kalender pengeluaran, hari bulan lain bergaris putus-putus
  - `ui/components/TimeWheel.kt`: `TimePickerCard` roda jam/menit + chip menit cepat
  - `ui/components/ReportCharts.kt`: `GroupedBars`, `DailyLine`, `MonthHeatmap`
  - `ui/components/Charts.kt`: `Donut`
- **`ui/components/Illus.kt`:** `CatIcon(key, size, onBlue)` menggambar path dari `IconPaths.kt` (hasil `icons.py`) sekali ke bitmap cache; `illusBitmap()` untuk widget. Kunci yang tidak dikenal jatuh ke ikon `coin`.
- **`ui/components/Adaptive.kt`:** `LocalWide` (lebar ≥600dp), `Centered` (lebar baca maks. 720dp), `AdaptiveTwoColumn` (Beranda dua kolom di tablet).
- **`Modifier.pressable(onClick)`** di `Common.kt` untuk semua area yang bisa diketuk.

## 4. Navigasi dan alur ketuk

**Tab bawah** (`ui/CatetApp.kt`):
- Empat tab: Beranda, Laporan, Aset, Saya.
- Papan putih selebar layar (`K.Card`, tinggi 66dp + bar navigasi HP), terangkat dengan bayangan lembut (tanpa garis). Tab aktif: tanda kuning 28x4 di tepi atas, pil `NavPill` 58x32 di belakang ikon, label `Navy` ExtraBold; tab lain `Muted`.
- Tidak ada tombol + mengambang.
- **Tablet (lebar ≥600dp, `LocalWide`):** bar bawah diganti rel samping putih 92dp (`SideRail`: logo, empat tab, tanda kuning 4×28 di kiri tab aktif). Beranda dua kolom (kiri: kepala sampai jatah harian; kanan: riwayat). Tab lain dan semua layar dorong (`Screen`) di tengah, maks. 720dp. Lembar maks. 640dp, `FloatingCard` maks. 560dp. HP tetap potret; tablet boleh diputar (`MainActivity` memilih orientasi dari `smallestScreenWidthDp`, manifest memakai `configChanges` supaya putar layar tidak membuat ulang activity).

**Rute** (`object R`):
- Tab: `HOME`, `REPORTS`, `ASSETS`, `ME`.
- Layar yang didorong di atas tab:
  - `add(editId)`, `SEARCH`
  - `CATEGORIES`, `categoryAdd`
  - `LEDGERS`, `ledger(id)`
  - `account(id)`, `accountEdit(id)`
  - `types(kind)`
  - `RECURRING`, `REIMBURSE`, `BOOKMARKS`, `GOALS`

**Alur ketuk di Beranda** (lihat `desain/arsip/5-Alur-navigasi.png`):

| Ketuk | Tujuan |
|---|---|
| Pil buku kas | Menu buku kas (`CDropdown`) |
| Judul bulan | `PeriodSheet` (mengubah `ViewPeriod`) |
| Cari | Riwayat lengkap (`R.SEARCH`) |
| Ikon mata | `Prefs.hideAmounts` |
| Cincin anggaran / "Lihat anggaran" | `BudgetSheet` |
| Tombol cepat Pemasukan / Pengeluaran / Transfer | `vm.startAdd(kind)`, lalu `R.add()` |
| Kartu pink: Ubah | `R.RECURRING` |
| Kartu pink: Catat | `vm.payBill` (langsung tercatat) |
| Baris riwayat | `RecordDetailCard`, lalu Ubah (`R.add(id)`) atau Hapus |
| "Lihat semua" | `R.SEARCH` |

**Bulan yang dilihat** dibagi antara Beranda dan Laporan lewat `data/ViewPeriod.kt`. Nilai 0 berarti bulan berjalan.

## 5. Aturan penempatan per layar

**Beranda** (`HomeScreen.kt`), urutan wajib:
1. Logo + "catet" (kiri); pil buku kas dua baris di kanan (ikon dua warna + nama + "Buku kas" + ▾).
2. Judul bulan 27sp dengan ▾, di bawahnya satu baris "Minggu, 22 Nov · sisa N hari" (Muted); bila tanggal gajian diatur: "Gajian N hari lagi · Senin, 25 Nov". Tombol cari bulat 46dp dengan `CatIcon("search")` di kanan judul.
   Warna teks: `Ink` untuk judul, `Muted` untuk keterangan, `Label` untuk label grid menu.
3. Kartu **biru `CHero`**:
   - "Sisa uang bulan ini" + mata.
   - Nominal besar putih, dengan cincin anggaran kuning di kanan (persen di tengah, label "anggaran").
   - Dua `HeroBox` Masuk | Keluar, lalu `HeroArrow` (buka Laporan).
   - Koin kuning bercincin di kanan atas kartu (`CHero(coin = true)`); panah berdiri sendiri di pojok kanan bawah.
   - Di bawah kartu: tautan "Lihat anggaran" rata kanan.
3b. **Grid menu** (`CMenuGrid`, 4×2): Pemasukan, Pengeluaran, Transfer, Anggaran, Riwayat, Berulang, Target, Lainnya. Lainnya membuka lembar **Semua menu** (`AllMenuSheet`) dengan empat kelompok: Catat, Rencana, Aset & utang, Alat (termasuk Widget, Laporan PDF, Akun catet).
4. Bagian **"MENUNGGU DICATAT"** + "1 dari N", kartu putih: ikon di lingkaran kuning lembut, tombol Ubah/Tinjau (outline navy) dan Catat (biru). Hanya muncul kalau ada tagihan/deteksi.
5. Bagian **"JATAH HARIAN"** + chip "Sisa N hari", kartu putih:
   - Nominal per hari (`Navy`).
   - Strip 7 hari (`WeekStrip`): batang = pengeluaran ÷ jatah, oranye kalau lewat, hari ini bergaris putus-putus.
   - Baris putih "Anggaran terpakai" + "Lihat ›" (buka `BudgetSheet`).
   - Kalau belum ada anggaran: ajakan dengan tombol "Atur anggaran".
6. "Riwayat" + "Lihat semua", lalu `RecordTimeline` bulan yang dilihat.

**Riwayat** (`RecordTimeline` dan `SearchScreen.kt`):
- Label hari bertebal Ink2. Total harian berupa pill kecil di kanan: hijau di atas sage kalau positif, Ink2 di atas Field kalau negatif, tanpa "Rp".
- Baris:
  - ikon 30dp tanpa kotak,
  - judul 16sp,
  - chip "Reimburse" kuning dan bintang emas kalau di-bookmark,
  - keterangan "● Kategori › ● Akun",
  - nominal tanpa "Rp" di kanan.
- Jam tidak ditampilkan di daftar; jam ada di lembar detail.
- Riwayat lengkap berisi kotak cari, chip filter (Semua, Keluar, Masuk, Reimburse, Bookmark, dan "Filter lain"), kartu kuning Masuk|Keluar, lalu timeline.

**Tambah transaksi** (`AddTransactionScreen.kt`): kalkulator dengan kartu biru di atas.
- Tombol tutup bulat + segmen Masuk/Keluar/Transfer (urutan Masuk dulu di semua layar).
- Kartu biru `CHero` (teks putih, chip `HeroBox` dengan ikon di lingkaran putih):
  - chip kategori dan chip tanggal,
  - nominal 54sp dengan ekspresi hitungan di bawahnya,
  - chip akun, kolom catatan, dan tombol "⋯" (buku kas, reimburse).
- "Kategori" + "Semua ›", lalu satu baris lingkaran kategori 58dp yang bisa digeser.
  - Kategori terpilih: latar `Sun` dengan cincin biru; lainnya putih berbayang.
  - Ketuk lagi atau tekan lama untuk memilih subkategori.
- Keypad 4×4 datar tanpa kotak:
  - Angka 28sp. Kolom kanan ⌫ + − = berupa lingkaran `Wash` dengan glyph navy.
  - Tombol "," dipakai untuk simpan & lanjut.
- Tombol lebar "✓ Simpan · RpX".
- Jangan kembali ke grid 12 kategori. Itu ditolak karena terlalu menumpuk.

**Laporan** (`ReportsScreen.kt`): satu tampilan tanpa tab, urutannya:
1. Judul + PDF + cari; baris tab Minggu / Bulan / Tahun / Rentang (Rentang membuka `PeriodCard`); pemilih periode putih dengan ‹ › (ketuk label = `PeriodCard`).
2. Kartu biru `CHero` "Arus kas": sisa uang putih, `HeroBox` Masuk | Keluar (+ persen), chip pembanding.
3. Kartu putih "Masuk vs keluar" 6 bulan: batang berpasangan, angka hanya di bulan terpilih, ketuk batang untuk pindah bulan.
4. Baris "Grafik" + segmen **Pemasukan | Pengeluaran** (Masuk selalu di kiri). Segmen ini satu-satunya pengatur jenis untuk semua grafik di bawahnya. Jangan menambah tab ganda lagi.
5. Tiga kotak sorotan putih berikon (per hari, hari terboros atau teramai, jumlah transaksi).
6. Kartu putih grafik harian dengan garis batas anggaran putus-putus (khusus pengeluaran).
7. Kartu putih donat per kategori, ditambah daftar lengkap kalau kategorinya lebih dari lima.
8. Kartu putih kalender (heatmap biru).

**Aset** (`AssetsScreen.kt`):
- Judul + chip Transfer + tombol "+" bulat.
- Kartu biru `CHero` "Kekayaan bersih" (+ mata), bar Uang (kuning) | Investasi (putih), `HeroBox` Uang | Investasi. Judul kelompok huruf kapital.
- Kelompok akun dengan subtotal: Tunai & e-wallet, Bank, Lainnya, Kartu kredit & utang.
- Di bawahnya: bagian Grafik dan Target tabungan.

**Saya** (`SettingsScreen.kt`):
- Logo + "catet", judul "Saya".
- Bila masuk akun: kartu biru `CHero` akun (inisial, "Akun catet", email, `HeroBox` Status dengan titik warna + Terakhir, tombol "Detail akun" outline putih dan "Sinkron sekarang" kuning). Tanpa akun (build luring): kartu cadangan dengan tombol Pulihkan dan Cadangkan.
- "KELOLA" berupa grid menu 4×3: Buku kas, Kategori, Berulang, Anggaran, Reimburse, Bookmark, Target, Utang, Zakat, Deteksi, Pencapaian, Widget. Di bawahnya satu baris keterangan bila ada tagihan menunggu atau reimburse.
- "PENGATURAN" berupa satu daftar; setiap baris membuka lembarnya sendiri (`SettingsPage`): Akun & sinkron (hanya bila masuk: status, Sinkron sekarang, Ganti kata sandi lewat email, Keluar, Cara kerjanya), Keamanan & pengingat, Bulan & gajian (`PaydaySheet`), Tampilan, Cadangan file (opsional bila masuk akun), Data, Tentang.

**Lembar** (sheet): sudut atas radius 30, pegangan (`CHandle`), tombol tutup bulat, tombol aksi di bawah (outline + hijau). Scrim memakai `K.Scrim`.

**Kategori** (`CategoriesScreen.kt`): kembali + judul + tombol "+" biru; segmen Pemasukan | Pengeluaran; "SERING DIPAKAI" (grid putih 4 kategori paling sering dicatat); "SEMUA KATEGORI" + jumlah, daftar dengan nama subkategori sebagai keterangan; ketuk = lembar subkategori.

## 6. Status fitur

**Sudah ada:**
- Beranda, Riwayat lengkap (`SearchScreen`), Tambah/ubah transaksi (kalkulator, subkategori, transfer + biaya, reimburse, buku kas).
- Laporan dengan grafik, Aset, Saya (PIN, pengingat harian, cadangan otomatis SAF, ekspor CSV, impor, hapus data, gaya tampilan catatan).
- Lembar anggaran per kategori (`BudgetSheet`), form anggaran (`BudgetForm`), detail transaksi (`RecordDetailCard`), pilih bulan, menu buku kas.
- `CategoriesScreen`, `CategoryAddScreen` (kategori & subkategori).
- `LedgersScreen`, `LedgerDetailScreen` (daftar & analisis buku kas).
- `RecurringScreen` (tagihan rutin bulanan), `ReimburseScreen`, `BookmarksScreen`, `GoalsScreen` (target tabungan, bersih tanpa maskot & tanpa babi).
- `AccountDetailScreen`, `AccountEditScreen`.
- `AllTypesScreen` (distribusi kategori laporan), `LockScreen` (layar kunci PIN bersih dengan ikon shield).
- Teks kategori panjang di riwayat sudah dilindungi dari pemotongan (`widthIn` pada nama akun).
- Tombol "Atur" di baris kategori pada layar Tambah terhubung dengan benar.
- Onboarding 4 langkah (`OnboardingScreen.kt`, `Prefs.onboarded`): sambutan, nama buku kas, saldo akun, anggaran bulanan. Data disimpan hanya saat Selesai; "Lewati" tidak mengubah data.
- Rollover anggaran (`Budget.rollover`, `rolloverOver`; `AppData.carryFor`/`limitOf`): sisa periode lalu ditambahkan, opsional kelebihan dikurangkan. `budgetTotal` memakai `limitOf`.
- Investasi (`data/Invest.kt`, `ui/screens/InvestScreen.kt`, tabel `holdings` + `inv_txns`, DB v3 `MIGRATION_2_3`):
  - Aset dibagi **Uang** (kartu krem) dan **Investasi** (kartu sage + daftar krem, sakelar `Prefs.showInvest`).
  - Harga rata-rata tertimbang dihitung dari riwayat beli (`Position.of`); jual tidak mengubah rata-rata.
  - Beli = transfer keluar dari akun (toAccountId null); jual/dividen = transfer masuk (accountId 0), supaya tidak dihitung pengeluaran/pemasukan.
  - Harga saham BEI dari Yahoo Finance (`Prices`), hanya saat tombol ↻ diketuk atau detail dibuka.
  - Emas: penjual Antam / UBS / Galeri24 (Pegadaian) dari galeri24.co.id (`Prices.gold()`, baris 1 gram); `code` = kunci penjual, nilai memakai harga buyback, beli memakai harga jual. "Lainnya" = harga manual.
  - Obligasi: kolom `coupon` (% per tahun, DB v5 `MIGRATION_4_5`); kupon bersih per bulan = modal × kupon ÷ 12 × 0,9 (pajak final 10%). Reksa dana: harga manual (tidak ada sumber gratis yang andal).
  - Biaya broker otomatis (`Brokers`, `Prefs.broker`): Ajaib, Stockbit, IPOT, BNI, Mirae, Tanpa biaya; mengisi biaya beli/jual saham sampai pengguna mengetik sendiri.
- Utang & piutang (`data/Debts.kt`, `ui/screens/DebtScreen.kt`, tabel `debts` + `debt_pays`, DB v4 `MIGRATION_3_4`). Arisan sengaja tidak dibuat (keputusan pemilik).
  - Rute `R.DEBTS`, `R.debt(id)`; masuk dari kartu ringkas di Aset dan Saya › Kelola. Piutang/utang ikut kekayaan bersih.
  - Cicilan bulanan terjadwal (`installments`, `firstDue`), status lewat jatuh tempo, "Ingatkan via WA" (wa.me, pengguna yang menekan kirim).
- Ekspor PDF laporan bulanan (`data/PdfReport.kt`, `ui/screens/PdfExport.kt`, ikon di header Laporan): PdfDocument bawaan Android + font Nunito (tebal disintesis). Hal. 1 ringkasan vs bulan lalu, wawasan otomatis, grafik harian, kategori, paling sering; hal. 2 anggaran, pemasukan, saldo akun, kekayaan; lalu daftar transaksi (opsional). Simpan via pemilih file, Bagikan via FileProvider (`external-cache-path` pdf/).
- Widget layar utama (Jetpack Glance, `widget/CatetWidgets.kt`): **Catat cepat 4×1** (hari ini + 3 kategori favorit + "Catat") dan **Anggaran & catat 4×2** (sisa anggaran, bar, chip kategori ≥80%, 4 kategori + "Catat"). Ketuk kategori → Catat dengan kategori terpilih (`LaunchAction`, `vm.startAddCategory`); ketuk anggaran → `BudgetSheet`. Diperbarui saat data berubah. Pasang dari Saya › Kelola › "Widget layar utama" (`WidgetSheet`, `requestPinAppWidget`).
  - Widget tambahan: **2×2** Sisa bulan ini (`MonthWidget`), Jatah harian (`DailyWidget`, 5 hari terakhir: hijau aman, oranye lewat), Streak (`StreakWidget`); **2×1** Catat (`CatatWidget`) dan Menunggu dicatat (`WaitWidget`, jumlah tagihan + deteksi). Semua 2×2 memakai susunan `Square` yang sama (kepala, angka 22sp, satu baris, zona bawah 32dp); 2×1 memakai `Half` (lingkaran 36dp, judul, satu baris).
  - Warna widget ikut mode terang/gelap **HP** lewat `ColorProvider(day, night)` di `K` lokal widget (bukan pilihan tema di dalam aplikasi; itu batasan widget Android). Glyph putih diwarnai dengan `ColorFilter.tint`. Gambar pratinjau di `res/drawable-nodpi/widget_*_preview.png`.
- Zakat & sedekah (`ui/screens/ZakatScreen.kt`, rute `R.ZAKAT`, dari Saya › Kelola): zakat maal 2,5% bila harta (uang + investasi + piutang − utang) ≥ nisab 85 g × harga emas Antam buyback (`Prefs.zakatGold`), dikurangi zakat yang sudah dibayar sejak awal haul (`Prefs.haulStart`); zakat penghasilan 2,5% bila pemasukan bulan ini ≥ nisab/12; target sedekah (`Prefs.sedekahTarget`). Bayar/catat lewat `vm.recordCharity` (kategori "Zakat"/"Sedekah" dibuat otomatis).
  - Patungan dari `RecordDetailCard` (`onSplit`, `SplitSheet`): catatan pengeluaran jadi bagian sendiri, bagian teman jadi piutang lewat transfer dari akun yang sama sehingga saldo tidak berubah.

- Deteksi otomatis dari notifikasi (`data/NotifParser.kt`, `data/Detector.kt`, `ui/screens/DetectScreen.kt`, rute `R.DETECT`, dari Saya › Kelola; tabel `detected`, DB v8 `MIGRATION_7_8`).
  - `TxnListener` (NotificationListenerService) hanya membaca aplikasi di `DetectApps`; izin akses notifikasi dinyalakan pengguna sendiri di pengaturan Android. Semua di HP, teks asli tidak disimpan.
  - `NotifParser` (tanpa dependensi Android, diuji di `app/src/test/.../NotifParserTest.kt`): nominal pertama yang bukan saldo/biaya, arah masuk/keluar dari kata kunci, nama toko/pengirim; OTP, promo, gagal, dan teks tanpa arah dilewati. Ulangan sama dalam 10 menit diabaikan.
  - Kategori ditebak dari catatan terakhir dengan nama toko yang sama, lalu kata kunci; rekening dari pilihan per aplikasi (`Prefs.detectAccount`) atau nama/jenis akun.
  - Hasil masuk kartu merah muda "Menunggu dicatat" di Beranda (sebelum tagihan, ikon lonceng) dan notifikasi Catet dengan aksi Catat / Tinjau / Lewati (`DetectActionReceiver`, `LaunchAction.review`). `DetectReviewSheet` untuk memeriksa kategori/rekening; tanda "Mirip catatan" bila nominal sama dalam 2 hari.

- Gamifikasi ringan tanpa maskot (`ui/screens/AchieveScreen.kt`, rute `R.ACHIEVE`, dari chip api di Beranda dan Saya › Kelola).
  - `streakOf`: hari dengan ≥1 catatan; streak tetap hidup sampai satu hari penuh terlewat tanpa catatan. Chip Beranda solid bila hari ini sudah mencatat, bergaris putus bila belum.
  - `badgesOf`: 9 lencana dari data yang ada (catatan pertama, 7 & 30 hari berturut-turut, 100 catatan, pas anggaran bulan lalu, target tabungan, target sedekah, bebas utang, sebulan tanpa absen). Lencana yang pernah didapat disimpan di `Prefs.badgeTime` dan tidak hilang.
  - `BadgeWatcher` (di Beranda) menampilkan `BadgeSheet` sekali untuk lencana baru; pemeriksaan pertama (`Prefs.badgesInit`) menandai lencana lama sebagai sudah dilihat.
  - Layar Pencapaian (r7): `CHero` "Mencatat berturut-turut" + kalimat status yang ramah (tanpa menyalahkan) + `HeroBox` Rekor terbaik | Tercatat bulan ini, tombol "Catat sekarang" bila hari ini belum ada catatan; kartu kalender bulan ini (mulai Senin, keterangan Tercatat/Terlewat/Hari ini); kartu "Berikutnya"; lencana dalam dua kelompok (Kebiasaan mencatat, Keuangan). Status lencana tidak hanya lewat warna: didapat = cincin kuning + centang + tanggal, berjalan = cincin biru + "23/30", belum mulai = gembok + "Belum mulai". Tanpa poin atau papan peringkat.

- Mode gelap "senja redup" (`ui/theme/Theme.kt`): setiap token `K` punya pasangan gelap dan membaca `K.dark` (Compose state), jadi seluruh UI ikut berganti. `Tone` juga dihitung ulang. Warna sekali pakai lewat `K.c(terang, gelap)`, lapisan lembut di atas kartu berwarna lewat `K.veil(alpha)`, teks/ikon di atas tombol biru pakai `K.OnPrimary`.
  - Pilihan di Saya › Tampilan: Terang / Gelap / Sistem (`Prefs.theme`) dan "Gelap otomatis malam" 18.00–06.00 (`Prefs.autoNight`), diperiksa tiap menit (`isDarkTheme`). Ikon status bar ikut tema.
  - Jangan menulis `Color(0x…)` atau `Color.White` baru di layar; pakai token. Ikon stiker (`Illus.kt`) dan PDF sengaja tetap memakai palet terang. Widget punya `K` lokal sendiri yang mengikuti mode HP.

- Siklus gajian (`Cycle`, `cycleStart/End/Days/Day/DaysLeft/Name/OfMonth/Shift/Range` di `data/Format.kt`, `Prefs.payday` 1–28, atur di Saya › Bulan & gajian dan langkah anggaran onboarding). "Bulan" untuk uang berjalan dari tanggal gajian sampai sehari sebelum gajian berikutnya dan dinamai bulan yang memuat hari terbanyak. Dipakai oleh `ViewPeriod`, `AppData.monthTxns/safePerDay/dailySpend`, anggaran periode bulan (`periodRange("month")`), Laporan, PDF, widget, zakat penghasilan, lencana "Pas anggaran". Tagihan rutin (`dueDay`, `paidMonthKey`), streak, dan lencana "sebulan tanpa absen" sengaja tetap memakai bulan kalender, karena jatuh tempo tagihan mengikuti tanggal kalender. Payday 1 = perilaku lama. `payday` ikut file cadangan JSON. Jeda PIN memakai jam HP, jadi bisa dilewati dengan memajukan jam (batasan yang diterima).
- Laporan: tab **Rentang** di `PeriodCard` (pilihan cepat 7/30 hari, 3/6/12 bulan, tahun ini, plus dua tanggal via `CalendarCard`); baris pembanding "Keluar ▲12% vs Okt" (`CompareLine`, `previousRange`) yang membandingkan jumlah hari yang sama selama periode berjalan.
- `PeriodSheet`: titik tingkat pengeluaran (warna `K.Heat`) di strip 2×6 bulan.
- Urungkan hapus: `vm.deleteTxn` menyimpan `undoTxn`; `UndoBar` di `CatetApp` menampilkan "Catatan dihapus · Urungkan" 4,5 detik.
- Batas PIN: setelah 5 kali salah, jeda 30 detik lalu berlipat sampai 15 menit (`AppLock.waitAfter`, `Prefs.pinFails`, `Prefs.pinWaitUntil`).
- Test JVM: `CycleTest`, `MoneyTest` (anggaran, rollover, jatah harian, harga rata-rata), `RulesTest` (zakat, jeda PIN), `NotifParserTest`.
- Ukuran teks minimal 12sp di UI aplikasi; tombol berisi ikon saja memakai `Modifier.pressable(label) { }` supaya terbaca TalkBack.
- HP dikunci ke potret, tablet boleh diputar (lihat bagian 4); latar status bar buram di `CatetApp` supaya konten yang digulir tidak menabrak jam. Jatah harian (`safePerDay`) dibulatkan ke bawah per Rp500. Keterangan baris di Saya dibuat muat satu baris.

- Satu format cadangan (`data/Backup.kt`: `json`, `signature`, `restore`) untuk semua jalur: Buat cadangan dan file sinkron (`AutoBackup`). Sinkron Google Drive lewat API sengaja tidak dibuat (keputusan pemilik: tanpa API/pendaftaran Google Cloud). Pemulihan berjalan dalam satu transaksi Room. File lama tanpa kunci `holdings`/`debts` tidak mengosongkan investasi/utang di HP. (Sebelum v3.9.0 file sinkron otomatis tidak memuat investasi, utang, dan rollover.)

- Redesain r6 (v3.10.0): ikon garis baru dari `icons.py`, ukuran dan tebal huruf kartu/menu dirapikan, tata letak tablet adaptif, teks dirapikan dengan glosarium di bawah, kode tak terpakai dibuang.
- Redesain r7 (v3.11.0): kartu biru melayang (gradasi halus, bayangan biru, kartu intip), bidang biru muda di kepala layar, grid menu dengan kotak ikon, tab bawah terangkat dengan pil, `CField`/`CNote` di semua formulir, semua layar sekunder memakai satu `CHero` + kartu putih, Saya berpusat pada akun, lembar Semua menu, Pencapaian baru.
- Ciri sendiri (Desember 2026, pilihan pemilik dari mockup): lima ikon digambar ulang supaya bentuknya milik catet sendiri (Transfer = dua panah berlawanan, Dompet = dompet koin berkancing, E-wallet = HP + koin, Kartu = chip + nomor, Lainnya = empat bulatan). Garis putus bertitik tetap jadi ciri ikon. Hiasan kartu Beranda jadi koin bercincin di kanan atas (`coin`), panah sendiri di pojok kanan bawah; kartu lain tetap dengan gumpalan kecilnya. Jangan kembali ke bidang kuning besar di bawah panah atau bentuk ikon lama.

**Glosarium kata (pakai yang sama di semua layar):**
- **catatan** = satu entri uang (bukan "transaksi"); "transaksi" hanya untuk beli/jual/dividen investasi. Kolom teks bebas pada catatan disebut **keterangan** (bukan "catatan").
- **akun** = dompet, rekening, e-wallet yang dikelola pengguna; "rekening" hanya untuk rekening bank.
- Sapaan **kamu** (-mu), bukan "Anda". "Saya" adalah suara pengguna (tab Saya, "Saya meminjamkan").
- **tagihan rutin** dalam kalimat; "Berulang" sebagai nama layar/menu.
- **Sinkron** = akun Supabase (Saya › Akun); **Cadangan otomatis** = file cadangan yang diperbarui tiap catet ditutup (SAF); **Buat cadangan / Pulihkan** = cadangan manual.
- Reimburse: **Menunggu / Belum diganti / Sudah diganti**. **pinjaman** untuk entri di Utang & piutang.
- Baris pilihan (`CPicker`) yang belum diisi menulis **Belum dipilih**, karena tautannya sudah "Pilih ›".
- **dulu** (bukan "terlebih dahulu"); contoh di kolom isian diawali **Contoh:**; huruf kapital hanya di awal (gaya kalimat): "Ubah anggaran", bukan "Ubah Anggaran".
- Teks yang tersimpan di database (merchant otomatis "Pinjamkan ke X", "Patungan · X", `GOLD_VENDORS`) jangan diubah karena dipakai sebagai kunci.

- **Akun Supabase (wajib login, keputusan pemilik)** (`data/Cloud.kt`, `data/Sync.kt`, `ui/screens/LoginScreen.kt`, skema `supabase/migrations/`, panduan `supabase/README.md`):
  - Aktif hanya bila `local.properties` berisi `supabase.url` dan `supabase.anonKey` (→ `BuildConfig`). Tanpa itu aplikasi berjalan luring seperti dulu, tanpa login. Jangan menaruh kunci `service_role` di aplikasi; jangan meng-commit `local.properties`.
  - Link di email Supabase memakai `redirect_to=catet://auth` (`Cloud.REDIRECT`, intent-filter di manifest, `MainActivity` `launchMode=singleTask`): `Cloud.openLink` menyimpan sesi dari token di link; link lupa kata sandi (`type=recovery`) membuka `NewPasswordScreen` (`Cloud.setPassword`, PUT /auth/v1/user). `catet://auth` wajib ada di Redirect URLs proyek.
  - `CloudGate` (di `MainActivity`, sebelum `LockGate`): Masuk/Daftar/Lupa kata sandi (email), lalu `JoinScreen` saat pertama masuk di HP itu: akun kosong → data HP diunggah; HP tanpa catatan → data akun diambil; keduanya berisi → pengguna memilih Gabungkan (buku kas/akun/kategori bernama sama disatukan) atau Pakai data akun.
  - Room tetap sumber data UI dan tetap bisa dipakai tanpa internet. Trigger SQLite memasukkan setiap perubahan ke `sync_queue`; `sync_ids` memetakan id lokal ↔ uuid server; `sync_meta` menyimpan pemilik dan `rev` terakhir. Tabel ini bukan entitas Room (dibuat di `Callback.onOpen`), jadi skema Room dan versi DB tidak berubah. Tulisan oleh sinkron memakai flag `applying` supaya tidak masuk antrean.
  - Push (upsert + RPC `catet_mark_deleted` untuk hapus lunak), lalu pull per tabel `rev > terakhir` ditambah baris yang ditulis 10 menit terakhir (komit terlambat). Perubahan lokal yang belum terkirim menang atas salinan server, kecuali penghapusan: yang sudah dihapus tetap terhapus (juga dijaga trigger server `catet_keep_deleted`). Baris yang ditolak server dikirim satu per satu dan sisanya tetap antre; pull tetap jalan. Sinkron berjalan saat aplikasi dibuka, ±2,5 detik setelah data berubah, dan lewat Saya › Akun › Sinkron sekarang.
  - Referensi ke baris yang belum tiba disimpan di `sync_pending` (bukan dibuang) dan diisi saat barisnya datang; saat dikirim, uuid yang ditunggu itu yang dipakai. Insert yang gagal membatalkan seluruh pull.
  - "Pakai data akun" mengunduh semuanya dulu, baru mengganti data HP dalam satu transaksi. Gabungkan: baris bernama sama memakai versi akun.
  - Sesi berakhir: aplikasi tetap bisa dipakai dengan bar "Masuk lagi" (`Sync.expired`); akun lain yang masuk harus mengonfirmasi sebelum data akun sebelumnya dihapus dari HP. Keluar memakai `Sync.signOut` (`NonCancellable`) dan mengembalikan pengaturan akun ke bawaan.
  - Server menyimpan `lid` (id lokal) supaya perangkat lain memakai id yang sama bila masih bebas (buku kas 1 = default catatan baru).
  - Build dengan akun tidak memasukkan data contoh saat pertama dibuka (`Seed.defaults` saja), karena data contoh akan ikut terkirim.
  - Keluar: kirim antrean dulu, lalu HP dikosongkan (`Sync.reset`); data tetap di akun. "Hapus semua data" saat masuk juga menghapus data di akun.
  - Tidak ikut sinkron: deteksi notifikasi, PIN, tema, tampilan. Ikut sinkron (tabel `settings`): gajian, zakat, target sedekah, broker, sakelar investasi.
  - Sesi (`catet_cloud`) dikecualikan dari Cadangan Android.

**Belum dibuat** (rencana berikutnya, urut prioritas):
0. **Versi web (PWA) + Supabase:** aplikasi web terpisah dengan desain Biru Cerah yang sama, membaca dan menulis tabel Supabase yang sama (lihat `supabase/README.md`). Ikon dari `icons.py` (simbol SVG), token warna dari `Theme.kt`/mockup.
1. **Widget ke palet r7:** widget (`widget/CatetWidgets.kt`) masih memakai palet lamanya sendiri. Layar sekunder sudah memakai `CHero` sejak r7.
2. **Foto/pindai struk: DITUNDA** (keputusan pemilik). Sempat dibuat lalu dicabut. Kolom `Txn.photo` dan `Txn.items` (DB v6–v7, `MIGRATION_5_6`, `MIGRATION_6_7`) tetap ada tapi tidak dipakai; jangan dihapus karena migrasi tidak bisa dibalik.

## 7. Struktur kode dan data

- `data/Model.kt`: entitas Room (Account, Category dengan `parentId` untuk subkategori, Txn, Goal, Bill, Ledger, Budget), DAO, dan migrasi `MIGRATION_1_2` sampai `MIGRATION_7_8`. Versi DB 8.
- `data/AppViewModel.kt`: `AppData` dengan fungsi bantu `forLedger`, `spentMonth`, `incomeMonth`, `budgetTotal`, `safePerDay`, `spentFor(budget)`, `rootOf`, `subsOf`, `balanceOf`, dll. Ada juga aksi VM: save/delete untuk setiap entitas, `payBill`, `toggleStar`, `setReimburse`, `startAdd`, ekspor/impor JSON (kunci `"app": "kantong"` dipertahankan agar cadangan lama tetap terbaca).
- `data/Prefs.kt`: preferensi berbentuk Compose state (buku kas aktif, sembunyikan nominal, opsi tampilan baris, PIN, pengingat, cadangan otomatis).
- `data/Format.kt`: `grouped()`, `rupiah()`, `short()`, `fmt()`, rentang periode.
- **Performa:**
  - Tab dibiarkan tetap tersusun (`TabsHost`) dan diparkir di luar layar.
  - Ikon digambar sekali ke bitmap cache.
  - Tidak ada animasi transisi halaman; dulu terasa berat, jangan ditambah lagi.
  - Overlay memakai `OverlayHost` di dalam aplikasi, bukan Dialog sistem.
- **Kepadatan layar:** `MainActivity` hanya mengecilkan density untuk layar yang lebih sempit dari 390dp, supaya muat seperti lebar 390. Layar lebih lebar (HP besar, tablet) memakai density asli. Desain HP dibuat untuk lebar 390.

- **Penyimpanan di HP (bersih saat dihapus):** semua data ada di penyimpanan internal aplikasi (`catet.db`, `catet_prefs`) dan cache aplikasi (`Android/data/id.catet.app/cache/pdf` untuk PDF yang dibagikan). Android menghapus semuanya saat aplikasi di-uninstall. Satu-satunya yang tertinggal adalah file sinkron otomatis di folder yang dipilih pengguna sendiri (SAF), dan itu disengaja supaya cadangan selamat. Jangan menulis file ke folder publik (Download, Documents) tanpa pemilih file.

## 8. Build dan pasang (Windows)

**Build:**

```bash
cd /d/Koding/Catet
export JAVA_HOME="D:/AndroidDev/jdk17"
/d/AndroidDev/gradle-8.9/bin/gradle compileReleaseKotlin --no-daemon -q   # cek cepat, sekitar 2 menit
/d/AndroidDev/gradle-8.9/bin/gradle assembleRelease --no-daemon -q        # APK, 6-10 menit
```

**Pasang:**
- Perintah: `D:/AndroidDev/sdk/platform-tools/adb.exe install -r app/build/outputs/apk/release/app-release.apk`
- HP OPPO menampilkan layar "Lanjutkan pemasangan"; ketuk tombolnya (sekitar 360,1368).
- **Sebelum mengetuk lewat `adb shell input`, pastikan `dumpsys window` → `mCurrentFocus` berisi `id.catet.app`.** Aplikasi lain bisa sedang terbuka di depan.
- Jangan mengubah setelan sistem HP dan jangan memasukkan PIN pengguna.

## 9. Cara kerja yang diharapkan

1. Baca layar dan komponen terkait sebelum mengedit.
2. Ubah sesedikit mungkin, dan pakai ulang komponen bersama.
3. Build, pasang, lalu ambil tangkapan layar dan bandingkan dengan mockup di `desain/`.
4. Kalau ragu soal gaya, ikuti mockup "Biru Cerah" r7 (`desain/redesain-biru/mockup-r7.html`). Jangan menebak gaya baru.
5. Laporkan ke pengguna dalam bahasa Indonesia yang singkat: apa yang berubah, apa yang belum dicek.
