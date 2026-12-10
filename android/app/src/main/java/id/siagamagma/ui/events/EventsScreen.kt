package id.siagamagma.ui.events

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import id.siagamagma.ui.theme.Level4
import id.siagamagma.ui.theme.Stone
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.data.Earthquake
import id.siagamagma.data.Envelope
import id.siagamagma.data.Landslide
import id.siagamagma.ui.Loadable
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.ErrorState
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.OutlinedCard
import id.siagamagma.ui.components.SourceFooter
import id.siagamagma.ui.theme.Ash
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.ui.theme.Lava
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceKm
import id.siagamagma.util.formatKm
import java.util.Locale

@Composable
fun EventsScreen(vm: SiagaViewModel) {
    val quakes by vm.earthquakes.collectAsStateWithLifecycle()
    val slides by vm.landslides.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        if (quakes.value == null && !quakes.loading) vm.refreshEvents()
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(Basalt).padding(16.dp)) {
            Text("Kejadian Terkini", style = MaterialTheme.typography.headlineMedium, color = Ash)
        }
        TabRow(selectedTabIndex = tab, containerColor = Basalt, contentColor = Ash) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Gempa bumi") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Gerakan tanah") })
        }
        if (tab == 0) {
            EventList(quakes, onRetry = vm::refreshEvents) { q -> QuakeCard(q, location) }
        } else {
            EventList(slides, onRetry = vm::refreshEvents) { l -> LandslideCard(l, location) }
        }
    }
}

@Composable
private fun <T> EventList(
    state: Loadable<Envelope<List<T>>>,
    onRetry: () -> Unit,
    card: @Composable (T) -> Unit,
) {
    val env = state.value
    when {
        state.loading && env == null -> LoadingState()
        state.error != null && env == null -> ErrorState(state.error, onRetry)
        env != null -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { DataNotice(env.meta) }
            if (env.data.isEmpty()) item { Text("Belum ada data kejadian.", style = MaterialTheme.typography.bodyMedium) }
            items(env.data) { card(it) }
            item { SourceFooter(env.meta) }
        }
    }
}

private fun distanceText(user: LatLon?, lat: Double?, lon: Double?, valid: Boolean = true): String? = when {
    !valid -> "Koordinat pada sumber tidak valid, jarak tidak dihitung"
    user != null && lat != null && lon != null -> formatKm(distanceKm(user, LatLon(lat, lon))) + " dari Anda"
    else -> null
}

@Composable
private fun OpenSourceButton(url: String?) {
    val context = LocalContext.current
    if (url == null) return
    TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }) {
        Text("Baca lengkap di MAGMA")
    }
}

@Composable
private fun QuakeCard(q: Earthquake, user: LatLon?) {
    var expanded by rememberSaveable(q.id) { mutableStateOf(false) }
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Lava.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(q.magnitude?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                        style = MaterialTheme.typography.headlineSmall, color = Lava)
                    Text("M", style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(q.nearestCity ?: q.location ?: "Lokasi tidak tersedia", style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(q.time, q.depthKm?.let { "kedalaman ${it.toInt()} km" }).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    distanceText(user, q.latitude, q.longitude, q.coordinatesInIndonesia)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (q.tsunamiPotential) Tag("Berpotensi tsunami", Level4)
                        q.intensity?.let { Tag("Intensitas $it", Stone) }
                    }
                }
            }
            q.title?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            if (expanded) {
                q.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (q.recommendation.isNotEmpty()) {
                    Text("Rekomendasi resmi", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
                    q.recommendation.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
            Row {
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Tutup" else "Analisis & rekomendasi") }
                OpenSourceButton(q.shareUrl)
            }
        }
    }
}

@Composable
private fun LandslideCard(l: Landslide, user: LatLon?) {
    OutlinedCard {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(l.title ?: "Tanggapan gerakan tanah", style = MaterialTheme.typography.titleMedium)
            Text(
                listOfNotNull(l.village, l.district, l.regency, l.province).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                listOfNotNull(l.time, distanceText(user, l.latitude, l.longitude, l.coordinatesInIndonesia)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
            )
            l.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            l.vulnerability?.let {
                Text("Kondisi daerah", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            Text("Rekomendasi", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
            Text(
                l.recommendation ?: "Masih dievaluasi tim lapangan PVMBG.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OpenSourceButton(l.shareUrl)
        }
    }
}

@Composable
private fun Tag(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}
