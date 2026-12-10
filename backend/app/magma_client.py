"""Client ke API MAGMA, khusus sisi server.

- Login: POST /login/stakeholder?app_id=..&secret_key=.. -> {token, type, days_remaining, expired_at}
- Token disimpan ke file dan dipakai ulang sampai kedaluwarsa (dokumentasi: "log in once, store the token").
- Login dijaga maksimal 1x per jam, termasuk percobaan gagal (batas API: 1 sukses/jam, 10 gagal/jam).
- Request data dijaga di bawah 60/menit; kalau API membalas 429, kita patuhi Retry-After.
- Secret Key & token TIDAK pernah di-log: logger httpx dimatikan ke WARNING di main.py
  karena httpx mencatat URL lengkap (termasuk query secret_key).
"""
from __future__ import annotations

import asyncio
import json
import logging
import os
import time
from collections import deque
from pathlib import Path
from typing import Any

import httpx

from .config import Settings

log = logging.getLogger("magma")


class MagmaError(Exception):
    """Gagal mengambil data dari MAGMA."""


class LoginRateLimited(MagmaError):
    """Login ditahan karena belum lewat 1 jam dari login terakhir."""


class TokenStore:
    """Simpan token + waktu login terakhir ke file lokal (di-.gitignore, izin 600)."""

    def __init__(self, path: str):
        self.path = Path(path)
        self.token: str | None = None
        self.expired_at: str | None = None
        self.last_login_attempt: float = 0.0
        self._load()

    def _load(self) -> None:
        if self.path.exists():
            try:
                data = json.loads(self.path.read_text())
                self.token = data.get("token")
                self.expired_at = data.get("expired_at")
                self.last_login_attempt = float(data.get("last_login_attempt", 0))
            except (ValueError, OSError):
                log.warning("token store rusak, diabaikan")

    def save(self) -> None:
        tmp = self.path.with_suffix(".tmp")
        tmp.write_text(json.dumps({
            "token": self.token,
            "expired_at": self.expired_at,
            "last_login_attempt": self.last_login_attempt,
        }))
        os.chmod(tmp, 0o600)
        tmp.replace(self.path)


class MagmaClient:
    def __init__(self, settings: Settings, transport: httpx.AsyncBaseTransport | None = None):
        self.s = settings
        self.store = TokenStore(settings.token_store_path)
        self._login_lock = asyncio.Lock()
        self._sent: deque[float] = deque()
        self._blocked_until: float = 0.0
        self._http = httpx.AsyncClient(
            base_url=settings.magma_base_url,
            timeout=settings.http_timeout_seconds,
            transport=transport,
            headers={"Accept": "application/json", "User-Agent": "SiagaMagma-Hackathon/0.2"},
        )

    async def aclose(self) -> None:
        await self._http.aclose()

    @property
    def has_token(self) -> bool:
        return bool(self.store.token)

    def seconds_until_login_allowed(self) -> int:
        wait = self.s.login_min_interval_seconds - (time.time() - self.store.last_login_attempt)
        return max(0, int(wait))

    # ---------- batas laju ----------

    def _take_slot(self) -> None:
        now = time.time()
        if now < self._blocked_until:
            raise MagmaError(f"API MAGMA meminta jeda {int(self._blocked_until - now)} detik (429)")
        while self._sent and now - self._sent[0] > 60:
            self._sent.popleft()
        if len(self._sent) >= self.s.upstream_max_per_minute:
            raise MagmaError("Batas internal request per menit ke MAGMA tercapai")
        self._sent.append(now)

    def _respect_retry_after(self, r: httpx.Response) -> None:
        try:
            wait = int(r.headers.get("Retry-After", "60"))
        except ValueError:
            wait = 60
        self._blocked_until = time.time() + max(wait, 1)

    # ---------- login ----------

    async def _login(self) -> None:
        async with self._login_lock:
            if self.store.token:  # sudah login oleh request lain selagi menunggu lock
                return
            if self.seconds_until_login_allowed() > 0:
                raise LoginRateLimited(
                    f"Login ditahan, coba lagi dalam {self.seconds_until_login_allowed()} detik"
                )
            # Catat percobaan SEBELUM request, supaya kegagalan pun tetap dihitung
            self.store.last_login_attempt = time.time()
            self.store.save()
            try:
                r = await self._http.post(
                    self.s.magma_login_path,
                    params={"app_id": self.s.magma_app_id, "secret_key": self.s.magma_secret_key},
                )
            except httpx.HTTPError as e:
                raise MagmaError(f"Login gagal (jaringan): {type(e).__name__}") from e
            if r.status_code == 401:
                raise MagmaError("Login ditolak: app_id atau secret_key tidak cocok (401)")
            if r.status_code == 403:
                raise MagmaError("Login ditolak: app_id dinonaktifkan atau kedaluwarsa (403)")
            if r.status_code == 429:
                self._respect_retry_after(r)
                raise MagmaError("Login dibatasi API MAGMA (429), pakai token yang ada")
            if r.status_code >= 400:
                raise MagmaError(f"Login gagal (HTTP {r.status_code})")
            body = r.json()
            token = body.get("token") if isinstance(body, dict) else None
            if not token:
                raise MagmaError("Token tidak ada di respons login")
            self.store.token = str(token)
            self.store.expired_at = body.get("expired_at")
            self.store.save()
            log.info("login MAGMA berhasil; token disimpan (berlaku s.d. %s)", self.store.expired_at)

    def _drop_token(self) -> None:
        self.store.token = None
        self.store.save()

    # ---------- request ----------

    async def get(self, path: str, params: dict[str, Any] | None = None) -> Any:
        """GET endpoint /v2/** dengan Bearer token."""
        if not self.store.token:
            await self._login()

        async def _do() -> httpx.Response:
            self._take_slot()
            return await self._http.get(
                path, params=params, headers={"Authorization": f"Bearer {self.store.token}"}
            )

        try:
            r = await _do()
            if r.status_code in (401, 403):
                # Token dicabut/kedaluwarsa. Login ulang hanya kalau sudah boleh.
                log.warning("token ditolak (%s), mencoba login ulang", r.status_code)
                self._drop_token()
                await self._login()
                r = await _do()
        except httpx.HTTPError as e:
            raise MagmaError(f"Gagal menghubungi MAGMA: {type(e).__name__}") from e
        return self._parse(r)

    async def get_public(self, path: str, params: dict[str, Any] | None = None) -> Any:
        """GET endpoint publik (Geospatial API), tanpa token."""
        try:
            self._take_slot()
            r = await self._http.get(path, params=params)
        except httpx.HTTPError as e:
            raise MagmaError(f"Gagal menghubungi MAGMA: {type(e).__name__}") from e
        return self._parse(r)

    def _parse(self, r: httpx.Response) -> Any:
        if r.status_code == 429:
            self._respect_retry_after(r)
            raise MagmaError("Batas penggunaan API MAGMA tercapai (429)")
        if r.status_code == 404:
            raise MagmaError("Data tidak ditemukan di MAGMA (404)")
        if r.status_code >= 400:
            raise MagmaError(f"MAGMA mengembalikan HTTP {r.status_code}")
        try:
            return r.json()
        except ValueError as e:
            raise MagmaError("Respons MAGMA bukan JSON") from e
