# LAPORAN VC9 — OffCash POS (2026-12-20)

Status: **siap dites Aldi di HP** (belum selesai final sampai Aldi tes di HP). APK unsigned, ditandatangani keystore resmi di lokal oleh Muse.

## 1. Ganti nama POS Pintar -> OffCash POS

- Label aplikasi: prod `OffCash POS`, demo `OffCash POS Demo` (dari `appLabel` di `app/build.gradle.kts`, diverifikasi lewat `aapt2 dump badging`).
- Semua string UI "POS Pintar" -> "OffCash POS" (`strings.xml`, judul, bantuan, pesan, struk).
- Namespace & applicationId: `com.pospintar.app` -> `cv.offcash.pos`; demo `cv.offcash.pos.demo`; debug tetap suffix `.debug`.
- Seluruh kode, unit test, androidTest, manifest, gradle dipindah ke package `cv.offcash.pos` (class utama `OffCashPosApp`, `Theme.PosPintar` dll. tidak lagi menyebut nama lama).
- Nilai internal yang ikut disesuaikan:
  - FileProvider authority: `${applicationId}.berkas` -> `cv.offcash.pos.berkas` (demo `.demo.berkas`).
  - Database SQLCipher: `offcash.db` (sebelumnya `pospintar.db`); file sementara restore `offcash-pulihkan.db`.
  - Backup `.posbak` baru: prefix `offcash-` (`offcash-<KODE>-<YYYYMMDD-HHmm>.posbak`), rotasi otomatis `offcash-...-otomatis.posbak`.
  - File crash: `filesDir/crash-offcash-pos.txt`.
  - Nama WorkManager unik, channel notifikasi, dan proguard/R8 rules ikut package baru (`cv.offcash.pos.**_Impl` di-keep).
  - Room schema: `app/schemas/cv.offcash.pos.data.AppDatabase/12.json`.
  - Workflow `.github/workflows/*.yml`, `README.md`, `scripts/`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `app/lint.xml` ikut disesuaikan.
- versionCode: prod 9, demo 9; versionName tetap `1.0.0` (pola vc8).
- JavaCompile untuk KSP Room tetap aktif; `AppDatabase_Impl` + 21 class `*_Impl` di package `cv.offcash.pos` ada di dex kedua APK.

### Dampak Device ID aktivasi

- Device ID diambil dari `Settings.Secure.ANDROID_ID` (`AktivasiViewModel`, `StartupViewModel`).
- Di Android 8+ `ANDROID_ID` unik per kombinasi **signing key + user + perangkat** (bukan package name). Jadi bila APK baru ditandatangani dengan keystore resmi yang sama, Device ID yang dihasilkan tetap sama dan kode aktivasi lama tetap berlaku.
- Karena package name baru, data lokal aplikasi (aktivasi tersimpan, database, pengaturan) mulai kosong; Aldi cukup memasukkan ulang kode aktivasi lama atau memulihkan backup `.posbak` (lihat bawah). Tidak perlu menerbitkan kode baru bila keystore sama. Jika di suatu HP `ANDROID_ID` berbeda, terbitkan kode baru dari Device ID yang tampil di layar Aktivasi.
- Payload aktivasi ECDSA `pospintar-aktivasi-v2:...` **sengaja tidak diubah** (`Aktivasi.AWALAN_PESAN`, `tools/aktivasi/BuatKodeAktivasi.java`) agar kode yang sudah diterbitkan tetap valid. Format v1 juga tetap dikenali.

### Backup `.posbak` dari aplikasi lama

- Format `POSBAK` (PBKDF2-SHA256 + AES-256-GCM) tidak bergantung pada package name; kunci enkripsi diturunkan dari password backup. Backup lama `pospintar-...posbak` bisa dibaca dan dipulihkan di OffCash POS.
- Prefix lama `pospintar-` tetap dikenali oleh rotasi backup otomatis (`BackupOtomatis.kt`).
- Bukti: unit test `BackupKompatibilitasTest` (`app/src/test/java/cv/offcash/pos/backup/BackupKompatibilitasTest.kt`) — payload lama dibuat lalu dibaca/dipulihkan utuh, nama file lama/baru dikenali, nama internal baru (`offcash.db`, `offcash-pulihkan.db`) tidak memuat nama lama.

### Sisa "POS Pintar"/"pospintar" yang sengaja dipertahankan

| Lokasi | Alasan |
|---|---|
| `Aktivasi.AWALAN_PESAN`, `tools/aktivasi/BuatKodeAktivasi.java`, `AktivasiTest` | String payload `pospintar-aktivasi-v2:` (dan v1 di test) harus tetap agar kode aktivasi yang sudah terbit valid. |
| `BackupOtomatis.kt` (prefix `pospintar-`) + `BackupKompatibilitasTest` | Mengenali file backup lama `pospintar-...posbak` untuk rotasi/bersih-bersih. |
| `app/build.gradle.kts`, `.github/workflows/android.yml`, `README.md` (alias `pospintar`) | Alias keystore resmi di lokal/CI tidak boleh berubah; ini bukan teks tampil ke pengguna. |
| `.kiro/` (spec, log, prompt historis) | Dokumen arsip pengembangan lama, tidak ikut aplikasi. |

