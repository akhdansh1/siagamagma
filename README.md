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
cp .env.example .env                                     # MAGMA_MODE=mock dulu
pytest -q                                                # 20 tes, pakai MAGMA tiruan
uvicorn app.main:create_app --factory --host 0.0.0.0 --port 8000
```
Swagger: `http://localhost:8000/docs`

### Pindah ke data asli (setelah briefing)
1. `.env`: `MAGMA_MODE=live`, isi base URL, App ID, Secret Key, path & format login
2. `app/endpoints.py`: isi path endpoint resmi
3. `app/adapters.py`: kalau nama field beda, tambah nama kuncinya di `CANDIDATES`
4. Tes login **sekali** (`curl localhost:8000/api/v1/gunungapi`), cek `/health`
5. Bandingkan status di app dengan magma.esdm.go.id

## Endpoint backend
| Method | Path | Isi `data` |
|---|---|---|
| GET | `/health` | status server (token tidak pernah dikirim) |
| GET | `/api/v1/gunungapi` | list `Volcano` |
| GET | `/api/v1/gunungapi/{code}` | satu `Volcano` |
| GET | `/api/v1/gempa` | list `Earthquake` |
| GET | `/api/v1/gerakan-tanah` | list `Landslide` |

Setiap respons: `{ "data": ..., "meta": { source, disclaimer, fetched_at, is_stale, stale_reason, is_sample } }`.

## Android
Buka folder `android/` di Android Studio, atau dari terminal:
```bash
cd android
# Emulator + backend di laptop yang sama (default):
./gradlew assembleDebug
# HP asli di Wi-Fi yang sama dengan laptop:
./gradlew assembleDebug -PSIAGA_BASE_URL=http://192.168.x.x:8000/
# Rilis untuk demo/penjurian (WAJIB HTTPS):
./gradlew assembleRelease -PSIAGA_BASE_URL=https://domain-backend-kamu/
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
- **Beranda**: lokasi pengguna, gunung api terdekat, jumlah gunung api per level, daftar terdekat
- **Peta**: OpenStreetMap (osmdroid), marker berwarna per level, posisi pengguna
- **Gunung Api**: cari + filter level, detail dengan status resmi, rekomendasi resmi, jarak, tautan ke MAGMA
- **Kejadian**: gempa bumi & gerakan tanah terkini
- **Pengaturan**: notifikasi perubahan status (WorkManager, tanpa FCM), radius, notifikasi uji
- Setiap layar: sumber, waktu pembaruan, disclaimer; banner untuk data contoh / data kedaluwarsa
