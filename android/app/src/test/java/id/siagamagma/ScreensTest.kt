package id.siagamagma

import android.Manifest
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationManager
import org.robolectric.Shadows.shadowOf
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

        // Lokasi tiruan: Yogyakarta, lewat Android Platform API (LocationManager)
        val app = rule.activity.application
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        val lm = app.getSystemService(LocationManager::class.java)
        shadowOf(lm).setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadowOf(lm).setLastKnownLocation(LocationManager.GPS_PROVIDER, Location(LocationManager.GPS_PROVIDER).apply {
            latitude = -7.7956; longitude = 110.3695; time = System.currentTimeMillis()
        })

        waitText("Merapi")
        shot("1_beranda")

        rule.onNodeWithText("Gunakan lokasi saya").performClick()
        waitText("Zona rawan bencana di lokasi Anda")
        waitText("KRB 3")
        shot("2_beranda_lokasi")

        rule.onNodeWithText("Gunung Api").performClick()
        waitText("Anak Krakatau")
        shot("3_daftar")

        rule.onNodeWithText("Anak Krakatau").performClick()
        waitText("Rekomendasi resmi")
        shot("4_detail")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitText("Kejadian")

        rule.onNodeWithText("Kejadian").performClick()
        waitText("TANIMBAR")
        shot("5_gempa")

        rule.onNodeWithText("Gerakan tanah").performClick()
        waitText("MANDAILING")
        shot("6_gerakan_tanah")

        rule.onNodeWithText("Peta").performClick()
        repeat(10) { Thread.sleep(150); ShadowLooper.idleMainLooper(); rule.mainClock.advanceTimeBy(200) }
        shot("7_peta")
    }
}
