package id.siagamagma

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import id.siagamagma.ui.splash.AnimatedSplash
import id.siagamagma.ui.theme.SiagaTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Simpan beberapa bingkai splash beranimasi untuk dicek mata. Hanya jalan kalau -Psmoke=true. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = TestApp::class)
class SplashFramesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun frames() {
        assumeTrue(System.getProperty("smoke") == "true")
        val out = File(System.getProperty("smoke.out") ?: "build/smoke").apply { mkdirs() }
        var finished = false
        rule.mainClock.autoAdvance = false
        rule.setContent { SiagaTheme { AnimatedSplash(onFinished = { finished = true }) } }
        var t = 0L
        for (target in listOf(0L, 400L, 800L, 1100L, 1400L, 1800L, 2300L)) {
            rule.mainClock.advanceTimeBy(target - t); t = target
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            File(out, "splash_$target.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        rule.mainClock.advanceTimeBy(1000)
        check(finished) { "Splash tidak selesai" }
    }
}
