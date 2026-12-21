# Prompt Google Stitch — OffCash POS vc10 (4 layar)

Dibuat 21 Des 2026 dari PRD-OFFCASH-POS.md §6.2 + referensi gaya visual kiriman Aldi
(aplikasi pengiriman hitam-putih minimalis, @victogrammn). Dua versi dibuat paralel
dengan akun aetherion.id@gmail.com:

- **Gemini** (Bahasa Indonesia, satu prompt gabungan + prompt lanjutan per layar):
  https://gemini.google.com/u/1/app/7821c62bfc3e2cc1?pli=1&pageId=none
- **ChatGPT** (Bahasa Inggris, prompt utama + tambahan "Visual direction" + prompt
  lanjutan per layar): https://chatgpt.com/c/6b2903c3-0b64-83e8-bd4e-7362ba6010a7

Teks lengkap persis apa adanya ada di kedua chat itu. Ringkasan isi keduanya sama:
redesign 4 layar (Laporan, Laporan Pajak, Promo & Voucher, Sinkronisasi), gaya
hitam-putih premium (kartu utama hitam radius 24, kartu isi abu muda #F5F6F8
radius 16–20 flat, chip pil, tombol utama hitam pil lebar, ikon outline tipis,
bottom nav pil melayang aktif hitam), warna per fungsi PRD + satu aksen grafik,
teks Indonesia ≥12sp, sentuh ≥48dp, 360dp tidak terpotong, state
normal/kosong/loading/error, tema terang+gelap, data contoh UMKM realistis,
backend sinkronisasi ditampilkan jujur belum aktif, pajak tepat 12 bulan dan
rumus tidak diubah.

Perbedaan: Gemini langsung menggabungkan referensi visual ke satu prompt
Indonesia siap tempel. ChatGPT memisah prompt utama (Inggris, lebih rinci soal
larangan mengarang fitur/pajak/backend) + blok visual direction terpisah, dan
mengingatkan biru tetap penanda terpilih sesuai PRD (bukan hitam).

## Prompt utama Gemini (siap tempel)

Buatkan desain ulang UI aplikasi kasir Android offline-first bernama "OffCash POS"
(untuk UMKM F&B dan ritel Indonesia) khusus 4 layar: (1) Laporan, (2) Laporan
Pajak, (3) Promo & Voucher, dan (4) Sinkronisasi Antar Perangkat.

GAYA VISUAL (Minimalis Premium, High-Contrast — jangan jiplak layout/isi referensi):
dasar putih bersih, kartu utama hitam pekat #0A0A0A radius 24dp dengan angka besar
putih + tombol pil putih, kartu isi abu sangat muda #F5F6F8 radius 16–20dp flat
tanpa bayangan mencolok, chip status pil (terpilih/info biru muda), tombol utama
hitam pil lebar, ikon outline tipis satu set, angka tabular besar, teks pendukung
abu kecil ≥12sp, spacing lega, bottom nav pil melayang item aktif kapsul hitam,
tema terang + gelap kontras terbaca.

WARNA PER FUNGSI: hijau sukses/lunas/terhubung, kuning perlu tindakan, merah
error/gagal, biru terpilih/fokus, satu aksen khusus data grafik. Status ikon +
label. Sentuh ≥48dp, 360dp tidak terpotong, setiap layar state
normal/kosong/loading/error, jangan karang fitur, pairing sinkronisasi jujur
backend belum aktif. Data contoh: "Kopi & Warung Berkah", produk Es Kopi Susu
Gula Aren, Nasi Goreng Kampung, format Rp1.250.000.

1. LAPORAN: chip periode + dropdown outlet; kartu hitam Total Omzet + pembanding
periode lalu + ⓘ; kartu abu: rasio HPP bar progres target 30–35%, arus kas bar
horizontal, grafik batang per jam/per hari satu aksen, produk terlaris bar +
kontribusi; kosong: "Belum ada penjualan".
2. LAPORAN PAJAK: kartu hitam ringkasan status pajak; bar progres sisa batas
Rp500.000.000; grafik batang tepat 12 bulan Jan–Des + daftar lipat; disclaimer
gaya info; input "Omzet usaha lain" format ribuan; pengingat jatuh tempo tgl 15
aksen kuning.
3. PROMO & VOUCHER: satu daftar + filter chip; jenis dipilih di form; kartu abu
nama/nilai/masa berlaku/chip status/saklar ≥48dp; kosong + template cepat;
tombol hitam pil "Tambah Promo".
4. SINKRONISASI: kartu hitam status + "Hubungkan kasir dan tablet agar menu,
stok, dan transaksi selalu sama."; hubungkan perangkat QR/pairing 6 digit +
catatan backend belum aktif; pengaturan lanjutan URL/token; tombol "Tes koneksi"
+ alasan nonaktif; kartu backup lokal .posbak terpisah.
