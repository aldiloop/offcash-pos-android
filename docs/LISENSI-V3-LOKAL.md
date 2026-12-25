# Prototipe lokal lisensi v3

Jangan distribusikan kode v3. Jalur produksi bacaKode dan pemindai tetap khusus v2.
Generator tanpa --tier tetap membuat v2 untuk kompatibilitas CLI. Dalam pengujian gunakan
buat-kode DEVICE --masa 7h --tier STANDARD atau --tier PREMIUM dengan pasangan kunci uji sementara.
Untuk v3 prototipe hanya mencetak kode, tanpa QR atau pesan pelanggan.
Sebelum peluncuran wajibkan pilihan paket untuk penerbitan baru dan pisahkan penerbitan lama.

V3S atau V3P diikuti 109 karakter isi biner v2. Tanda tangan SHA256withECDSA P-256
mencakup UTF-8 dari offcash-aktivasi-v3:<STANDARD|PREMIUM>:<deviceId>:<terbit>:<akhir>.
Tanggal memakai epoch day, akhir 0 berarti tanpa kedaluwarsa. Parser internal bacaLintasVersi
hanya mengembalikan paket setelah verifikasi. Jangan membaca hak dari awalan saja.

HakPaket adalah kebijakan murni yang belum dihubungkan ke UI atau repository.
Standard mencakup kasir, barcode, produk/stok, struk, laporan dasar dan backup lokal.
Premium menambah HPP/resep, laporan lanjut, meja, multi-outlet, sync dan tema custom.
V2 terverifikasi mempertahankan fitur lama sebagai WARISAN_V2. Jangan menetapkan status ini
dari kegagalan verifikasi v3. Pertahankan aktivasi lama tanpa kode melalui jalur migrasi
khusus yang memvalidasi status lama dan perangkat sebelum membuat penanda migrasi satu kali.
Jangan mengubah paket aktif melalui pemutaran ulang kode terdahulu. Aturan pergantian
paket bertanggal sama perlu keputusan pemilik sebelum penerapan.

Masa tenggang tiga hari seperti v2. Setelah itu atau saat jam mundur, pertahankan baca
riwayat, struk, ekspor, backup dan rekonsiliasi pembayaran yang sudah ada. Rekonsiliasi
tidak boleh membuat tagihan baru. Hak peran dan verifikasi pembayaran tetap wajib.
Jangan hapus data saat downgrade atau mengubah perhitungan stok resep historis.

Sebelum membuka v3, verifikasi kode tersimpan terhadap perangkat saat startup,
terapkan terimaKode dan simpan secara atomik dengan penanda waktu tertinggi.
Gunakan satu kebijakan di navigasi, aksi UI, use case, transaksi dan worker sinkronisasi.
Uji migrasi DataStore, restart offline, downgrade, deep link, QR, order meja terbuka,
callback gateway dan pemulihan backup. Uji JVM paketLintasVersi hanya mencakup
generator, parser, kompatibilitas kode dan matriks akses, bukan migrasi penyimpanan.
