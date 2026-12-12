package id.siagamagma.ui.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.data.Volcano
import id.siagamagma.location.LocationHelper
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.AppTopBar
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.ErrorState
import id.siagamagma.ui.components.LevelBadge
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.SectionHeader
import id.siagamagma.ui.components.SourceFooter
import id.siagamagma.ui.components.StatusPanel
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.ui.theme.levelInk
import id.siagamagma.ui.volcano.VolcanoRow
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceFrom
import id.siagamagma.util.formatDateId
import id.siagamagma.util.formatKm

@Composable
fun HomeScreen(vm: SiagaViewModel, onOpenVolcano: (String) -> Unit, onOpenList: (Int?) -> Unit = {}) {
    val state by vm.volcanoes.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    val locating by vm.locating.collectAsStateWithLifecycle()
    val locError by vm.locationError.collectAsStateWithLifecycle()
    val risk by vm.risk.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) vm.locate()
    }
    val askLocation: () -> Unit = {
        if (LocationHelper.hasPermission(context)) {
            vm.locate()
        } else {
            permLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    val env = state.value
    val volcanoes = env?.data.orEmpty()
    val nearest = if (location != null) volcanoes.sortedBy { it.distanceFrom(location) ?: Double.MAX_VALUE } else emptyList()
    val highest = volcanoes.sortedWith(compareByDescending<Volcano> { it.level ?: 0 }.thenBy { it.name })

    Scaffold(
        topBar = {
            AppTopBar("SiagaMagma", actions = {
                IconButton(onClick = { vm.refreshVolcanoes(); vm.refreshRisk() }) { Icon(Icons.Filled.Refresh, "Muat ulang") }
            })
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { DataNotice(env?.meta) }

            item {
                when {
                    location == null -> LocationPrompt(locating, locError, askLocation)
                    nearest.isNotEmpty() -> NearestHero(nearest.first(), location, locating, onOpenVolcano, askLocation)
                    // Tinggi tetap selagi memuat, supaya kartu di bawahnya tidak melompat
                    else -> StatusPanel(level = null, modifier = Modifier.height(232.dp)) {
                        Text("Gunung api terdekat", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (state.error != null && env == null) {
                            Text(state.error!!, style = MaterialTheme.typography.bodyMedium)
                        } else {
                            LoadingState()
                        }
                    }
                }
            }

            if (location != null) {
                item { RiskCard(risk, onRetry = { vm.refreshRisk() }) }
            }

            when {
                state.loading && env == null && location == null -> item { LoadingState() }
                state.error != null && env == null -> item { ErrorState(state.error!!, onRetry = { vm.refreshVolcanoes() }) }
                env != null -> {
                    item {
                        SectionHeader("Tingkat aktivitas gunung api")
                        LevelSummary(volcanoes, onOpenList)
                    }
                    item {
                        SectionHeader(
                            if (location != null) "Terdekat dari Anda" else "Level tertinggi saat ini",
                            action = { TextButton(onClick = { onOpenList(null) }) { Text("Lihat semua") } },
                        )
                    }
                    val list = if (location != null) nearest.drop(1).take(5) else highest.take(6)
                    items(list, key = { it.code }) { v -> VolcanoRow(v, location, onClick = { onOpenVolcano(v.code) }) }
                    item { SourceFooter(env.meta, modifier = Modifier.padding(top = 8.dp)) }
                }
            }
        }
    }
}

@Composable
private fun LocationPrompt(locating: Boolean, error: String?, onLocate: () -> Unit) {
    StatusPanel(level = null) {
        Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Text("Cek kondisi di sekitar Anda", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Izinkan lokasi untuk melihat gunung api terdekat dan zona rawan bencana di tempat Anda berada.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onLocate, enabled = !locating, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(if (locating) "Mencari lokasi…" else "Gunakan lokasi saya")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun NearestHero(v: Volcano, user: LatLon?, locating: Boolean, onOpen: (String) -> Unit, onRelocate: () -> Unit) {
    StatusPanel(level = v.level, onClick = { onOpen(v.code) }) {
        Text("Gunung api terdekat", style = MaterialTheme.typography.labelMedium, color = levelInk(v.level))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(v.name, style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
            v.distanceFrom(user)?.let {
                Text(formatKm(it), style = MaterialTheme.typography.titleLarge, color = levelInk(v.level))
            }
        }
        LevelBadge(v.status, v.level, large = true)
        Text(
            listOfNotNull(v.province, v.levelSince?.let { "berlaku sejak ${formatDateId(it)}" }).joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Lihat laporan", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f))
            TextButton(onClick = onRelocate, enabled = !locating) {
                Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (locating) "Memperbarui…" else "Perbarui lokasi")
            }
        }
    }
}

@Composable
private fun LevelSummary(volcanoes: List<Volcano>, onOpenList: (Int?) -> Unit) {
    val names = mapOf(4 to "Awas", 3 to "Siaga", 2 to "Waspada", 1 to "Normal")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        (4 downTo 1).forEach { lvl ->
            val n = volcanoes.count { it.level == lvl }
            Column(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(levelColor(lvl).copy(alpha = 0.12f))
                    .clickable(role = Role.Button) { onOpenList(lvl) }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("$n", style = MaterialTheme.typography.headlineMedium, color = levelInk(lvl))
                Text(names.getValue(lvl), style = MaterialTheme.typography.labelSmall, color = levelInk(lvl),
                    fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

fun roman(n: Int) = when (n) { 1 -> "I"; 2 -> "II"; 3 -> "III"; 4 -> "IV"; else -> "?" }
