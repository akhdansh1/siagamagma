"""DATA CONTOH untuk pengembangan & demo UI sebelum akses API MAGMA tersedia.

BUKAN data resmi. Status di bawah sengaja contoh dan TIDAK mencerminkan kondisi sebenarnya.
Setiap respons dari mode ini ditandai meta.is_sample = true dan app menampilkan banner "DATA CONTOH".
Jangan pernah dipakai untuk demo penjurian: set MAGMA_MODE=live.
"""

SAMPLE_VOLCANOES = [
    {"code": "MER", "nama": "Merapi", "status": "Level III (Siaga)", "provinsi": "Jawa Tengah / DI Yogyakarta",
     "latitude": -7.540, "longitude": 110.446, "tanggal": "2026-12-10 06:00 WIB",
     "rekomendasi": ["CONTOH: Tidak melakukan aktivitas di radius bahaya yang ditetapkan.",
                     "CONTOH: Masyarakat mewaspadai bahaya lahar saat hujan."]},
    {"code": "SMR", "nama": "Semeru", "status": "Level II (Waspada)", "provinsi": "Jawa Timur",
     "latitude": -8.108, "longitude": 112.922, "tanggal": "2026-12-10 06:00 WIB",
     "rekomendasi": ["CONTOH: Tidak beraktivitas di sektor tenggara sepanjang Besuk Kobokan."]},
    {"code": "BRO", "nama": "Bromo", "status": "Level II (Waspada)", "provinsi": "Jawa Timur",
     "latitude": -7.942, "longitude": 112.950, "tanggal": "2026-12-10 06:00 WIB",
     "rekomendasi": ["CONTOH: Tidak memasuki radius 1 km dari kawah."]},
    {"code": "TPR", "nama": "Tangkuban Parahu", "status": "Level I (Normal)", "provinsi": "Jawa Barat",
     "latitude": -6.770, "longitude": 107.600, "tanggal": "2026-12-10 06:00 WIB",
     "rekomendasi": ["CONTOH: Tidak turun ke dasar kawah."]},
    {"code": "PAP", "nama": "Papandayan", "status": "Level I (Normal)", "provinsi": "Jawa Barat",
     "latitude": -7.320, "longitude": 107.730, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "GED", "nama": "Gede", "status": "Level I (Normal)", "provinsi": "Jawa Barat",
     "latitude": -6.780, "longitude": 106.980, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "KLD", "nama": "Kelud", "status": "Level I (Normal)", "provinsi": "Jawa Timur",
     "latitude": -7.930, "longitude": 112.308, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "AGU", "nama": "Agung", "status": "Level I (Normal)", "provinsi": "Bali",
     "latitude": -8.343, "longitude": 115.508, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "LWK", "nama": "Lewotobi Laki-laki", "status": "Level IV (Awas)", "provinsi": "Nusa Tenggara Timur",
     "latitude": -8.542, "longitude": 122.775, "tanggal": "2026-12-10 06:00 WIB",
     "rekomendasi": ["CONTOH: Masyarakat tidak melakukan aktivitas dalam radius bahaya.",
                     "CONTOH: Mengikuti arahan pemerintah daerah."]},
    {"code": "ILW", "nama": "Ili Lewotolok", "status": "Level II (Waspada)", "provinsi": "Nusa Tenggara Timur",
     "latitude": -8.272, "longitude": 123.505, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "MAR", "nama": "Marapi", "status": "Level II (Waspada)", "provinsi": "Sumatera Barat",
     "latitude": -0.381, "longitude": 100.473, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "SIN", "nama": "Sinabung", "status": "Level II (Waspada)", "provinsi": "Sumatera Utara",
     "latitude": 3.170, "longitude": 98.392, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "IBU", "nama": "Ibu", "status": "Level III (Siaga)", "provinsi": "Maluku Utara",
     "latitude": 1.488, "longitude": 127.630, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
    {"code": "LOK", "nama": "Lokon", "status": "Level II (Waspada)", "provinsi": "Sulawesi Utara",
     "latitude": 1.358, "longitude": 124.792, "tanggal": "2026-12-10 06:00 WIB", "rekomendasi": []},
]

SAMPLE_EARTHQUAKES = [
    {"id": "Q1", "waktu": "2026-12-10 05:12 WIB", "magnitudo": 4.8, "kedalaman": 10,
     "latitude": -7.10, "longitude": 106.90, "lokasi": "CONTOH: Selatan Jawa Barat",
     "keterangan": "CONTOH data gempa untuk pengembangan."},
    {"id": "Q2", "waktu": "2026-12-09 22:40 WIB", "magnitudo": 5.3, "kedalaman": 35,
     "latitude": -8.60, "longitude": 116.10, "lokasi": "CONTOH: Lombok",
     "keterangan": "CONTOH data gempa untuk pengembangan."},
    {"id": "Q3", "waktu": "2026-12-09 14:03 WIB", "magnitudo": 3.9, "kedalaman": 12,
     "latitude": 1.20, "longitude": 124.80, "lokasi": "CONTOH: Minahasa",
     "keterangan": "CONTOH data gempa untuk pengembangan."},
]

SAMPLE_LANDSLIDES = [
    {"id": "L1", "tanggal": "2026-12-09", "lokasi": "CONTOH: Kec. Cisarua, Kab. Bandung Barat",
     "provinsi": "Jawa Barat", "latitude": -6.82, "longitude": 107.55,
     "keterangan": "CONTOH data gerakan tanah untuk pengembangan.",
     "rekomendasi": ["CONTOH: Waspadai retakan tanah saat hujan deras."]},
    {"id": "L2", "tanggal": "2026-12-08", "lokasi": "CONTOH: Kec. Banjarmangu, Kab. Banjarnegara",
     "provinsi": "Jawa Tengah", "latitude": -7.32, "longitude": 109.69,
     "keterangan": "CONTOH data gerakan tanah untuk pengembangan.", "rekomendasi": []},
]
