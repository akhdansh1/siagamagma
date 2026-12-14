import pytest


@pytest.fixture(autouse=True)
def _isolasi_cache(tmp_path, monkeypatch):
    """Setiap tes memakai file cache sendiri, tidak menulis ke folder backend."""
    monkeypatch.setenv("CACHE_STORE_PATH", str(tmp_path / "cache_store.json"))
