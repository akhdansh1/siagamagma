package id.siagamagma.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Palet "abu vulkanik": basalt gelap, abu krem, lava sebagai aksen
val Basalt = Color(0xFF1E1B18)
val BasaltSoft = Color(0xFF3A342E)
val Ash = Color(0xFFF4EFE6)
val AshDeep = Color(0xFFE7DFD1)
val Lava = Color(0xFFD9480F)
val Ember = Color(0xFFF08C00)
val Stone = Color(0xFF6B635A)

// Warna level mengikuti konvensi tingkat aktivitas gunung api (I–IV)
val Level1 = Color(0xFF2F9E44)
val Level2 = Color(0xFFE0B000)
val Level3 = Color(0xFFF76707)
val Level4 = Color(0xFFC92A2A)
val LevelUnknown = Color(0xFF868E96)

fun levelColor(level: Int?): Color = when (level) {
    1 -> Level1
    2 -> Level2
    3 -> Level3
    4 -> Level4
    else -> LevelUnknown
}

fun onLevelColor(level: Int?): Color = if (level == 2) Basalt else Color.White

private val Scheme = lightColorScheme(
    primary = Lava,
    onPrimary = Color.White,
    secondary = BasaltSoft,
    onSecondary = Ash,
    tertiary = Ember,
    background = Ash,
    onBackground = Basalt,
    surface = Color(0xFFFFFCF7),
    onSurface = Basalt,
    surfaceVariant = AshDeep,
    onSurfaceVariant = Stone,
    outline = Color(0xFFCFC5B5),
    error = Level4,
)

private val Display = FontFamily.Serif
private val Body = FontFamily.SansSerif
private val Mono = FontFamily.Monospace

private val Type = Typography(
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Body, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.8.sp),
    labelSmall = TextStyle(fontFamily = Mono, fontSize = 11.sp, letterSpacing = 0.6.sp),
)

@Composable
fun SiagaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = Type, content = content)
}
