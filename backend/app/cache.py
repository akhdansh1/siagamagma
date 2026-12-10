"""Cache TTL sederhana di memori + single-flight (satu request upstream per key walau banyak klien)."""
from __future__ import annotations

import asyncio
import time
from dataclasses import dataclass
from typing import Any, Awaitable, Callable


@dataclass
class Entry:
    value: Any
    fetched_at: float  # epoch detik


class TTLCache:
    def __init__(self, ttl: int):
        self.ttl = ttl
        self._data: dict[str, Entry] = {}
        self._locks: dict[str, asyncio.Lock] = {}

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
            return e, False

    def stats(self) -> dict[str, int]:
        return {"keys": len(self._data)}
