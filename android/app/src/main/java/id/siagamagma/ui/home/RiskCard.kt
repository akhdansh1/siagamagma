package id.siagamagma.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.siagamagma.data.Envelope
import id.siagamagma.data.LocationRisk
import id.siagamagma.ui.Loadable
import id.siagamagma.ui.components.AppCard
import id.siagamagma.ui.components.ExpandableRow
import id.siagamagma.ui.components.LoadingState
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
    AppCard(modifier) {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)) {
                Text("Zona rawan bencana di lokasi Anda", style = MaterialTheme.typography.titleMedium)
                env?.data?.let { r ->
                    listOfNotNull(r.regency, r.province).joinToString(", ").takeIf { it.isNotBlank() }?.let {
                        Text(titleCase(it), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            when {
                state.loading && env == null -> LoadingState()
                env == null -> Column(Modifier.padding(16.dp)) {
                    Text(state.error ?: "Belum ada data.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = onRetry) { Text("Muat ulang") }
                }
                else -> RiskContent(env)
            }
        }
    }
}

private val SMALL_WORDS = setOf("dan", "di", "ke", "dari", "atau")

/** "JAWA BARAT" -> "Jawa Barat" (hanya kapitalisasi, isi tetap). Kata sambung tetap kecil. */
fun titleCase(s: String): String =
    s.lowercase().split(" ").mapIndexed { i, w ->
        if (i > 0 && w in SMALL_WORDS) w else w.replaceFirstChar(Char::titlecase)
    }.joinToString(" ")

@Composable
private fun RiskContent(env: Envelope<LocationRisk>) {
    val r = env.data
    if (env.meta.isSample) {
        Text(
            "Data contoh dari dokumentasi API (titik di lereng Merapi), bukan lokasi Anda.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }

    val v = r.volcano
    Zone(
        title = "Gunung api",
        badge = v?.krbLevel?.let { "KRB $it" } ?: "Di luar KRB",
        color = when (v?.krbLevel) { 3 -> Level4; 2 -> Level3; 1 -> Level2; else -> Level1 },
        detail = v?.let { listOfNotNull(it.volcanoName?.let { n -> "Kawasan Rawan Bencana Gunung ${titleCase(n)}" }, it.remark).joinToString(". ") }
            ?: "Lokasi ini tidak berada di dalam Kawasan Rawan Bencana gunung api.",
    )
    r.volcanoAdvisory?.let { a ->
        // Bukan KRB: tampilkan remark-nya saja, tanpa level (sesuai dokumentasi API)
        Zone("Catatan pemodelan", "Bukan KRB", LevelUnknown, listOfNotNull(a.volcanoName, a.remark).joinToString(": "))
    }
    val gm = r.groundMovement
    Zone(
        title = "Gerakan tanah",
        badge = gm?.level ?: "Tidak terpetakan",
        color = when (gm?.level?.lowercase()) {
            "tinggi" -> Level4; "menengah" -> Level3; "rendah" -> Level2; "sangat rendah" -> Level1; else -> LevelUnknown
        },
        detail = gm?.description,
    )
    val eq = r.earthquake
    Zone(
        title = "Gempa bumi",
        badge = eq?.className?.substringAfterLast("Gempabumi ")?.takeIf { it.length < 20 }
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
    Zone(
        title = "Tsunami",
        badge = ts?.level ?: "Di luar kawasan",
        color = if (ts == null) Level1 else Level3,
        detail = ts?.let { listOfNotNull(it.area, it.mapYear?.let { y -> "peta tahun $y" }).joinToString(", ") }
            ?: "Lokasi ini tidak berada di kawasan rawan tsunami.",
        last = true,
    )
    Text(
        "Berdasarkan peta kawasan rawan bencana PVMBG. Ini bukan peringatan dan bukan status aktivitas terkini.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp),
    )
}

@Composable
private fun Zone(title: String, badge: String, color: Color, detail: String?, last: Boolean = false) {
    // Kuning terlalu terang untuk teks; pakai versi gelap
    val textColor = if (color == Level2) Color(0xFF7A5A00) else color
    ExpandableRow(
        title = title,
        leading = { Box(Modifier.size(10.dp).clip(CircleShape).background(color)) },
        trailing = {
            Text(badge, style = MaterialTheme.typography.labelMedium, color = textColor, fontWeight = FontWeight.Bold)
        },
    ) {
        Text(detail ?: "Tidak ada keterangan tambahan.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (!last) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outline)
}
