package id.siagamagma

import android.app.Application
import id.siagamagma.work.Notifier
import id.siagamagma.work.StatusCheckWorker
import org.osmdroid.config.Configuration
import java.io.File

open class SiagaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // osmdroid: user agent wajib (kebijakan tile OSM) + cache di folder app sendiri
        Configuration.getInstance().apply {
            userAgentValue = BuildConfig.APPLICATION_ID
            osmdroidBasePath = File(cacheDir, "osmdroid")
            osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
        }

        Notifier.createChannel(this)
        StatusCheckWorker.schedule(this)
    }
}
