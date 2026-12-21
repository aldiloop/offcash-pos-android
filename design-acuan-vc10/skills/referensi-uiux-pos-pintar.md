---
name: referensi-uiux-pos-pintar
description: Cara Muse mempelajari referensi UI/UX minimalis untuk POS Pintar (reel, website, screenshot app) lalu mengembangkannya jadi design sendiri tanpa jiplak — fondasi Material 3, riset alur Mobbin, ikon Feather/Material Symbols, animasi dibatasi micro-interaction fungsional. Pakai skill ini setiap Aldi mengirim referensi design atau meminta design POS Pintar dibuat/direvisi.
---

# REFERENSI UI/UX MINIMALIS — POS PINTAR

Sumber awal: reel Instagram @notyourgas (Dbk-DBvNqGC, dipelajari 17 Des 2026 atas perintah Aldi "pelajari ini dl", lalu "buat skill mu ini"). Catatan bedah lengkap: `~/workspace/pos-pintar/referensi-reel-notyourgas.md`. Pedoman design berjalan: `~/workspace/goals/pos-pintar-android-f-b-ritel/files/POS-PINTAR-DESIGN-GUIDELINES.md`.

Komunikasi Bahasa Indonesia, singkat, langsung. Design dikirim ke Aldi sebagai **gambar langsung**, bukan link/ZIP. Aldi yang menilai bagus/jelek — taste-nya final. Jangan jiplak design orang, jangan AI slop.

## 6 SUMBER REFERENSI (dari reel) & CARA PAKAINYA

1. **Material Design 3 — m3.material.io** · FONDASI.
   Ambil aturan & logikanya: struktur, komponen, spacing, hierarki, warna semantik, perilaku tombol/navigasi/dialog. Bukan menyalin tampilan situsnya. Ini sistem desain Android, jadi fondasi langsung layar Kasir, Produk, Checkout, Laporan.
2. **Mobbin — mobbin.com** · RISET ALUR.
   Lihat implementasi aplikasi nyata (onboarding, checkout, profil, subscription) untuk urutan langkah sesingkat mungkin, terutama checkout: ringkasan → metode bayar → konfirmasi. Bukan untuk menyalin gaya visual.
3. **Skipper UI — skipper-ui.com** · IDE KOMPONEN.
   Komponen web modern beranimasi (React/shadcn/Tailwind) anti-template. Ambil ide bentuk kartu/chip/transisi saja; hero section, carousel promosi, navbar web tidak cocok kasir.
4. **21st.dev** · IDE KOMPONEN SPESIFIK.
   Preview langsung untuk memilih button/card/chip yang cocok karakter produk. Sama: adaptasi bentuknya ke Android, jangan tempel mentah.
5. **React Bits — reactbits.dev** · ANIMASI, DIBATASI.
   Kreator reel sendiri memperingatkan: semua dianimasikan = berat & mengganggu. Di POS hanya micro-interaction fungsional: feedback tambah ke keranjang, sukses bayar singkat, transisi kategori/pindah halaman 180–220 ms. Dilarang: animasi teks dekoratif, background bergerak, efek kursor, nominal count-up, animasi yang menunda Bayar/PIN benar.
6. **Feather Icons — feathericons.com** · IKON.
   Satu set ikon outline tipis konsisten (kasir, produk, keranjang, credit-card, printer, bar-chart, settings) supaya banyak ikon tanpa terlihat ramai. Di Android pertimbangkan padanannya, Material Symbols, agar konsisten dengan Material 3. Ukuran & ketebalan garis seragam.

## PRINSIP MINIMALIS POS (hasil bedah)
- Minimalis kasir = **sedikit elemen per layar + satu aksi utama dominan**, bukan sekadar gelap dan kosong.
- Tombol **Bayar besar, selalu terlihat** (sticky), angka total besar dan jelas.
- Terbaca di cahaya toko, target sentuh minimum **48dp**, grid produk padat tapi rapi.
- Kartu radius 12–18, border sangat tipis, tanpa bayangan mencolok; tombol pil, primer kontras tinggi, sekunder outline/ghost.
- Spacing lega dan konsisten, banyak ruang kosong yang disengaja, headline tegas, teks pendukung abu kecil.
- Warna hanya per fungsi (keputusan Aldi 16 Des 2026): hijau sukses/lunas, kuning perlu tindakan, merah error/hapus/void/refund/PIN salah, biru terpilih/fokus. Status selalu ikon + label. Jangan warna-warni dekoratif.
- Arah berjalan: Minimalis Premium + Balanced Motion, Charcoal `#171717`, Soft White `#F5F5F2` (roadmap Penpot pilihan Aldi 17 Des 2026) — kecuali Aldi mengganti arah.

