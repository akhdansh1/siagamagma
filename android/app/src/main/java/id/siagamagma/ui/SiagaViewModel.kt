package id.siagamagma.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.siagamagma.SiagaApp
import id.siagamagma.data.Earthquake
import id.siagamagma.data.Envelope
import id.siagamagma.data.Landslide
import id.siagamagma.data.LocationRisk
import id.siagamagma.data.UserSettings
import id.siagamagma.data.Volcano
import id.siagamagma.data.VolcanoDetail
import id.siagamagma.location.LocationHelper
import id.siagamagma.util.LatLon
import id.siagamagma.work.Notifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Loadable<T>(val loading: Boolean = false, val value: T? = null, val error: String? = null)

class SiagaViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as SiagaApp).container
    private val repo = container.repository
    private val store = container.settings

    private val _volcanoes = MutableStateFlow(Loadable<Envelope<List<Volcano>>>())
    val volcanoes: StateFlow<Loadable<Envelope<List<Volcano>>>> = _volcanoes.asStateFlow()

    private val _earthquakes = MutableStateFlow(Loadable<Envelope<List<Earthquake>>>())
    val earthquakes: StateFlow<Loadable<Envelope<List<Earthquake>>>> = _earthquakes.asStateFlow()

    private val _landslides = MutableStateFlow(Loadable<Envelope<List<Landslide>>>())
    val landslides: StateFlow<Loadable<Envelope<List<Landslide>>>> = _landslides.asStateFlow()

    private val _detail = MutableStateFlow<Map<String, Loadable<Envelope<VolcanoDetail>>>>(emptyMap())
    val detail: StateFlow<Map<String, Loadable<Envelope<VolcanoDetail>>>> = _detail.asStateFlow()

    private val _risk = MutableStateFlow(Loadable<Envelope<LocationRisk>>())
    val risk: StateFlow<Loadable<Envelope<LocationRisk>>> = _risk.asStateFlow()

    private val _location = MutableStateFlow<LatLon?>(null)
    val location: StateFlow<LatLon?> = _location.asStateFlow()

    private val _locating = MutableStateFlow(false)
    val locating: StateFlow<Boolean> = _locating.asStateFlow()

    private val _locationError = MutableStateFlow<String?>(null)
    val locationError: StateFlow<String?> = _locationError.asStateFlow()

    val settings: StateFlow<UserSettings> =
        store.settings.stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    init {
        viewModelScope.launch {
            val s = store.current()
            if (s.lastLat != null && s.lastLon != null) {
                _location.value = LatLon(s.lastLat, s.lastLon)
                refreshRisk()
            }
        }
        refreshVolcanoes()
        // Diambil di awal supaya tab Kejadian langsung berisi saat dibuka (tidak menunggu spinner)
        refreshEvents()
    }

    fun refreshVolcanoes() = viewModelScope.launch {
        _volcanoes.update { it.copy(loading = true, error = null) }
        repo.volcanoes()
            .onSuccess { env -> _volcanoes.value = Loadable(value = env) }
            .onFailure { e -> _volcanoes.update { it.copy(loading = false, error = e.message) } }
    }

    fun refreshEvents() {
        viewModelScope.launch {
            _earthquakes.update { it.copy(loading = true, error = null) }
            repo.earthquakes()
                .onSuccess { _earthquakes.value = Loadable(value = it) }
                .onFailure { e -> _earthquakes.update { it.copy(loading = false, error = e.message) } }
        }
        viewModelScope.launch {
            _landslides.update { it.copy(loading = true, error = null) }
            repo.landslides()
                .onSuccess { _landslides.value = Loadable(value = it) }
                .onFailure { e -> _landslides.update { it.copy(loading = false, error = e.message) } }
        }
    }

    fun locate() = viewModelScope.launch {
        _locating.value = true
        _locationError.value = null
        val loc = LocationHelper.currentLocation(getApplication())
        if (loc != null) {
            _location.value = LatLon(loc.latitude, loc.longitude)
            store.setLocation(loc.latitude, loc.longitude)
            refreshRisk()
        } else {
            _locationError.value = "Lokasi belum didapat. Pastikan GPS/lokasi HP aktif lalu coba lagi."
        }
        _locating.value = false
    }

    fun findVolcano(code: String): Volcano? = _volcanoes.value.value?.data?.firstOrNull { it.code == code }

    fun loadDetail(code: String) = viewModelScope.launch {
        _detail.update { it + (code to (it[code] ?: Loadable()).copy(loading = true, error = null)) }
        repo.volcano(code)
            .onSuccess { env -> _detail.update { it + (code to Loadable(value = env)) } }
            .onFailure { e -> _detail.update { it + (code to (it[code] ?: Loadable()).copy(loading = false, error = e.message)) } }
    }

    fun refreshRisk() = viewModelScope.launch {
        val loc = _location.value ?: return@launch
        _risk.update { it.copy(loading = true, error = null) }
        repo.locationRisk(loc.lat, loc.lon)
            .onSuccess { _risk.value = Loadable(value = it) }
            .onFailure { e -> _risk.update { it.copy(loading = false, error = e.message) } }
    }

    fun setNotifications(enabled: Boolean) = viewModelScope.launch { store.setNotifications(enabled) }

    fun setRadius(km: Int) = viewModelScope.launch { store.setRadius(km) }

    fun sendTestNotification() {
        Notifier.show(
            getApplication(), id = 1,
            title = "Uji notifikasi SiagaMagma",
            body = "Notifikasi berfungsi. Pemberitahuan sungguhan hanya dikirim saat status resmi gunung api " +
                "di sekitar Anda berubah. Aplikasi ini bukan kanal peringatan resmi PVMBG.",
        )
    }
}
