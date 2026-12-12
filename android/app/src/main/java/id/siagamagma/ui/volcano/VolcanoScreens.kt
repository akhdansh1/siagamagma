package id.siagamagma.ui.volcano

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.data.Volcano
import id.siagamagma.data.VolcanoReport
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.AppCard
import id.siagamagma.ui.components.AppTopBar
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.ErrorState
import id.siagamagma.ui.components.ExpandableRow
import id.siagamagma.ui.components.LevelBadge
import id.siagamagma.ui.components.LevelDot
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.PhotoViewerDialog
import id.siagamagma.ui.components.SectionHeader
import id.siagamagma.ui.components.SourceFooter
import id.siagamagma.ui.components.StatusPanel
import id.siagamagma.ui.home.titleCase
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.ui.theme.levelInk
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceFrom
import id.siagamagma.util.formatDateId
import id.siagamagma.util.formatKm

private val LEVEL_NAMES = mapOf(4 to "Awas", 3 to "Siaga", 2 to "Waspada", 1 to "Normal")

/** Baris gunung api: strip warna level di kiri supaya status terbaca sekilas saat menggulir. */
@Composable
fun VolcanoRow(v: Volcano, user: LatLon?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier, onClick = onClick) {
        Row(Modifier.height(IntrinsicSize.Min).heightIn(min = 72.dp)) {
            Box(Modifier.width(5.dp).fillMaxHeight().background(levelColor(v.level)))
            Row(
                Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(v.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(v.province?.let(::titleCase), v.distanceFrom(user)?.let { "${formatKm(it)} dari Anda" })
                            .joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                LevelBadge(v.status, v.level)
            }
        }
    }
}

@Composable
fun VolcanoListScreen(vm: SiagaViewModel, onOpen: (String) -> Unit, initialLevel: Int? = null) {
    val state by vm.volcanoes.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var levelFilter by rememberSaveable(initialLevel) { mutableStateOf(initialLevel) }

    val env = state.value
    val all = env?.data.orEmpty()
    val list = all
        .filter { levelFilter == null || it.level == levelFilter }
        .filter { query.isBlank() || it.name.contains(query, true) || (it.province?.contains(query, true) == true) }
        .sortedWith(compareByDescending<Volcano> { it.level ?: 0 }.thenBy { it.name })

    Scaffold(
        topBar = { AppTopBar("Gunung api") },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(50) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, "Hapus pencarian") }
                },
                placeholder = { Text("Cari nama gunung atau provinsi") },
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(selected = levelFilter == null, onClick = { levelFilter = null },
                        label = { Text("Semua (${all.size})") })
                }
                items((4 downTo 1).toList()) { lvl ->
                    val n = all.count { it.level == lvl }
                    FilterChip(
                        selected = levelFilter == lvl,
                        onClick = { levelFilter = if (levelFilter == lvl) null else lvl },
                        label = { Text("${LEVEL_NAMES[lvl]} ($n)") },
                        leadingIcon = { LevelDot(lvl, size = 10) },
                    )
                }
            }
            when {
                state.loading && env == null -> LoadingState()
                state.error != null && env == null -> ErrorState(state.error!!, onRetry = { vm.refreshVolcanoes() })
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { DataNotice(env?.meta) }
                    if (list.isEmpty()) item {
                        Text(
                            if (query.isNotBlank()) "Tidak ada gunung api yang cocok dengan \"$query\"."
                            else "Tidak ada gunung api pada level ini.",
                            Modifier.padding(vertical = 24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    items(list, key = { it.code }) { v -> VolcanoRow(v, location, onClick = { onOpen(v.code) }) }
                    item { SourceFooter(env?.meta, modifier = Modifier.padding(top = 8.dp)) }
                }
            }
        }
    }
}

