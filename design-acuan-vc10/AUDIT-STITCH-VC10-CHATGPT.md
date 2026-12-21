# Audit Stitch vc10 gaya ChatGPT — 21 Des 2026

Status: 37 layar terkirim ke Aldi 18.10 WIB (16 turunan vc10 + 21 layar aplikasi), DISETUJUI Aldi 21 Des 2026 18.48 WIB jadi acuan resmi vc10, cacat di bawah wajib diperbaiki coder.

Sampel yang diaudit visual sesudah pengiriman: QRIS, Form Produk, Sinkronisasi, Keranjang/Checkout (di luar sampel awal Kasir, PIN, HPP, Laporan gelap, Promo kosong).

## Yang benar
- QRIS: label "QRIS Statis" jujur, tombol "Sudah Dibayar" = konfirmasi manual, sesuai keadaan sekarang. Tidak mengklaim QRIS dinamis/EDC/kartu.
- Sinkronisasi: chip "Layanan Cloud Belum Tersedia", pairing QR/6 digit "Tidak aktif", tombol Tes koneksi nonaktif + alasan, backup .posbak offline ditonjolkan. Jujur, tidak pura-pura cloud jalan.
- Form Produk: pasangan field dua kolom sekarang sejajar (Harga jual/Harga modal, Stok sekarang/Stok minimum) — beda dari bug vc9. Barcode tidak lagi terkubur di "Informasi tambahan".
- Checkout: hitungan benar — subtotal Rp61.000, diskon 15% kopi Rp5.400, total Rp55.600, uang Rp100.000, kembalian Rp44.400.

## Cacat yang harus diperbaiki coder, jangan ditiru persis
1. Form Produk: dua tombol simpan bertumpuk — "Simpan" abu nonaktif di atas "Simpan Produk" hitam. Satu saja.
2. Form Produk: saklar "Lacak stok otomatis" tampil pil biru tanpa knob; nama produk terpotong di field ("Es Kopi Susu Gula Ar").
3. Form Produk: tombol "Scan" di samping Barcode/SKU — ini keputusan yang belum diambil Aldi (tombol scan di form saja vs spesifikasi HID lengkap). Jangan dianggap sudah disetujui hanya karena ada di gambar.
4. Sinkronisasi: placeholder URL "https://sync.offcash.id" karangan — domain Aldi offcash.cv, backend belum ada. Placeholder harus netral/kosong.
5. Sinkronisasi: label terpotong "Pindai / Tampilk..." dan "Kode Pairing 6-..." di lebar 360dp.
6. QRIS: chip "Menunggu pembayaran" biru muda — menurut aturan warna per fungsi, menunggu/perlu tindakan = kuning/amber; biru hanya terpilih/fokus.
7. HPP (catatan pengiriman): chip laba biru, harusnya hijau.
8. Kasir (catatan pengiriman): chip Favorit kedua terpotong di tepi baris geser horizontal — pastikan affordance geser jelas di APK asli.

## Keputusan menunggu Aldi
- Gaya hitam-putih ChatGPT ini disetujui jadi acuan design resmi vc10 di PRD, atau revisi dulu.
- Coder lanjutan vc10 (Kiro pakai kredit bonus / ganti model Agy / tunggu kuota 27 Des) — brief di ~/workspace/proactivity/brief-lanjut-vc10-2026-12-21.md, urutan pertama selamatkan patch 32 file Agy.
