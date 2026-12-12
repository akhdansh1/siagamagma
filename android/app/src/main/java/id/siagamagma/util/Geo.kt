package id.siagamagma.util

import id.siagamagma.data.Volcano
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLon(val lat: Double, val lon: Double)

/** Jarak garis lurus (haversine) dalam km. */
fun distanceKm(a: LatLon, b: LatLon): Double {
    val r = 6371.0
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLon = Math.toRadians(b.lon - a.lon)
    val h = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * atan2(sqrt(h), sqrt(1 - h))
}

fun Volcano.position(): LatLon? =
    if (latitude != null && longitude != null) LatLon(latitude, longitude) else null

fun Volcano.distanceFrom(user: LatLon?): Double? {
    val p = position() ?: return null
    return user?.let { distanceKm(it, p) }
}

fun formatKm(km: Double): String =
    if (km < 10) String.format(Locale("id", "ID"), "%.1f km", km) else "${km.roundToInt()} km"

private val ID_FORMAT = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm z", Locale("id", "ID"))

/** "2026-12-10T07:12:00Z" -> "10 Des 2026, 14:12 WIB". Kalau gagal, tampilkan teks aslinya. */
fun formatIsoLocal(iso: String): String = runCatching {
    OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault()).format(ID_FORMAT)
}.getOrDefault(iso)

private val ID_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))

/** "2026-12-10" -> "10 Des 2026". Kalau formatnya lain, tampilkan teks aslinya. */
fun formatDateId(raw: String): String = runCatching {
    java.time.LocalDate.parse(raw.take(10)).format(ID_DATE)
}.getOrDefault(raw)

private val ID_DATETIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", Locale("id", "ID"))

/**
 * "2026-11-22 14:54:39 WIB" -> "22 Nov 2026, 14.54 WIB".
 * Zona waktu dari sumber dipertahankan apa adanya; kalau format tak dikenal, tampilkan teks asli.
 */
fun formatSourceDateTime(raw: String): String = runCatching {
    val parts = raw.trim().split(" ")
    val dt = java.time.LocalDateTime.parse("${parts[0]}T${parts[1]}")
    val zone = parts.drop(2).joinToString(" ")
    (dt.format(ID_DATETIME) + if (zone.isNotBlank()) " $zone" else "")
}.getOrDefault(raw)
