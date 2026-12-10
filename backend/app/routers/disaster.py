"""Endpoint publik untuk app mobile. App TIDAK pernah memanggil MAGMA langsung (Ketentuan Teknis 2.6)."""
from __future__ import annotations

import logging
import time
from datetime import datetime, timezone
from typing import Any, Awaitable, Callable

from fastapi import APIRouter, HTTPException, Path, Request

from ..cache import Entry
from ..magma_client import LoginRateLimited, MagmaError
from ..schemas import SAMPLE_SOURCE, EarthquakeList, Envelope, LandslideList, Meta, VolcanoList, VolcanoOne

log = logging.getLogger("api")
router = APIRouter(prefix="/api/v1", tags=["kebencanaan"])

CODE = Path(..., pattern=r"^[A-Za-z0-9_-]{1,32}$")


def _meta(request: Request, e: Entry, from_cache: bool, stale_reason: str | None = None) -> Meta:
    s = request.app.state.settings
    sample = request.app.state.source.is_sample
    age = time.time() - e.fetched_at
    is_stale = stale_reason is not None or age > s.stale_after_seconds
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


async def _serve(request: Request, key: str, fetch: Callable[[], Awaitable[Any]]) -> Envelope:
    cache = request.app.state.cache
    try:
        entry, from_cache = await cache.get_or_fetch(key, fetch)
        meta = _meta(request, entry, from_cache)
    except (MagmaError, LoginRateLimited) as err:
        log.warning("upstream gagal untuk %s: %s", key, err)
        entry = cache.peek(key)
        if entry is None:
            raise HTTPException(status_code=503, detail="Data MAGMA belum tersedia. Coba beberapa saat lagi.")
        # Tetap tampilkan data lama, tapi DITANDAI tidak terkini
        meta = _meta(request, entry, True, "Gagal memperbarui dari MAGMA, menampilkan data terakhir")
    if entry.value is None:
        raise HTTPException(status_code=404, detail="Data tidak ditemukan")
    return Envelope(data=entry.value, meta=meta)


@router.get("/gunungapi", response_model=VolcanoList)
async def list_volcanoes(request: Request):
    src = request.app.state.source
    return await _serve(request, "gunungapi:list", lambda: src.fetch_list("gunungapi"))


@router.get("/gunungapi/{code}", response_model=VolcanoOne)
async def volcano_detail(request: Request, code: str = CODE):
    src = request.app.state.source
    return await _serve(request, f"gunungapi:{code}", lambda: src.fetch_detail("gunungapi", code))


@router.get("/gempa", response_model=EarthquakeList)
async def list_earthquakes(request: Request):
    src = request.app.state.source
    return await _serve(request, "gempa:list", lambda: src.fetch_list("gempa"))


@router.get("/gerakan-tanah", response_model=LandslideList)
async def list_landslides(request: Request):
    src = request.app.state.source
    return await _serve(request, "gerakan-tanah:list", lambda: src.fetch_list("gerakan-tanah"))
