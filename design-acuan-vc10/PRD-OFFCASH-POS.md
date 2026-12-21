# PRD OffCash POS

Versi 1.0 — 21 Desember 2026. Pemilik produk: Aldi Muhamad (Founder, fullstack developer).
Sumber: prompt vc10 (`PROMPT-AGY-OFFCASH-POS-VC10.md`), keadaan produk vc9, keputusan Aldi sampai 20 Des 2026.
Cara pakai: dokumen ini pegangan coder mana pun (Agy, ML AI Code, Kiro, Junie). Kerjakan bertahap sesuai §11, jangan lompat tahap, jangan menambah/mengurangi scope tanpa perintah Aldi. "Siap dites" bukan selesai — selesai = terverifikasi di HP Aldi (OPPO Reno5).

## 1. Produk
- **OffCash POS** — aplikasi kasir Android offline-first untuk UMKM Indonesia (F&B dan ritel).
- Tagline: "Internet mati, kasir tetap jalan."
- Domain: offcash.cv. Email: aldi@offcash.cv.
- Berdiri November 2026, peluncuran direncanakan Januari 2027. Belum ada badan hukum PT/CV — jangan mengarang legalitas di form/dokumen mana pun.
- Harga yang ditetapkan Aldi: **Demo gratis tanpa kartu, Lite Rp15.000/bulan, Premium Rp30.000/bulan.**
- Langganan dua jalur (keputusan Aldi): beli dari web atau in-app. In-app belum bisa karena belum ada akun Google Play Developer; sekarang aktivasi kode ECDSA lewat web. Jangan mengklaim Play Billing/IAP sudah jalan.

## 2. Pengguna
- Pemilik UMKM (warung, kafe, toko ritel) dengan HP Android, internet tidak selalu ada, tidak punya laptop/PC kasir.
- Karyawan/kasir dengan PIN sendiri dan hak akses terbatas.
- Aldi sendiri sebagai pemilik produk: hanya HP, menilai design dari gambar/preview yang bisa dilihat dan ditap di HP.

