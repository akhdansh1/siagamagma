"""Bentuk respons API kita. Setiap data kebencanaan WAJIB membawa atribusi (Ketentuan Teknis 8.1)."""
from datetime import datetime
from typing import Generic, TypeVar

from pydantic import BaseModel

from .models import Earthquake, Landslide, LocationRisk, Volcano, VolcanoDetail

SOURCE_NAME = "MAGMA Indonesia, PVMBG"
SOURCE_URL = "https://magma.esdm.go.id"
DISCLAIMER = (
    "Aplikasi ini bukan kanal peringatan resmi PVMBG. "
    "Untuk informasi resmi, rujuk MAGMA Indonesia (magma.esdm.go.id)."
)
SAMPLE_SOURCE = "DATA CONTOH dari dokumentasi API — bukan data terkini MAGMA Indonesia, PVMBG"

T = TypeVar("T")


class Meta(BaseModel):
    source: str = SOURCE_NAME
    source_url: str = SOURCE_URL
    disclaimer: str = DISCLAIMER
    fetched_at: datetime          # kapan server kita mengambil data dari MAGMA
    is_stale: bool                # True = jangan tampilkan sebagai data terkini
    stale_reason: str | None = None
    from_cache: bool
    is_sample: bool = False       # True = data contoh, bukan data resmi terkini


class Envelope(BaseModel, Generic[T]):
    data: T
    meta: Meta


VolcanoList = Envelope[list[Volcano]]
VolcanoOne = Envelope[VolcanoDetail]
EarthquakeList = Envelope[list[Earthquake]]
LandslideList = Envelope[list[Landslide]]
LocationRiskOne = Envelope[LocationRisk]
