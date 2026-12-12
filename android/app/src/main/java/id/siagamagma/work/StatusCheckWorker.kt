package id.siagamagma.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import id.siagamagma.SiagaApp
import id.siagamagma.util.LatLon
import id.siagamagma.util.distanceFrom
import id.siagamagma.util.formatDateId
import id.siagamagma.util.formatKm
import java.util.concurrent.TimeUnit

/**
 * Pengganti push FCM (proprietary): cek berkala ke backend kita, minimal tiap 15 menit.
 * Notifikasi hanya dikirim kalau TEKS STATUS RESMI berubah. Tidak ada prediksi.
 * Data yang ditandai kedaluwarsa tidak dipakai untuk notifikasi (Ketentuan Teknis 8.4).
 */
class StatusCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as SiagaApp).container
        val settings = container.settings.current()
        if (!settings.notificationsEnabled) return Result.success()

        val env = container.repository.volcanoes().getOrElse { return Result.retry() }
        if (env.meta.isStale) return Result.success()

        val user = if (settings.lastLat != null && settings.lastLon != null)
            LatLon(settings.lastLat, settings.lastLon) else null
        val nearby = env.data.filter { v ->
            val d = v.distanceFrom(user)
            user == null || (d != null && d <= settings.radiusKm)
        }

        val known = container.settings.knownStatuses()
        val firstRun = known.isEmpty()
        val prefix = if (env.meta.isSample) "[DATA CONTOH] " else ""

        nearby.forEach { v ->
            val before = known[v.code]
            if (!firstRun && before != null && before != v.status) {
                val dist = v.distanceFrom(user)?.let { " (${formatKm(it)} dari Anda)" } ?: ""
                Notifier.show(
                    applicationContext,
                    id = v.code.hashCode(),
                    title = "${prefix}Status ${v.name} berubah",
                    // Ketentuan Teknis 8.1: sumber, waktu berlaku/pembaruan, dan keterangan bukan kanal resmi
                    body = "Status kini: ${v.status}$dist, berlaku sejak ${v.levelSince?.let(::formatDateId) ?: "-"}. " +
                        "Sebelumnya: $before. " +
                        "Sumber: ${env.meta.source}. ${env.meta.disclaimer}",
                    volcanoCode = v.code,
                )
            }
        }
        container.settings.saveKnownStatuses(env.data.associate { it.code to it.status })
        return Result.success()
    }

    companion object {
        private const val NAME = "status_check"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<StatusCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}
