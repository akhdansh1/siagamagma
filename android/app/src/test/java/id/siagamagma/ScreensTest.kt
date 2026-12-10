package id.siagamagma

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * Smoke test UI: jalankan MainActivity asli terhadap backend lokal (mode mock),
 * pindah ke tiap tab, simpan screenshot. Hanya jalan kalau -Psmoke=true.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi", application = TestApp::class)
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private val out = File(System.getProperty("smoke.out") ?: "build/smoke").apply { mkdirs() }

    private fun waitText(text: String, timeoutMs: Long = 15_000) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(150)
            rule.mainClock.advanceTimeBy(200)
            if (rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()) return
        }
        throw AssertionError("Teks tidak muncul: $text")
    }

    private fun shot(name: String) {
        repeat(5) { ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeBy(200) }
        val v = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun allScreens() {
        assumeTrue(System.getProperty("smoke") == "true")
        rule.mainClock.autoAdvance = false
        waitText("Merapi")
        shot("1_beranda")

        rule.onNodeWithText("Gunung Api").performClick()
        waitText("Lewotobi")
        shot("2_daftar")

        rule.onAllNodesWithText("Lewotobi", substring = true).fetchSemanticsNodes()
        rule.onNodeWithText("Lewotobi Laki-laki").performClick()
        waitText("STATUS RESMI")
        shot("3_detail")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitText("Kejadian")

        rule.onNodeWithText("Kejadian").performClick()
        waitText("Lombok")
        shot("4_kejadian")

        rule.onNodeWithText("Pengaturan").performClick()
        waitText("Beri tahu saat status berubah")
        shot("5_pengaturan")

        rule.onNodeWithText("Peta").performClick()
        repeat(10) { Thread.sleep(150); ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeBy(200) }
        shot("6_peta")
    }
}
