package id.siagamagma

import id.siagamagma.data.Earthquake
import id.siagamagma.data.Envelope
import id.siagamagma.data.Landslide
import id.siagamagma.data.Volcano
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceKm
import id.siagamagma.util.formatIsoLocal
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kontrak JSON backend <-> app. Fixture dihasilkan dari backend asli (mode mock). */
class ContractTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
    private fun res(name: String) = javaClass.classLoader!!.getResource("$name.json")!!.readText()

    @Test fun volcanoList() {
        val env = json.decodeFromString<Envelope<List<Volcano>>>(res("volcanoes"))
        assertTrue(env.data.size > 5)
        assertTrue(env.meta.isSample)
        assertTrue(env.data.all { it.level in 1..4 })
    }

    @Test fun volcanoDetail() {
        val env = json.decodeFromString<Envelope<Volcano>>(res("volcano"))
        assertEquals("Level III (Siaga)", env.data.status)
        assertEquals(2, env.data.recommendation.size)
    }

    @Test fun events() {
        assertTrue(json.decodeFromString<Envelope<List<Earthquake>>>(res("earthquakes")).data.isNotEmpty())
        assertTrue(json.decodeFromString<Envelope<List<Landslide>>>(res("landslides")).data.isNotEmpty())
    }

    @Test fun haversineJakartaBandung() {
        val d = distanceKm(LatLon(-6.2, 106.816), LatLon(-6.917, 107.619))
        assertTrue(d in 110.0..125.0)
    }

    @Test fun fetchedAtParsed() {
        val env = json.decodeFromString<Envelope<Volcano>>(res("volcano"))
        assertTrue(formatIsoLocal(env.meta.fetchedAt) != env.meta.fetchedAt)
    }
}
