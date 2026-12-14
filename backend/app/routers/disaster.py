"""Endpoint publik untuk app mobile. App TIDAK pernah memanggil MAGMA langsung (Ketentuan Teknis 2.6)."""
from __future__ import annotations

import logging
import time
from datetime import datetime, timezone
from typing import Any, Awaitable, Callable

from fastapi import APIRouter, HTTPException, Path, Query, Request

from ..cache import Entry, TTLCache
from ..magma_client import LoginRateLimited, MagmaError
from ..schemas import (
    SAMPLE_SOURCE, EarthquakeList, Envelope, LandslideList, LocationRiskOne, Meta, VolcanoList, VolcanoOne,
)
from ..sources import volcano_detail

log = logging.getLogger("api")
router = APIRouter(prefix="/api/v1", tags=["kebencanaan"])

CODE = Path(..., pattern=r"^[A-Za-z0-9]{2,8}$", description="Kode gunung api, mis. KRA")


def _meta(request: Request, cache: TTLCache, e: Entry, from_cache: bool, stale_reason: str | None = None) -> Meta:
    s = request.app.state.settings
    sample = request.app.state.source.is_sample
    age = time.time() - e.fetched_at
    # Data yang masih dalam TTL cache-nya sendiri itu data terkini menurut desain (mis. laporan VAR di-cache
    # 30 menit, zona rawan 24 jam). Batas kedaluwarsa = yang lebih panjang antara stale_after dan TTL cache.
    limit = max(s.stale_after_seconds, cache.ttl)
    is_stale = stale_reason is not None or age > limit
    if is_stale and stale_reason is None:
        stale_reason = "Data cache sudah kedaluwarsa"
    m = Meta(
        fetched_at=datetime.fromtimestamp(e.fetched_at, tz=timezone.utc),
        is_stale=is_stale,
        stale_reason=stale_reason,
        from_cache=from_cache,
        is_sample=sample,
    )
    if sample:
        m.source = SAMPLE_SOURCE
    return m


async def _cached(request: Request, cache: TTLCache, key: str, fetch: Callable[[], Awaitable[Any]]) -> Envelope:
    try:
        entry, from_cache = await cache.get_or_fetch(key, fetch)
        meta = _meta(request, cache, entry, from_cache)
    except (MagmaError, LoginRateLimited) as err:
        log.warning("upstream gagal untuk %s: %s", key.split(":")[0], err)
        entry = cache.peek(key)
        if entry is None:
            raise HTTPException(
                status_code=503,
                detail="Sumber data MAGMA sedang tidak dapat diakses. Data akan tampil kembali begitu akses pulih.",
            )
        # Tetap tampilkan data lama, tapi DITANDAI tidak terkini
        meta = _meta(request, cache, entry, True, "Gagal memperbarui dari MAGMA, menampilkan data terakhir")
    if entry.value is None:
        raise HTTPException(status_code=404, detail="Data tidak ditemukan")
    return Envelope(data=entry.value, meta=meta)


@router.get("/gunungapi", response_model=VolcanoList, summary="Status semua gunung api aktif")
async def list_volcanoes(request: Request):
    st = request.app.state
    return await _cached(request, st.cache, "gunungapi", st.source.volcanoes)


@router.get("/gunungapi/{code}", response_model=VolcanoOne, summary="Status + laporan aktivitas terbaru")
async def get_volcano(request: Request, code: str = CODE):
    st = request.app.state
    code = code.upper()
    # Status resmi selalu dari daftar terkini (cache bersama), laporan VAR di-cache lebih lama
    listing = await _cached(request, st.cache, "gunungapi", st.source.volcanoes)
    return await _cached(
        request, st.detail_cache, f"gunungapi:{code}",
        lambda: volcano_detail(st.source, listing.data, code),
    )


@router.get("/gempa", response_model=EarthquakeList, summary="Kajian gempa bumi terbaru")
async def list_earthquakes(request: Request):
    st = request.app.state
    return await _cached(request, st.cache, "gempa", st.source.earthquakes)


@router.get("/gerakan-tanah", response_model=LandslideList, summary="Tanggapan gerakan tanah terbaru")
async def list_landslides(request: Request):
    st = request.app.state
    return await _cached(request, st.cache, "gerakan-tanah", st.source.landslides)


@router.get("/lokasi-saya", response_model=LocationRiskOne, summary="Zona rawan bencana di sebuah koordinat")
async def location_risk(
    request: Request,
    lat: float = Query(..., ge=-11.5, le=6.5, description="Lintang (wilayah Indonesia)"),
    lon: float = Query(..., ge=94.5, le=141.5, description="Bujur (wilayah Indonesia)"),
):
    st = request.app.state
    # Dibulatkan ~100 m: cukup untuk zona peta, dan koordinat persis pengguna tidak disimpan
    lat_r, lon_r = round(lat, 3), round(lon, 3)
    return await _cached(
        request, st.location_cache, f"lokasi:{lat_r}:{lon_r}",
        lambda: st.source.location_risk(lat_r, lon_r),
    )
