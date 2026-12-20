# Terapkan hasil belajar UI/UX ke APK POS Pintar — perintah untuk ML AI Code

Model Opus 5.5R, effort high. Sesi terlihat. Jangan merge. Jangan ubah fitur/logika uang.
Basis: commit lokal vc7 13d1da4 di sandbox Archil (branch junie/stitch-terbaru-layar).
Acuan visual: 6 PNG di folder ini (01-kasir s.d. 06-pengaturan-struk) + design.html.
Isi layar persis screenshot asli Aldi (aldi store, Pemilik/Owner, menu Kelola asli). Jangan karang fitur/layar baru. Ikuti 41 rute existing, mobile+tablet saja.

## Yang diterapkan dari hasil belajar (bukan sekadar ganti warna)
1. Target sentuh minimum 48dp + celah 8dp: tombol + produk 48dp kotak radius 14 (bukan lingkaran kecil), chip kategori tinggi 48, tombol cepat 48, area ketuk ikon/titik-tiga diperbesar walau ikon visual kecil.
2. Sudut tidak terlalu lonjong: kartu radius 16, chip/tombol 12–14, bukan pill 999 kecuali switch/badge kecil.
3. Spacing lega, tidak mepet, tidak kepenuhan: padding layar 20, jarak antar-blok 12–16, whitespace sebelum garis/border.
4. Favorit kecil sama tinggi, harga sejajar di bawah (nama area tetap), angka tabular untuk semua harga/total/HPP/laporan.
5. Warna fungsional saja: hitam-putih/abu kerangka; hijau hanya sukses/lunas/shift terbuka; kuning hanya perlu tindakan (stok habis/menipis, selisih kas) selalu ikon+label; merah hanya error/hapus/void/refund/PIN salah; biru hanya terpilih/fokus. Status tidak pernah warna saja.
6. Kasir: scan QR kotak-kotak kecil terpisah dari pencarian, tombol Atur UI terpisah, kategori chip horizontal, kartu kotak tap foto/inisial+nama+tag kategori+harga+tombol +, bar Bayar hitam nempel bawah dengan total+jumlah item, status "tersimpan di HP" terlihat (offline tidak memblokir jualan tunai/QRIS statis).
7. PIN tepat 6 digit tanpa tombol Masuk, salah merah, BENAR LANGSUNG MASUK KASIR OTOMATIS begitu digit ke-6 dimasukkan (tanpa Enter/tombol), muat satu layar tidak geser/terpotong. PENTING: cek dulu PIN tersimpan saat ini (demo lama 4 digit) dan buat migrasi yang aman supaya Aldi tidak terkunci dari akunnya; PIN demo diperbarui jadi 6 digit dan dilaporkan jelas. Buktikan dengan test: 6 digit benar = langsung Kasir, 6 digit salah = merah + kosong lagi.
8. Pengaturan Struk (di Outlet · Profil & struk): edit nama toko, alamat toko, nama kasir di struk (bukan "Pemilik"), pesan bawah, format nomor struk, tanggal tampil; pratinjau langsung berubah.
9. HPP SIMPLE satu layar (acuan 03-hpp.png / hpp-simple.png, perintah Aldi 16 Des 17:40 WIB): tanpa langkah 1-8, tanpa tab. Pilih menu di atas, daftar bahan sekali masak (nama · qty, biaya kanan, ketuk untuk ubah), + Tambah bahan, total bahan, stepper Jadi berapa porsi, kartu hasil hitam: total ÷ porsi = HPP per porsi besar, harga jual bisa diubah, laba per porsi hijau, Simpan ke produk. Semua muat satu layar, angka berubah langsung tiap bahan/porsi/harga diubah.
10. Error/empty/loading per rute existing: pesan bahasa kasir + langkah berikutnya, retry idempoten anti dobel bayar, undo untuk yang bisa dibalik, konfirmasi spesifik void/refund di Struk (fokus awal Batal).
11. Rotasi/resize tablet: layout dari window size class, state keranjang/checkout selamat rotasi, anti double-submit checkout.
12. QRIS statis: klaim/screenshot pelanggan bukan verifikasi. Status transaksi QRIS "Belum terverifikasi" kuning ikon+label sampai mutasi dicek di Cek Mutasi (cocokkan nominal+waktu satu-satu), baru hijau lunas. Void catatan QRIS bukan refund dana, labelnya dibedakan.

## Bukti wajib sebelum bilang selesai
- Screenshot test render PNG: Kasir, Keranjang, Checkout, Produk, HPP, Kelola, Akun, Pengaturan Struk, PIN — bandingkan lawan acuan, perbaiki, render ulang.
- Unit test prod+demo lulus, sebut jumlahnya.
- Build release prod+demo versionCode di atas 7, signed release.keystore alias pospintar (keystore kiriman Aldi), verifikasi apksigner v2+v3 + AppDatabase_Impl ada di dex.
- Jangan suruh Aldi uninstall prod. Jangan merge. Laporkan commit hash + file APK.
- "Selesai" hanya setelah Aldi tes di HP-nya.
