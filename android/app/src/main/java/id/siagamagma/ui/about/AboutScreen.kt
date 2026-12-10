package id.siagamagma.ui.about

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.siagamagma.BuildConfig
import id.siagamagma.ui.SiagaViewModel
import id.siagamagma.ui.components.OutlinedCard
import id.siagamagma.ui.components.SectionLabel
import id.siagamagma.ui.theme.Ash
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.work.Notifier

@Composable
fun AboutScreen(vm: SiagaViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val location by vm.location.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var radius by remember(settings.radiusKm) { mutableFloatStateOf(settings.radiusKm.toFloat()) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.setNotifications(granted)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Basalt).padding(16.dp)) {
            Text("Pengaturan & Tentang", style = MaterialTheme.typography.headlineMedium, color = Ash)
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("Notifikasi")
            OutlinedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Beri tahu saat status berubah", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Dicek sekitar tiap 15 menit. Hanya untuk gunung api dalam radius di bawah.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { on ->
                                if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifier.canNotify(context)) {
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else vm.setNotifications(on)
                            },
                        )
                    }
                    Text("Radius: ${radius.toInt()} km", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = radius,
                        onValueChange = { radius = it },
                        onValueChangeFinished = { vm.setRadius(radius.toInt()) },
                        valueRange = 10f..300f,
                        steps = 28,
                    )
                    if (location == null) {
                        Text(
                            "Lokasi belum aktif. Tanpa lokasi, notifikasi berlaku untuk semua gunung api.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    OutlinedButton(onClick = { vm.sendTestNotification() }) { Text("Kirim notifikasi uji") }
                }
            }

            SectionLabel("Sumber data")
            OutlinedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("MAGMA Indonesia, PVMBG — Badan Geologi", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Status dan rekomendasi ditampilkan apa adanya sesuai sumber resmi, tanpa diubah, " +
                            "ditafsirkan ulang, atau diprakirakan.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "SiagaMagma bukan kanal peringatan resmi PVMBG. Untuk informasi resmi, rujuk MAGMA Indonesia " +
                            "(magma.esdm.go.id) dan ikuti arahan pemerintah daerah setempat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            SectionLabel("Peta")
            Text("Peta © OpenStreetMap contributors, dirender dengan osmdroid (Apache-2.0).", style = MaterialTheme.typography.bodySmall)

            SectionLabel("Aplikasi")
            Text(
                "Versi ${BuildConfig.VERSION_NAME} · Dibuat untuk MAGMA API Hack 2026\nServer: ${BuildConfig.BASE_URL}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
