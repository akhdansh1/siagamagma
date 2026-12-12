package id.siagamagma.ui.about

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import id.siagamagma.ui.components.AppCard
import id.siagamagma.ui.components.AppTopBar
import id.siagamagma.ui.components.SectionHeader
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

    Scaffold(
        topBar = { AppTopBar("Setelan") },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SectionHeader("Notifikasi")
            AppCard {
                Column {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Beri tahu saat status berubah", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Dicek sekitar tiap 15 menit untuk gunung api di dalam radius pilihan Anda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = settings.notificationsEnabled,
                            onCheckedChange = { on ->
                                if (on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifier.canNotify(context)) {
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else vm.setNotifications(on)
                            },
                        )
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
                    Column(Modifier.padding(16.dp)) {
                        Row {
                            Text("Radius pemantauan", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text("${radius.toInt()} km", style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = radius,
                            onValueChange = { radius = it },
                            onValueChangeFinished = { vm.setRadius(radius.toInt()) },
                            valueRange = 10f..300f,
                            steps = 28,
                        )
                        if (location == null) {
                            Text(
                                "Lokasi belum aktif, jadi notifikasi berlaku untuk semua gunung api. Aktifkan lokasi di Beranda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = { vm.sendTestNotification() }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text("Kirim notifikasi uji")
                        }
                    }
                }
            }

            SectionHeader("Tentang data")
            AppCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MAGMA Indonesia, PVMBG, Badan Geologi", style = MaterialTheme.typography.titleSmall)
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

            SectionHeader("Aplikasi")
            AppCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoLine("Versi", BuildConfig.VERSION_NAME)
                    InfoLine("Peta", "© OpenStreetMap contributors, osmdroid")
                    InfoLine("Huruf", "Plus Jakarta Sans (OFL)")
                    InfoLine("Dibuat untuk", "MAGMA API Hack 2026")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
