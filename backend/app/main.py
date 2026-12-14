"""Entry point backend SiagaMagma."""
from __future__ import annotations

import logging
import time
from collections import defaultdict, deque
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from .cache import TTLCache
from .config import Settings, get_settings
from .magma_client import MagmaClient
from .routers import disaster
from .sources import LiveSource, MockSource

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s: %(message)s")
# PENTING: httpx mencatat URL lengkap tiap request di level INFO, termasuk query secret_key saat login.
# Dinaikkan ke WARNING supaya Secret Key tidak pernah tertulis di log.
for _name in ("httpx", "httpx2", "httpcore"):
    logging.getLogger(_name).setLevel(logging.WARNING)


TRUSTED_PROXIES = {"127.0.0.1", "::1"}


def client_ip(request: Request) -> str:
    """IP pengguna untuk rate limit.

    Di belakang Tailscale Funnel / reverse proxy lokal, semua request datang dari 127.0.0.1.
    X-Forwarded-For HANYA dipercaya kalau request datang dari proxy lokal; dari luar, header itu
    bisa dipalsukan untuk mengakali batas.
    """
    peer = request.client.host if request.client else "unknown"
    if peer in TRUSTED_PROXIES:
        fwd = request.headers.get("x-forwarded-for", "")
        first = fwd.split(",")[0].strip()
        if first:
            return first
    return peer


def create_app(settings: Settings | None = None, transport=None) -> FastAPI:
    settings = settings or get_settings()

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        app.state.settings = settings
        mode = settings.magma_mode
        store = settings.cache_store_path
        # Daftar & laporan disimpan ke disk; zona lokasi TIDAK (berisi koordinat pengguna)
        app.state.cache = TTLCache(settings.cache_ttl_seconds, max_entries=50, persist_path=store, mode=mode)
        app.state.detail_cache = TTLCache(
            settings.detail_cache_ttl_seconds, max_entries=200,
            persist_path=store.replace(".json", "_detail.json") if store else None, mode=mode,
        )
        app.state.location_cache = TTLCache(settings.location_cache_ttl_seconds, max_entries=5000)
        app.state.magma = MagmaClient(settings, transport=transport)
        app.state.source = LiveSource(app.state.magma) if settings.magma_mode == "live" else MockSource()
        logging.getLogger("app").info("mode data: %s", settings.magma_mode)
        yield
        await app.state.magma.aclose()

    app = FastAPI(title="SiagaMagma API", version="0.2.0", lifespan=lifespan)

    if settings.cors_origins:
        app.add_middleware(
            CORSMiddleware, allow_origins=settings.cors_origins, allow_methods=["GET"], allow_headers=["*"]
        )

    # Rate limit sederhana per IP, melindungi kuota API MAGMA dari klien yang bandel
    hits: dict[str, deque[float]] = defaultdict(deque)

    @app.middleware("http")
    async def guard(request: Request, call_next):
        ip = client_ip(request)
        now = time.time()
        q = hits[ip]
        while q and now - q[0] > 60:
            q.popleft()
        if len(q) >= settings.rate_limit_per_minute:
            return JSONResponse({"detail": "Terlalu banyak permintaan, coba lagi sebentar"}, status_code=429)
        q.append(now)
        resp = await call_next(request)
        resp.headers["X-Content-Type-Options"] = "nosniff"
        resp.headers["X-Frame-Options"] = "DENY"
        resp.headers["Referrer-Policy"] = "no-referrer"
        return resp

    @app.get("/health", tags=["sistem"])
    async def health(request: Request):
        m: MagmaClient = request.app.state.magma
        return {
            "status": "ok",
            "mode": request.app.state.settings.magma_mode,
            "has_token": m.has_token,  # hanya boolean, token TIDAK pernah dikirim
            "token_expired_at": m.store.expired_at,
            "login_allowed_in_seconds": m.seconds_until_login_allowed(),
            "upstream_blocked_seconds": m.seconds_blocked(),  # >0 = firewall MAGMA memblokir, sedang jeda
            "cache": request.app.state.cache.stats(),
        }

    app.include_router(disaster.router)
    return app

# Jalankan dengan: uvicorn app.main:create_app --factory --no-access-log
# (--no-access-log: supaya koordinat pengguna di /lokasi-saya tidak tercatat di log akses)
