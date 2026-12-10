"""Endpoint API MAGMA yang dipakai aplikasi — HANYA yang tercantum di dokumentasi resmi (Ketentuan Teknis 5.1).

Sumber: MAGMA - OPEN API v2 (Public), https://documenter.getpostman.com/view/8106830/2sBY4Mu1rW
Path relatif terhadap MAGMA_BASE_URL (https://vsi.esdm.go.id/data/api).
"""

# Butuh Bearer token
VOLCANO_LIST = "/v2/volcano/list"                # Daftar Gunung Api Aktif (array polos)
VOLCANO_STATUS = "/v2/volcano/list/status"       # Tingkat Aktivitas Gunung Api (label resmi per level)
VOLCANO_VAR = "/v2/volcano/var/{code}"           # Laporan Aktivitas per Gunung Api (terbaru dulu)
EARTHQUAKE_LIST = "/v2/earthquake-tsunami"       # Daftar Kajian Gempa Bumi
GROUND_MOVEMENT_LIST = "/v2/ground-movement"     # Daftar Tanggapan Gerakan Tanah

# Publik, tanpa token
MY_LOCATION = "/public/geohazard/my-location"    # Geohazard Location Awareness (point-in-polygon)
