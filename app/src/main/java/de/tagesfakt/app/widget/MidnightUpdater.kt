package de.tagesfakt.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.tagesfakt.app.data.FactRepository
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/**
 * Aktualisiert das Widget kurz nach Mitternacht und plant sich danach selbst für die
 * nächste Nacht neu. Die Zeit wird jedes Mal frisch berechnet, deshalb verschiebt sich
 * nichts über die Tage, auch nicht bei Sommer- und Winterzeit.
 */
class MidnightUpdateWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // Erst neue Fakten holen (klappt nur mit Internet, sonst bleibt der alte Stand).
        FactRepository.refresh(applicationContext)
        FactWidget().updateAll(applicationContext)
        MidnightUpdater.scheduleNext(applicationContext)
        return Result.success()
    }
}

object MidnightUpdater {
    private const val WORK_NAME = "tagesfakt-midnight-update"

    /** Beim App-Start und beim Hinzufügen des Widgets: nur planen, wenn noch nichts geplant ist. */
    fun ensureScheduled(context: Context) = enqueue(context, ExistingWorkPolicy.KEEP)

    /** Aus dem laufenden Worker: das nächste Update hinten anhängen. */
    fun scheduleNext(context: Context) = enqueue(context, ExistingWorkPolicy.APPEND_OR_REPLACE)

    private fun enqueue(context: Context, policy: ExistingWorkPolicy) {
        val now = LocalDateTime.now()
        val nextRun = now.toLocalDate().plusDays(1).atStartOfDay().plusMinutes(1)
        val delay = Duration.between(now, nextRun)
        val request = OneTimeWorkRequestBuilder<MidnightUpdateWorker>()
            .setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}
