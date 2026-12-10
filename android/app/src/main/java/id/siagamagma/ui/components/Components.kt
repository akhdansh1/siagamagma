package id.siagamagma.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.siagamagma.data.Meta
import id.siagamagma.ui.theme.Basalt
import id.siagamagma.ui.theme.Ember
import id.siagamagma.ui.theme.Level4
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.ui.theme.onLevelColor
import id.siagamagma.util.formatIsoLocal

/** Status resmi ditampilkan APA ADANYA; warna hanya penanda level. */
@Composable
fun LevelBadge(status: String, level: Int?, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(if (large) 10.dp else 6.dp))
            .background(levelColor(level))
            .padding(horizontal = if (large) 14.dp else 8.dp, vertical = if (large) 8.dp else 3.dp)
    ) {
        Text(
            status,
            color = onLevelColor(level),
            style = if (large) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun LevelDot(level: Int?, modifier: Modifier = Modifier) {
    Box(modifier.size(12.dp).clip(CircleShape).background(levelColor(level)))
}

/** Wajib di setiap layar yang menampilkan data kebencanaan (Ketentuan Teknis 8.1). */
@Composable
fun SourceFooter(meta: Meta?, sourceUpdatedAt: String? = null, modifier: Modifier = Modifier) {
    if (meta == null) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("SUMBER: ${meta.source.uppercase()}", style = MaterialTheme.typography.labelMedium)
        if (sourceUpdatedAt != null) {
            Text("Diterbitkan/diperbarui: $sourceUpdatedAt", style = MaterialTheme.typography.labelSmall)
        }
        Text("Diambil server: ${formatIsoLocal(meta.fetchedAt)}", style = MaterialTheme.typography.labelSmall)
        Text(meta.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Banner untuk data contoh dan data kedaluwarsa (Ketentuan Teknis 8.4). */
@Composable
fun DataNotice(meta: Meta?, modifier: Modifier = Modifier) {
    if (meta == null) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (meta.isSample) {
            NoticeBar(
                text = "DATA CONTOH — bukan data resmi MAGMA. Hanya untuk uji tampilan.",
                bg = Basalt, fg = Ember,
            )
        }
        if (meta.isStale) {
            NoticeBar(
                text = "Data tidak terkini. ${meta.staleReason ?: ""} Terakhir diambil ${formatIsoLocal(meta.fetchedAt)}.",
                bg = Level4, fg = Color.White,
            )
        }
    }
}

@Composable
private fun NoticeBar(text: String, bg: Color, fg: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Warning, null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = fg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onRetry) { Text("Coba lagi") }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
fun OutlinedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
    ) { content() }
}
