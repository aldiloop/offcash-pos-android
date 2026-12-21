---
name: vibe-coder-becus
description: Workflow vibe coding becus dari reel @rafiul_m — PRD, prototype, template best-practices, implementasi bertahap, Git selalu. Pakai sebelum membangun aplikasi/fitur besar dengan AI.
---

# Vibe Coder Becus (reel @rafiul_m, 3 Des 2026)

Model dan tool yang sama (DeepSeek Flash di OpenCode) menghasilkan fondasi beda jauh hanya karena workflow. Tampilan bisa sama-sama bagus, bedanya di balik layar.

## Urutan wajib
1. **PRD dulu** — rencana lengkap app-nya sebelum prompt kode apa pun.
2. **Prototype** — buktikan alur/tampilan sebelum implementasi penuh.
3. **Template best-practices** — mulai dari template full-stack yang teruji, jangan dari nol.
4. **Implementasi bertahap** mengikuti plan, satu tahap fokus, minim halusinasi, fondasi rapi mudah dirawat/ditambah fitur.

## Aturan keras
- **Jangan bikin auth sendiri.** Pakai library teruji (contoh di reel: Better Auth). Auth buatan sendiri = password bisa terekspos di halaman login.
- **Git selalu.** Commit lengkap ke GitHub, perubahan ter-track, bisa revert kapan pun. Tanpa Git = becusn't.
- **Struktur folder pisah:** app/routes, components (tampilan), services (logika), db (database).
- Biaya becus lebih mahal sedikit ($0.98 vs $0.28 di reel) tapi fondasinya aman. Murah di awal, mahal saat rusak.

## Cek sebelum bilang selesai
- PRD ada dan diikuti bertahap?
- Auth pakai library teruji?
- Semua perubahan ter-commit?
- Struktur folder rapi per tanggung jawab?