Tidak ada lagi teks "POS Pintar" di resource/string yang tampil ke pengguna maupun di dex APK (`aapt2 dump strings` dan pemindaian dex: 0 kemunculan "POS Pintar"; sisa `pospintar` hanya string internal di atas).

## 2. Ringkasan layout per layar (perubahan struktur dari vc8)

Acuan: `design-terapan-2026-12-16/` (7 layar utama 390x844 + 20 turunan). Token warna tetap greige OffCash POS; komponen bersama baru ada di `ui/screens/Vc9Komponen.kt` (`KartuVc9` radius 16, `KepalaTokoVc9`, `KepalaKembaliVc9`, `KotakInisialVc9`, `PilKategoriVc9`, `PilStatusVc9`, `TombolHitamVc9`, `TombolKotakVc9`, `LabelSeksiVc9`, `BadgeStokHabisVc9`).

- **Kasir (01-kasir + turunan 01–05)** — `KatalogKasir.kt`: header toko (kotak ikon + nama toko + subjudul "Kasir · tersimpan di HP") dengan pil status shift; kolom cari radius 14 putih; tombol scan QR kotak hitam terpisah + tombol filter/urut (menu Urutan: bawaan/nama/termurah/termahal); 3 pil aksi putih bergaris (Item Cepat, Ditahan berbadge, Riwayat); chip kategori horizontal `PilKategoriVc9` (aktif hitam); baris Favorit 3 kartu sejajar; grid produk 2 kolom (kotak inisial/foto, nama bold, badge B1G1/qty, tag kategori, harga bold, stok, badge "Stok habis" kuning, tombol `+` hitam 48dp radius 14); bar Bayar hitam menempel bawah (total + jumlah item + "Bayar ›"). Harga panjang otomatis 12sp/ellipsis agar tidak terpotong. Keranjang/Checkout/QRIS/Struk/Ditahan mengikuti turunan 01–05 (render `render-vc9/turunan/01..05`).
- **Produk (02-produk + turunan 06–08)** — `ProdukScreens.kt`: header kembali + judul bold + menu (Impor/Opname); segmen tab Produk/Kategori/Stok Menipis (container greige, aktif hitam); cari radius 14 + chip kategori + "Stok menipis"; baris produk: kotak inisial krem 44dp, nama bold + ★ favorit, kategori, harga bold, status stok (HABIS merah + ikon Warning, MENIPIS kuning/peringatan, normal abu), menu ⋮; tombol bawah "Tambah Produk" hitam penuh. Form produk, kategori, stok menipis mengikuti turunan 06–08.
- **HPP (03-hpp + turunan 09–10)** — `HitungHppScreen.kt`: header kembali + subjudul; segmen tab; kartu pemilih produk (inisial gelap + nama + "Ganti"); kartu bagian radius 16 judul bold; bilah bawah hitam berisi pembagian porsi, HPP per porsi besar, divider, laba per porsi hijau, pil margin, tombol putih "Simpan ke produk". Bagian tengah tetap memuat form data produk/jumlah produksi dan daftar bahan yang sudah ada (fitur dipertahankan; acuan hanya menampilkan versi ringkas satu layar).
- **Kelola (04-kelola + turunan 11–16)** — `KelolaScreen.kt`: header toko + pil outlet (panah); label seksi; grid 2 kolom kartu menu sama tinggi (ikon krem, judul bold, keterangan). Cek Mutasi, Piutang, Laporan, Shift, Supplier, Outlet mengikuti turunan 11–16.
- **Akun (05-akun + turunan 17–20)** — `AkunScreen.kt`: header toko; kartu profil radius 16 avatar 64dp; label preferensi; seksi menu dengan kotak ikon krem 36dp radius 10; baris "Kode aktivasi" kondisional. PIN, Pengaturan, Ganti PIN, Aktivasi mengikuti turunan 17–20.
- **Pengaturan Struk (06-pengaturan-struk)** — `PengaturanStrukScreen.kt` dipecah menjadi wrapper VM + `PengaturanStrukIsi`: header kembali, field radius 12 putih (nama toko, alamat, nama kasir di struk, pesan bawah), pratinjau struk kartu radius 16 berubah langsung, tombol Simpan hitam di bawah. Outlet = Profil & struk. Toko contoh "aldi store".
- **Turunan lain** (render `render-vc9/turunan/`): 20 layar turunan 01–20 dirender ulang dengan gaya vc9 (header kembali + subjudul toko, kartu radius 16, kotak inisial, papan angka putih radius 12).

### Uji data ekstrem (break-ui)

