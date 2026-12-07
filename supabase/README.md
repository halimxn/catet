# catet + Supabase

catet bisa menyimpan data di akun Supabase milikmu sendiri. Dengan begitu data yang sama muncul di HP, tablet, dan versi web. Selama server belum diatur, aplikasi tetap berjalan seperti biasa tanpa login, dan data hanya ada di HP.

## Cara kerja

- **Wajib login.** Kalau aplikasi dibangun dengan alamat Supabase, layar masuk muncul sebelum aplikasi bisa dipakai. Akunnya memakai email dan kata sandi.
- **Tetap jalan tanpa internet.** Semua catatan tetap disimpan dulu di HP (Room). Perubahan masuk antrean, lalu dikirim ke server saat ada internet: waktu aplikasi dibuka, beberapa detik setelah ada perubahan, atau lewat tombol "Sinkron sekarang" di Saya.
- **Satu pemilik per baris.** Setiap tabel punya kolom `user_id` dan RLS (Row Level Security), jadi pengguna hanya bisa membaca dan menulis datanya sendiri. Kunci `anon` boleh ikut di dalam aplikasi karena RLS yang menjaga data.
- **Hapus lunak.** Catatan yang dihapus ditandai `deleted = true`, supaya perangkat lain ikut menghapusnya. Baris yang sudah dihapus tetap terhapus. Perubahan terlambat dari perangkat yang sempat luring tidak menghidupkannya lagi (dijaga trigger `catet_keep_deleted`).
- **Data lama aman.** Saat pertama masuk, data yang sudah ada di HP diunggah ke akun. Kalau akun itu sudah berisi data dari perangkat lain, aplikasi menanyakan apakah data digabung atau diganti dengan data akun.
- **Keluar = HP bersih.** Saat keluar, perubahan yang belum terkirim dikirim dulu, lalu data di HP dihapus. Data tetap ada di akun.
- **Sesi berakhir ≠ terkunci.** Kalau sesi kedaluwarsa, aplikasi tetap bisa dipakai dengan bar "Masuk lagi", dan perubahan menunggu sampai kamu masuk. Kalau yang masuk akun lain, aplikasi bertanya dulu sebelum data akun sebelumnya dihapus dari HP.
- **Proyek gratis dijeda** setelah sekitar seminggu tanpa aktivitas. Data tetap aman; aplikasi menampilkan "Server catet sedang dijeda" sampai proyek diaktifkan lagi di dashboard.
- **Email bawaan Supabase terbatas:** hanya beberapa email per jam. Untuk pemakaian pribadi cukup; kalau banyak orang mendaftar, pasang SMTP sendiri di **Authentication › Emails › SMTP Settings**.
- **Tidak ikut sinkron:** deteksi notifikasi (hanya ada di HP itu), PIN, tema, dan pengaturan tampilan. Tanggal gajian, zakat, target sedekah, broker, dan sakelar investasi ikut sinkron.

## Langkah pemasangan (sekali saja)

1. Buat akun dan proyek baru di [supabase.com](https://supabase.com). Pilih region terdekat, misalnya Singapore.
2. Buka **SQL Editor**, tempel isi [`migrations/20261206000000_catet_init.sql`](migrations/20261206000000_catet_init.sql), lalu jalankan. Atau pakai Supabase CLI: `supabase db push`.
3. Buka **Authentication › Providers › Email** dan pastikan Email aktif. Sebaiknya "Confirm email" tetap menyala.
4. Buka **Authentication › URL Configuration**. Di **Redirect URLs**, tambahkan `catet://auth`. Dengan begitu link di email (konfirmasi akun dan lupa kata sandi) langsung membuka catet di HP: akun langsung masuk, dan link lupa kata sandi membuka layar "Buat kata sandi baru". Kalau `catet://auth` belum ditambahkan, link mengarah ke Site URL dan berhenti di halaman kosong. Site URL nanti diisi alamat versi web catet.
5. Buka **Project Settings › API** (atau **API Keys**), lalu salin **Project URL** dan kunci **anon public** atau **publishable** (`sb_publishable_…`).
6. Tambahkan dua baris ini ke `local.properties` di akar proyek. File ini tidak ikut git.

   ```properties
   supabase.url=https://xxxx.supabase.co
   supabase.anonKey=eyJ...
   ```

7. Build ulang APK. Login sekarang wajib.

Jangan pernah menaruh kunci **service_role** atau **secret** (`sb_secret_…`) di aplikasi atau di web, karena kunci itu bisa melewati RLS. Build Android menolak kunci seperti itu, dan alamat harus `https://`.

## Tabel

Nama tabel sama dengan nama tabel di Room. Kolomnya ditulis dengan snake_case.

`ledgers`, `accounts`, `categories`, `transactions`, `budgets`, `goals`, `bills`, `holdings`, `inv_txns`, `debts`, `debt_pays`, dan `settings` (satu baris per pengguna, kolom `prefs` jsonb).

Setiap tabel data punya kolom berikut:

| Kolom | Isi |
|---|---|
| `id` | uuid yang dibuat di perangkat |
| `user_id` | otomatis `auth.uid()` |
| `rev` | nomor urut global. Naik setiap kali baris ditulis, dan dipakai untuk menarik perubahan (`rev > terakhir`). |
| `updated_at` | waktu server |
| `deleted` | penanda hapus lunak |

Rujukan antartabel (`category_id`, `account_id`, `ledger_id`, dan sejenisnya) berisi uuid tanpa foreign key, sama seperti di Room. Nominal disimpan sebagai `bigint` rupiah tanpa desimal. Waktu (`time`) disimpan sebagai milidetik epoch.
