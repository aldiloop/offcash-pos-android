---
name: break-ui
description: Uji UI dengan data ekstrem sebelum ship — nama super panjang, email aneh, nama satu huruf, angka raksasa, daftar kosong, non-Latin, emoji. Pakai sebelum merilis fitur/layar apa pun. Metode dari aiforui.dev/skills/break-ui (Emil Kowalski), ditulis ulang sendiri karena skill aslinya bagian kursus berbayar.
---

# Break UI — uji data terburuk

Sumber metode: https://aiforui.dev/skills/break-ui (Emil Kowalski). Skill aslinya kursus, jadi ini penerapan metodenya, bukan salinannya.

## Langkah
1. **Petakan tiap field dinamis** di UI: nama, email, harga, jumlah, label, avatar, badge — catat seberapa panjang/besar nilainya bisa jadi.
2. **Bangun dataset terburuk:** nama super panjang, nama 1 huruf, email aneh/panjang, angka raksasa (Rp999.999.999, 1.000.000 item), daftar kosong, teks non-Latin, emoji, nilai hilang/null.
3. **Tampilkan sebelum/sesudah** — toggle "Demo data / Worst case" bila bisa, atau screenshot dua keadaan.
4. **Laporkan tiap elemen rusak + penyebab + perbaikan**, lalu perbaiki:
   - truncate tanpa `min-width: 0` → tambah `min-w-0`
   - avatar/badge menyusut → `shrink-0`, badge `nowrap`
   - teks meluber → `overflow-wrap: anywhere`
   - jamak/angka → `Intl.PluralRules` / format lokal
   - baris tidak sejajar → `items-start` untuk teks multi-baris
5. Ulangi sampai UI tetap rapi di data se-liar apa pun.

## Untuk OffCash
Wajib cek: nama menu super panjang di demo kasir + APK, harga besar, stok 0/ribuan, nama karyawan panjang di PIN/struk, daftar produk kosong, layar 320px.
