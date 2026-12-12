package id.siagamagma

import id.siagamagma.ui.components.staleNoticeText
import id.siagamagma.ui.events.wrapAtHyphen
import org.junit.Assert.assertEquals
import org.junit.Test

class TextFormatTest {
    @Test fun bannerKedaluwarsaTandaBacanyaRapi() {
        assertEquals(
            "Data belum diperbarui. Data cache sudah kedaluwarsa. Terakhir diambil 12 Des 2026, 08.02 WIB.",
            staleNoticeText("Data cache sudah kedaluwarsa", "12 Des 2026, 08.02 WIB"),
        )
        assertEquals(
            "Data belum diperbarui. Terakhir diambil 12 Des 2026, 08.02 WIB.",
            staleNoticeText(null, "12 Des 2026, 08.02 WIB"),
        )
        assertEquals(
            "Data belum diperbarui. Gagal. Terakhir diambil x.",
            staleNoticeText("Gagal.", "x"),
        )
    }

    @Test fun namaLokasiTidakDiubahHanyaDiberiTitikPatah() {
        val out = wrapAtHyphen("127 km BaratLaut GORONTALOUTARA-GORONTALO")
        assertEquals("127 km BaratLaut GORONTALOUTARA-GORONTALO", out.replace("​", ""))
        assertEquals("GORONTALOUTARA-​GORONTALO", out.substringAfter("BaratLaut "))
    }
}
