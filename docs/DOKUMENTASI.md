# Dokumentasi Aplikasi SiagaMagma

> Template dokumentasi resmi untuk pengumpulan MAGMA API Hack 2026. Ganti bagian bertanda [ISI].

## 1. Nama dan Deskripsi Aplikasi
**SiagaMagma** adalah aplikasi mobile informasi kebencanaan geologi berbasis lokasi yang memanfaatkan API MAGMA Indonesia. Aplikasi menyajikan status gunung api, informasi gempa bumi, dan gerakan tanah di sekitar pengguna, serta mengirimkan notifikasi ketika status resmi gunung api di dekat pengguna berubah.

## 2. Permasalahan yang Ingin Diselesaikan
[ISI: siapa penggunanya, apa masalahnya (misal informasi status tersebar, warga di sekitar gunung api terlambat mengetahui perubahan status), dan dampaknya.]

## 3. Fitur Utama dan Cara Kerja
| Fitur | Cara kerja |
|---|---|
| Zona rawan bencana di lokasi pengguna | Koordinat pengguna (dibulatkan ±100 m) dicocokkan dengan peta kawasan rawan bencana PVMBG; ditampilkan KRB gunung api, kerentanan gerakan tanah, kawasan rawan gempa bumi dan tsunami |
| Laporan aktivitas gunung api | Laporan harian (VAR) terbaru ditampilkan apa adanya: rekomendasi, pengamatan visual, klimatologi, kegempaan |
| Status gunung api | Menampilkan status resmi dari MAGMA tanpa perubahan |
| Informasi gempa bumi & gerakan tanah | Daftar kejadian terkini beserta lokasi, waktu, dan jarak dari pengguna |
| Peta kebencanaan | Peta OpenStreetMap dengan penanda berwarna sesuai tingkat aktivitas resmi |
| Gunung api terdekat | Menghitung jarak garis lurus dari lokasi pengguna ke setiap gunung api |
| Pencarian dan filter | Mencari gunung api berdasarkan nama/provinsi dan menyaring berdasarkan level |
| Detail gunung api | Status resmi, waktu pembaruan, rekomendasi resmi, serta tautan ke laporan MAGMA |
| Notifikasi perubahan status | Pemeriksaan berkala (±15 menit); notifikasi dikirim hanya saat teks status resmi gunung api dalam radius pengguna berubah |

Arsitektur:
```
Aplikasi Android  ──HTTPS──>  Backend SiagaMagma (FastAPI)  ──Bearer token──>  API MAGMA
                               • token disimpan di server & dipakai ulang
                               • cache + penanda data kedaluwarsa
                               • atribusi sumber di setiap respons
```

## 4. Pemanfaatan API MAGMA
| Endpoint MAGMA | Digunakan untuk |
|---|---|
| `POST /login/stakeholder` | Memperoleh token akses (sekali, disimpan dan digunakan ulang) |
| `GET /v2/volcano/list` | Daftar gunung api aktif: kode, nama, lokasi, koordinat, level, tanggal berlaku |
| `GET /v2/volcano/list/status` | Label resmi tingkat aktivitas per level (mis. "Level III (Siaga)") |
| `GET /v2/volcano/var/{code}` | Laporan aktivitas terbaru: rekomendasi, visual, klimatologi, kegempaan |
| `GET /v2/earthquake-tsunami` | Kajian gempa bumi: magnitudo, kedalaman, potensi tsunami, analisis, rekomendasi |
| `GET /v2/ground-movement` | Tanggapan gerakan tanah: lokasi, deskripsi, kondisi daerah, rekomendasi |
| `GET /public/geohazard/my-location` | Zona rawan bencana pada titik lokasi pengguna (KRB gunung api, gerakan tanah, gempa, tsunami) |

Kepatuhan terhadap Ketentuan Teknis dan Keamanan:
- Seluruh permintaan ke API MAGMA dilakukan dari backend; aplikasi tidak menyimpan Secret Key maupun token akses.
- Token akses disimpan di server dan digunakan ulang; login dibatasi maksimal satu kali per jam.
- Request ke API MAGMA dibatasi maksimal 50 per menit (batas API: 60/menit, 5.000/hari); respons `429` dipatuhi sesuai header `Retry-After`.
- Respons disimpan sementara (cache): daftar 5 menit, laporan aktivitas 30 menit, zona rawan 24 jam; tidak ada polling di bawah 3 detik.
- Secret Key tidak pernah tertulis di log (log pustaka HTTP yang mencatat URL beserta query dimatikan; diuji otomatis).
- Data yang kedaluwarsa ditandai dan tidak ditampilkan sebagai data terkini.
- Setiap tampilan mencantumkan sumber "MAGMA Indonesia, PVMBG", waktu pembaruan, dan keterangan bahwa aplikasi bukan kanal peringatan resmi PVMBG.
- Status dan tingkat aktivitas ditampilkan sesuai sumber resmi, tanpa diubah atau diprakirakan.

## 5. Teknologi yang Digunakan
Lihat `docs/KOMPONEN.md` untuk daftar lengkap beserta versi dan lisensi.

## 6. Petunjuk Instalasi dan Penggunaan
### Backend
```bash
cd backend
python -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env   # isi kredensial
uvicorn app.main:create_app --factory --host 0.0.0.0 --port 8000
```
### Aplikasi Android
```bash
cd android
./gradlew assembleRelease -PSIAGA_BASE_URL=https://domain-backend/
```
Berkas APK berada di `android/app/build/outputs/apk/release/`. Aplikasi membutuhkan Android 8.0 (API 26) atau lebih baru.

## 7. Keamanan
- Tidak ada kredensial di kode sumber maupun riwayat repositori; contoh konfigurasi tersedia di `backend/.env.example`.
- Demo daring menggunakan HTTPS.
- Validasi input pada seluruh parameter; tidak ada fitur unggah berkas maupun fungsi administrasi.
- Pembatasan laju permintaan per IP pada backend.
- Hasil pemindaian kerentanan dependensi: lihat `docs/KOMPONEN.md`.

## 8. Penggunaan Asisten Kecerdasan Artifisial
| Asisten AI | Kegunaan |
|---|---|
| Claude (Anthropic) | Membantu menyusun kerangka backend, pengujian, dan templat dokumentasi |
| [ISI] | [ISI] |

## 9. Tautan
- Repository: [ISI]
- Video demo: [ISI]
- APK: [ISI]

## 10. Tim
| Nama | Peran | Perguruan tinggi |
|---|---|---|
| [ISI] | Ketua tim | [ISI] |
