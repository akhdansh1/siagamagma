"""Daftar endpoint MAGMA yang boleh diakses aplikasi (dipakai saat MAGMA_MODE=live).

PENTING (Ketentuan Teknis 5.1): hanya isi endpoint yang tercantum di dokumentasi API resmi.
Semua path di bawah masih PLACEHOLDER. Ganti setelah technical briefing 10 Des.

"list"   = path untuk daftar data.
"detail" = path untuk satu item, {code} diganti kode dari app. Isi None kalau tidak ada;
           backend akan mencari item dari hasil "list".
"""

ENDPOINTS: dict[str, dict[str, str | None]] = {
    "gunungapi": {
        "list": "/TODO/gunungapi/status",
        "detail": None,
    },
    "gempa": {
        "list": "/TODO/gempa/terkini",
        "detail": None,
    },
    "gerakan-tanah": {
        "list": "/TODO/gerakan-tanah/terkini",
        "detail": None,
    },
}
