---
name: repo-aldi
description: Satu skill gabungan semua repo/tool yang pernah diberikan Aldi. Pakai skill ini setiap Aldi memberi repo baru (tambahkan ke daftar di sini), meminta design/website premium, animasi web, audit keamanan/bug hunting, atau bilang "pakai semua skill-nya". Isinya peta repo -> kapan dipakai -> lokasi file, supaya tidak ada repo yang kelewat.
---

# Repo Aldi — satu skill untuk semua repo pemberian Aldi

Aturan Aldi (20 Des 2026): setiap repo yang ia kasih dijadikan 1 skill ini. Repo baru = tambahkan baris baru di tabel bawah + install isinya ke custom-skills bila berupa skill, lalu pakai dari sini.

## Design & website premium
| Repo/sumber | Fungsi | Lokasi / cara pakai |
|---|---|---|
| heydamir/unslop (CC BY 4.0) | Anti AI-slop: audit + 9 pass spacing/warna/ikon/copy/tipografi/layout/detail/visual/motion | `~/workspace/custom-skills/unslop/SKILL.md` — baca & terapkan penuh untuk rombak/polish UI |
| referensi UI/UX (reel @notyourgas) | Standar minimalis premium, warna fungsional, tap target >=44px | `~/workspace/custom-skills/referensi-uiux-pos-pintar/SKILL.md` (standar saja, brand publik = OffCash) |
| Impeccable + Taste + Emil (anti-slop @dionis_.s) | Aturan anti-slop tambahan, easing/durasi animasi | `~/workspace/pos-pintar/anti-slop-skills/` + RINGKASAN-ATURAN.md |
| Uiverse (uiverse.io) | Elemen UI CSS murni copy-paste (toggle/tombol/loader) | Ambil gaya elemennya saja, sesuaikan hitam-putih; MIT |
| Vengeance UI / Animate UI / Forge UI / UI Lora | Komponen React/Next.js animasi | Hanya bila proyek React/Next; website statis cukup tiru gayanya |
| Library animasi web: Motion, Anime.js, Ola, GSAP, Lottie, Konva, Two.js, TweenJS, Shifty, Lume, gifenc, affectui | Animasi website | Website OffCash: Ola+CSS utama, Motion/Anime.js hemat; sisanya sesuai kebutuhan |

## Keamanan
| Repo | Fungsi | Lokasi |
|---|---|---|
| awarexone/Agentic-Bug-Hunter (MIT) | Skill bug-bounty: recon, hunt, validate, report + 25 sub-skill | `~/workspace/custom-skills/agentic-bug-hunter/SKILL.md` — hanya target milik Aldi/berizin |
| Checklist keamanan web app (@yusrilasrul_) | Auth, rate limit, validasi input, CSRF, CORS ketat, HTTPS, secret via env | Terapkan saat ada backend/API |

## Menunggu daftar (reel @hanmashann, 5 repo AI)
- 5 repo dari reel DgpRaLghon- sedang dibaca; begitu namanya terverifikasi, install & tambahkan barisnya di sini.

## Cara pakai
1. Aldi bilang "pakai semua skill-nya" / minta premium / animasi profesional -> baca skill design di atas, terapkan semuanya yang relevan, sebutkan yang benar-benar dipakai.
2. Aldi kasih repo/link baru -> identifikasi, install bila skill, tambahkan ke tabel ini dalam turn yang sama.
3. Brand publik aplikasi Aldi = OffCash. Harga/fitur tidak dikarang.

