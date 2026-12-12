# Rencana Sprint — MAGMA API Hack 2026

> Update 10 Des sore: backend sudah disesuaikan dengan dokumentasi resmi MAGMA Open API v2 (login, 6 endpoint, zona rawan bencana). Tinggal isi App ID + Secret Key, uji live, deploy HTTPS, uji di HP, dokumentasi & video.

Deadline kumpul: **sebelum 14 Des 2026**. Anggap aja **Minggu 13 Des jam 21.00** biar ada buffer, terus tanya panitia jam pastinya.

Prinsip: **MVP dulu, fitur tambahan belakangan.** Status yang salah = langsung gugur, jadi akurasi > fitur.

---

## Kamis, 10 Des — Briefing + Fondasi
- [ ] Ikut technical briefing, catat: base URL, endpoint login, format respons, batas request per menit/hari, endpoint yang tersedia
- [ ] Simpan App ID + Secret Key di password manager tim (JANGAN di grup chat)
- [ ] Isi `backend/.env` + `backend/app/endpoints.py` sesuai dokumentasi
- [ ] Tes login **sekali** pakai backend (ingat: login cuma boleh 1x/jam)
- [ ] Simpan contoh respons asli tiap endpoint ke `backend/tests/fixtures/` buat bahan tes & desain UI
- [ ] Bikin repo GitHub (private dulu), push scaffold, bagi tugas tim
- [x] Project Android sudah dibuat (lihat README)

## Jumat, 11 Des — Inti jalan end-to-end
- Backend
  - [ ] Pastikan semua endpoint MVP balikin data asli + `meta` atribusi
  - [ ] Deploy ke server dengan HTTPS (wajib buat demo online)
- Android
  - [ ] Layar daftar gunung api: nama, **status persis dari MAGMA**, waktu update, sumber, disclaimer
  - [ ] Layar detail gunung api (rekomendasi resmi ditampilkan apa adanya)
  - [ ] Layar gempa / gerakan tanah terkini
  - [ ] Banner "data tidak terkini" kalau `meta.is_stale == true`
- Target malam: **app bisa demo dari HP pakai data asli**

## Sabtu, 12 Des — Fitur pembeda
- [ ] Peta (OpenStreetMap) dengan marker gunung api berwarna sesuai level resmi
- [ ] Lokasi pengguna + jarak ke gunung api terdekat (Android LocationManager, bukan Google Play Services)
- [ ] Notifikasi lokal: WorkManager cek backend tiap ≥15 menit, kirim notif kalau level gunung api di dekat user **berubah** (teks level dari MAGMA, bukan prediksi)
- [ ] Opsional kalau waktu cukup: asisten penjelas berbasis model open source (lihat catatan AI di bawah)

## Minggu, 13 Des — Polish + Pengumpulan
- [ ] Bug fixing, cek ulang setiap status di app = status di magma.esdm.go.id
- [ ] `pip-audit -r backend/requirements.txt` + audit dependensi Gradle, tempel hasilnya ke dokumentasi
- [ ] Cek repo: tidak ada secret di kode & riwayat git (`git log -p | grep -i secret`)
- [ ] Isi `docs/DOKUMENTASI.md` dan `docs/KOMPONEN.md`
- [ ] Rekam video demo 2–3 menit
- [ ] Build APK release, kumpulkan semua sebelum deadline

---

## Pembagian tugas (contoh, 2–3 orang)
| Peran | Tanggung jawab |
|---|---|
| Backend + DevOps | Isi endpoint, deploy HTTPS, audit, keamanan |
| Android | Semua layar, peta, notifikasi |
| Produk + Dok | Desain UI, cek akurasi data, dokumentasi, video, pitch |

## Catatan aturan yang gampang kelupaan
- Status gunung api **tidak boleh diubah/ditafsirkan/diprediksi**. Tampilkan apa adanya.
- Setiap layar info bencana: sumber "MAGMA Indonesia, PVMBG" + waktu update + "bukan kanal peringatan resmi PVMBG".
- Jangan pakai logo PVMBG/Badan Geologi/ESDM dengan cara yang memberi kesan aplikasi ini layanan resmi (Ketentuan Teknis 8). Atribusi cukup berupa teks.
- Komponen runtime wajib open source: **tanpa Google Maps, tanpa FCM, tanpa Google Play Services Location**, tanpa API LLM komersial kecuali ada izin tertulis panitia.
- Hak ekonomi karya pindah ke PVMBG, jadi jangan masukin kode dari proyek lain yang masih mau dipakai sendiri.

## Catatan soal fitur AI
Kalau mau ada asisten AI di app: jalankan model open source di backend (misal Ollama + model berlisensi Apache-2.0 seperti Qwen2.5). Tugasnya cuma **menjelaskan** data yang dikirim backend (arti level, isi rekomendasi resmi), **bukan** memprediksi status. Jawaban wajib tetap ada atribusi sumber. Kalau waktu mepet, skip aja, karena fitur ini nggak wajib dan risikonya tinggi.
