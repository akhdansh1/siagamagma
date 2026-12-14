"""Tes pakai MAGMA tiruan yang membalas contoh respons ASLI dari dokumentasi Postman.
Tidak menyentuh API asli dan tidak memakan kuota."""
import json
import logging
from pathlib import Path

import httpx
import pytest
from fastapi.testclient import TestClient

from app import adapters
from app.config import Settings
from app.main import create_app

SAMPLES = Path(__file__).resolve().parents[1] / "app" / "sample_data"
SECRET = "rahasia-super-123"
APP_ID = "8f9f1d2e-0000-4000-8000-000000000001"


def sample(name):
    return json.loads((SAMPLES / f"{name}.json").read_text(encoding="utf-8"))


class FakeMagma:
    """Meniru vsi.esdm.go.id/data/api sesuai dokumentasi."""

    def __init__(self):
        self.logins = 0
        self.calls: list[str] = []
        self.fail = False
        self.reject_token = False
        self.status_fail = False
        self.rate_limited = False

    def __call__(self, request: httpx.Request) -> httpx.Response:
        path = request.url.path.removeprefix("/data/api")
        if path == "/login/stakeholder":
            assert request.method == "POST"
            assert request.url.params["app_id"] == APP_ID
            assert request.url.params["secret_key"] == SECRET
            self.logins += 1
            return httpx.Response(200, json={"token": f"tok-{self.logins}", "type": "Bearer",
                                             "days_remaining": 120, "expired_at": "2027-04-09 00:00:00"})
        self.calls.append(path)
        if path == "/public/geohazard/my-location":
            assert "Authorization" not in request.headers  # publik, tanpa token
            assert -11.5 <= float(request.url.params["lat"]) <= 6.5
            return httpx.Response(200, json=sample("my_location"))
        if self.rate_limited:
            return httpx.Response(429, headers={"Retry-After": "30"}, json={"message": "Rate limit exceeded"})
        if self.fail:
            return httpx.Response(500)
        if self.reject_token:
            return httpx.Response(401)
        assert request.headers["Authorization"].startswith("Bearer tok-")
        routes = {
            "/v2/volcano/list": "volcano_list",
            "/v2/volcano/list/status": "volcano_status",
            "/v2/volcano/var/KRA": "volcano_var",
            "/v2/earthquake-tsunami": "earthquake",
            "/v2/ground-movement": "ground_movement",
        }
        if path == "/v2/volcano/list/status" and self.status_fail:
            return httpx.Response(500)
        if path in routes:
            return httpx.Response(200, json=sample(routes[path]))
        if path.startswith("/v2/volcano/var/"):
            return httpx.Response(200, json={"data": [], "links": {}, "meta": {}})
        return httpx.Response(404)


def live(tmp_path, fake, **kw):
    s = Settings(magma_mode="live", magma_app_id=APP_ID, magma_secret_key=SECRET,
                 token_store_path=str(tmp_path / "tok.json"), **kw)
    return TestClient(create_app(s, transport=httpx.MockTransport(fake)))


def mock(tmp_path, **kw):
    return TestClient(create_app(Settings(magma_mode="mock", token_store_path=str(tmp_path / "t.json"), **kw)))


# ---------- autentikasi & token ----------

