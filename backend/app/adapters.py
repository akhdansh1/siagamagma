"""Ubah respons mentah API MAGMA v2 ke model stabil.

Aturan: isi teks tidak diubah. Yang dilakukan hanya: memindahkan nama field, mengubah HTML jadi teks
biasa (tag dibuang, entitas seperti &deg; diterjemahkan), dan memecah rekomendasi bernomor per baris.
"""
from __future__ import annotations

import re
from html.parser import HTMLParser
from typing import Any

from .models import (
    Earthquake, EarthquakeZone, GroundMovementZone, Landslide, LocationRisk, TsunamiZone,
    Volcano, VolcanoAdvisory, VolcanoDetail, VolcanoReport, VolcanoZone,
)

# Label resmi per level sesuai dokumentasi endpoint "Tingkat Aktivitas Gunung Api".
# Dipakai HANYA kalau endpoint status gagal diambil; normalnya label diambil dari API.
OFFICIAL_LABELS = {
    1: "Level I (Normal)",
    2: "Level II (Waspada)",
    3: "Level III (Siaga)",
    4: "Level IV (Awas)",
}


# ---------- utilitas teks ----------

class _TextExtractor(HTMLParser):
    BREAK_TAGS = {"p", "br", "div", "li", "tr", "h1", "h2", "h3", "h4", "h5", "h6"}

    def __init__(self) -> None:
        super().__init__(convert_charrefs=True)
        self.parts: list[str] = []

    def handle_starttag(self, tag: str, attrs: Any) -> None:
        if tag in self.BREAK_TAGS:
            self.parts.append("\n")

    def handle_endtag(self, tag: str) -> None:
        if tag in self.BREAK_TAGS:
            self.parts.append("\n")

    def handle_data(self, data: str) -> None:
        self.parts.append(data)


def html_to_paragraphs(value: str | None) -> list[str]:
    """HTML -> daftar paragraf teks biasa, isi tidak diubah."""
    if not value:
        return []
    p = _TextExtractor()
    p.feed(value)
    text = "".join(p.parts).replace("\xa0", " ")
    lines = [re.sub(r"[ \t]+", " ", ln).strip() for ln in text.split("\n")]
    return [ln for ln in lines if ln]


def clean_text(value: Any) -> str | None:
    """Teks biasa: buang tag, terjemahkan entitas (&deg; -> °), rapikan spasi. Isi tidak diubah."""
    if value is None:
        return None
    out = "\n".join(html_to_paragraphs(str(value))).strip()
    return out or None


def split_lines(value: Any) -> list[str]:
    """Rekomendasi bernomor '1. ...\\r\\n2. ...' atau list -> satu item per baris, isi tetap."""
    if value is None:
        return []
    if isinstance(value, list):
        return [t for v in value if (t := clean_text(v))]
    return html_to_paragraphs(str(value))


def _float(v: Any) -> float | None:
    try:
        return None if v is None else float(v)
    except (TypeError, ValueError):
        return None


def _blank_none(v: Any) -> Any:
    """String kosong dari sumber diperlakukan sebagai 'tidak ada'."""
    return None if isinstance(v, str) and not v.strip() else v


def in_indonesia(lat: float | None, lon: float | None) -> bool:
    """Rentang wilayah Indonesia sesuai dokumentasi Geohazard Location Awareness."""
    return lat is not None and lon is not None and -11.5 <= lat <= 6.5 and 94.5 <= lon <= 141.5


def author_name(v: Any) -> str | None:
    """'Yulianto#Yulianto' -> 'Yulianto'. Hanya merapikan duplikat pemisah '#', tidak mengubah nama."""
    v = _blank_none(v)
    if v is None:
        return None
    parts = list(dict.fromkeys(p.strip() for p in str(v).split("#") if p.strip()))
    return ", ".join(parts) or None


def _int(v: Any) -> int | None:
    try:
        return None if v is None else int(v)
    except (TypeError, ValueError):
        return None


def _data(raw: Any) -> list[dict[str, Any]]:
    """Ambil list dari respons berpaginasi {data: [...]} atau array polos."""
    if isinstance(raw, list):
        return [x for x in raw if isinstance(x, dict)]
    if isinstance(raw, dict) and isinstance(raw.get("data"), list):
        return [x for x in raw["data"] if isinstance(x, dict)]
    return []


# ---------- gunung api ----------

def status_labels(status_raw: Any) -> dict[int, str]:
    """Dari /volcano/list/status: {level: label resmi}."""
    out: dict[int, str] = {}
    if isinstance(status_raw, dict):
        for e in status_raw.get("latest") or []:
            lvl, label = _int(e.get("level")), e.get("status")
            if lvl is not None and label:
                out[lvl] = str(label)
    return out


def volcanoes(list_raw: Any, status_raw: Any | None) -> list[Volcano]:
    labels = {**OFFICIAL_LABELS, **status_labels(status_raw)}
    out: list[Volcano] = []
    for it in list_raw if isinstance(list_raw, list) else _data(list_raw):
        name, code = it.get("ga_nama_gapi"), it.get("ga_code")
        if not name or not code:
            continue
        level = _int(it.get("ga_status"))
        since = it.get("since") or {}
        out.append(Volcano(
            code=str(code),
            name=str(name),
            level=level,
            status=labels.get(level, "Status tidak tersedia") if level is not None else "Status tidak tersedia",
            level_since=since.get("date"),
            timezone=since.get("timezone"),
            latitude=_float(it.get("ga_lat_gapi")),
            longitude=_float(it.get("ga_lon_gapi")),
            elevation_m=_float(it.get("ga_elev_gapi")),
            regency=it.get("ga_kab_gapi"),
            province=it.get("ga_prov_gapi"),
            has_vona=bool(it.get("has_vona")),
        ))
    return out


