"""Client ke API MAGMA, khusus sisi server.

- Token disimpan ke file dan dipakai ulang (Ketentuan Teknis 2.3), jadi restart server tidak memicu login baru.
- Login dijaga maksimal 1x per jam (Ketentuan Teknis 3.2), termasuk percobaan yang gagal.
- Token & Secret Key tidak pernah di-log atau dikirim ke klien.
"""
from __future__ import annotations

import asyncio
import json
import logging
import os
import time
from pathlib import Path
from typing import Any

import httpx

from .config import Settings

log = logging.getLogger("magma")


class MagmaError(Exception):
    """Gagal mengambil data dari MAGMA."""


class LoginRateLimited(MagmaError):
    """Login ditahan karena belum lewat 1 jam dari login terakhir."""


def _dig(obj: Any, dotted: str) -> Any:
    for part in dotted.split("."):
        if not isinstance(obj, dict) or part not in obj:
            return None
        obj = obj[part]
    return obj


class TokenStore:
    """Simpan token + waktu login terakhir ke file lokal (di-.gitignore)."""

    def __init__(self, path: str):
        self.path = Path(path)
        self.token: str | None = None
        self.last_login_attempt: float = 0.0
        self._load()

    def _load(self) -> None:
        if self.path.exists():
            try:
                data = json.loads(self.path.read_text())
                self.token = data.get("token")
                self.last_login_attempt = float(data.get("last_login_attempt", 0))
            except (ValueError, OSError):
                log.warning("token store rusak, diabaikan")

    def save(self) -> None:
        tmp = self.path.with_suffix(".tmp")
        tmp.write_text(json.dumps({"token": self.token, "last_login_attempt": self.last_login_attempt}))
        os.chmod(tmp, 0o600)
        tmp.replace(self.path)


class MagmaClient:
    def __init__(self, settings: Settings, transport: httpx.AsyncBaseTransport | None = None):
        self.s = settings
        self.store = TokenStore(settings.token_store_path)
        self._login_lock = asyncio.Lock()
        self._http = httpx.AsyncClient(
            base_url=settings.magma_base_url,
            timeout=settings.http_timeout_seconds,
            transport=transport,
            headers={"Accept": "application/json", "User-Agent": "SiagaMagma-Hackathon/0.1"},
        )

    async def aclose(self) -> None:
        await self._http.aclose()

    @property
    def has_token(self) -> bool:
        return bool(self.store.token)

    def seconds_until_login_allowed(self) -> int:
        wait = self.s.login_min_interval_seconds - (time.time() - self.store.last_login_attempt)
        return max(0, int(wait))

    async def _login(self) -> None:
        async with self._login_lock:
            if self.seconds_until_login_allowed() > 0:
                raise LoginRateLimited(
                    f"Login ditahan, coba lagi dalam {self.seconds_until_login_allowed()} detik"
                )
            # Catat percobaan SEBELUM request, supaya kegagalan pun tetap dihitung
            self.store.last_login_attempt = time.time()
            self.store.save()
            payload = {
                self.s.magma_login_id_field: self.s.magma_app_id,
                self.s.magma_login_secret_field: self.s.magma_secret_key,
            }
            try:
                r = await self._http.post(self.s.magma_login_path, json=payload)
            except httpx.HTTPError as e:
                raise MagmaError(f"Login gagal (jaringan): {type(e).__name__}") from e
            if r.status_code >= 400:
                raise MagmaError(f"Login ditolak MAGMA (HTTP {r.status_code})")
            token = _dig(r.json(), self.s.magma_token_json_path)
            if not token:
                raise MagmaError("Token tidak ditemukan di respons login. Cek MAGMA_TOKEN_JSON_PATH")
            self.store.token = str(token)
            self.store.save()
            log.info("login MAGMA berhasil, token disimpan")

    async def get(self, path: str, params: dict[str, Any] | None = None) -> Any:
        if not self.store.token:
            await self._login()

        async def _do() -> httpx.Response:
            return await self._http.get(
                path, params=params, headers={"Authorization": f"Bearer {self.store.token}"}
            )

        try:
            r = await _do()
            if r.status_code == 401:
                # Token dicabut/kedaluwarsa. Login ulang hanya kalau sudah boleh.
                log.warning("token ditolak (401), mencoba login ulang")
                self.store.token = None
                self.store.save()
                await self._login()
                r = await _do()
        except httpx.HTTPError as e:
            raise MagmaError(f"Gagal menghubungi MAGMA: {type(e).__name__}") from e

        if r.status_code == 429:
            raise MagmaError("Batas penggunaan API MAGMA tercapai (HTTP 429)")
        if r.status_code >= 400:
            raise MagmaError(f"MAGMA mengembalikan HTTP {r.status_code}")
        return r.json()
