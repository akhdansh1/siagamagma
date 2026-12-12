package id.siagamagma.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.siagamagma.data.Meta
import id.siagamagma.ui.theme.Ink
import id.siagamagma.ui.theme.levelColor
import id.siagamagma.ui.theme.onLevelColor
import id.siagamagma.util.formatIsoLocal

// ---------- bar atas ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
        ),
    )
}

// ---------- status level ----------

/** Status resmi ditampilkan APA ADANYA; warna hanya penanda level. */
@Composable
fun LevelBadge(status: String, level: Int?, modifier: Modifier = Modifier, large: Boolean = false) {
    Box(
        modifier
            .clip(CircleShape)
            .background(levelColor(level))
            .padding(horizontal = if (large) 14.dp else 10.dp, vertical = if (large) 7.dp else 4.dp)
    ) {
        Text(
            status,
            color = onLevelColor(level),
            style = if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun LevelDot(level: Int?, modifier: Modifier = Modifier, size: Int = 12) {
    Box(modifier.size(size.dp).clip(CircleShape).background(levelColor(level)))
}

/**
 * Motif garis kontur topografi: elips konsentris yang sedikit miring, digambar di belakang kartu status.
 * Satu-satunya elemen dekoratif di aplikasi; sengaja halus.
 */
@Composable
fun ContourBackdrop(color: Color, modifier: Modifier = Modifier, rings: Int = 7) {
    Canvas(modifier.rotate(-8f)) {
        val c = Offset(size.width * 0.86f, size.height * 0.30f)
        val stroke = Stroke(width = 1.4.dp.toPx())
        for (i in 1..rings) {
            val rx = size.width * 0.12f * i
            val ry = rx * 0.62f
            drawOval(
                color = color.copy(alpha = (0.34f - i * 0.035f).coerceAtLeast(0.06f)),
                topLeft = Offset(c.x - rx, c.y - ry),
                size = Size(rx * 2, ry * 2),
                style = stroke,
            )
        }
    }
}

/** Kartu status: lapisan warna level + kontur. Dipakai di Beranda dan halaman detail. */
@Composable
fun StatusPanel(
    level: Int?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = levelColor(level)
    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(base.copy(alpha = 0.11f))
            .border(1.dp, base.copy(alpha = 0.35f), MaterialTheme.shapes.large)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
    ) {
        ContourBackdrop(base, Modifier.matchParentSize())
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

// ---------- struktur ----------

@Composable
fun AppCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        content = content,
    )
}

/** Kompatibilitas nama lama. */
@Composable
fun OutlinedCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    AppCard(modifier) { content() }

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp).heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

/** Kompatibilitas nama lama: label bagian, kini sentence case. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) = SectionHeader(text, modifier)

/** Baris yang bisa dibuka-tutup untuk teks panjang. */
@Composable
fun ExpandableRow(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    var open by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(role = Role.Button, onClickLabel = if (open) "Tutup" else "Buka") { open = !open }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) { leading(); Spacer(Modifier.width(12.dp)) }
            Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (trailing != null) { trailing(); Spacer(Modifier.width(6.dp)) }
            Icon(
                Icons.Filled.KeyboardArrowDown, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.rotate(turn),
            )
        }
        AnimatedVisibility(open) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

// ---------- atribusi & status data ----------

/** Wajib di setiap layar yang menampilkan data kebencanaan (Ketentuan Teknis 8.1). */
@Composable
fun SourceFooter(meta: Meta?, sourceUpdatedAt: String? = null, modifier: Modifier = Modifier) {
    if (meta == null) return
    Row(
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            Icons.Filled.Info, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Sumber: ${meta.source}", style = MaterialTheme.typography.labelMedium)
            if (sourceUpdatedAt != null) {
                Text("Diterbitkan: $sourceUpdatedAt", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Diperbarui ${formatIsoLocal(meta.fetchedAt)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(meta.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Banner untuk data contoh dan data kedaluwarsa (Ketentuan Teknis 8.4). */
@Composable
fun DataNotice(meta: Meta?, modifier: Modifier = Modifier) {
    if (meta == null || (!meta.isSample && !meta.isStale)) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (meta.isSample) {
            NoticeBar("Data contoh, bukan data resmi terkini. Hanya untuk uji tampilan.", Ink, Color.White)
        }
        if (meta.isStale) {
            // Kuning/amber, bukan merah: merah disisakan untuk status bahaya resmi (Level IV Awas)
            NoticeBar(staleNoticeText(meta.staleReason, formatIsoLocal(meta.fetchedAt)), StaleBg, StaleFg)
        }
    }
}

private val StaleBg = Color(0xFFFFF3D6)
private val StaleFg = Color(0xFF6B4500)

/** "Data belum diperbarui. <alasan>. Terakhir diambil <waktu>." dengan tanda baca yang rapi. */
internal fun staleNoticeText(reason: String?, fetchedAt: String): String {
    val r = reason?.trim()?.trimEnd('.')?.takeIf { it.isNotEmpty() }
    return buildString {
        append("Data belum diperbarui.")
        if (r != null) append(" ").append(r).append(".")
        append(" Terakhir diambil ").append(fetchedAt).append(".")
    }
}

@Composable
private fun NoticeBar(text: String, bg: Color, fg: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Warning, null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = fg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 3.dp)
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        FilledTonalButton(onClick = onRetry) { Text("Muat ulang") }
    }
}

@Composable
fun LinkButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun FullScreenCenter(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
}