def volcano_report(var_raw: Any) -> VolcanoReport | None:
    """Laporan terbaru dari /volcano/var/{code} (item pertama = terbaru)."""
    items = _data(var_raw)
    if not items:
        return None
    first = items[0]
    lap = first.get("laporan_terakhir") or {}
    visual = lap.get("visual") or {}
    share = first.get("share") or {}
    gempa = (lap.get("gempa") or {}).get("deskripsi")
    return VolcanoReport(
        notice_number=lap.get("noticenumber"),
        date=lap.get("tanggal"),
        author=author_name(lap.get("dibuat_oleh")),
        visual=clean_text(visual.get("deskripsi")),
        visual_other=clean_text(visual.get("lainnya")),
        photo_url=visual.get("foto") or share.get("photo"),
        weather=clean_text((lap.get("klimatologi") or {}).get("deskripsi")),
        seismicity=split_lines(gempa),
        recommendation=split_lines(lap.get("rekomendasi")),
        share_url=share.get("url"),
        share_description=share.get("description"),
    )


def volcano_detail(volcano: Volcano, var_raw: Any | None) -> VolcanoDetail:
    return VolcanoDetail(volcano=volcano, report=volcano_report(var_raw) if var_raw is not None else None)


# ---------- gempa bumi ----------

def earthquakes(raw: Any) -> list[Earthquake]:
    out = []
    for it in _data(raw):
        when = it.get("local_datetime") or it.get("date")
        tz = it.get("time_zone") or it.get("zone")
        lat, lon = _float(it.get("latitude")), _float(it.get("longitude"))
        out.append(Earthquake(
            id=str(it.get("id")),
            coordinates_in_indonesia=in_indonesia(lat, lon),
            title=clean_text(it.get("judul")),
            time=f"{when} {tz}".strip() if when else None,
            magnitude=_float(it.get("magnitude")),
            depth_km=_float(it.get("kedalaman")),
            latitude=lat,
            longitude=lon,
            location=it.get("lokasi"),
            nearest_city=it.get("kota_terdekat"),
            intensity=_blank_none(it.get("intensitas")),
            tsunami_potential=bool(it.get("berpotensi_tsunami")),
            description="\n\n".join(html_to_paragraphs(it.get("deskripsi"))) or None,
            recommendation=html_to_paragraphs(it.get("rekomendasi")),
            thumbnail_url=it.get("thumbnail"),
            share_url=(it.get("share") or {}).get("url"),
        ))
    return out


# ---------- gerakan tanah ----------

def landslides(raw: Any) -> list[Landslide]:
    out = []
    for it in _data(raw):
        when, tz = it.get("local_datetime"), it.get("time_zone")
        lat, lon = _float(it.get("latitude")), _float(it.get("longitude"))
        out.append(Landslide(
            id=str(it.get("id")),
            coordinates_in_indonesia=in_indonesia(lat, lon),
            title=clean_text(it.get("judul")),
            time=f"{when} {tz}".strip() if when else None,
            updated_at=it.get("updated_at"),
            latitude=lat,
            longitude=lon,
            village=it.get("kelurahan"),
            district=it.get("kecamatan"),
            regency=it.get("kabupaten_kota"),
            province=it.get("provinsi"),
            description=clean_text(it.get("deskripsi")),
            vulnerability=clean_text(it.get("kerentanan")),
            recommendation=clean_text(it.get("rekomendasi")),
            reporter=author_name(it.get("pelapor")),
            thumbnail_url=it.get("thumbnail"),
            share_url=(it.get("share") or {}).get("url"),
        ))
    return out


# ---------- risiko lokasi ----------

def location_risk(raw: Any) -> LocationRisk | None:
    if not isinstance(raw, dict) or not raw.get("success") or not isinstance(raw.get("data"), dict):
        return None
    d = raw["data"]
    v, va, gm, eq, ts = (d.get(k) for k in ("volcano", "volcano_advisory", "ground_movement", "earthquake", "tsunami"))
    return LocationRisk(
        province=d.get("provinsi"),
        regency=d.get("kab_kota"),
        volcano=VolcanoZone(
            volcano_name=v.get("namobj"), krb_level=_int(v.get("indga")), remark=clean_text(v.get("remark")),
        ) if isinstance(v, dict) else None,
        volcano_advisory=VolcanoAdvisory(
            volcano_name=va.get("namobj"), remark=clean_text(va.get("remark")),
        ) if isinstance(va, dict) else None,
        ground_movement=GroundMovementZone(
            level=gm.get("unsur"), description=clean_text(gm.get("keterangan")), area=gm.get("wilayah"),
        ) if isinstance(gm, dict) else None,
        earthquake=EarthquakeZone(
            class_name=eq.get("kelas"), description=clean_text(eq.get("namobj")),
        ) if isinstance(eq, dict) else None,
        tsunami=TsunamiZone(
            level=ts.get("unsur"), area=ts.get("wilayah"),
            map_year=str(ts["tahun"]) if ts.get("tahun") is not None else None,
        ) if isinstance(ts, dict) else None,
    )
