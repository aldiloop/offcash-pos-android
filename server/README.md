# Server Sinkronisasi OffCash (calon rilis)

Backend REST v1 untuk HP OffCash Premium. SQLite WAL, satu instalasi server dengan penyimpanan persisten. Belum di-host dan **belum dinyatakan siap produksi** sebelum pengujian APK prod dua perangkat, konflik data, pemulihan, dan deployment HTTPS. Tidak menyimpan private key aktivasi, PIN, token autentikasi plaintext atau file keystore. Data toko yang diizinkan (termasuk data pelanggan) tetap membutuhkan akses server ketat, enkripsi penyimpanan, backup, dan kebijakan retensi.

## Jalankan tes (tanpa dependency eksternal)
```sh
cd server
python3 -m unittest -v
```

## Setup server milik owner
1. Pilih domain HTTPS, host/container, penyimpanan persisten terenkripsi dan backup database (gunakan SQLite backup API, bukan menyalin file aktif tanpa WAL). Jalankan hanya satu deployment (bukan beberapa replika independen).
2. Build image dan jalankan di localhost host, di belakang reverse proxy HTTPS valid. Jangan expose port HTTP langsung ke internet.
   ```sh
   docker build -t offcash-sync .
   docker volume create offcash-data
   docker run -d --name offcash-sync --restart unless-stopped -p 127.0.0.1:8080:8080 -v offcash-data:/data offcash-sync
   ```
   Proxy boleh mencatat path/status, **jangan body, Authorization, atau kode pairing**. Set request body limit 2 MiB dan rate limit. Default aplikasi membatasi redeem per alamat peer (proxy bisa membuat semua pengguna berbagi kuota) dan limit global; sesuaikan edge rate limit sesuai deployment tanpa mempercayai header IP palsu. Jangan menggunakan server WSGI dev untuk produksi.
3. Provision setiap toko dari terminal admin host:
   ```sh
   docker exec offcash-sync python offcash_sync.py --db /data/offcash.sqlite3 provision "Nama Toko"
   ```
   Hasil: storeId, deviceCode (default A1), token acak hanya tampil sekali. Simpan aman dan serahkan lewat kanal aman ke owner toko yang benar. Jangan commit, screenshot, atau mengirim token di chat publik. Token awal terikat ke device ID saat tes koneksi pertama.
4. HP utama (Owner Premium): Sinkronisasi → Pengaturan server (lanjutan), masukkan URL HTTPS, token, kode A1, Tes Koneksi, Aktifkan. Tutup seluruh shift dan bill aktif; sinkronkan semua data, pastikan tidak ada antrean/penolakan. Buat backup terbaru di HP utama.
5. HP kedua (Owner Premium): restore backup terbaru HP utama agar ID outlet identik. **Jangan restore di HP yang sudah punya data toko berbeda sebelum backup diverifikasi**. Tidak ada penggabungan database otomatis. Buka Sinkronisasi → Hubungkan perangkat.
6. Pada HP utama, pilih Tambah perangkat. Kode 10 karakter + QR berlaku maksimum 5 menit dan hanya sekali pakai. HP kedua scan QR (atau masukkan kode dan URL), periksa domain sebelum Hubungkan. Server memvalidasi ID outlet yang sama, mengalokasi kode struk dua karakter unik dan menerbitkan token terpisah. Tidak ada bearer token dalam QR. Pairing bukan pengganti lisensi Premium.
7. HP kedua mempertahankan database dan antreannya; cursor pull di-reset ke awal agar tidak melewatkan data server. Uji transaksi sampel, putus internet, retry, rekonsiliasi stok, struk unik dan login pada dua HP sebelum menggunakannya dalam toko.

## Endpoint pairing
- Auth `POST /v1/pairing/invite`: Bearer HP utama + X-Device-Id; body `{"outletIds":["uuid-outlet"]}` → `{"code":"...","expiresAt":123456789,"outletIds":[...]}`. Undangan sebelumnya untuk issuer dinonaktifkan. Hanya HP utama dapat membuat invite.
- `POST /v1/pairing/redeem`: `{"code":"...","deviceId":"uuid-hp-kedua","outletIds":[...]}` → `{"token":"...","deviceCode":"00","outletIds":[...]}`. Token disimpan sebagai hash di server dan penyimpanan terenkripsi Android. 409 jika outlet tidak cocok. Kode kedaluwarsa/sudah dipakai → 404. Setelah gagal jaringan, buat undangan baru (token lama perangkat terkait dibatalkan saat re-pair yang sah).
- `GET /v1/health`, `POST /v1/sync/push`, `GET /v1/sync/pull`: kontrak README utama. Cursor numerik opaque bagi klien; LWW berdasarkan updatedAt, versi sama dengan isi berbeda diparkir untuk rekonsiliasi. Token + device ID wajib cocok; query selalu scoped toko dari token, bukan dari body. Urutan event per toko/outlet menggunakan sequence DB.

## Cabut perangkat
Admin dapat mencabut kode HP dari server:
```sh
docker exec offcash-sync python offcash_sync.py --db /data/offcash.sqlite3 revoke STORE_ID DEVICE_CODE
```
Token tidak bisa digunakan lagi. Token awal harus dijaga; kehilangan akses HP utama perlu prosedur pemulihan admin (jangan cabut HP utama tanpa rencana).

## Batasan yang masih perlu verifikasi
- Real HTTPS, proses backup/restore database Android asli, pairing fisik, kamera dan upgrade APK.
- Kontrak sync saat ini tidak mencakup resep, foto, kredensial lokal, bill OPEN/HELD, status meja. Tidak boleh menjanjikan semua data tersalin. Dua HP yang offline dapat menjual stok yang sama; sinkronisasi bukan jaminan stok real-time. Uji konflik stok, transaksi, dan rekonsiliasi.
- Penyimpanan event historis mengandung data toko; sebelum produksi pilih retensi/anonymisasi, backup terenkripsi, monitoring, rotasi token dan pemulihan admin. SQLite single-host tidak dirancang untuk skala cluster atau transparansi multi-region. Dependensi/reverse proxy perlu hardening sebelum deployment.
