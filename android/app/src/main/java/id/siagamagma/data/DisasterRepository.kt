package id.siagamagma.data

import retrofit2.HttpException
import java.io.IOException

class DisasterRepository(private val api: SiagaApi) {

    suspend fun volcanoes() = call { api.volcanoes() }
    suspend fun volcano(code: String) = call { api.volcano(code) }
    suspend fun earthquakes() = call { api.earthquakes() }
    suspend fun landslides() = call { api.landslides() }
    suspend fun locationRisk(lat: Double, lon: Double) = call { api.locationRisk(lat, lon) }

    private suspend fun <T> call(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: HttpException) {
        Result.failure(Exception(
            when (e.code()) {
                404 -> "Data tidak ditemukan."
                422 -> "Lokasi di luar wilayah Indonesia."
                429 -> "Terlalu banyak permintaan. Coba lagi sebentar."
                503 -> "Sumber data MAGMA sedang tidak dapat diakses. Data akan tampil kembali begitu akses pulih."
                else -> "Server mengembalikan kesalahan (${e.code()})."
            }
        ))
    } catch (e: IOException) {
        Result.failure(Exception("Tidak dapat terhubung ke server. Periksa koneksi internet."))
    } catch (e: Exception) {
        Result.failure(Exception("Terjadi kesalahan saat memuat data."))
    }
}
