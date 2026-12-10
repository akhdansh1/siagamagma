"""Konfigurasi aplikasi. Semua rahasia dibaca dari environment / file .env (tidak pernah di-hardcode)."""
from functools import lru_cache
from typing import Literal

from pydantic import field_validator, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    # "mock" = data contoh berlabel (untuk ngoding UI), "live" = API MAGMA asli
    magma_mode: Literal["mock", "live"] = "mock"

    # --- Kredensial MAGMA (wajib saat live, dari panitia) ---
    magma_base_url: str = "https://example.invalid"
    magma_app_id: str = ""
    magma_secret_key: str = ""

    # --- Detail login (sesuaikan setelah technical briefing) ---
    magma_login_path: str = "/auth/login"
    magma_login_id_field: str = "app_id"
    magma_login_secret_field: str = "secret_key"
    # Lokasi token di JSON respons login, pakai titik untuk nested. Contoh: "data.token"
    magma_token_json_path: str = "token"

    # --- Aturan kompetisi ---
    # Login maksimal 1x per jam per kredensial (Ketentuan Teknis 3.2)
    login_min_interval_seconds: int = 3600
    # Cache wajib; polling ke upstream tidak boleh < 3 detik (Ketentuan Teknis 3.4)
    cache_ttl_seconds: int = 300
    # Data cache yang lebih tua dari ini ditandai kedaluwarsa (Ketentuan Teknis 8.4)
    stale_after_seconds: int = 900

    token_store_path: str = ".token_store.json"
    http_timeout_seconds: float = 15.0

    # --- Keamanan API milik kita ---
    cors_origins: list[str] = []
    rate_limit_per_minute: int = 60

    @field_validator("cache_ttl_seconds")
    @classmethod
    def _ttl_min(cls, v: int) -> int:
        if v < 30:
            raise ValueError("cache_ttl_seconds minimal 30 detik supaya tidak membebani API MAGMA")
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
