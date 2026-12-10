package id.siagamagma.ui.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.data.Volcano
import id.siagamagma.location.LocationHelper
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.DataNotice
import id.siagamagma.ui.components.ErrorState
import id.siagamagma.ui.components.LevelBadge
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.OutlinedCard
import id.siagamagma.ui.components.SectionLabel
import id.siagamagma.ui.components.SourceFooter
import id.siagamagma.ui.theme.Ash
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.ui.theme.Ember
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.ui.volcano.VolcanoRow
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceFrom
import id.siagamagma.util.formatKm

@Composable
fun HomeScreen(vm: SiagaViewModel, onOpenVolcano: (String) -> Unit) {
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
    val sorted = if (location != null) {
        volcanoes.sortedBy { it.distanceFrom(location) ?: Double.MAX_VALUE }
    } else {
        volcanoes.sortedWith(compareByDescending<Volcano> { it.level ?: 0 }.thenBy { it.name })
    }

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Header(onRefresh = { vm.refreshVolcanoes() })
        }
        item { DataNotice(env?.meta, Modifier.padding(horizontal = 16.dp)) }
        item {
            LocationCard(
                location = location,
                nearest = sorted.firstOrNull()?.takeIf { location != null },
                locating = locating,
                error = locError,
                onLocate = askLocation,
                onOpen = onOpenVolcano,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        if (location != null) {
            item { RiskCard(risk, onRetry = { vm.refreshRisk() }, modifier = Modifier.padding(horizontal = 16.dp)) }
        }
        when {
            state.loading && env == null -> item { LoadingState() }
            state.error != null && env == null -> item { ErrorState(state.error!!, onRetry = { vm.refreshVolcanoes() }) }
            env != null -> {
                item { LevelSummary(volcanoes, Modifier.padding(horizontal = 16.dp)) }
                item {
                    SectionLabel(
                        if (location != null) "Gunung api terdekat" else "Diurutkan dari level tertinggi",
                        Modifier.padding(horizontal = 16.dp),
                    )
                }
                items(sorted.take(8), key = { it.code }) { v ->
                    VolcanoRow(v, location, onClick = { onOpenVolcano(v.code) }, modifier = Modifier.padding(horizontal = 16.dp))
                }
                item { SourceFooter(env.meta, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) }
            }
        }
    }
}

@Composable
private fun Header(onRefresh: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Basalt)
            .padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SIAGAMAGMA", style = MaterialTheme.typography.labelMedium, color = Ember)
                Spacer(Modifier.padding(2.dp))
                Text("Kenali status gunung api di sekitarmu", style = MaterialTheme.typography.headlineMedium, color = Ash)
            }
            IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, "Muat ulang", tint = Ash) }
        }
    }
}

@Composable
private fun LocationCard(
    location: LatLon?,
    nearest: Volcano?,
    locating: Boolean,
    error: String?,
    onLocate: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Text("Lokasi Anda", style = MaterialTheme.typography.titleMedium)
            }
            if (location == null) {
                Text(
                    "Aktifkan lokasi untuk melihat gunung api terdekat dan menerima notifikasi saat statusnya berubah.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onLocate, enabled = !locating) {
                    Text(if (locating) "Mencari lokasi…" else "Gunakan lokasi saya")
                }
            } else {
                Text(
                    String.format("%.4f, %.4f", location.lat, location.lon),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (nearest != null) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(levelColor(nearest.level).copy(alpha = 0.10f))
                            .clickable { onOpen(nearest.code) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Terdekat", style = MaterialTheme.typography.labelSmall)
                        Text(nearest.name, style = MaterialTheme.typography.headlineSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LevelBadge(nearest.status, nearest.level)
                            Spacer(Modifier.width(8.dp))
                            nearest.distanceFrom(location)?.let {
                                Text(formatKm(it), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                OutlinedButton(onClick = onLocate, enabled = !locating) {
                    Text(if (locating) "Memperbarui…" else "Perbarui lokasi")
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun LevelSummary(volcanoes: List<Volcano>, modifier: Modifier = Modifier) {
    val counts = (4 downTo 1).map { lvl -> lvl to volcanoes.count { it.level == lvl } }
    Column(modifier) {
        SectionLabel("Jumlah gunung api per level")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            counts.forEach { (lvl, n) ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(levelColor(lvl).copy(alpha = 0.14f))
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("$n", style = MaterialTheme.typography.headlineSmall, color = levelColor(lvl))
                    Text("Level ${roman(lvl)}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

fun roman(n: Int) = when (n) { 1 -> "I"; 2 -> "II"; 3 -> "III"; 4 -> "IV"; else -> "?" }
