# OffCash — UX & tema (pengembangan lokal)
Acuan: preview kasir sebelumnya dan OffCash-Tema(1).html dari pemilik.
- Pertahankan tema asli untuk instalasi lama; pilih Candy Pop, Ocean Blue, Emerald, Lavender, Strawberry, Sunset, Coffee, Midnight, atau Custom.
- Pratinjau sebelum menerapkan; pilihan tersimpan lintas restart; batal tidak mengubah tema. Warna status sukses/peringatan/galat tetap independen.
- Tombol pemindai barcode menyatu dengan pencarian; bukan ikon QR yang ambigu. Sortir tetap tersedia.
- Katalog ritel ringkas tanpa foto; F&B menampilkan foto produk lokal yang tersedia. Foto kosong memakai inisial, bukan foto palsu.
- Ubah jumlah produksi HPP dengan stepper; rincian analisa tambahan tetap tersedia, hasil per porsi dan tombol simpan tetap terlihat.
- Cegah transaksi scan paralel pada kamera; fallback manual dan pesan barcode tidak valid tetap tersedia.
- Tidak mengubah data transaksi, konfigurasi aktivasi, signing produksi, atau push GitHub. Uji kompilasi dan unit test jika dependensi tersedia; kamera fisik perlu uji perangkat.

## Hasil validasi
- 9 unit test JVM langsung dengan Kotlin 1.9.22/JUnit/ZXing 3.5.3 berhasil: tema, fallback UPC-A/EAN-13, decode gambar sintetis normal/rotasi/inversi, debounce.
- Parse sintaks Kotlin 20 file sukses. AAPT2 Android 34 berhasil mengompilasi semua resource. Pemeriksaan string hardcode dan secret lulus.
- Gradle 8.7 dan SDK 34 tersedia. Build Android penuh dicoba dua kali; tidak mencapai kompilasi karena jaringan JVM tidak bisa mengakses repository plugin Android Gradle 8.5.2. Ini bukan APK yang sudah tervalidasi.
- Perlu verifikasi berikutnya: `./gradlew :app:assembleDemoDebug :app:testDemoDebugUnitTest`; uji handset fisik untuk kamera, jumlah transaksi, tema, peralihan mode, serta screenshot ukuran compact/tablet.
- Konsep paket Standard/Premium dibahas terpisah; belum diterapkan dalam perubahan ini.
