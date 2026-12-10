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


def create_app(settings: Settings | None = None, transport=None) -> FastAPI:
    settings = settings or get_settings()

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        app.state.settings = settings
        app.state.cache = TTLCache(settings.cache_ttl_seconds)
        app.state.magma = MagmaClient(settings, transport=transport)
        app.state.source = LiveSource(app.state.magma) if settings.magma_mode == "live" else MockSource()
        logging.getLogger("app").info("mode data: %s", settings.magma_mode)
        yield
        await app.state.magma.aclose()

    app = FastAPI(title="SiagaMagma API", version="0.1.0", lifespan=lifespan)

    if settings.cors_origins:
        app.add_middleware(
            CORSMiddleware, allow_origins=settings.cors_origins, allow_methods=["GET"], allow_headers=["*"]
        )

    # Rate limit sederhana per IP, melindungi kuota API MAGMA dari klien yang bandel
    hits: dict[str, deque[float]] = defaultdict(deque)

    @app.middleware("http")
    async def guard(request: Request, call_next):
        ip = request.client.host if request.client else "unknown"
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
            "login_allowed_in_seconds": m.seconds_until_login_allowed(),
            "cache": request.app.state.cache.stats(),
        }

    app.include_router(disaster.router)
    return app

# Jalankan dengan: uvicorn app.main:create_app --factory
