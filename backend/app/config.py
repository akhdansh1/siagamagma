"""Konfigurasi aplikasi. Semua rahasia dibaca dari environment / file .env (tidak pernah di-hardcode)."""
from functools import lru_cache
from typing import Literal

from pydantic import field_validator, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    # "mock" = data contoh berlabel (contoh respons dari dokumentasi), "live" = API MAGMA asli
    magma_mode: Literal["mock", "live"] = "mock"

    # --- API MAGMA Open API v2 (dokumentasi Postman resmi) ---
    magma_base_url: str = "https://vsi.esdm.go.id/data/api"
    magma_login_path: str = "/login/stakeholder"
    magma_app_id: str = ""        # rahasia, dari panitia
    magma_secret_key: str = ""    # rahasia, dari panitia

    # --- Aturan kompetisi & batas API ---
    # Login berhasil maksimal 1x per jam per app_id (dokumentasi + Ketentuan Teknis 3.2)
    login_min_interval_seconds: int = 3600
    # API: 60 req/menit & 5.000 req/hari per app_id. Kita jaga di bawahnya.
    upstream_max_per_minute: int = 50
    # Cache wajib; polling ke upstream tidak boleh < 3 detik (Ketentuan Teknis 3.4)
    cache_ttl_seconds: int = 300          # daftar gunung api, gempa, gerakan tanah
    detail_cache_ttl_seconds: int = 1800  # laporan aktivitas per gunung api
    location_cache_ttl_seconds: int = 86400  # zona rawan bencana (peta, jarang berubah)
    # Data cache yang lebih tua dari ini ditandai kedaluwarsa (Ketentuan Teknis 8.4)
    stale_after_seconds: int = 900

    # Kalau firewall (WAF) ESDM memblokir, berhenti total selama ini sebelum mencoba lagi
    waf_backoff_seconds: int = 21600
    # Data terakhir yang berhasil diambil disimpan ke disk agar tetap tampil (ditandai kedaluwarsa) setelah restart
    cache_store_path: str = ".cache_store.json"

    token_store_path: str = ".token_store.json"
    http_timeout_seconds: float = 20.0

    # --- Keamanan API milik kita ---
    cors_origins: list[str] = []
    rate_limit_per_minute: int = 60

    @field_validator("cache_ttl_seconds", "detail_cache_ttl_seconds")
    @classmethod
    def _ttl_min(cls, v: int) -> int:
        if v < 30:
            raise ValueError("TTL cache minimal 30 detik supaya tidak membebani API MAGMA")
        return v

    @field_validator("magma_base_url")
    @classmethod
    def _strip_slash(cls, v: str) -> str:
        return v.rstrip("/")

    @model_validator(mode="after")
    def _live_needs_creds(self):
        if self.magma_mode == "live" and not (self.magma_app_id and self.magma_secret_key):
            raise ValueError("MAGMA_MODE=live butuh MAGMA_APP_ID dan MAGMA_SECRET_KEY di .env")
        return self


@lru_cache
def get_settings() -> Settings:
    return Settings()
