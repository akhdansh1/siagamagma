"""Tes pakai MAGMA tiruan (mock), jadi tidak menyentuh API asli dan tidak memakan kuota."""
import json

import httpx
import pytest
from fastapi.testclient import TestClient

from app import adapters
from app.config import Settings
from app.main import create_app

RAW_VOLCANO = {"data": [
    {"ga_code": "MER", "ga_nama_gapi": "Merapi", "cu_status": "Level III (Siaga)",
     "latitude": "-7.54", "longitude": 110.446, "var_data_date": "2026-12-10",
     "rekomendasi": ["Tidak beraktivitas di radius 3 km."]},
    {"ga_code": "TPR", "ga_nama_gapi": "Tangkuban Parahu", "cu_status": "Level I (Normal)"},
]}


class FakeMagma:
    def __init__(self):
        self.logins = 0
        self.gets = 0
        self.fail = False
        self.reject_token = False

    def __call__(self, request: httpx.Request) -> httpx.Response:
        if request.url.path.endswith("/auth/login"):
            self.logins += 1
            body = json.loads(request.content)
            assert body == {"app_id": "id-test", "secret_key": "secret-test"}
            return httpx.Response(200, json={"token": f"tok-{self.logins}"})
        self.gets += 1
        if self.fail:
            return httpx.Response(500)
        if self.reject_token:
            return httpx.Response(401)
        assert request.headers["Authorization"].startswith("Bearer tok-")
        if "gunungapi" in request.url.path:
            return httpx.Response(200, json=RAW_VOLCANO)
        if "gempa" in request.url.path:
            return httpx.Response(200, json=[{"id": "1", "waktu": "x", "magnitudo": "M 4,5", "kedalaman": "10 km"}])
        return httpx.Response(200, json={"data": []})


def live(tmp_path, fake, **kw):
    s = Settings(
        magma_mode="live",
        magma_base_url="https://magma.test/api",
        magma_app_id="id-test",
        magma_secret_key="secret-test",
        token_store_path=str(tmp_path / "tok.json"),
        **kw,
    )
    return TestClient(create_app(s, transport=httpx.MockTransport(fake)))


def mock(tmp_path):
    return TestClient(create_app(Settings(magma_mode="mock", token_store_path=str(tmp_path / "t.json"))))


# ---------- mode live ----------

def test_login_sekali_dan_token_dipakai_ulang(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gempa").status_code == 200
        c.get("/api/v1/gunungapi")
        c.get("/api/v1/gerakan-tanah")
    assert fake.logins == 1
    with live(tmp_path, fake) as c:  # restart server: token dibaca dari file
        c.get("/api/v1/gunungapi/MER")
    assert fake.logins == 1


def test_adapter_status_verbatim_dan_atribusi(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        body = c.get("/api/v1/gunungapi").json()
    v = body["data"][0]
    assert v["status"] == "Level III (Siaga)" and v["level"] == 3
    assert v["latitude"] == -7.54 and v["recommendation"] == ["Tidak beraktivitas di radius 3 km."]
    m = body["meta"]
    assert m["source"] == "MAGMA Indonesia, PVMBG" and m["is_sample"] is False
    assert "bukan kanal peringatan resmi PVMBG" in m["disclaimer"]


def test_detail_dari_list(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        assert c.get("/api/v1/gunungapi/TPR").json()["data"]["name"] == "Tangkuban Parahu"
        assert c.get("/api/v1/gunungapi/XXX").status_code == 404


def test_cache_mencegah_request_berulang(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        for _ in range(5):
            c.get("/api/v1/gempa")
    assert fake.gets == 1


def test_upstream_gagal_pakai_data_lama_ditandai_stale(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")
        c.app.state.cache._data["gempa:list"].fetched_at -= 10_000
        fake.fail = True
        body = c.get("/api/v1/gempa").json()
    assert body["meta"]["is_stale"] is True and body["meta"]["stale_reason"]


def test_upstream_gagal_tanpa_cache_503(tmp_path):
    fake = FakeMagma()
    fake.fail = True
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gempa").status_code == 503


def test_login_ulang_ditahan_kalau_belum_1_jam(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")
        fake.reject_token = True
        assert c.get("/api/v1/gunungapi").status_code == 503
    assert fake.logins == 1


def test_health_tidak_bocorkan_token(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        c.get("/api/v1/gempa")
        h = c.get("/health").json()
    assert h["has_token"] is True and "tok-" not in json.dumps(h)


def test_live_tanpa_kredensial_ditolak():
    with pytest.raises(ValueError):
        Settings(magma_mode="live", magma_app_id="", magma_secret_key="")


# ---------- mode mock ----------

def test_mock_berlabel_data_contoh(tmp_path):
    with mock(tmp_path) as c:
        body = c.get("/api/v1/gunungapi").json()
        assert c.get("/api/v1/gempa").status_code == 200
        assert c.get("/api/v1/gerakan-tanah").status_code == 200
    assert body["meta"]["is_sample"] is True
    assert body["meta"]["source"].startswith("DATA CONTOH")
    assert len(body["data"]) > 5 and all(v["level"] in (1, 2, 3, 4) for v in body["data"])


# ---------- validasi & keamanan ----------

def test_validasi_input(tmp_path):
    with mock(tmp_path) as c:
        assert c.get("/api/v1/bukan-resource").status_code == 404
        assert c.get("/api/v1/gunungapi/<script>").status_code == 422
        assert c.get("/api/v1/gunungapi/" + "A" * 40).status_code == 422


def test_rate_limit(tmp_path):
    s = Settings(magma_mode="mock", rate_limit_per_minute=3, token_store_path=str(tmp_path / "t.json"))
    with TestClient(create_app(s)) as c:
        codes = [c.get("/health").status_code for _ in range(4)]
    assert codes[-1] == 429


# ---------- adapter ----------

@pytest.mark.parametrize("text,lvl", [
    ("Level I (Normal)", 1), ("Level II (Waspada)", 2), ("Level III (Siaga)", 3),
    ("Level IV (Awas)", 4), ("level 2", 2), ("Normal", None), (None, None),
])
def test_level_dari_teks_resmi(text, lvl):
    assert adapters.level_from_status(text) == lvl


def test_adapter_gempa_angka_dari_teks():
    q = adapters.earthquakes([{"id": "1", "magnitudo": "M 4,5", "kedalaman": "10 km"}])[0]
    assert q.magnitude == 4.5 and q.depth_km == 10