## 3. Keadaan sekarang (vc9, 20 Des 2026)
- Package `cv.offcash.pos` / demo `cv.offcash.pos.demo`, versionCode 9, label OffCash POS / OffCash POS Demo.
- Repo: github.com/aldiloop/offcash-pos-android. Commit vc9 lokal belum push/merge — push/merge hanya atas perintah Aldi.
- Sudah jalan: kasir offline, HPP, PIN karyawan, QRIS statis + konfirmasi manual, kode gateway Midtrans/Xendit (dinamis butuh API key), backup terenkripsi `.posbak`, impor produk, pembelian, opname stok, meja + gabung/pisah bon, modifier, piutang, laporan pajak, shift, printer ESC/POS + tiket dapur, promo, ekspor CSV, outlet, onboarding.
- Belum ada: backend cloud sinkronisasi (klien siap), Play Billing, tier Lite/Premium di kode, self-order tablet (ada di PR #40 belum merge — jangan merge tanpa perintah).
- Android Developer Console limited distribution: kedua package terdaftar, kunci terverifikasi, perangkat Aldi terotorisasi (1 dari 50). Pembeli berikutnya perlu undangan + kode otorisasi per perangkat.
- vc10 dikerjakan Agy (Antigravity, aetherion.id@gmail.com, Gemini Helium Extra High), berhenti karena kuota model habis di tahap 4/7, 32 file berubah belum commit/render/APK. Keputusan Aldi berikutnya: ganti model di Agy, atau selamatkan 32 file lalu pindah coder.

## 4. Prinsip yang mengikat
1. **Offline-first mutlak.** Semua fungsi inti kasir jalan tanpa internet. Internet hanya untuk aktivasi, sinkronisasi, gateway.
2. **Data asli, jangan karang.** Label, nama, harga, fitur dari kode/APK asli. Fitur yang belum ada tidak boleh tampil seolah sudah jalan.
3. **Design minimalis premium, layout berubah nyata** — bukan cuma ganti warna. Referensi dulu sebelum design; jangan menjiplak design orang; jangan AI slop.
4. **Bebas rombak layar** termasuk menambah/mengubah layar dan rute bila alur lebih baik (aturan rute lama dicabut Aldi 20 Des 2026 23.15 WIB).
5. **Warna per fungsi saja:** hijau sukses/lunas, kuning perlu tindakan, merah error/hapus/void/refund/PIN salah, biru terpilih/fokus. Status pakai ikon + label. Satu warna aksen khusus data grafik.
6. **Aksesibilitas dasar:** teks ≥12sp, target sentuh ≥48dp, kontras terbaca di tema terang dan gelap.
7. **PIN 6 digit satu layar**, tidak geser/terpotong; PIN benar langsung masuk, PIN salah merah.
8. **HPP satu layar ringkas:** total bahan ÷ porsi = HPP per porsi + harga jual + laba.
9. **Mobile + tablet** untuk Android. Desktop Rust hanya planning (`OFFCASH-DESKTOP-RUST-PLANNING.md`), build sesudah APK + IAP beres.
10. **Git selalu.** Perubahan ter-commit bertahap, bisa revert. Tanpa Git = becusn't.
11. **Keamanan jangan bikin sendiri:** aktivasi ECDSA P-256 (kode 109 karakter), kunci privat di luar repo, tidak pernah dicetak/dikirim/di-commit. Keystore release resmi alias `pospintar` untuk semua build; password keystore tidak pernah lewat chat.

## 5. Fungsional inti (sudah ada, jangan dirusak)
- Kasir: katalog kotak tap (foto+nama+tag kategori+harga+tombol +), chip kategori horizontal, pencarian + tombol scan terpisah, bar Bayar, keranjang, tahan bon, meja, modifier, diskon/promo, pembayaran tunai + QRIS, struk (void/refund dari Struk).
- Produk & stok: form produk (ritel/Menu F&B), kategori, stok + stok minimum, bahan baku + HPP, pembelian, opname, impor produk.
- Kelola: laporan, laporan pajak, promo & voucher, piutang, supplier, outlet/profil & struk, shift, karyawan + PIN + hak akses, sinkronisasi, backup/restore `.posbak`, aktivasi.
- Pengaturan struk: nama toko, alamat, nama kasir di struk (bukan "Pemilik"), pesan bawah, pratinjau langsung.

## 6. Scope vc10 (pekerjaan berjalan)
### 6.1 Perbaikan bug (temuan Aldi 20 Des 2026)
1. **Mode gelap:** toggle "Mode Gelap" di Akun tidak tersambung ke penyimpanan tema; audit semua layar tema gelap, perbaiki pola warna hardcoded yang sama (siblings), buktikan dengan render sebelum/sesudah.
2. **Scan kamera** tidak membaca EAN-13 8997225841384 padahal di kotak bidik. Decoder ZXing mendukung EAN_13; periksa crop analyzer vs kotak bidik, rotasi, resolusi, fokus, cahaya rendah (tombol senter bila perlu). Reproduksi + test decoder.
3. **Barcode hasil scan/manual** harus terisi dan terlihat di form Tambah Produk, tidak ketutup lipatan.
4. **Form Tambah Produk sejajar:** label pasangan kolom sama tinggi, "Informasi tambahan" tidak terpotong, tombol Simpan nonaktif terbaca di mode gelap. Cek form lain dengan pola sama.
5. **Laporan Pajak bulan dobel:** Okt/Nov/Des muncul dua kali (15 baris). Perbaiki + test tepat 12 bulan. Logika Badan (CV/PT/Koperasi) soal sisa batas Rp500jt: jangan ubah rumus, tandai TODO, laporkan — menunggu konfirmasi aturan resmi.

### 6.2 Redesign 4 layar
1. **Laporan:** chip periode + dropdown outlet; Omzet + pembanding periode sebelumnya + info ⓘ; rasio HPP bar progres target 30–35%; arus kas bar horizontal; grafik batang per jam/per hari; produk terlaris bar horizontal + kontribusi; state kosong kerangka grafik "Belum ada penjualan".
2. **Laporan Pajak:** grafik batang per bulan + daftar lipat; bar progres sisa batas bebas pajak; disclaimer gaya info; input omzet usaha lain format ribuan; status pajak; pengingat jatuh tempo tanggal 15.
3. **Promo & Voucher:** satu daftar + filter chip; jenis dipilih di form; kartu + saklar aktif; state kosong + template cepat; tombol Tambah solid/FAB.
4. **Sinkronisasi:** kartu status; kalimat manfaat "Hubungkan kasir dan tablet agar menu, stok, dan transaksi selalu sama."; Hubungkan perangkat (QR/pairing 6 digit — backend belum ada, laporkan jujur); pengaturan lanjutan URL/token; Tes koneksi; alasan tombol nonaktif; backup jelas.
Semua layar: state normal/kosong/loading/error, teks Indonesia, tidak terpotong di 360dp, cek tema gelap.

### 6.3 Logo & ikon
Logo opsi 1 "Koin + simbol off" jadi ikon adaptive (safe zone 66%) + monochrome; demo dibedakan secukupnya.

### 6.4 Di luar scope vc10
Scanner HID eksternal lengkap (spesifikasi ada, penempatan belum diputuskan Aldi), Play Billing, backend cloud, desktop, merge PR #40.

## 7. Aktivasi & lisensi
- Kode ECDSA P-256, 109 karakter; durasi 7/30 hari, 1 tahun, selamanya.
- Banner H-7 dengan tombol X; tenggang 3 hari, sesudahnya hanya penjualan baru diblokir; jam mundur >1 hari memblokir penjualan.
- Demo tanpa aktivasi. Device ID terikat signing key, bukan package — kode lama tetap berlaku sesudah ganti package.
- Package baru = aplikasi baru berdampingan; data tidak pindah otomatis. Urutan aman: backup `.posbak` dari aplikasi lama → install baru → restore → aktivasi → buktikan data utuh → baru hapus aplikasi lama.

## 8. Build & rilis
- Setiap build ke HP Aldi: versionCode lebih tinggi dari yang terpasang, walau isi kembali ke versi lama.
- Release prod + demo, bukan debug, ditandatangani keystore resmi alias `pospintar`, signer sama antar versi.
- Coder membangun unsigned; signing dilakukan di luar coder. Password keystore tidak pernah diminta/ditulis di chat.
- Unit test jalan sebelum serah terima; hasil test dilaporkan apa adanya.
- Render PNG layar berubah (terang + gelap + state kosong) dikirim sebagai gambar langsung, bukan link/ZIP.
- Laporan per layar + daftar yang perlu keputusan Aldi + skill yang benar-benar dipakai.

## 9. Skill wajib dipakai
`repo-aldi` (gabungan semua repo pemberian Aldi), `referensi-uiux-pos-pintar`, `break-ui`, `agentic-bug-hunter` untuk debugging, `vibe-coder-becus` untuk workflow. Skill bukan pajangan: pakai yang relevan di setiap pengerjaan tanpa disuruh, laporkan yang benar-benar dipakai.

## 10. Kriteria terima
- [ ] Bug §6.1 terbukti beres dengan test/render, bukan klaim.
- [ ] 4 layar §6.2 sesuai spesifikasi, semua state ada, tema gelap dicek.
- [ ] Ikon logo opsi 1 terpasang, terbaca di ukuran kecil dan berbagai bentuk mask.
- [ ] versionCode 10, package dan signer terverifikasi, unit test lolos.
- [ ] Aldi menguji di HP-nya: install, aktivasi, restore backup, scan barcode asli, cetak struk. Ini penentu selesai.

## 11. Tahapan kerja (becus)
1. Clone repo + install skill + audit keadaan (branch, build, design yang berlaku).
2. Audit bug dengan bukti (render/kode), petakan siblings, buang temuan teori.
3. Perbaiki bug §6.1.
4. Rombak 4 layar §6.2.
5. Logo/ikon §6.3.
6. Test + render terang/gelap/state kosong.
7. Build release unsigned vc10 + laporan.
Setiap tahap: commit, laporkan bukti. Kalau macet (host offline, kuota habis), lapor saat itu juga dengan opsi berikutnya — jangan diam.

## 12. Keputusan terbuka (menunggu Aldi)
- Lanjut vc10: ganti model di Agy, atau selamatkan 32 file dan pindah coder.
- Scanner HID eksternal: masuk Android, desktop, atau catat saja. Tombol scan di form Produk belum diputuskan.
- Aturan pajak Badan (CV/PT/Koperasi) soal batas Rp500jt: konfirmasi DJP/konsultan pajak sebelum rumus diubah.
- Rilis umum: Play Console (US$25, ada IAP) vs Android Developer Console full distribution (US$25, tanpa IAP). Limited distribution hanya jembatan 50 perangkat.
- Website live saat ini menampilkan harga Starter/Pro Rp49.000/Bisnis Rp129.000 dari file kiriman Aldi, berbeda dari harga §1 — belum dinyatakan Aldi sebagai harga resmi baru; jangan ubah sepihak.

## 13. Acuan design resmi vc10 (disetujui Aldi 21 Des 2026 18.48 WIB)
Gaya hitam-putih premium versi prompt ChatGPT di Google Stitch, proyek
"OffCash POS vc10 - ChatGPT": 4 layar vc10 + 16 turunan (gelap/kosong/loading/
error) + 21 layar aplikasi tema terang, gambar di
`stitch-vc10-chatgpt/` (turunan/ dan semua-layar/). Prompt di
`PROMPT-STITCH-VC10.md`. Referensi rasa: gambar kiriman Aldi 21 Des 2026
(aplikasi pengiriman hitam-putih, @victogrammn) — rasa diambil, layout/isi
tidak dijiplak.
Cacat gambar wajib diperbaiki coder, jangan ditiru persis (detail
`AUDIT-STITCH-VC10-CHATGPT.md`): form produk satu tombol Simpan saja, saklar
stok ber-knob, nama tidak terpotong; placeholder URL sinkronisasi netral
(bukan sync.offcash.id karangan); label sinkronisasi tidak terpotong 360dp;
chip "Menunggu pembayaran" kuning; chip laba HPP hijau. Tombol Scan di form
produk belum keputusan Aldi — jangan dianggap disetujui dari gambar.
