package id.siagamagma.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.siagamagma.data.Envelope
import id.siagamagma.data.LocationRisk
import id.siagamagma.ui.Loadable
import id.siagamagma.ui.components.LoadingState
import id.siagamagma.ui.components.OutlinedCard
import id.siagamagma.ui.theme.Level1
import id.siagamagma.ui.theme.Level2
import id.siagamagma.ui.theme.Level3
import id.siagamagma.ui.theme.Level4
import id.siagamagma.ui.theme.LevelUnknown

/**
 * Zona rawan bencana di titik lokasi pengguna (Geohazard Location Awareness, PVMBG).
 * Ini informasi peta kawasan rawan, BUKAN peringatan atau status aktivitas.
 */
@Composable
fun RiskCard(state: Loadable<Envelope<LocationRisk>>, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val env = state.value
    OutlinedCard(modifier) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Zona rawan bencana di lokasi Anda", style = MaterialTheme.typography.titleMedium)
            when {
                state.loading && env == null -> LoadingState()
                env == null -> {
                    Text(state.error ?: "Belum ada data.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onRetry) { Text("Coba lagi") }
                }
                else -> RiskContent(env)
            }
        }
    }
}

@Composable
private fun RiskContent(env: Envelope<LocationRisk>) {
    val r = env.data
    listOfNotNull(r.regency, r.province).joinToString(", ").takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (env.meta.isSample) {
        Text(
            "DATA CONTOH: hasil di bawah adalah contoh dari dokumentasi API (titik di lereng Merapi), bukan lokasi Anda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold,
        )
    }

    val v = r.volcano
    ZoneRow(
        title = "Gunung api",
        badge = v?.krbLevel?.let { "KRB $it" } ?: "Di luar KRB",
        color = when (v?.krbLevel) { 3 -> Level4; 2 -> Level3; 1 -> Level2; else -> Level1 },
        detail = v?.let { listOfNotNull(it.volcanoName?.let { n -> "Kawasan Rawan Bencana $n" }, it.remark).joinToString(": ") },
    )
    r.volcanoAdvisory?.let { a ->
        // Bukan KRB: tampilkan remark-nya saja, tanpa level (sesuai dokumentasi API)
        ZoneRow(
            title = "Catatan pemodelan",
            badge = "Bukan KRB",
            color = LevelUnknown,
            detail = listOfNotNull(a.volcanoName, a.remark).joinToString(": "),
        )
    }
    val gm = r.groundMovement
    ZoneRow(
        title = "Gerakan tanah",
        badge = gm?.level?.let { "Kerentanan $it" } ?: "Tidak terpetakan",
        color = when (gm?.level?.lowercase()) {
            "tinggi" -> Level4; "menengah" -> Level3; "rendah" -> Level2; "sangat rendah" -> Level1; else -> LevelUnknown
        },
        detail = gm?.description,
    )
    val eq = r.earthquake
    ZoneRow(
        title = "Gempa bumi",
        badge = eq?.className?.substringAfterLast("Gempabumi ")?.takeIf { it.length < 20 }?.let { "Rawan $it" }
            ?: (if (eq == null) "Tidak terpetakan" else "Rawan"),
        color = when {
            eq == null -> LevelUnknown
            eq.className?.contains("Tinggi", true) == true -> Level4
            eq.className?.contains("Menengah", true) == true -> Level3
            else -> Level2
        },
        detail = listOfNotNull(eq?.className, eq?.description).joinToString(". ").ifBlank { null },
    )
    val ts = r.tsunami
    ZoneRow(
        title = "Tsunami",
        badge = ts?.level ?: "Di luar kawasan",
        color = if (ts == null) Level1 else Level3,
        detail = ts?.let { listOfNotNull(it.area, it.mapYear?.let { y -> "peta tahun $y" }).joinToString(", ") },
    )
    Text(
        "Berdasarkan peta kawasan rawan bencana PVMBG. Ini bukan peringatan dan bukan status aktivitas terkini.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ZoneRow(title: String, badge: String, color: Color, detail: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(color.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(badge, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            }
        }
        if (!detail.isNullOrBlank()) {
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
