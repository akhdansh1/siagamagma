package id.siagamagma

import androidx.work.Configuration
import androidx.work.WorkManager

/** Robolectric tidak menjalankan androidx.startup, jadi WorkManager diinisialisasi manual. */
class TestApp : SiagaApp() {
    override fun onCreate() {
        WorkManager.initialize(this, Configuration.Builder().build())
        super.onCreate()
    }
}