Render di `render-vc9/break-ui/` (test `BreakUiScreenshotTest.kt`): kasir 390 & 360, produk, PIN nama panjang — memakai nama menu super panjang, nama 1 huruf, harga Rp999.999.999, stok 0 & 1.000/12.345, daftar produk kosong (`produk-kosong.png`), nama outlet/karyawan panjang, layar 360x640.

Perbaikan yang dilakukan setelah render:
- Harga `Rp999.999.999` di kartu Favorit Kasir: font turun ke 12sp + ellipsis (tidak lagi terpotong).
- Harga di kartu produk grid: ditambah ellipsis.
- Pil aksi Kasir (Item Cepat/Ditahan/Riwayat) di 360x640: padding 8->6dp, ikon 18->16dp, label 12sp SemiBold — teks dan badge tidak lagi terpotong.
- Placeholder cari Kasir memakai bodySmall agar tidak terpotong di 390dp.
- Nama produk di daftar Produk: jarak 12->8dp dan kolom harga min 88->72dp sehingga "Air Mineral 600ml" tampil penuh.
- Test 360x640 Kasir kini dibungkus tema & bingkai tab yang benar (sebelumnya salah tema ungu).

## 3. Render screenshot

- Layar utama (`render-vc9/`): 12 PNG — `kasir.png`, `kasir-360.png`, `kasir-pencarian-kosong.png`, `produk.png`, `produk-kosong.png`, `produk-loading-skeleton.png`, `produk-error.png`, `hpp.png`, `kelola.png`, `akun.png`, `akun-tema-gelap.png`, `pengaturan-struk.png` (semua 390x844 kecuali `kasir-360.png` 360x640).
- Turunan (`render-vc9/turunan/`): 20 PNG (01–20).
- Break-ui (`render-vc9/break-ui/`): 4 PNG (`kasir-ekstrem.png`, `kasir-ekstrem-360.png`, `produk-ekstrem.png`, `pin-nama-panjang.png`).
- Perbandingan vs acuan sudah dilakukan per layar; catatan penyimpangan yang disengaja: (a) HPP mempertahankan form lengkap di tengah; (b) sub-route (Keranjang, Struk, Pengaturan Struk, dll.) di aplikasi menyembunyikan bottom nav, sedangkan render turunan memakai bingkai tab seperti acuan; (c) ikon bottom nav mengikuti set ikon aplikasi yang ada.

## 4. Hasil test & kompilasi

- Unit test prodDebug: **651 test, 0 gagal, 0 error, 0 skip**.
- Unit test demoDebug: **651 test, 0 gagal, 0 error, 0 skip**.
- Test screenshot (`cv.offcash.pos.ui.screenshot.*`): lulus, menghasilkan 36 PNG di `render-vc9/`.
- `:app:compileProdDebugAndroidTestKotlin`: **BUILD SUCCESSFUL**.
- Perintah Gradle memakai cache offline + `-I .mlai-tmp/init.gradle` (state Gradle di `.mlai-tmp`, bukan di repo).

## 5. APK release vc9 (unsigned)

Disimpan di `build-vc9/`:

| File | applicationId | Label | versionCode | versionName | Native code | zipalign |
|---|---|---|---|---|---|---|
| `offcash-pos-prod-vc9-unsigned.apk` | `cv.offcash.pos` | OffCash POS | 9 | 1.0.0 | arm64-v8a, armeabi-v7a | OK (exit 0) |
| `offcash-pos-demo-vc9-unsigned.apk` | `cv.offcash.pos.demo` | OffCash POS Demo | 9 | 1.0.0 | arm64-v8a, armeabi-v7a | OK (exit 0) |

- Keduanya **unsigned** (`apksigner verify`: DOES NOT VERIFY / Missing META-INF/MANIFEST.MF — sesuai harapan, ditandatangani keystore resmi di lokal).
- Dex: `Lcv/offcash/pos/data/AppDatabase_Impl;` ada (1), 21 class `Lcv/offcash/pos/..._Impl;` (DAO Room), 0 class `com/pospintar/app/...`; string "OffCash POS" ada, "POS Pintar" tidak ada.

## 6. Commit & yang belum terverifikasi

- Commit lokal dibuat tanpa push dan tanpa merge. Hash commit kode utama (semua perubahan kode, render, APK, dan laporan ini): `3487b26` (`vc9: OffCash POS — layout vc9 per acuan, rename package cv.offcash.pos, render 36 PNG, APK release vc9 unsigned, LAPORAN-VC9`). Commit tambahan setelahnya hanya mencatat hash ini di laporan.
- Belum terverifikasi: uji di HP fisik Aldi (instalasi, aktivasi, restore backup lama dari aplikasi lama, cetak struk, scanner); penandatanganan APK dengan keystore resmi; perilaku runtime di perangkat nyata (semua verifikasi di atas lewat unit test Robolectric, aapt2, zipalign, dan pemindaian dex).
- Catatan: `mlai-engine-cache-1001/`, `mlai-vc9.log`, `.mlai-tmp/`, dan `desain-stitch-terbaru/` tidak di-commit (cache/log/artefak lama).