def test_login_query_param_sekali_dan_token_dipakai_ulang(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gunungapi").status_code == 200
        c.get("/api/v1/gempa")
        c.get("/api/v1/gerakan-tanah")
    assert fake.logins == 1
    with live(tmp_path, fake) as c:  # restart server: token dibaca dari file
        assert c.get("/api/v1/gunungapi/KRA").status_code == 200
        assert c.get("/health").json()["token_expired_at"] == "2027-04-09 00:00:00"
    assert fake.logins == 1


def test_login_ulang_ditahan_kalau_belum_1_jam(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")
        fake.reject_token = True
        assert c.get("/api/v1/gerakan-tanah").status_code == 503
    assert fake.logins == 1


def test_secret_key_dan_token_tidak_pernah_di_log(tmp_path, caplog):
    caplog.set_level(logging.DEBUG)
    with live(tmp_path, FakeMagma()) as c:
        c.get("/api/v1/gunungapi")
        h = c.get("/health").json()
    assert SECRET not in caplog.text and "tok-1" not in caplog.text
    assert "tok-" not in json.dumps(h)


def test_live_tanpa_kredensial_ditolak():
    with pytest.raises(ValueError):
        Settings(magma_mode="live", magma_app_id="", magma_secret_key="")


# ---------- gunung api ----------

def test_daftar_gunungapi_label_resmi_dan_atribusi(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        body = c.get("/api/v1/gunungapi").json()
    vs = {v["code"]: v for v in body["data"]}
    assert len(vs) == 69
    assert vs["KRA"]["level"] == 3 and vs["KRA"]["status"] == "Level III (Siaga)"
    assert vs["AGU"]["status"] == "Level I (Normal)" and vs["AGU"]["province"] == "Bali"
    assert vs["KRA"]["level_since"] and vs["KRA"]["latitude"] == -6.102
    m = body["meta"]
    assert m["source"] == "MAGMA Indonesia, PVMBG" and m["is_sample"] is False
    assert "bukan kanal peringatan resmi PVMBG" in m["disclaimer"]


def test_label_fallback_kalau_endpoint_status_gagal(tmp_path):
    fake = FakeMagma()
    fake.status_fail = True
    with live(tmp_path, fake) as c:
        vs = {v["code"]: v for v in c.get("/api/v1/gunungapi").json()["data"]}
    assert vs["KRA"]["status"] == "Level III (Siaga)"


def test_detail_dengan_laporan_var(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        d = c.get("/api/v1/gunungapi/kra").json()["data"]
    assert d["volcano"]["status"] == "Level III (Siaga)"  # status dari daftar terkini, bukan dari laporan
    r = d["report"]
    assert r["notice_number"] == "202612042400" and r["date"] == "2026-12-04"
    assert len(r["recommendation"]) == 5 and r["recommendation"][0].startswith("1. Masyarakat")
    assert "°C" in r["weather"] and "&deg;" not in r["weather"]
    assert len(r["seismicity"]) == 4
    assert r["share_url"].startswith("https://magma.esdm.go.id/")


def test_detail_tanpa_laporan_tetap_ada_status(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        d = c.get("/api/v1/gunungapi/AGU").json()["data"]
    assert d["volcano"]["name"] == "Agung" and d["report"] is None


def test_detail_kode_tidak_ada_404(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        assert c.get("/api/v1/gunungapi/ZZZ").status_code == 404


# ---------- gempa & gerakan tanah ----------

def test_gempa_html_jadi_teks(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        q = c.get("/api/v1/gempa").json()["data"][0]
    assert q["magnitude"] == 5.5 and q["depth_km"] == 130 and q["time"] == "2026-11-02 07:53:11 WIB"
    assert "<p" not in q["description"] and "&ndash;" not in q["description"]
    assert len(q["recommendation"]) == 6 and q["recommendation"][0].startswith("1. Masyarakat")
    assert q["tsunami_potential"] is False


def test_gerakan_tanah(tmp_path):
    with live(tmp_path, FakeMagma()) as c:
        g = c.get("/api/v1/gerakan-tanah").json()["data"]
    assert len(g) == 3 and g[0]["province"] == "SUMATERA UTARA" and g[0]["time"].endswith("WIB")
    assert g[1]["vulnerability"] is None


# ---------- risiko lokasi ----------

def test_lokasi_saya_publik_dan_dibulatkan(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        r = c.get("/api/v1/lokasi-saya", params={"lat": -7.54213, "lon": 110.44619}).json()
        c.get("/api/v1/lokasi-saya", params={"lat": -7.54208, "lon": 110.44621})  # ~sama, kena cache
    d = r["data"]
    assert d["volcano"]["krb_level"] == 3 and d["volcano"]["volcano_name"] == "MERAPI"
    assert d["ground_movement"]["level"] == "Tinggi" and d["tsunami"] is None
    assert fake.calls.count("/public/geohazard/my-location") == 1
    assert fake.logins == 0  # endpoint publik tidak memicu login


@pytest.mark.parametrize("lat,lon", [(20, 110), (-7, 160), (None, 110)])
def test_lokasi_saya_di_luar_indonesia_ditolak(tmp_path, lat, lon):
    with mock(tmp_path) as c:
        params = {"lon": lon} if lat is None else {"lat": lat, "lon": lon}
        assert c.get("/api/v1/lokasi-saya", params=params).status_code == 422


# ---------- ketahanan ----------

def test_cache_mencegah_request_berulang(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        for _ in range(5):
            c.get("/api/v1/gempa")
    assert fake.calls.count("/v2/earthquake-tsunami") == 1


def test_upstream_gagal_pakai_data_lama_ditandai_stale(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")
        c.app.state.cache._data["gempa"].fetched_at -= 10_000
        fake.fail = True
        body = c.get("/api/v1/gempa").json()
    assert body["meta"]["is_stale"] is True and body["meta"]["stale_reason"]


def test_laporan_dalam_ttl_cache_detail_tidak_ditandai_stale(tmp_path):
    # Bug dari uji di HP: laporan VAR (TTL 30 menit) sudah ditandai kedaluwarsa setelah 15 menit
    with live(tmp_path, FakeMagma()) as c:
        c.get("/api/v1/gunungapi/KRA")
        c.app.state.detail_cache._data["gunungapi:KRA"].fetched_at -= 17 * 60
        c.app.state.cache._data["gunungapi"].fetched_at -= 60
        meta = c.get("/api/v1/gunungapi/KRA").json()["meta"]
    assert meta["is_stale"] is False and meta["from_cache"] is True


def test_429_dipatuhi_tanpa_retry_berulang(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")  # login + 1 call
        fake.rate_limited = True
        assert c.get("/api/v1/gerakan-tanah").status_code == 503
        before = len(fake.calls)
        assert c.get("/api/v1/gerakan-tanah").status_code == 503  # masih jeda, tidak menembak API lagi
    assert len(fake.calls) == before


def test_batas_internal_per_menit(tmp_path):
    fake = FakeMagma()
    with live(tmp_path, fake, upstream_max_per_minute=3) as c:
        c.get("/api/v1/gunungapi")   # 2 request (list + status)
        c.get("/api/v1/gempa")       # 1 request -> total 3
        assert c.get("/api/v1/gerakan-tanah").status_code == 503
    assert len(fake.calls) == 3


def test_upstream_gagal_tanpa_cache_503(tmp_path):
    fake = FakeMagma()
    fake.fail = True
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gempa").status_code == 503


# ---------- mode mock ----------

def test_mock_berlabel_data_contoh(tmp_path):
    with mock(tmp_path) as c:
        body = c.get("/api/v1/gunungapi").json()
        assert c.get("/api/v1/gunungapi/KRA").json()["data"]["report"] is not None
        assert c.get("/api/v1/gempa").status_code == 200
        assert c.get("/api/v1/gerakan-tanah").status_code == 200
        loc = c.get("/api/v1/lokasi-saya", params={"lat": -6.9, "lon": 107.6}).json()
    assert body["meta"]["is_sample"] is True and body["meta"]["source"].startswith("DATA CONTOH")
    assert loc["meta"]["is_sample"] is True


# ---------- validasi & keamanan ----------

def test_validasi_input(tmp_path):
    with mock(tmp_path) as c:
        assert c.get("/api/v1/bukan-resource").status_code == 404
        assert c.get("/api/v1/gunungapi/<script>").status_code in (404, 422)
        assert c.get("/api/v1/gunungapi/" + "A" * 20).status_code == 422


def test_rate_limit_per_ip(tmp_path):
    with mock(tmp_path, rate_limit_per_minute=3) as c:
        codes = [c.get("/health").status_code for _ in range(4)]
    assert codes[-1] == 429


# ---------- adapter ----------

def test_adapter_html_ke_paragraf():
    assert adapters.html_to_paragraphs('<p>a &ndash; b</p>\n<p>&nbsp;</p><p><br />2. c</p>') == ["a – b", "2. c"]
    assert adapters.split_lines("1. x \r\n2. y") == ["1. x", "2. y"]
    assert adapters.clean_text("26&deg;C") == "26°C"


def test_adapter_volkano_advisory_bukan_krb():
    raw = {"success": True, "data": {"provinsi": "X", "volcano": None,
           "volcano_advisory": {"namobj": "SEMERU", "indga": 0, "remark": "Pemodelan Lahar, survei deliniasi akurat masih berlangsung"}}}
    r = adapters.location_risk(raw)
    assert r.volcano is None and "survei deliniasi" in r.volcano_advisory.remark
    assert not hasattr(r.volcano_advisory, "krb_level")


# ---------- temuan dari data asli (10 Des) ----------

def test_koordinat_di_luar_indonesia_ditandai_tidak_diubah():
    raw = {"data": [{"id": "a", "latitude": 5.210082, "longitude": 48.262233},
                    {"id": "b", "latitude": 5.210082, "longitude": 96.262233}]}
    a, b = adapters.landslides(raw)
    assert a.coordinates_in_indonesia is False and a.longitude == 48.262233  # nilai sumber tetap
    assert b.coordinates_in_indonesia is True


def test_intensitas_kosong_jadi_none():
    q = adapters.earthquakes({"data": [{"id": "x", "intensitas": ""}, {"id": "y", "intensitas": "III MMI"}]})
    assert q[0].intensity is None and q[1].intensity == "III MMI"


def test_nama_penulis_ganda_dirapikan():
    assert adapters.author_name("Yulianto#Yulianto") == "Yulianto"
    assert adapters.author_name("A#B") == "A, B"
    assert adapters.author_name("") is None


# ---------- rate limit di belakang proxy ----------

def test_rate_limit_per_pengguna_di_belakang_proxy_lokal(tmp_path):
    from app.main import client_ip
    from starlette.requests import Request

    def req(peer, xff=None):
        headers = [(b"x-forwarded-for", xff.encode())] if xff else []
        return Request({"type": "http", "client": (peer, 1234), "headers": headers})

    assert client_ip(req("127.0.0.1", "36.1.2.3, 10.0.0.1")) == "36.1.2.3"   # dari proxy lokal: dipercaya
    assert client_ip(req("127.0.0.1")) == "127.0.0.1"
    assert client_ip(req("36.9.9.9", "1.1.1.1")) == "36.9.9.9"               # dari luar: header diabaikan


def test_rate_limit_tidak_bisa_diakali_header_palsu(tmp_path):
    s = Settings(magma_mode="mock", rate_limit_per_minute=2, token_store_path=str(tmp_path / "t.json"))
    with TestClient(create_app(s), client=("36.9.9.9", 50000)) as c:
        codes = [c.get("/health", headers={"X-Forwarded-For": f"1.1.1.{i}"}).status_code for i in range(3)]
    assert codes[-1] == 429


def test_rate_limit_dipisah_per_ip_asli(tmp_path):
    s = Settings(magma_mode="mock", rate_limit_per_minute=2, token_store_path=str(tmp_path / "t.json"))
    with TestClient(create_app(s), client=("127.0.0.1", 50000)) as c:
        a = [c.get("/health", headers={"X-Forwarded-For": "36.1.1.1"}).status_code for _ in range(2)]
        b = c.get("/health", headers={"X-Forwarded-For": "36.2.2.2"}).status_code
    assert a == [200, 200] and b == 200


# ---------- blokir firewall (WAF) ESDM, 14 Des ----------

WAF_HTML = ("<html><head><title>Request Rejected</title></head><body>Mohon Maaf<br>Sistem Kami mengindikasikan "
            "adanya aktivitas mencurigakan pada perangkat dan atau jaringan yang Anda gunakan</body></html>")


class WafMagma(FakeMagma):
    def __init__(self):
        super().__init__()
        self.waf = False
        self.waf_login = False

    def __call__(self, request):
        path = request.url.path.removeprefix("/data/api")
        if (self.waf and path != "/login/stakeholder") or (self.waf_login and path == "/login/stakeholder"):
            self.calls.append(path)
            return httpx.Response(403, headers={"content-type": "text/html"}, text=WAF_HTML)
        return super().__call__(request)


def test_waf_tidak_membuang_token_dan_tidak_login_ulang(tmp_path):
    fake = WafMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")                       # login + 1 call, token tersimpan
        fake.waf = True
        c.app.state.cache._data.clear()
        assert c.get("/api/v1/gerakan-tanah").status_code == 503
        h = c.get("/health").json()
    assert fake.logins == 1                          # tidak ada login ulang
    assert h["has_token"] is True                    # token TIDAK dibuang
    assert h["upstream_blocked_seconds"] > 0


def test_waf_jeda_total_dan_bertahan_saat_restart(tmp_path):
    fake = WafMagma()
    with live(tmp_path, fake) as c:
        c.get("/api/v1/gempa")
        fake.waf = True
        c.get("/api/v1/gerakan-tanah")               # kena blokir -> jeda
        n = len(fake.calls)
        for _ in range(3):
            c.get("/api/v1/gunungapi")
            c.get("/api/v1/lokasi-saya", params={"lat": -6.3, "lon": 107.15})
        assert len(fake.calls) == n                  # selama jeda: nol request ke MAGMA
    with live(tmp_path, fake) as c:                  # restart server
        c.get("/api/v1/gunungapi")
        assert c.get("/health").json()["upstream_blocked_seconds"] > 0
    assert len(fake.calls) == n


def test_waf_saat_login_juga_jeda(tmp_path):
    fake = WafMagma()
    fake.waf_login = True
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gunungapi").status_code == 503
        assert c.get("/health").json()["upstream_blocked_seconds"] > 0
        before = len(fake.calls)
        c.get("/api/v1/gempa")
    assert len(fake.calls) == before


def test_penolakan_json_403_tetap_dianggap_token_ditolak(tmp_path):
    from app.magma_client import is_waf_block
    assert is_waf_block(httpx.Response(403, headers={"content-type": "text/html"}, text=WAF_HTML))
    assert not is_waf_block(httpx.Response(403, json={"message": "Forbidden"}))
    assert not is_waf_block(httpx.Response(200, text="ok"))


def test_data_terakhir_tetap_tampil_setelah_restart(tmp_path):
    fake = WafMagma()
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gunungapi").status_code == 200   # data asli tersimpan ke disk
    fake.waf = True
    with live(tmp_path, fake) as c:                            # restart + akses terblokir
        c.app.state.cache._data["gunungapi"].fetched_at -= 10_000
        body = c.get("/api/v1/gunungapi").json()
    assert len(body["data"]) == 69
    assert body["meta"]["is_stale"] is True and body["meta"]["is_sample"] is False


def test_cache_mode_mock_tidak_pernah_dimuat_di_live(tmp_path):
    with mock(tmp_path) as c:
        c.get("/api/v1/gunungapi")                             # cache mock tersimpan
    fake = WafMagma()
    fake.waf_login = True
    with live(tmp_path, fake) as c:
        assert c.get("/api/v1/gunungapi").status_code == 503   # bukan data contoh berlabel resmi


def test_pesan_503_jelas(tmp_path):
    fake = WafMagma()
    fake.waf_login = True
    with live(tmp_path, fake) as c:
        assert "tidak dapat diakses" in c.get("/api/v1/gempa").json()["detail"]
