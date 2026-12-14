"""Sumber data: 'live' (API MAGMA v2) atau 'mock' (contoh respons resmi dari dokumentasi, berlabel DATA CONTOH)."""
from __future__ import annotations

import asyncio
import json
import logging
from pathlib import Path
from typing import Any, Protocol

from . import adapters, endpoints
from .magma_client import MagmaClient, MagmaError
from .models import Earthquake, Landslide, LocationRisk, Volcano, VolcanoDetail

log = logging.getLogger("sources")
SAMPLE_DIR = Path(__file__).parent / "sample_data"


class DataSource(Protocol):
    is_sample: bool

    async def volcanoes(self) -> list[Volcano]: ...
    async def volcano_var(self, code: str) -> Any: ...
    async def earthquakes(self) -> list[Earthquake]: ...
    async def landslides(self) -> list[Landslide]: ...
    async def location_risk(self, lat: float, lon: float) -> LocationRisk | None: ...


class LiveSource:
    is_sample = False

    def __init__(self, client: MagmaClient):
        self.client = client

    async def volcanoes(self) -> list[Volcano]:
        list_raw, status_raw = await asyncio.gather(
            self.client.get(endpoints.VOLCANO_LIST),
            self.client.get(endpoints.VOLCANO_STATUS),
            return_exceptions=True,
        )
        if isinstance(list_raw, BaseException):
            raise list_raw if isinstance(list_raw, MagmaError) else MagmaError(str(list_raw))
        if isinstance(status_raw, BaseException):
            # Label tetap label resmi dari dokumentasi; level tetap dari daftar resmi.
            log.warning("gagal ambil label status, pakai label resmi dokumentasi: %s", status_raw)
            status_raw = None
        return adapters.volcanoes(list_raw, status_raw)

    async def volcano_var(self, code: str) -> Any:
        return await self.client.get(endpoints.VOLCANO_VAR.format(code=code))

    async def earthquakes(self) -> list[Earthquake]:
        return adapters.earthquakes(await self.client.get(endpoints.EARTHQUAKE_LIST))

    async def landslides(self) -> list[Landslide]:
        return adapters.landslides(await self.client.get(endpoints.GROUND_MOVEMENT_LIST))

    async def location_risk(self, lat: float, lon: float) -> LocationRisk | None:
        raw = await self.client.get_public(endpoints.MY_LOCATION, params={"lat": lat, "lng": lon})
        return adapters.location_risk(raw)


def _sample(name: str) -> Any:
    return json.loads((SAMPLE_DIR / f"{name}.json").read_text(encoding="utf-8"))


class MockSource:
    """Contoh respons dari dokumentasi resmi, diproses lewat adapter yang SAMA dengan mode live."""
    is_sample = True

    async def volcanoes(self) -> list[Volcano]:
        return adapters.volcanoes(_sample("volcano_list"), _sample("volcano_status"))

    async def volcano_var(self, code: str) -> Any:
        # Dokumentasi hanya memberi contoh laporan Anak Krakatau (KRA)
        return _sample("volcano_var") if code == "KRA" else {"data": []}

    async def earthquakes(self) -> list[Earthquake]:
        return adapters.earthquakes(_sample("earthquake"))

    async def landslides(self) -> list[Landslide]:
        return adapters.landslides(_sample("ground_movement"))

    async def location_risk(self, lat: float, lon: float) -> LocationRisk | None:
        # Contoh dokumentasi adalah titik di lereng Merapi, apa pun koordinat yang diminta
        return adapters.location_risk(_sample("my_location"))


async def volcano_detail(src: DataSource, volcanoes: list[Volcano], code: str) -> VolcanoDetail | None:
    # Data dari cache disk berbentuk dict; ubah kembali ke model
    volcanoes = [Volcano.model_validate(x) if isinstance(x, dict) else x for x in volcanoes]
    v = next((x for x in volcanoes if x.code == code), None)
    if v is None:
        return None
    try:
        var_raw = await src.volcano_var(code)
    except MagmaError as e:
        # Status resmi tetap tampil; laporan harian saja yang tidak ada
        log.warning("laporan VAR %s gagal diambil: %s", code, e)
        var_raw = None
    return adapters.volcano_detail(v, var_raw)
