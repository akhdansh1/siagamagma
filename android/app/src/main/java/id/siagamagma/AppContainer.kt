package id.siagamagma

import android.content.Context
import id.siagamagma.data.DisasterRepository
import id.siagamagma.data.SettingsStore
import id.siagamagma.data.SiagaApi
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/** Dependency sederhana tanpa framework DI. */
@OptIn(ExperimentalSerializationApi::class)
class AppContainer(context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val api: SiagaApi = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(http)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(SiagaApi::class.java)

    val repository = DisasterRepository(api)
    val settings = SettingsStore(context.applicationContext)
}
