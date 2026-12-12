package id.siagamagma.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.siagamagma.R

/*
 * Tema "kartografi kebencanaan": dasar abu kebiruan yang tenang seperti lembar peta,
 * tinta slate, dan aksen toska kawah. Merah/oranye/kuning/hijau DISISAKAN khusus untuk
 * level aktivitas gunung api supaya maknanya tidak tertukar dengan elemen antarmuka.
 */

// Dasar
val Paper = Color(0xFFF4F6F7)        // latar
val Sheet = Color(0xFFFFFFFF)        // permukaan kartu
val Ink = Color(0xFF1B2733)          // teks utama
val InkSoft = Color(0xFF55636F)      // teks sekunder
val Contour = Color(0xFFD9DFE3)      // garis, pembatas
val Mist = Color(0xFFE9EEF0)         // permukaan sekunder
val Crater = Color(0xFF0E7C7B)       // aksen: toska danau kawah
val CraterSoft = Color(0xFFD7EEEC)

// Nama lama dipertahankan sebagai alias agar layar yang belum diubah tetap terkompilasi
val Basalt = Ink
val Ash = Paper
val Lava = Crater
val Stone = InkSoft

// Level aktivitas (konvensi I–IV)
val Level1 = Color(0xFF2B8A3E)
val Level2 = Color(0xFFE8B10C)
val Level3 = Color(0xFFE8590C)
val Level4 = Color(0xFFC92A2A)
val LevelUnknown = Color(0xFF868E96)

fun levelColor(level: Int?): Color = when (level) {
    1 -> Level1
    2 -> Level2
    3 -> Level3
    4 -> Level4
    else -> LevelUnknown
}

/** Warna teks di atas warna level (kuning butuh teks gelap supaya terbaca). */
fun onLevelColor(level: Int?): Color = if (level == 2) Ink else Color.White

/** Versi gelap warna level untuk teks di atas latar level muda. */
fun levelInk(level: Int?): Color = when (level) {
    1 -> Color(0xFF1F6A2F)
    2 -> Color(0xFF7A5A00)
    3 -> Color(0xFFB0420A)
    4 -> Color(0xFFA51F1F)
    else -> InkSoft
}

private val Scheme = lightColorScheme(
    primary = Crater,
    onPrimary = Color.White,
    primaryContainer = CraterSoft,
    onPrimaryContainer = Color(0xFF07403F),
    secondary = InkSoft,
    onSecondary = Color.White,
    secondaryContainer = CraterSoft,
    onSecondaryContainer = Color(0xFF07403F),
    background = Paper,
    onBackground = Ink,
    surface = Sheet,
    onSurface = Ink,
    surfaceVariant = Mist,
    onSurfaceVariant = InkSoft,
    surfaceContainer = Sheet,
    outline = Contour,
    outlineVariant = Contour,
    error = Level4,
)

val Jakarta = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun style(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = Jakarta, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp,
)

// Skala tipe ~1.2, teks badan 15sp agar nyaman dibaca di HP dan di bawah sinar matahari
private val Type = Typography(
    displaySmall = style(34, 40, FontWeight.ExtraBold, -0.6),
    headlineMedium = style(26, 32, FontWeight.ExtraBold, -0.4),
    headlineSmall = style(22, 28, FontWeight.Bold, -0.2),
    titleLarge = style(19, 25, FontWeight.Bold),
    titleMedium = style(16, 22, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(15, 22, FontWeight.Normal),
    bodySmall = style(13, 19, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.SemiBold),
    labelMedium = style(13, 18, FontWeight.SemiBold),
    labelSmall = style(12, 16, FontWeight.Medium),
)

// Radius berjenjang: elemen besar lebih bulat, elemen kecil lebih tegas
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SiagaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, shapes = AppShapes, content = content)
}
