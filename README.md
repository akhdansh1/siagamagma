# SiagaMagma

Aplikasi informasi kebencanaan geologi berbasis API MAGMA Indonesia, dibuat untuk MAGMA API Hack 2026.

> Sumber data: MAGMA Indonesia, PVMBG. Aplikasi ini bukan kanal peringatan resmi PVMBG.

## Struktur
```
backend/   FastAPI — satu-satunya pihak yang bicara ke API MAGMA (token, cache, atribusi)
android/   App Kotlin + Jetpack Compose
docs/      Rencana sprint, dokumentasi pengumpulan, daftar komponen
```

```
App Android ──HTTPS──> Backend (FastAPI) ──Bearer token──> API MAGMA
                       • adapter: respons MAGMA -> model stabil (teks status tidak diubah)
                       • token disimpan & dipakai ulang, login ≤ 1x/jam
                       • cache + penanda data kedaluwarsa
                       • mode "mock" (DATA CONTOH berlabel) untuk ngoding sebelum akses API ada
```

## Backend
```bash
cd backend
python -m venv .venv && source .venv/bin/activate      # Windows: .venv\Scripts\activate
pip install -r requirements-dev.txt
cp .env.example .env                                     # MAGMA_MODE=mock: contoh respons dari dokumentasi
pytest -q                                                # 25 tes, MAGMA tiruan dgn contoh respons resmi
python -m uvicorn app.main:create_app --factory --host 127.0.0.1 --port 18100 --no-access-log
```
- `--no-access-log`: supaya koordinat pengguna di `/lokasi-saya` tidak tercatat di log.
- Port **18100** di `127.0.0.1`: di workstation, port 8000 dan 8100 sudah dipakai server lain. Bind ke `127.0.0.1`
  membuat uvicorn langsung error kalau port sudah terpakai (tidak diam-diam berbagi port).
- Windows: pakai `python -m uvicorn`, bukan `uvicorn.exe` (bisa diblokir Smart App Control).
- Untuk diakses dari HP di jaringan yang sama, ganti host jadi `0.0.0.0` setelah memastikan port-nya kosong:
  `Get-NetTCPConnection -State Listen | Where-Object LocalPort -eq 18100`
Swagger: `http://127.0.0.1:18100/docs`

### Pindah ke data asli
Endpoint & format sudah disesuaikan dengan dokumentasi resmi **MAGMA Open API v2**
(https://documenter.getpostman.com/view/8106830/2sBY4Mu1rW). Tinggal:
1. `.env`: `MAGMA_MODE=live`, isi `MAGMA_APP_ID` dan `MAGMA_SECRET_KEY` dari panitia
2. Jalankan backend, cek dulu `curl.exe http://127.0.0.1:18100/health` menunjukkan `"mode":"live"` (memastikan yang menjawab memang SiagaMagma)
3. Panggil **sekali** `curl.exe http://127.0.0.1:18100/api/v1/gunungapi` (memicu login pertama, token disimpan), lalu cek `/health` lagi → `has_token: true`, `token_expired_at` terisi
4. Bandingkan beberapa status di app dengan magma.esdm.go.id

Catatan: login berhasil dibatasi 1x/jam dan percobaan gagal 10x/jam per app_id. Kalau salah isi kredensial,
backend menahan login ulang selama 1 jam (bisa di-reset dengan menghapus `.token_store.json`, tapi jangan berulang).

### Akses dari HP / demo online (HTTPS lewat Tailscale Funnel)
Di workstation, port Funnel 443 & 8443 dipakai AI Kakao, jadi SiagaMagma memakai **10000**:
```powershell
tailscale funnel --bg --https=10000 http://127.0.0.1:18100
tailscale funnel status          # cek: jalur Kakao tetap ada + blok :10000
# matikan HANYA jalur SiagaMagma:  tailscale funnel --https=10000 off
# JANGAN: tailscale funnel reset / tailscale serve reset (ikut mematikan jalur Kakao)
```
URL publik: `https://desktop-ietvm9c.tail54bc8d.ts.net:10000/`

Rate limit backend dihitung per IP asli pengguna: `X-Forwarded-For` hanya dipercaya kalau request datang dari proxy lokal (127.0.0.1).

## Endpoint backend
| Method | Path | Isi `data` |
|---|---|---|
| GET | `/health` | status server (token tidak pernah dikirim) |
| GET | `/api/v1/gunungapi` | list `Volcano` |
| GET | `/api/v1/gunungapi/{code}` | `VolcanoDetail`: status terkini + laporan aktivitas (VAR) terbaru |
| GET | `/api/v1/gempa` | list `Earthquake` |
| GET | `/api/v1/gerakan-tanah` | list `Landslide` |
| GET | `/api/v1/lokasi-saya?lat=&lon=` | `LocationRisk`: zona rawan bencana (KRB gunung api, gerakan tanah, gempa, tsunami) di titik itu |

Setiap respons: `{ "data": ..., "meta": { source, disclaimer, fetched_at, is_stale, stale_reason, is_sample } }`.

## Android
Buka folder `android/` di Android Studio, atau dari terminal:
```bash
cd android
# Emulator + backend di laptop yang sama (default):
./gradlew assembleDebug
# HP asli di Wi-Fi yang sama dengan laptop:
./gradlew assembleDebug -PSIAGA_BASE_URL=http://192.168.x.x:18100/
# Rilis untuk demo/penjurian (WAJIB HTTPS):
./gradlew assembleRelease -PSIAGA_BASE_URL=https://desktop-ietvm9c.tail54bc8d.ts.net:10000/
```
- Build **debug** mengizinkan HTTP (buat tes lokal). Build **release** hanya HTTPS.
- Kunci rilis: buat `android/keystore.properties` (storeFile, storePassword, keyAlias, keyPassword). Tanpa file itu, rilis ditandatangani kunci debug.

Tes:
```bash
./gradlew testDebugUnitTest                # tes kontrak JSON backend <-> app
# Smoke test UI + screenshot semua layar (butuh backend jalan di port 8765):
./gradlew testDebugUnitTest -Psmoke=true -PSIAGA_BASE_URL=http://127.0.0.1:8765/
# hasil: android/build/smoke/*.png
```

## Fitur app
- **Beranda**: lokasi pengguna, gunung api terdekat, **zona rawan bencana di lokasi pengguna** (KRB gunung api, kerentanan gerakan tanah, kawasan rawan gempa & tsunami), jumlah gunung api per level
- **Peta**: OpenStreetMap (osmdroid), marker berwarna per level, posisi pengguna
- **Gunung Api**: cari + filter level; detail berisi status resmi, tanggal berlaku, laporan aktivitas terbaru (rekomendasi, visual, klimatologi, kegempaan), tautan ke laporan & foto di MAGMA
- **Kejadian**: kajian gempa bumi (magnitudo, kedalaman, potensi tsunami, analisis & rekomendasi) dan tanggapan gerakan tanah
- **Pengaturan**: notifikasi perubahan status (WorkManager, tanpa FCM), radius, notifikasi uji
- Setiap layar: sumber, waktu pembaruan, disclaimer; banner untuk data contoh / data kedaluwarsa
