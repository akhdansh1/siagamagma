package id.siagamagma.ui.volcano

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.data.Volcano
import id.siagamagma.data.VolcanoReport
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.ErrorState
import id.siagamagma.ui.components.LevelBadge
import id.siagamagma.ui.components.LevelDot
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.OutlinedCard
import id.siagamagma.ui.components.SectionLabel
import id.siagamagma.ui.components.SourceFooter
import id.siagamagma.ui.home.roman
import id.siagamagma.ui.theme.Ash
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceFrom
import id.siagamagma.util.formatKm

@Composable
fun VolcanoRow(v: Volcano, user: LatLon?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedCard(modifier.clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            LevelDot(v.level)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(v.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    listOfNotNull(v.province, v.distanceFrom(user)?.let(::formatKm)).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LevelBadge(v.status, v.level)
        }
    }
}

@Composable
fun VolcanoListScreen(vm: SiagaViewModel, onOpen: (String) -> Unit) {
    val state by vm.volcanoes.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var levelFilter by rememberSaveable { mutableStateOf<Int?>(null) }

    val env = state.value
    val list = env?.data.orEmpty()
        .filter { levelFilter == null || it.level == levelFilter }
        .filter { query.isBlank() || it.name.contains(query, true) || (it.province?.contains(query, true) == true) }
        .sortedWith(compareByDescending<Volcano> { it.level ?: 0 }.thenBy { it.name })

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().background(Basalt).padding(16.dp)) {
            Text("Gunung Api", style = MaterialTheme.typography.headlineMedium, color = Ash)
            Spacer(Modifier.padding(4.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(50) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Cari nama atau provinsi") },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Ash),
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FilterChip(selected = levelFilter == null, onClick = { levelFilter = null }, label = { Text("Semua") }) }
            items((4 downTo 1).toList()) { lvl ->
                FilterChip(
                    selected = levelFilter == lvl,
                    onClick = { levelFilter = if (levelFilter == lvl) null else lvl },
                    label = { Text("Level ${roman(lvl)}") },
                    leadingIcon = { LevelDot(lvl) },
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
                    Text("Tidak ada gunung api yang cocok.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                }
                items(list, key = { it.code }) { v -> VolcanoRow(v, location, onClick = { onOpen(v.code) }) }
                item { SourceFooter(env?.meta, modifier = Modifier.padding(top = 8.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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

    fun open(url: String?) {
        if (url != null) runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(v?.name ?: "Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Basalt, titleContentColor = Ash, navigationIconContentColor = Ash,
                ),
            )
        },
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
                Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                DataNotice(env?.meta)
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(levelColor(v.level).copy(alpha = 0.10f))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("TINGKAT AKTIVITAS RESMI", style = MaterialTheme.typography.labelMedium)
                    LevelBadge(v.status, v.level, large = true)
                    v.levelSince?.let { Text("Berlaku sejak: $it", style = MaterialTheme.typography.bodySmall) }
                }

                OutlinedCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        InfoLine("Wilayah", listOfNotNull(v.regency, v.province).joinToString(", ").ifBlank { "-" })
                        InfoLine("Ketinggian", v.elevationM?.let { "${it.toInt()} mdpl" } ?: "-")
                        InfoLine(
                            "Koordinat",
                            if (v.latitude != null && v.longitude != null)
                                String.format("%.3f, %.3f", v.latitude, v.longitude) else "-",
                        )
                        InfoLine("Jarak dari Anda", v.distanceFrom(location)?.let(::formatKm) ?: "Lokasi belum aktif")
                    }
                }

                SectionLabel("Laporan aktivitas terbaru")
                when {
                    state?.loading == true && report == null -> LoadingState()
                    report == null -> Text(
                        state?.error ?: "Laporan harian tidak tersedia untuk gunung api ini saat ini. " +
                            "Periksa MAGMA Indonesia untuk laporan lengkap.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    else -> ReportSection(report, onOpen = ::open)
                }

                SourceFooter(env?.meta, sourceUpdatedAt = report?.date?.let { "laporan $it" })
            }
        }
    }
}

@Composable
private fun ReportSection(r: VolcanoReport, onOpen: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            listOfNotNull(r.date?.let { "Tanggal $it" }, r.noticeNumber?.let { "No. $it" }, r.author?.let { "oleh $it" })
                .joinToString(" · "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (r.recommendation.isNotEmpty()) {
            OutlinedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rekomendasi resmi", style = MaterialTheme.typography.titleMedium)
                    r.recommendation.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        r.visual?.let { ReportBlock("Pengamatan visual", listOfNotNull(it, r.visualOther?.takeIf { o -> !o.equals("nihil", true) })) }
        r.weather?.let { ReportBlock("Klimatologi", listOf(it)) }
        if (r.seismicity.isNotEmpty()) ReportBlock("Kegempaan", r.seismicity)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (r.photoUrl != null) OutlinedButton(onClick = { onOpen(r.photoUrl) }) { Text("Lihat foto") }
            OutlinedButton(onClick = { onOpen(r.shareUrl ?: "https://magma.esdm.go.id") }) { Text("Laporan di MAGMA") }
        }
    }
}

@Composable
private fun ReportBlock(title: String, lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
