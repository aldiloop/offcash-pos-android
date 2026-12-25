# OffCash vc10 — pengujian lisensi lokal

## Batas distribusi

Cabang ini untuk pemeriksaan internal. Jangan kirim kode uji kepada pelanggan.
Penerimaan v3 hanya tersedia melalui konfigurasi uji eksplisit di prodDebug.
Demo tetap melewati aktivasi agar kompatibel dengan demo lama. Release dan debug
biasa tetap menolak v3. Tidak ada perubahan versionCode atau kunci dalam patch.
Jangan memasang debug untuk menguji data usaha asli.

## Protokol dan cara uji

Generator dengan --tier STANDARD atau --tier PREMIUM menandatangani paket.
Tanpa --tier generator masih membuat v2. Gunakan kompatibilitas itu untuk pelanggan
lama saja. Sebelum penerbitan komersial, pisahkan perintah pembuatan v2 dan v3.

V3S atau V3P diikuti 109 karakter data biner v2. Pesan UTF-8 bertanda tangan
SHA256withECDSA P-256 berbentuk
`offcash-aktivasi-v3:<STANDARD|PREMIUM>:<deviceId>:<terbit>:<akhir>`.
Tanggal memakai epoch day. Akhir 0 berarti tanpa kedaluwarsa. Awalan hanya
menentukan pesan yang diuji. Hak berasal dari tanda tangan yang lolos verifikasi.

Untuk uji perangkat gunakan salinan proyek sementara dan pasangan kunci uji baru,
terpisah dari semua kunci pemilik. Tempatkan hanya kunci publik uji di file konfigurasi
publik salinan tersebut. Jangan commit atau bagikan kunci apa pun. Jalankan
`./gradlew :app:assembleProdDebug -PujiPaketLokal=true` dengan JDK 17 dan SDK 34.
Pada perangkat uji kosong, buka aktivasi, gunakan ID yang ditampilkan, lalu jalankan
`java tools/aktivasi/BuatKodeAktivasi.java buat-kode DEVICE --masa 7h --tier STANDARD --kunci FILE_UJI`.
Uji teks, tempel, QR, putus jaringan, tutup paksa, dan buka kembali. Ulangi dengan
PREMIUM pada instalasi uji terpisah. QR memerlukan ZXing sesuai petunjuk generator.

## Aturan akses

- Standard mencakup kasir, barcode, stok dan produk, harga modal dasar, struk,
  ringkasan satu outlet, biaya, riwayat, ekspor dan backup lokal.
- Premium menambah kalkulator HPP, penulisan resep/bahan, grafik dan peringkat,
  pengelolaan meja F&B, multi-outlet, sinkronisasi dan palet custom.
- Perhitungan otomatis stok dan biaya resep yang sudah ada tetap berjalan.
  Riwayat, struk, laporan pajak, backup dan ekspor tetap dapat dibaca sesuai peran.
  Setelah turun paket, meja berisi masih dapat dibuka untuk penyelesaian atau
  pembatalan sah. Pembuatan bill, ronde baru, pindah, gabung dan split ditolak.
- Setelah tenggang tiga hari, penjualan baru tetap diblokir. Rekonsiliasi gateway
  yang sudah berjalan mengikuti jalur lama. Jangan membuat tagihan baru hanya
  untuk menguji rekonsiliasi. Uji juga pembayaran sebagian saat masa berakhir.
- Migrasi DataStore mengenali instalasi pra-v2 berdasarkan status lama yang cocok
  dengan perangkat tanpa kode atau tanggal. V2 diverifikasi kembali sebelum
  penanda ditulis. Pelanggan lama tetap mendapat hak lama. Penanda v3 tidak boleh
  kembali ke v2. Pergantian tier v3 harus memakai tanggal terbit lebih baru.
  Tanggal berlaku tidak boleh dipersingkat. Jika perangkat dihapus, riwayat lokal
  penerbitan ikut hilang. Pencegahan replay lintas reset butuh catatan penerbitan
  di luar perangkat. Jangan menjanjikan pencabutan offline lintas reset.

## Pemeriksaan sebelum rilis

1. Jalankan tes demo, kompilasi androidTest dan uji perangkat dengan SQLCipher.
   Periksa perpanjangan, aktivasi lama, jam mundur, ganti perangkat, salah kode,
   hak peran, navigasi tersimpan, worker terjadwal, meja terbuka dan QRIS.
2. Uji pemindaian berulang, HID, pilihan wajib dan harga di tiket dapur. Uji HPP
   0, kosong, perubahan cepat dan pergantian menu. Uji hapus/impor/pull barcode.
3. Jurnal restore normal menyalin berkas SQLCipher tertutup dan menyimpan nilai
   lama di SecureStore terenkripsi sebelum menulis. Pembukaan DB setelah proses
   mati memulihkan snapshot bila penanda masih ada. Siapkan ruang untuk satu
   salinan DB tambahan. Uji ruang habis, proses mati dan perangkat mati.
   Pemulihan saat DB terkunci, metadata DataStore setelah pergantian DB serta
   paket foto/printer belum menjadi satu transaksi dengan jurnal ini.
4. Jangan mengaktifkan v3 untuk release sebelum pengujian perangkat dan review
   migrasi selesai. Periksa versi, tanda tangan dan kebijakan upgrade secara terpisah.

## Kandidat prod OffCash 1.1.0 (vc10)

Owner meminta APK prod bertanda tangan langsung (bukan demo/debug). Flag eksplisit
`-PaktifkanPaketV3Release=true` mengaktifkan penerimaan v3 pada prodRelease saja.
Default build tanpa flag tetap menolak v3; demo tidak berubah. Generator dan
verifikasi tanda tangan tetap sama, tidak ada kunci baru. Workflow branch
`offcash-prod-vc10` menguji lint dan unit test, membangun hanya prodRelease
untuk artefak, memverifikasi tanda tangan dan batas ukuran. APK ini perlu pengujian
perangkat sebelum dibagikan ke pelanggan: migrasi v2/v3, penggantian paket, izin
peran, kamera fisik, dan crash recovery. Nama launcher prod adalah OffCash,
versionCode 10, versionName 1.1.0.