## Tambahan 20 Des 2026 (reel @hanmashann + @daann.u)
| Repo | Fungsi | Lokasi |
|---|---|---|
| nextlevelbuilder/ui-ux-pro-max-skill | Design intelligence: palet per jenis usaha, gaya, font pairing, guideline UX | `~/workspace/custom-skills/ui-ux-pro-max/` |
| VoltAgent/awesome-design-md | 134 DESIGN.md brand besar | `~/workspace/custom-skills/awesome-design-md/` |
| emilkowalski/skills + Impeccable | Animasi & anti-slop | sudah ada di anti-slop-skills |
| Nutlope/hallmark (Together AI) | Anti-AI-slop: tema, gerbang slop, audit/redesign | `~/workspace/custom-skills/hallmark/` |
| mvanhorn/last30days-skill | Riset tren 30 hari Reddit/X/YouTube dll + sumber | `~/workspace/custom-skills/last30days/` |
| blader/humanizer | 26 pola tulisan AI (Wikipedia) -> tulisan manusia | `~/workspace/custom-skills/humanizer/` |
| DietrichGebert/ponytail | Kode seminimal mungkin, senior males tapi pinter | `~/workspace/custom-skills/ponytail/` |
| JuneYaooo/rea-video | Bongkar video shot-by-shot, VIDEO.md | `~/workspace/custom-skills/rea-video/` |
| Textura / getlayers.ai (reel @textura.eu) | Prinsip hero 3D: mobile dikomposisi ulang, bukan desktop diperkecil — kamera lebih dekat, objek isi ruang vertikal, teks zona baru, interaksi sentuh/tilt | Terapkan ke hero/demo website OffCash; prompt library-nya berbayar, prinsipnya gratis |
| styles.refero.design / designmd.supply / designmd.me (reel @hilmirafiff) | Sumber file DESIGN.md: Refero ±2.000 design system brand terkenal; designmd.supply/me ekstrak DESIGN.md dari link website referensi (me bisa impor ke Figma) | Pelengkap awesome-design-md; ambil kualitas, jangan jiplak brand |
| wheresryan22/anatomy (MIT, reel @gemaantikahr) | Objek 3D/isometrik interaktif dari konsep teknis (SVG/WebGL/3D beta) untuk website & video | `~/workspace/custom-skills/anatomy/` |
| Rencana desktop Rust (20 Des 2026) | Aldi: catat dulu. Jalur Tauri (backend Rust, UI web, SQLite lokal, installer kecil), egui/iced alternatif native. Logika APK ditulis ulang, design/data dipakai ulang, sinkron HP-desktop nunggu backend cloud, SmartScreen tanpa code signing berbayar. Urutan: APK+IAP dulu, desktop produk kedua. | Belum dibuat prototipe |
| Lenis + GSAP (reel @digitallab.ind, 20 Des 2026) | Lenis smooth scroll (smoothTouch false di mobile), GSAP+ScrollTrigger animasi reveal/parallax/count-up pas scroll, Motion komponen hidup | CDN jsdelivr gsap@3.12.5 + lenis@1.1.14; terpasang di website OffCash v3, fallback IntersectionObserver bila CDN gagal, mati di prefers-reduced-motion |
| vibe-coder-becus (reel @rafiul_m) | PRD → Prototype → Template best-practices → Implementasi bertahap; auth library teruji (Better Auth), jangan bikin sendiri; Git selalu commit; struktur app/components/services/db | ~/workspace/custom-skills/vibe-coder-becus/SKILL.md |

## Aturan Aldi 20 Des 2026: skill dipakai, bukan disimpan
Setiap pengerjaan WAJIB memakai skill yang relevan tanpa Aldi bilang dulu: design/website pakai unslop + ui-ux-pro-max + awesome-design-md + hallmark + referensi UI/UX + generate-icons + break-ui; kode pakai ponytail + vibe-coder-becus; copy pakai humanizer; riset pakai last30days. Laporkan skill yang benar-benar dipakai di hasil akhir.
| sergiobanhos/generate-icons (MIT, post @nandawithtech) | Ikon custom nyatu design system: baca token/tema/font, style sheet, contoh kecil, gambar SVG asli, komponen React/Vue/Svelte/RN/SVG + katalog | `~/workspace/custom-skills/generate-icons/SKILL.md` |
| pbakaus/impeccable (Apache 2.0, post @nandawithtech) | Selera desain: audit/critique/polish/animate frontend, /impeccable polish | `~/workspace/custom-skills/impeccable/SKILL.md` (install resmi dari clone anti-slop) |
| break-ui aiforui.dev (Emil Kowalski, post @nandawithtech) | Uji UI data ekstrem: nama super panjang, email aneh, angka raksasa, kosong, emoji; lapor + perbaiki | `~/workspace/custom-skills/break-ui/SKILL.md` (metode ditulis ulang, aslinya kursus berbayar) |
