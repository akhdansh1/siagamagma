"""Cache TTL di memori + single-flight (satu request upstream per key walau banyak klien).

Opsional: disimpan ke disk, supaya data terakhir yang berhasil diambil tetap bisa ditampilkan
(ditandai kedaluwarsa) setelah server restart, misalnya saat akses ke MAGMA sedang terputus.
File menyimpan mode data; cache dari mode lain (mock vs live) tidak pernah dimuat, supaya data
contoh tidak pernah tampil sebagai data resmi.
"""
from __future__ import annotations

import asyncio
import json
import logging
import os
import time
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Awaitable, Callable

from fastapi.encoders import jsonable_encoder

log = logging.getLogger("cache")


@dataclass
class Entry:
    value: Any
    fetched_at: float  # epoch detik


class TTLCache:
    def __init__(self, ttl: int, max_entries: int = 1000, persist_path: str | None = None, mode: str = ""):
        self.ttl = ttl
        self.max_entries = max_entries
        self.persist_path = Path(persist_path) if persist_path else None
        self.mode = mode
        self._data: dict[str, Entry] = {}
        self._locks: dict[str, asyncio.Lock] = {}
        self._load()

    def peek(self, key: str) -> Entry | None:
        return self._data.get(key)

    def is_fresh(self, e: Entry) -> bool:
        return (time.time() - e.fetched_at) < self.ttl

    async def get_or_fetch(self, key: str, fetch: Callable[[], Awaitable[Any]]) -> tuple[Entry, bool]:
        """Kembalikan (entry, from_cache)."""
        e = self._data.get(key)
        if e and self.is_fresh(e):
            return e, True
        lock = self._locks.setdefault(key, asyncio.Lock())
        async with lock:
            e = self._data.get(key)
            if e and self.is_fresh(e):
                return e, True
            value = await fetch()
            e = Entry(value=value, fetched_at=time.time())
            self._data[key] = e
            self._evict()
            self._save()
            return e, False

    def _evict(self) -> None:
        if len(self._data) <= self.max_entries:
            return
        oldest = sorted(self._data, key=lambda k: self._data[k].fetched_at)
        for k in oldest[: len(self._data) - self.max_entries]:
            self._data.pop(k, None)
            self._locks.pop(k, None)

    # ---------- penyimpanan ke disk ----------

    def _save(self) -> None:
        if not self.persist_path:
            return
        try:
            payload = {
                "mode": self.mode,
                "entries": {k: {"fetched_at": e.fetched_at, "value": jsonable_encoder(e.value)}
                            for k, e in self._data.items() if e.value is not None},
            }
            tmp = self.persist_path.with_suffix(".tmp")
            tmp.write_text(json.dumps(payload, ensure_ascii=False))
            os.chmod(tmp, 0o600)
            tmp.replace(self.persist_path)
        except (OSError, TypeError, ValueError) as err:
            log.warning("gagal menyimpan cache ke disk: %s", type(err).__name__)

    def _load(self) -> None:
        if not self.persist_path or not self.persist_path.exists():
            return
        try:
            payload = json.loads(self.persist_path.read_text())
            if payload.get("mode") != self.mode:
                log.info("cache di disk dari mode %r diabaikan (mode sekarang %r)", payload.get("mode"), self.mode)
                return
            for k, v in payload.get("entries", {}).items():
                self._data[k] = Entry(value=v["value"], fetched_at=float(v["fetched_at"]))
            log.info("memuat %d data terakhir dari disk", len(self._data))
        except (OSError, ValueError, KeyError, TypeError):
            log.warning("file cache rusak, diabaikan")

    def stats(self) -> dict[str, int]:
        return {"keys": len(self._data)}
