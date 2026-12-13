package id.siagamagma.ui.events

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.data.Earthquake
import id.siagamagma.data.Envelope
import id.siagamagma.data.Landslide
import id.siagamagma.ui.Loadable
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.AppCard
import id.siagamagma.ui.components.AppTopBar
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.ErrorState
import id.siagamagma.ui.components.ExpandableRow
import id.siagamagma.ui.components.LinkButton
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.SourceFooter
import id.siagamagma.ui.home.titleCase
import id.siagamagma.ui.theme.Level4
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceKm
import id.siagamagma.util.formatKm
import id.siagamagma.util.formatSourceDateTime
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

    Scaffold(
        topBar = { AppTopBar("Kejadian terkini") },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outline) },
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 },
                    text = { Text("Gempa bumi", style = MaterialTheme.typography.labelLarge) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                Tab(selected = tab == 1, onClick = { tab = 1 },
                    text = { Text("Gerakan tanah", style = MaterialTheme.typography.labelLarge) },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (tab == 0) {
                EventList(quakes, onRetry = vm::refreshEvents, header = { QuakeExplainer() }) { q -> QuakeCard(q, location) }
            } else {
                EventList(slides, onRetry = vm::refreshEvents) { l -> LandslideCard(l, location) }
            }
        }
    }
}

@Composable
private fun <T> EventList(
    state: Loadable<Envelope<List<T>>>,
    onRetry: () -> Unit,
    header: (@Composable () -> Unit)? = null,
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
            header?.let { h -> item { h() } }
            if (env.data.isEmpty()) item { Text("Belum ada laporan kejadian.", style = MaterialTheme.typography.bodyMedium) }
            items(env.data) { card(it) }
            item { SourceFooter(env.meta) }
        }
    }
}

/**
 * Nama lokasi dari sumber (mis. "GORONTALOUTARA-GORONTALO") ditampilkan APA ADANYA, tapi diberi titik patah
 * tak terlihat setelah "-" supaya baris terpotong di tanda hubung, bukan di tengah kata ("GORONT / ALO").
 */
internal fun wrapAtHyphen(text: String): String = text.replace("-", "-\u200B")

/** Feed ini kajian geologi PVMBG untuk gempa signifikan, bukan daftar semua gempa secara real time. */
@Composable
private fun QuakeExplainer() {
    Text(
        "Daftar ini berisi kajian geologi PVMBG untuk gempa bumi yang signifikan, jadi tidak muncul setiap hari. " +
            "Untuk info gempa yang baru saja terjadi, pantau kanal resmi BMKG.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun distanceText(user: LatLon?, lat: Double?, lon: Double?, valid: Boolean = true): String? = when {
    !valid -> "Koordinat di sumber tidak valid"
    user != null && lat != null && lon != null -> formatKm(distanceKm(user, LatLon(lat, lon))) + " dari Anda"
    else -> null
}

@Composable
private fun openUrl(): (String) -> Unit {
    val context = LocalContext.current
    return { url -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }
}

@Composable
private fun QuakeCard(q: Earthquake, user: LatLon?) {
    val open = openUrl()
    AppCard {
        Column {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                // Magnitudo dalam warna netral: merah/oranye disisakan untuk status bahaya resmi
                Column(
                    Modifier
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(q.magnitude?.let { String.format(Locale.US, "%.1f", it) } ?: "-",
                        style = MaterialTheme.typography.headlineSmall)
                    Text("Magnitudo", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(wrapAtHyphen(q.nearestCity ?: q.location ?: "Lokasi tidak tersedia"), style = MaterialTheme.typography.titleMedium)
                    Text(
                        listOfNotNull(q.time?.let(::formatSourceDateTime), q.depthKm?.let { "kedalaman ${it.toInt()} km" }).joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    distanceText(user, q.latitude, q.longitude, q.coordinatesInIndonesia)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 2.dp)) {
                        if (q.tsunamiPotential) Tag("Berpotensi tsunami", Level4)
                        q.intensity?.let { Tag("Intensitas $it", MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
            ExpandableRow("Analisis dan rekomendasi") {
                q.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (q.recommendation.isNotEmpty()) {
                    Text("Rekomendasi resmi", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    q.recommendation.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                q.shareUrl?.let { url -> LinkButton("Baca di MAGMA Indonesia", onClick = { open(url) }) }
            }
        }
    }
}

@Composable
private fun LandslideCard(l: Landslide, user: LatLon?) {
    val open = openUrl()
    AppCard {
        Column {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    l.title ?: "Tanggapan gerakan tanah",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(l.district?.let { "Kec. ${titleCase(it)}" }, l.regency?.let(::titleCase), l.province?.let(::titleCase))
                        .joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    listOfNotNull(l.time?.let(::formatSourceDateTime), distanceText(user, l.latitude, l.longitude, l.coordinatesInIndonesia)).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
            ExpandableRow("Ringkasan laporan") {
                l.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                l.vulnerability?.let {
                    Text("Kondisi daerah", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
                Text("Rekomendasi", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                Text(l.recommendation ?: "Masih dievaluasi tim lapangan PVMBG.", style = MaterialTheme.typography.bodyMedium)
                l.reporter?.let {
                    Text("Pelapor: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Tautan "share" dari API gerakan tanah (magma.esdm.go.id/landslide/investigation/...) saat ini
                // membuka halaman 404 di situs MAGMA, jadi tidak ditampilkan. Isi laporannya sudah tampil di atas.
            }
        }
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Box(
        Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
    }
}
