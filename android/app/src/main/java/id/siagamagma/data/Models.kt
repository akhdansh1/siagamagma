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
    /** Teks status resmi dari MAGMA, ditampilkan apa adanya. */
    val status: String,
    /** 1–4, diturunkan dari teks status resmi. Hanya untuk warna. */
    val level: Int? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val province: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val recommendation: List<String> = emptyList(),
    @SerialName("source_url") val sourceUrl: String? = null,
)

@Serializable
data class Earthquake(
    val id: String,
    val time: String? = null,
    val magnitude: Double? = null,
    @SerialName("depth_km") val depthKm: Double? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val location: String? = null,
    val description: String? = null,
    @SerialName("source_url") val sourceUrl: String? = null,
)

@Serializable
data class Landslide(
    val id: String,
    val time: String? = null,
    val location: String? = null,
    val province: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val description: String? = null,
    val recommendation: List<String> = emptyList(),
    @SerialName("source_url") val sourceUrl: String? = null,
)
