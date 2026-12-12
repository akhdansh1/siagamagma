package id.siagamagma.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Teal = Color(0xFF0E7C7B)
private val ContourLine = Color(0xFF5FB3AE)
private val Lava = Color(0xFFE8590C)
private val LavaGlow = Color(0xFFFFA94D)

/**
 * Splash beranimasi. Bingkai pertamanya sama persis dengan splash sistem (ikon di tengah latar toska,
 * ukuran 288dp seperti ikon tanpa latar di SplashScreen API), jadi peralihannya tidak terlihat. Urutannya:
 * kawah menyala → garis kontur tergambar melebar → ikon naik → nama aplikasi & atribusi muncul → memudar.
 * Total ±2 detik; data Beranda sudah mulai dimuat di belakang selama itu.
 */
@Composable
fun AnimatedSplash(onFinished: () -> Unit) {
    val done by rememberUpdatedState(onFinished)
    val glow = remember { Animatable(0f) }
    val contour = remember { Animatable(0f) }
    val lift = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // Kawah berdenyut dua kali sambil kontur tergambar
        val g = async {
            repeat(2) {
                glow.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                glow.animateTo(0.25f, tween(320, easing = FastOutSlowInEasing))
            }
            glow.animateTo(1f, tween(300))
        }
        launch { delay(150); contour.animateTo(1f, tween(1100, easing = LinearEasing)) }
        delay(650)
        launch { lift.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        delay(300)
        text.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        g.await()
        delay(250)
        fade.animateTo(0f, tween(260))
        done()
    }

    Box(Modifier.fillMaxSize().alpha(fade.value).background(Teal), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(
                Modifier
                    .size(288.dp)
                    .offset(y = (-36).dp * lift.value),
            ) {
                // Viewport 108x108, sama dengan ic_launcher_foreground.xml
                scale(size.width / 108f, pivot = Offset.Zero) {
                    drawContours(contour.value)
                    drawMountain(glow.value)
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset(y = (-72).dp + 12.dp * (1f - text.value))
                    .alpha(text.value),
            ) {
                Text(
                    "SiagaMagma",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "Info gunung api, gempa bumi, dan gerakan tanah",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        Text(
            "Data: MAGMA Indonesia, PVMBG",
            color = Color.White.copy(alpha = 0.75f),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 28.dp)
                .alpha(text.value),
        )
    }
}

private val CONTOURS: List<Pair<String, Float>> = listOf(
    // (path dalam viewport 108, titik mulai progres). Dua yang pertama persis sama dengan ikon launcher.
    "M36,74 C42,60 48,51 54,48 C60,51 66,60 72,74" to 0f,
    "M30,74 C38,56 46,44 54,40 C62,44 70,56 78,74" to 0f,
    "M22,74 C32,52 44,36 54,32 C64,36 76,52 86,74" to 0.2f,
    "M14,74 C26,48 42,28 54,24 C66,28 82,48 94,74" to 0.45f,
)

private fun contourPath(d: String): Path {
    val n = Regex("-?[0-9.]+").findAll(d).map { it.value.toFloat() }.toList()
    return Path().apply {
        moveTo(n[0], n[1])
        cubicTo(n[2], n[3], n[4], n[5], n[6], n[7])
        cubicTo(n[8], n[9], n[10], n[11], n[12], n[13])
    }
}

/** Dua kontur bawaan ikon selalu tampil; dua kontur luar tergambar dari puncak ke kaki (progress 0..1). */
private fun DrawScope.drawContours(progress: Float) {
    CONTOURS.forEach { (d, start) ->
        val local = if (start == 0f) 1f else ((progress - start) / (1f - start)).coerceIn(0f, 1f)
        if (local <= 0f) return@forEach
        val alpha = if (start == 0f) 1f else 0.95f - start
        drawPartial(contourPath(d), local, ContourLine.copy(alpha = alpha))
    }
}

/** Gambar sebagian path, dimulai dari puncak (tengah) melebar ke dua kaki. */
private fun DrawScope.drawPartial(path: Path, fraction: Float, color: Color) {
    val m = PathMeasure().apply { setPath(path, false) }
    val len = m.length
    val half = len / 2f
    val out = Path()
    m.getSegment(half - half * fraction, half + half * fraction, out, true)
    drawPath(out, color, style = Stroke(width = 2f, cap = StrokeCap.Round))
}

private fun DrawScope.drawMountain(glow: Float) {
    val mountain = Path().apply {
        moveTo(26f, 78f); lineTo(48f, 44f); lineTo(51f, 47f); lineTo(57f, 47f); lineTo(60f, 44f); lineTo(82f, 78f); close()
    }
    // Pendaran kawah di belakang puncak
    drawCircle(Color(0xFFFFD8A8).copy(alpha = 0.55f * glow), radius = 3f + 5f * glow, center = Offset(54f, 45f))
    drawPath(mountain, Color.White)
    val crater = Path().apply {
        moveTo(48f, 44f); lineTo(51f, 47f); lineTo(57f, 47f); lineTo(60f, 44f)
        lineTo(57f, 51f); lineTo(54f, 48.5f); lineTo(51f, 51f); close()
    }
    drawPath(crater, Lava)
    drawPath(crater, LavaGlow.copy(alpha = 0.6f * glow))
}
