"""Sumber data: 'live' (API MAGMA) atau 'mock' (data contoh berlabel)."""
from __future__ import annotations

from typing import Any, Protocol

from . import adapters, mock_data
from .endpoints import ENDPOINTS
from .magma_client import MagmaClient, MagmaError

RESOURCES = ("gunungapi", "gempa", "gerakan-tanah")

_ADAPT = {
    "gunungapi": adapters.volcanoes,
    "gempa": adapters.earthquakes,
    "gerakan-tanah": adapters.landslides,
}


class DataSource(Protocol):
    is_sample: bool

    async def fetch_list(self, resource: str) -> list[Any]: ...
    async def fetch_detail(self, resource: str, code: str) -> Any | None: ...


class LiveSource:
    is_sample = False

    def __init__(self, client: MagmaClient):
        self.client = client

    async def fetch_list(self, resource: str) -> list[Any]:
        path = ENDPOINTS[resource]["list"]
        if not path:
            raise MagmaError(f"Endpoint list untuk {resource} belum diisi")
        return _ADAPT[resource](await self.client.get(path))

    async def fetch_detail(self, resource: str, code: str) -> Any | None:
        tpl = ENDPOINTS[resource].get("detail")
        if not tpl:
            # Tidak ada endpoint detail: ambil dari daftar
            return next((x for x in await self.fetch_list(resource) if _key(x) == code), None)
        items = _ADAPT[resource](await self.client.get(tpl.format(code=code)))
        return items[0] if items else None


class MockSource:
    is_sample = True

    _RAW = {
        "gunungapi": mock_data.SAMPLE_VOLCANOES,
        "gempa": mock_data.SAMPLE_EARTHQUAKES,
        "gerakan-tanah": mock_data.SAMPLE_LANDSLIDES,
    }

    async def fetch_list(self, resource: str) -> list[Any]:
        return _ADAPT[resource](self._RAW[resource])

    async def fetch_detail(self, resource: str, code: str) -> Any | None:
        return next((x for x in await self.fetch_list(resource) if _key(x) == code), None)


def _key(x: Any) -> str:
    return getattr(x, "code", None) or getattr(x, "id")
