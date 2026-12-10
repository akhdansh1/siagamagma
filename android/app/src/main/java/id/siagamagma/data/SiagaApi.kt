package id.siagamagma.data

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Backend SiagaMagma. App TIDAK pernah memanggil API MAGMA langsung (Ketentuan Teknis 2.6). */
interface SiagaApi {
    @GET("api/v1/gunungapi")
    suspend fun volcanoes(): Envelope<List<Volcano>>

    @GET("api/v1/gunungapi/{code}")
    suspend fun volcano(@Path("code") code: String): Envelope<VolcanoDetail>

    @GET("api/v1/gempa")
    suspend fun earthquakes(): Envelope<List<Earthquake>>

    @GET("api/v1/gerakan-tanah")
    suspend fun landslides(): Envelope<List<Landslide>>

    @GET("api/v1/lokasi-saya")
    suspend fun locationRisk(@Query("lat") lat: Double, @Query("lon") lon: Double): Envelope<LocationRisk>
}
