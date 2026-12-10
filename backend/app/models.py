"""Model data stabil yang dipakai app Android.

Semua nilai teks dari MAGMA (status, rekomendasi, deskripsi) disalin APA ADANYA. Adapter hanya
memindahkan nama field dan membersihkan format (HTML -> teks, entitas &deg; -> °), tidak mengubah isi.
"""
from pydantic import BaseModel


class Volcano(BaseModel):
    code: str
    name: str
    level: int | None = None            # ga_status: 1-4 dari MAGMA
    status: str                         # label resmi dari /volcano/list/status, mis. "Level II (Waspada)"
    level_since: str | None = None      # tanggal level ini berlaku (since.date)
    timezone: str | None = None         # zona waktu gunung api, mis. Asia/Makassar
    latitude: float | None = None
    longitude: float | None = None
    elevation_m: float | None = None
    regency: str | None = None
    province: str | None = None
    has_vona: bool = False


class VolcanoReport(BaseModel):
    """Laporan aktivitas (VAR) terbaru, verbatim."""
    notice_number: str | None = None
    date: str | None = None
    author: str | None = None
    visual: str | None = None
    visual_other: str | None = None
    photo_url: str | None = None
    weather: str | None = None
    seismicity: list[str] = []
    recommendation: list[str] = []
    share_url: str | None = None
    share_description: str | None = None


class VolcanoDetail(BaseModel):
    volcano: Volcano
    report: VolcanoReport | None = None


class Earthquake(BaseModel):
    id: str
    coordinates_in_indonesia: bool = True  # False = koordinat sumber di luar wilayah Indonesia (kemungkinan salah input)
    title: str | None = None
    time: str | None = None             # waktu lokal + zona, mis. "2026-11-02 07:53:11 WIB"
    magnitude: float | None = None
    depth_km: float | None = None
    latitude: float | None = None
    longitude: float | None = None
    location: str | None = None
    nearest_city: str | None = None
    intensity: str | None = None
    tsunami_potential: bool = False
    description: str | None = None
    recommendation: list[str] = []
    thumbnail_url: str | None = None
    share_url: str | None = None


class Landslide(BaseModel):
    id: str
    coordinates_in_indonesia: bool = True  # False = koordinat sumber di luar wilayah Indonesia (kemungkinan salah input)
    title: str | None = None
    time: str | None = None
    updated_at: str | None = None
    latitude: float | None = None
    longitude: float | None = None
    village: str | None = None
    district: str | None = None
    regency: str | None = None
    province: str | None = None
    description: str | None = None      # cuplikan maks 300 karakter dari MAGMA
    vulnerability: str | None = None
    recommendation: str | None = None   # None = masih dievaluasi tim lapangan (sesuai dokumentasi)
    reporter: str | None = None
    thumbnail_url: str | None = None
    share_url: str | None = None


class VolcanoZone(BaseModel):
    volcano_name: str | None = None
    krb_level: int | None = None        # 1-3, makin tinggi makin berbahaya
    remark: str | None = None


class VolcanoAdvisory(BaseModel):
    """Overlay pemodelan, BUKAN KRB. Wajib ditampilkan remark-nya, tidak boleh sebagai level KRB."""
    volcano_name: str | None = None
    remark: str | None = None


class GroundMovementZone(BaseModel):
    level: str | None = None            # mis. "Tinggi"
    description: str | None = None
    area: str | None = None


class EarthquakeZone(BaseModel):
    class_name: str | None = None
    description: str | None = None


class TsunamiZone(BaseModel):
    level: str | None = None
    area: str | None = None
    map_year: str | None = None


class LocationRisk(BaseModel):
    province: str | None = None
    regency: str | None = None
    volcano: VolcanoZone | None = None
    volcano_advisory: VolcanoAdvisory | None = None
    ground_movement: GroundMovementZone | None = None
    earthquake: EarthquakeZone | None = None
    tsunami: TsunamiZone | None = None
