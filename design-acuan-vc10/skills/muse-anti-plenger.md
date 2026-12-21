---
name: muse-anti-plenger
description: Workflow anti-plenger Aldi (adaptasi postingan @andyvandaric 20 Des 2026) — PRD dulu, persona spesialis, fork sesi panjang, aturan on-demand, chat utama jadi aspri+auditor. Pakai untuk pekerjaan besar/berkelanjutan Aldi.
---

# Muse Anti-Plenger (versi Aldi, HP-only)

Sumber: postingan Threads @andyvandaric soal memaksimalkan Muse (aturan tertulis, persona spesialis, auto-fork sesi, MuseLink-Turbo). MuseLink-Turbo TIDAK dipakai: Aldi tidak punya PC, VM Muse dan sandbox Archil sudah bisa diakses langsung; di Linux MuseLink hanya akses file dan sandbox Archil pause saat idle.

## Aturan
1. **PRD dulu sebelum kode.** Pekerjaan besar mulai dari PRD/brief tertulis (contoh: `PRD-OFFCASH-POS.md`), bukan prompt satu kalimat. Coder mana pun pegang PRD yang sama.
2. **Chat utama = aspri + auditor.** Muse di chat utama menerima perintah Aldi, membagi kerja, mengaudit hasil dengan bukti (file, render, test, link sesi). Coding OffCash tetap coder yang Aldi tunjuk (Agy/ML AI Code/Kiro/Junie); Muse joki, tidak mengubah perintah Aldi.
3. **Persona spesialis on-demand.** Pekerjaan paralel/berat dilempar ke subagent dengan brief sempit (satu tugas, satu hasil), bukan dikerjakan semua di chat utama. Skill dimuat saat relevan saja, tidak semua sekaligus.
4. **Fork sesi panjang.** Satu topik besar satu chat; kalau chat mulai campur topik atau konteks kepanjangan, pindah topik baru ke chat baru dengan ringkasan/PRD sebagai bekal, jangan ditumpuk.
5. **Aturan tertulis, bukan diulang.** Keputusan tetap (harga, nama produk, larangan, format laporan) ditulis di PRD/skill/memory sekali; sesi berikutnya membaca itu, Aldi tidak mengulang instruksi.
6. **Bukti, bukan klaim.** Selesai = bukti yang bisa Aldi lihat di HP (gambar, file, APK teruji di HP-nya). Macet = lapor saat itu juga dengan opsi berikutnya, jangan diam.
7. **Git selalu.** Perubahan kode ter-commit bertahap, bisa revert; push/merge hanya atas perintah Aldi.

## Cek sebelum bilang selesai
- PRD/brief ada dan diikuti?
- Hasil diaudit dari bukti, bukan laporan coder mentah?
- Skill yang benar-benar dipakai dilaporkan?
- Keputusan baru tertulis, bukan cuma di chat?
