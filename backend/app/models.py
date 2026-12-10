"""Model data stabil yang dipakai app Android.

Nilai teks dari MAGMA (status, rekomendasi, keterangan) disalin APA ADANYA. Adapter hanya memindahkan
nama field supaya app tidak bergantung pada format mentah API. `level` angka 1-4 diambil dari teks status
resmi (mis. "Level II (Waspada)" -> 2) hanya untuk warna marker, bukan penilaian ulang.
"""
from pydantic import BaseModel


class Volcano(BaseModel):
    code: str
    name: str
    status: str                       # teks status resmi, verbatim
    level: int | None = None          # 1-4, diturunkan dari teks status resmi
    latitude: float | None = None
    longitude: float | None = None
    province: str | None = None
    updated_at: str | None = None     # waktu terbit/pembaruan dari MAGMA
    recommendation: list[str] = []    # rekomendasi resmi, verbatim
    source_url: str | None = None


class Earthquake(BaseModel):
    id: str
    time: str | None = None
    magnitude: float | None = None
    depth_km: float | None = None
    latitude: float | None = None
    longitude: float | None = None
    location: str | None = None
    description: str | None = None    # verbatim
    source_url: str | None = None


class Landslide(BaseModel):
    id: str
    time: str | None = None
    location: str | None = None
    province: str | None = None
    latitude: float | None = None
    longitude: float | None = None
    description: str | None = None    # verbatim
    recommendation: list[str] = []
    source_url: str | None = None