## REFERENSI TAMBAHAN DARI ALDI (17 Des 2026 21.00 WIB)
- **Palet Teal Ocean** (@uiuxaadi, "08. Teal Ocean"): `#062C30` deep, `#0B6B6E`, `#0FA3A8`, `#2ED4C7` aksen terang, `#82ECE4`, `#D9FAF6` paling terang. Dipakai sebagai gradasi deep→teal untuk permukaan gelap (QRIS, PIN, kartu total/laporan) dan aksen tombol/chip terpilih di atas dasar terang — bukan mewarnai semua area.
- **30 Micro Interaction Buttons** (@gfx.om): press effect (Add to Cart), stepper −/+, segmented control, toggle switch, checkbox/radio, floating action +, loading button, success state, error state, favorite, theme toggle, progress ring. Prinsipnya tertulis di gambar: animasi halus, ikon bersih, state jelas. Untuk POS yang relevan: press effect tombol +, stepper kuantitas/porsi, segmented Tunai/QRIS/Transfer, toggle tampil-di-kasir, success state struk, error state PIN/field. Hover slide & icon pulse/like/heart tidak cocok kasir sentuh.
- Hasil penerapan pertama atas perintah Aldi (fitur sama persis, penempatan boleh diotak-atik, premium): `~/workspace/pos-pintar/penpot/png/premium-1-kasir-transaksi.png` + `premium-2-produk-kelola.png` (generator `gen_premium_teal.py`), 12 layar: Kasir, Keranjang, Checkout, QRIS, Struk, Riwayat, Produk, Form Produk, HPP, Kelola, Laporan, Login PIN. Penilaian Aldi belum ada saat skill ini diperbarui.

## CARA MEMPELAJARI REFERENSI BARU DARI ALDI
1. Tonton/buka sampai habis (reel: dua putaran bila perlu), catat teks persis di layar, nama tool/website/prompt.
2. Pisahkan: (a) isi sebenarnya, (b) gaya visualnya — layout, warna, tipografi, bentuk kartu/tombol, spacing, ikon, animasi, (c) yang relevan buat POS, (d) yang tidak cocok dan kenapa.
3. Simpan bedahnya ke `~/workspace/pos-pintar/referensi-<nama>.md`, laporkan ringkas ke Aldi.
4. Kembangkan jadi design sendiri: ambil aturan/rasa, bukan salin layout persis. Data layar pakai yang asli dari APK/GitHub — jangan karang fitur, harga, nama.
5. Kirim hasil sebagai gambar. "Selesai" hanya setelah Aldi menilai / terverifikasi di HP-nya, bukan dari render saja.

## BATAS YANG SUDAH DIKUNCI ALDI
- Kasir: chips kategori horizontal, kartu kotak tap (foto+nama+tag+harga+tombol +), scan QR kotak kecil terpisah dari pencarian, Atur UI, bar Bayar hitam, tepi tidak terlalu lonjong, tidak kepenuhan.
- PIN 6 digit, muat satu layar tidak geser/terpotong, benar langsung masuk, salah merah.
- HPP simple satu layar: bahan sekali masak, stepper porsi, total÷porsi = HPP per porsi + harga jual + laba + Simpan.
- Jangan buat layar baru di luar rute yang sudah ada (void/refund di Struk). Mobile + tablet saja.
- Stop = stop: kalau Aldi bilang berhenti, simpan apa adanya dan jangan lanjutkan/revisi sampai dia bilang lanjut. (Terakhir: design Penpot 7 halaman dinilai "b aja" 17 Des 2026, 3 varian gaya tidak ada yang dipilih, lalu berhenti — referensi reel ini bahan pengembangan berikutnya, bukan perintah menerapkan sekarang.)
- Penerapan ke APK hanya lewat coder yang Aldi namai (saat ini ML AI Code di Archil) dan hanya bila Aldi bilang lanjut; vc9/push berhenti sejak 16 Des 2026 21.35 WIB.
