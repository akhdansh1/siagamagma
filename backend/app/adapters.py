"""Ubah respons mentah MAGMA ke model stabil.

SETELAH BRIEFING: cocokkan daftar kunci kandidat (CANDIDATES) dengan nama field di dokumentasi resmi.
Adapter ini sengaja toleran: ia mencoba beberapa kemungkinan nama field, jadi seringkali cukup menambah
satu nama kunci di daftar, tanpa mengubah logika. Nilai teks tidak pernah diubah.
"""
from __future__ import annotations

import re
from typing import Any, Iterable

from .models import Earthquake, Landslide, Volcano

CANDIDATES: dict[str, list[str]] = {
    # gunung api
    "v_code": ["ga_code", "code", "kode", "id"],
    "v_name": ["ga_nama_gapi", "nama", "name", "gunung_api", "volcano"],
    "v_status": ["cu_status", "status", "tingkat_aktivitas", "level", "activity_level"],
    "v_province": ["ga_prov_gapi", "provinsi", "province"],
    "v_updated": ["updated_at", "var_data_date", "tanggal", "date", "waktu", "issued"],
    "v_reco": ["rekomendasi", "recommendation", "recommendations", "var_rekom"],
    # umum
    "lat": ["latitude", "lat", "ga_lat_gapi", "lintang"],
    "lon": ["longitude", "lon", "lng", "ga_lon_gapi", "bujur"],
    "url": ["url", "link", "share_url", "source_url"],
    # gempa
    "q_id": ["id", "no", "kode"],
    "q_time": ["waktu", "datetime", "time", "tanggal", "datetime_wib"],
    "q_mag": ["magnitudo", "magnitude", "mag", "m"],
    "q_depth": ["kedalaman", "depth", "depth_km"],
    "q_loc": ["lokasi", "wilayah", "location", "area"],
    "q_desc": ["keterangan", "deskripsi", "description", "dirasakan", "tanggapan"],
    # gerakan tanah
    "l_id": ["id", "no", "kode"],
    "l_time": ["waktu", "tanggal", "time", "datetime", "updated_at"],
    "l_loc": ["lokasi", "location", "desa", "kecamatan", "kabupaten"],
    "l_prov": ["provinsi", "province"],
    "l_desc": ["keterangan", "deskripsi", "description", "penyebab", "kondisi"],
    "l_reco": ["rekomendasi", "recommendation", "recommendations"],
}

_ROMAN = {"IV": 4, "III": 3, "II": 2, "I": 1}


def _pick(item: dict[str, Any], key: str) -> Any:
    for k in CANDIDATES[key]:
        if k in item and item[k] not in (None, ""):
            return item[k]
    return None


def _str(v: Any) -> str | None:
    return None if v is None else str(v).strip()


def _float(v: Any) -> float | None:
    if v is None:
        return None
    if isinstance(v, (int, float)):
        return float(v)
    m = re.search(r"-?\d+(?:[.,]\d+)?", str(v))
    return float(m.group().replace(",", ".")) if m else None


def _list_of_str(v: Any) -> list[str]:
    if v is None:
        return []
    if isinstance(v, list):
        return [str(x).strip() for x in v if str(x).strip()]
    return [str(v).strip()] if str(v).strip() else []


def level_from_status(status: str | None) -> int | None:
    """'Level II (Waspada)' -> 2. Hanya membaca teks resmi; tidak menebak."""
    if not status:
        return None
    m = re.search(r"\blevel\s*(IV|III|II|I|[1-4])\b", status, re.IGNORECASE)
    if not m:
        return None
    tok = m.group(1).upper()
    return int(tok) if tok.isdigit() else _ROMAN[tok]


def _items(raw: Any) -> Iterable[dict[str, Any]]:
    """Cari list data di dalam respons: list langsung, atau di bawah kunci data/result/items."""
    if isinstance(raw, list):
        return [x for x in raw if isinstance(x, dict)]
    if isinstance(raw, dict):
        for k in ("data", "result", "results", "items"):
            if k in raw:
                return _items(raw[k])
        return [raw]
    return []


def volcanoes(raw: Any) -> list[Volcano]:
    out = []
    for it in _items(raw):
        name, status = _str(_pick(it, "v_name")), _str(_pick(it, "v_status"))
        if not name or not status:
            continue
        out.append(Volcano(
            code=_str(_pick(it, "v_code")) or name,
            name=name,
            status=status,
            level=level_from_status(status),
            latitude=_float(_pick(it, "lat")),
            longitude=_float(_pick(it, "lon")),
            province=_str(_pick(it, "v_province")),
            updated_at=_str(_pick(it, "v_updated")),
            recommendation=_list_of_str(_pick(it, "v_reco")),
            source_url=_str(_pick(it, "url")),
        ))
    return out


def earthquakes(raw: Any) -> list[Earthquake]:
    out = []
    for i, it in enumerate(_items(raw)):
        out.append(Earthquake(
            id=_str(_pick(it, "q_id")) or f"q{i}",
            time=_str(_pick(it, "q_time")),
            magnitude=_float(_pick(it, "q_mag")),
            depth_km=_float(_pick(it, "q_depth")),
            latitude=_float(_pick(it, "lat")),
            longitude=_float(_pick(it, "lon")),
            location=_str(_pick(it, "q_loc")),
            description=_str(_pick(it, "q_desc")),
            source_url=_str(_pick(it, "url")),
        ))
    return out


def landslides(raw: Any) -> list[Landslide]:
    out = []
    for i, it in enumerate(_items(raw)):
        out.append(Landslide(
            id=_str(_pick(it, "l_id")) or f"l{i}",
            time=_str(_pick(it, "l_time")),
            location=_str(_pick(it, "l_loc")),
            province=_str(_pick(it, "l_prov")),
            latitude=_float(_pick(it, "lat")),
            longitude=_float(_pick(it, "lon")),
            description=_str(_pick(it, "l_desc")),
            recommendation=_list_of_str(_pick(it, "l_reco")),
            source_url=_str(_pick(it, "url")),
        ))
    return out
