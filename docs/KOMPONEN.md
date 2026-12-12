# Daftar Komponen Perangkat Lunak

Sesuai Ketentuan Teknis Bagian 10 dan Peraturan Bagian 6 poin 5. 

## Backend
| Nama | Versi | Sumber | Lisensi |
|---|---|---|---|
| Python | 3.12 | https://www.python.org | PSF-2.0 |
| FastAPI | 0.166.0 | https://github.com/fastapi/fastapi | MIT |
| Uvicorn | 0.54.0 | https://github.com/encode/uvicorn | BSD-3-Clause |
| HTTPX | 0.29.0 | https://github.com/encode/httpx | BSD-3-Clause |
| Pydantic | 2.13.5 | https://github.com/pydantic/pydantic | MIT |
| pydantic-settings | 2.16.4 | https://github.com/pydantic/pydantic-settings | MIT |
| pytest (dev) | 9.1.1 | https://github.com/pytest-dev/pytest | MIT |

## Android
| Nama | Versi | Sumber | Lisensi |
|---|---|---|---|
| Kotlin | 1.9.24 | https://github.com/JetBrains/kotlin | Apache-2.0 |
| Android Gradle Plugin | 8.5.2 | https://developer.android.com/build | Apache-2.0 |
| Jetpack Compose (BOM) | 2024.06.00 | https://developer.android.com/jetpack/compose | Apache-2.0 |
| Material 3 Compose | dari BOM | https://developer.android.com/jetpack/androidx/releases/compose-material3 | Apache-2.0 |
| AndroidX Core KTX | 1.13.1 | https://developer.android.com/jetpack/androidx/releases/core | Apache-2.0 |
| AndroidX Activity Compose | 1.9.0 | https://developer.android.com/jetpack/androidx/releases/activity | Apache-2.0 |
| AndroidX Lifecycle | 2.8.3 | https://developer.android.com/jetpack/androidx/releases/lifecycle | Apache-2.0 |
| Navigation Compose | 2.7.7 | https://developer.android.com/jetpack/androidx/releases/navigation | Apache-2.0 |
| WorkManager | 2.9.1 | https://developer.android.com/jetpack/androidx/releases/work | Apache-2.0 |
| DataStore Preferences | 1.1.1 | https://developer.android.com/jetpack/androidx/releases/datastore | Apache-2.0 |
| Retrofit + converter kotlinx-serialization | 2.11.0 | https://github.com/square/retrofit | Apache-2.0 |
| OkHttp | 4.12.0 | https://github.com/square/okhttp | Apache-2.0 |
| kotlinx.serialization JSON | 1.6.3 | https://github.com/Kotlin/kotlinx.serialization | Apache-2.0 |
| AndroidX Core SplashScreen | 1.0.1 | https://developer.android.com/jetpack/androidx/releases/core | Apache-2.0 |
| Coil (coil-compose) | 2.6.0 | https://github.com/coil-kt/coil | Apache-2.0 |
| osmdroid | 6.1.18 | https://github.com/osmdroid/osmdroid | Apache-2.0 |
| Plus Jakarta Sans (huruf) | Google Fonts, statis dari variable font | https://github.com/tokotype/PlusJakartaSans | OFL-1.1 |
| JUnit (tes) | 4.13.2 | https://github.com/junit-team/junit4 | EPL-1.0 |
| Robolectric (tes) | 4.12.2 | https://github.com/robolectric/robolectric | MIT |

Lokasi memakai Android Platform API (`LocationManager`), bukan Google Play Services. Notifikasi memakai WorkManager + notifikasi lokal, bukan Firebase Cloud Messaging. Peta memakai osmdroid + OpenStreetMap, bukan Google Maps.

## Data & layanan eksternal
| Nama | Sumber | Ketentuan |
|---|---|---|
| API MAGMA Indonesia | PVMBG – Badan Geologi | Sesuai ketentuan kompetisi |
| Tile peta OpenStreetMap | https://www.openstreetmap.org | ODbL, wajib atribusi "© OpenStreetMap contributors" |

## Hasil pemindaian kerentanan dependensi
Backend (`pip-audit -r backend/requirements.txt`, 12 Des 2026):
```
No known vulnerabilities found
```
Android (12 Des 2026): seluruh 132 dependensi runtime build rilis (`./gradlew :app:dependencies --configuration releaseRuntimeClasspath`)
dicocokkan dengan basis data kerentanan OSV (https://osv.dev, mencakup GitHub Advisory Database untuk ekosistem Maven)
lewat endpoint `https://api.osv.dev/v1/querybatch`:
```
132 dependensi diperiksa, 0 kerentanan diketahui
```
