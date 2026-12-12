package id.siagamagma

import id.siagamagma.data.Earthquake
import id.siagamagma.data.Envelope
import id.siagamagma.data.Landslide
import id.siagamagma.data.LocationRisk
import id.siagamagma.data.Volcano
import id.siagamagma.data.VolcanoDetail
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceKm
import id.siagamagma.util.formatIsoLocal
import id.siagamagma.util.formatSourceDateTime
import id.siagamagma.util.formatDateId
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kontrak JSON backend <-> app. Fixture dihasilkan dari backend asli (mode mock = contoh resmi dokumentasi). */
class ContractTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private fun res(name: String) = javaClass.classLoader!!.getResource("$name.json")!!.readText()

    @Test fun volcanoList() {
        val env = json.decodeFromString<Envelope<List<Volcano>>>(res("volcanoes"))
        assertEquals(69, env.data.size)
        assertTrue(env.meta.isSample)
        val kra = env.data.first { it.code == "KRA" }
        assertEquals("Level III (Siaga)", kra.status)
        assertEquals(3, kra.level)
    }

    @Test fun volcanoDetailWithReport() {
        val env = json.decodeFromString<Envelope<VolcanoDetail>>(res("volcano"))
        val r = env.data.report
        assertNotNull(r)
        assertEquals(5, r!!.recommendation.size)
        assertTrue(r.weather!!.contains("°C"))
    }

    @Test fun events() {
        val q = json.decodeFromString<Envelope<List<Earthquake>>>(res("earthquakes")).data.first()
        assertEquals(5.5, q.magnitude!!, 0.001)
        assertTrue(q.recommendation.isNotEmpty())
        val l = json.decodeFromString<Envelope<List<Landslide>>>(res("landslides")).data
        assertEquals(3, l.size)
    }

    @Test fun locationRisk() {
        val r = json.decodeFromString<Envelope<LocationRisk>>(res("location")).data
        assertEquals(3, r.volcano!!.krbLevel)
        assertEquals("Tinggi", r.groundMovement!!.level)
        assertNull(r.tsunami)
    }

    @Test fun haversineJakartaBandung() {
        val d = distanceKm(LatLon(-6.2, 106.816), LatLon(-6.917, 107.619))
        assertTrue(d in 110.0..125.0)
    }

    @Test fun fetchedAtParsed() {
        val env = json.decodeFromString<Envelope<VolcanoDetail>>(res("volcano"))
        assertTrue(formatIsoLocal(env.meta.fetchedAt) != env.meta.fetchedAt)
    }

    @Test fun sourceDateTimeFormatted() {
        assertEquals("22 Nov 2026, 14.54 WIB", formatSourceDateTime("2026-11-22 14:54:39 WIB"))
        assertEquals("teks aneh", formatSourceDateTime("teks aneh"))
        assertEquals("10 Des 2026", formatDateId("2026-12-10"))
    }
}
