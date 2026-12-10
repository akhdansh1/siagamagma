package id.siagamagma.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore("siaga_settings")

data class UserSettings(
    val notificationsEnabled: Boolean = false,
    val radiusKm: Int = 100,
    val lastLat: Double? = null,
    val lastLon: Double? = null,
)

class SettingsStore(private val context: Context) {
    private object K {
        val NOTIF = booleanPreferencesKey("notif_enabled")
        val RADIUS = intPreferencesKey("radius_km")
        val LAT = doublePreferencesKey("last_lat")
        val LON = doublePreferencesKey("last_lon")
        val LEVELS = stringPreferencesKey("known_statuses")
    }

    val settings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            notificationsEnabled = p[K.NOTIF] ?: false,
            radiusKm = p[K.RADIUS] ?: 100,
            lastLat = p[K.LAT],
            lastLon = p[K.LON],
        )
    }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setNotifications(enabled: Boolean) = context.dataStore.edit { it[K.NOTIF] = enabled }
    suspend fun setRadius(km: Int) = context.dataStore.edit { it[K.RADIUS] = km }
    suspend fun setLocation(lat: Double, lon: Double) = context.dataStore.edit {
        it[K.LAT] = lat
        it[K.LON] = lon
    }

    /** Status terakhir yang sudah diketahui per kode gunung api (untuk mendeteksi perubahan). */
    suspend fun knownStatuses(): Map<String, String> {
        val raw = context.dataStore.data.first()[K.LEVELS] ?: return emptyMap()
        return runCatching { Json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun saveKnownStatuses(map: Map<String, String>) = context.dataStore.edit {
        it[K.LEVELS] = Json.encodeToString(map)
    }
}
