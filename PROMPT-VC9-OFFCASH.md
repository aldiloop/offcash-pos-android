# Paket vc9 OffCash POS — perintah untuk ML AI Code

Kamu coder-nya. Muse hanya joki yang meneruskan perintah Aldi.
Basis: branch `junie/stitch-terbaru-layar`, HEAD vc8 `5a3246a` (di atas `05b79ce`). Jangan merge. JANGAN push ke GitHub. Commit lokal di sandbox saja.
Acuan visual: folder `design-terapan-2026-12-16/` di repo ini — 6 PNG utama (01-kasir s.d. 06-pengaturan-struk) + `turunan/` 20 PNG. Design ini disetujui Aldi 16 Des 17.44 WIB.
Tes Aldi atas vc8: "cuma ganti warna" — layout belum berubah. Jadi tugas utama vc9 adalah mengubah LAYOUT/UX per layar mengikuti acuan, bukan mengganti warna/token lagi.

## A. Layout vc9 (inti pekerjaan)
Bandingkan render vc8 sekarang vs acuan per layar, lalu ubah struktur layout-nya sampai sama dengan acuan. Per layar wajib:
1. Kasir (01-kasir + turunan 01–05): header toko + status tersimpan di HP, pencarian dengan tombol scan QR kotak-kotak kecil TERPISAH dari kolom cari, tombol Atur UI terpisah, chips kategori horizontal tinggi 48, kartu produk kotak (foto/inisial+nama+tag kategori+harga+tombol + 48dp kotak radius 14), Favorit kecil sama tinggi harga sejajar, bar Bayar hitam nempel bawah (total+jumlah item). Keranjang/Checkout/QRIS/Struk/Ditahan mengikuti turunan 01–05.
2. Produk (02-produk + turunan 06–08): layout daftar/grid, form produk, kategori, stok menipis kuning ikon+label.
3. HPP (03-hpp + turunan 09–10): SATU layar tanpa langkah/tab — pilih menu, bahan sekali masak, + Tambah bahan, total bahan, stepper porsi, kartu hasil hitam total÷porsi=HPP per porsi, harga jual, laba hijau, Simpan. Angka berubah langsung.
4. Kelola (04-kelola + turunan 11–16): grid menu per kelompok fungsi, kartu sama tinggi, label maks 2 baris; Cek Mutasi, Piutang, Laporan, Shift, Supplier, Outlet mengikuti turunan.
5. Akun (05-akun + turunan 17–20): PIN, Pengaturan, Ganti PIN, Aktivasi mengikuti turunan.
6. Pengaturan Struk (06-pengaturan-struk): edit nama toko, alamat, nama kasir di struk (bukan "Pemilik"), pesan bawah, format nomor struk, tanggal; pratinjau langsung berubah. Outlet = Profil & struk. Toko asli "aldi store".
Aturan tetap: hanya rute yang sudah ada, jangan buat layar baru, jangan tambah/kurang fitur. Warna per fungsi saja: hitam-putih/abu kerangka, hijau #15803D hanya sukses/lunas, kuning hanya perlu tindakan, merah hanya error/hapus/void/refund/PIN salah, biru hanya terpilih/fokus; status selalu ikon+label. Teks terkecil 12sp, target sentuh ≥48dp, sudut tidak terlalu lonjong (kartu radius 16, chip/tombol 12–14). PIN tepat 6 digit, benar langsung masuk Kasir tanpa tombol, salah merah, muat satu layar tidak geser/terpotong, dicek juga 360x640. Data/label/harga asli dari aplikasi, jangan karang. Checkout tetap Tunai/QRIS/Piutang, QRIS statis. JANGAN ubah alur QRIS, shift, atau laporan. Scanner eksternal HID TIDAK termasuk paket ini.
Uji data ekstrem di render (break-ui): nama menu super panjang, nama 1 huruf, harga Rp999.999.999, stok 0 dan ribuan, daftar produk kosong, nama karyawan panjang di PIN/struk, layar 360x640. Perbaiki yang meluber/terpotong.

