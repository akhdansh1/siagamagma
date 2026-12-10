package id.siagamagma.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Atribusi yang menyertai setiap data dari backend (Ketentuan Teknis 8.1). */
@Serializable
data class Meta(
    val source: String,
    @SerialName("source_url") val sourceUrl: String,
    val disclaimer: String,
    @SerialName("fetched_at") val fetchedAt: String,
    @SerialName("is_stale") val isStale: Boolean,
    @SerialName("stale_reason") val staleReason: String? = null,
    @SerialName("from_cache") val fromCache: Boolean = false,
    @SerialName("is_sample") val isSample: Boolean = false,
)

@Serializable
data class Envelope<T>(val data: T, val meta: Meta)

@Serializable
data class Volcano(
    val code: String,
    val name: String,
    /** 1–4 dari MAGMA (ga_status). */
    val level: Int? = null,
    /** Label resmi dari MAGMA, mis. "Level II (Waspada)". Ditampilkan apa adanya. */
    val status: String,
    @SerialName("level_since") val levelSince: String? = null,
    val timezone: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("elevation_m") val elevationM: Double? = null,
    val regency: String? = null,
    val province: String? = null,
    @SerialName("has_vona") val hasVona: Boolean = false,
)

/** Laporan aktivitas gunung api (VAR) terbaru, verbatim dari MAGMA. */
@Serializable
data class VolcanoReport(
    @SerialName("notice_number") val noticeNumber: String? = null,
    val date: String? = null,
    val author: String? = null,
    val visual: String? = null,
    @SerialName("visual_other") val visualOther: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    val weather: String? = null,
    val seismicity: List<String> = emptyList(),
    val recommendation: List<String> = emptyList(),
    @SerialName("share_url") val shareUrl: String? = null,
    @SerialName("share_description") val shareDescription: String? = null,
)

@Serializable
data class VolcanoDetail(val volcano: Volcano, val report: VolcanoReport? = null)

@Serializable
data class Earthquake(
    val id: String,
    /** false = koordinat dari sumber berada di luar Indonesia (kemungkinan salah input); jangan dipetakan. */
    @SerialName("coordinates_in_indonesia") val coordinatesInIndonesia: Boolean = true,
    val title: String? = null,
    val time: String? = null,
    val magnitude: Double? = null,
    @SerialName("depth_km") val depthKm: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val location: String? = null,
    @SerialName("nearest_city") val nearestCity: String? = null,
    val intensity: String? = null,
    @SerialName("tsunami_potential") val tsunamiPotential: Boolean = false,
    val description: String? = null,
    val recommendation: List<String> = emptyList(),
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("share_url") val shareUrl: String? = null,
)

@Serializable
data class Landslide(
    val id: String,
    /** false = koordinat dari sumber berada di luar Indonesia (kemungkinan salah input); jangan dipetakan. */
    @SerialName("coordinates_in_indonesia") val coordinatesInIndonesia: Boolean = true,
    val title: String? = null,
    val time: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val village: String? = null,
    val district: String? = null,
    val regency: String? = null,
    val province: String? = null,
    val description: String? = null,
    val vulnerability: String? = null,
    /** null = masih dievaluasi tim lapangan PVMBG. */
    val recommendation: String? = null,
    val reporter: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("share_url") val shareUrl: String? = null,
)

@Serializable
data class VolcanoZone(
    @SerialName("volcano_name") val volcanoName: String? = null,
    /** KRB 1–3, makin tinggi makin berbahaya. */
    @SerialName("krb_level") val krbLevel: Int? = null,
    val remark: String? = null,
)

/** Overlay pemodelan, BUKAN Kawasan Rawan Bencana. Hanya remark yang ditampilkan. */
@Serializable
data class VolcanoAdvisory(
    @SerialName("volcano_name") val volcanoName: String? = null,
    val remark: String? = null,
)

@Serializable
data class GroundMovementZone(val level: String? = null, val description: String? = null, val area: String? = null)

@Serializable
data class EarthquakeZone(
    @SerialName("class_name") val className: String? = null,
    val description: String? = null,
)

@Serializable
data class TsunamiZone(
    val level: String? = null,
    val area: String? = null,
    @SerialName("map_year") val mapYear: String? = null,
)

@Serializable
data class LocationRisk(
    val province: String? = null,
    val regency: String? = null,
    val volcano: VolcanoZone? = null,
    @SerialName("volcano_advisory") val volcanoAdvisory: VolcanoAdvisory? = null,
    @SerialName("ground_movement") val groundMovement: GroundMovementZone? = null,
    val earthquake: EarthquakeZone? = null,
    val tsunami: TsunamiZone? = null,
)