@Composable
fun VolcanoDetailScreen(vm: SiagaViewModel, code: String, onBack: () -> Unit) {
    val details by vm.detail.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val state = details[code]
    val env = state?.value
    val v = env?.data?.volcano ?: vm.findVolcano(code)
    val report = env?.data?.report

    LaunchedEffect(code) { vm.loadDetail(code) }
    var photoUrl by rememberSaveable { mutableStateOf<String?>(null) }

    fun open(url: String?) {
        if (url != null) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        topBar = { AppTopBar(v?.let { "Gunung ${it.name}" } ?: "Detail", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        when {
            v == null && (state == null || state.loading) -> LoadingState(Modifier.padding(pad))
            v == null -> ErrorState(
                state?.error ?: "Gunung api tidak ditemukan.",
                onRetry = { vm.loadDetail(code) },
                modifier = Modifier.padding(pad),
            )
            else -> Column(
                Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DataNotice(env?.meta)
                StatusPanel(level = v.level) {
                    Text("Tingkat aktivitas resmi", style = MaterialTheme.typography.labelMedium, color = levelInk(v.level))
                    LevelBadge(v.status, v.level, large = true)
                    v.levelSince?.let {
                        Text("Berlaku sejak ${formatDateId(it)}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(4.dp))
                    Facts(v, location)
                }

                when {
                    state?.loading == true && report == null -> LoadingState()
                    report == null -> AppCard {
                        Text(
                            state?.error ?: ("Laporan harian untuk gunung api ini belum tersedia. " +
                                "Laporan lengkap bisa dilihat di MAGMA Indonesia."),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    else -> Report(report, onOpen = ::open, onPhoto = { photoUrl = it })
                }

                photoUrl?.let { url ->
                    PhotoViewerDialog(
                        url = url,
                        caption = listOfNotNull(
                            "Foto pengamatan Gunung ${v.name}",
                            report?.date?.let { "laporan ${formatDateId(it)}" },
                            "Sumber: MAGMA Indonesia, PVMBG",
                        ).joinToString(" · "),
                        onDismiss = { photoUrl = null },
                        onOpenExternal = { open(it) },
                    )
                }

                SourceFooter(env?.meta, sourceUpdatedAt = report?.date?.let { "laporan ${formatDateId(it)}" })
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun Facts(v: Volcano, user: LatLon?) {
    val items = listOf(
        "Wilayah" to listOfNotNull(v.regency?.takeIf { it != "-" }?.let(::titleCase), v.province?.let(::titleCase))
            .joinToString(", ").ifBlank { "-" },
        "Ketinggian" to (v.elevationM?.let { "${it.toInt()} mdpl" } ?: "-"),
        "Jarak dari Anda" to (v.distanceFrom(user)?.let(::formatKm) ?: "Aktifkan lokasi di Beranda"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { (label, value) ->
            Row {
                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(120.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Report(r: VolcanoReport, onOpen: (String?) -> Unit, onPhoto: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (r.recommendation.isNotEmpty()) {
            SectionHeader("Rekomendasi resmi")
            AppCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Teks rekomendasi sudah bernomor dari sumber; ditampilkan apa adanya
                    r.recommendation.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }

        SectionHeader("Laporan pengamatan")
        Text(
            listOfNotNull(r.date?.let { "Tanggal ${formatDateId(it)}" }, r.author?.let { "oleh $it" }).joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val blocks = listOfNotNull(
            r.visual?.let { "Pengamatan visual" to listOfNotNull(it, r.visualOther?.takeIf { o -> !o.equals("nihil", true) }) },
            r.weather?.let { "Klimatologi" to listOf(it) },
            r.seismicity.takeIf { it.isNotEmpty() }?.let { "Kegempaan" to it },
        )
        if (blocks.isNotEmpty()) {
            AppCard {
                Column {
                    blocks.forEachIndexed { i, (title, lines) ->
                        ExpandableRow(title, initiallyExpanded = i == 0) {
                            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        }
                        if (i < blocks.lastIndex) {
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (r.photoUrl != null) {
                OutlinedButton(onClick = { onPhoto(r.photoUrl) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Lihat foto")
                }
            }
            Button(onClick = { onOpen(r.shareUrl ?: "https://magma.esdm.go.id") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text("Laporan lengkap")
            }
        }
    }
}