## B. Ganti nama semua: POS Pintar -> OffCash POS
Produk sekarang bernama OffCash POS. Ganti SEMUA:
1. Nama tampil aplikasi (label ikon) prod: "OffCash POS". Demo: "OffCash POS Demo" (ikuti pola label demo sekarang).
2. Semua string yang tampil ke pengguna yang menyebut "POS Pintar" menjadi "OffCash POS" (termasuk app_name, judul, bantuan, struk bila ada, nama file crash, pesan error). Cari di seluruh repo dan laporkan sisa kemunculan "POS Pintar"/"pospintar" yang sengaja dipertahankan beserta alasannya (mis. alias keystore, nama file historis).
3. Namespace dan package refactor: `com.pospintar.app` -> `cv.offcash.pos` di seluruh kode, test, manifest, gradle. applicationId prod `cv.offcash.pos`, demo suffix `.demo`, debug suffix `.debug` tetap.
4. Periksa dan sesuaikan: FileProvider authority, deep link/intent filter, nama database, nama folder/file backup .posbak, SharedPreferences/DataStore name, WorkManager unique names, notifikasi channel id, provider authorities di manifest, proguard/R8 rules yang menyebut package lama, androidTest/unit test yang menyebut package lama.
5. Dampak yang WAJIB kamu periksa di kode dan laporkan di LAPORAN-VC9.md:
   - Device ID aktivasi: bagaimana dibuat/disimpan; apakah instalasi aplikasi baru (package baru) menghasilkan Device ID baru sehingga kode aktivasi lama tidak berlaku dan Aldi harus menerbitkan kode baru.
   - Backup .posbak dari aplikasi lama: apakah bisa direstore ke aplikasi package baru (format/ekstensi/enkripsi/kunci turunan dari apa). Kalau ada ikatan ke package name, perbaiki supaya backup lama tetap bisa direstore, dan buktikan dengan unit test restore payload lama.
   - Payload aktivasi ECDSA memakai string `pospintar-aktivasi-v2:...` — JANGAN ubah string payload itu (kode yang sudah diterbitkan harus tetap valid); laporkan bahwa itu dipertahankan sengaja.
6. versionCode naik ke 9 (prod dan demo). versionName sesuaikan pola sekarang.
7. JavaCompile untuk hasil KSP Room WAJIB tetap aktif (akar crash vc5–vc6: JavaCompile dimatikan sejak vc2). Verifikasi AppDatabase_Impl + DAO *_Impl ada di dex APK hasil build.

## C. Bukti wajib sebelum bilang selesai
1. Render screenshot PNG per layar dari screenshot test yang ada (tambah bila kurang): Kasir, Keranjang, Checkout, QRIS, Struk, Produk, Form Produk, HPP, Kelola, Laporan, Akun, PIN, Pengaturan Struk, Aktivasi — simpan di `render-vc9/` di repo. Bandingkan sendiri vs acuan design-terapan per layar; kalau layout belum sama, perbaiki dan render ulang. Di LAPORAN-VC9.md tulis per layar: layout apa yang berubah dari vc8 (struktur, bukan warna).
2. Unit test prod+demo lulus, sebut jumlahnya. androidTest terkompilasi.
3. Build APK release prod+demo versionCode 9. Build UNSIGNED saja (jangan tanda tangani dengan keystore apa pun di sandbox, jangan buat keystore baru) — penandatanganan keystore resmi dilakukan Muse lokal di luar sandbox, seperti vc8. Simpan APK di `build-vc9/` di repo dengan nama `offcash-pos-prod-vc9-unsigned.apk` dan `offcash-pos-demo-vc9-unsigned.apk`. Verifikasi dan laporkan: applicationId, label, versionCode dari APK hasil build (aapt/apkanalyzer), AppDatabase_Impl di dex.
4. Commit lokal semua perubahan dengan pesan jelas. Jangan push, jangan merge. Laporkan commit hash.
5. Tulis `LAPORAN-VC9.md` di root repo: ringkasan layout per layar, ganti nama (label/string/namespace/applicationId), dampak Device ID + restore backup lama, hasil test, file APK, commit hash, sisa "POS Pintar" yang dipertahankan + alasan, dan yang belum terverifikasi.
6. "Selesai" hanya setelah Aldi tes di HP-nya. Laporanmu menyatakan siap dites, bukan selesai final. Jangan suruh Aldi uninstall aplikasi lama.

Kalau berhenti kena batas langkah, keadaan file harus tetap konsisten dan LAPORAN-VC9.md mencatat sampai mana. Kerjakan sampai tuntas dalam sesi ini.
