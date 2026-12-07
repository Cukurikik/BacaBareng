package com.bacabareng.app.data.download

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.lifecycle.asFlow
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import bacabareng.app.di.AppGraph
import bacabareng.core.metro.metroGraph
import bacabareng.domain.download.service.DownloadPreferences
import bacabareng.i18n.R
import com.bacabareng.app.data.download.model.Download
import com.bacabareng.app.data.notification.Notifications
import com.bacabareng.app.util.system.activeNetworkState
import com.bacabareng.app.util.system.notificationBuilder
import com.bacabareng.app.util.system.setForegroundSafely
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

/**
 * This worker owns the lifecycle of the downloader: it starts the downloader and stops it when the
 * worker is stopped by the system or there's no suitable network available.
 */
class DownloadWorker(context: Context, workerParams: WorkerParameters) : CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.metroGraph()

    @Inject private lateinit var downloader: Downloader

    @Inject private lateinit var downloadPreferences: DownloadPreferences

    init {
        graph.inject(this)
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = applicationContext.notificationBuilder(Notifications.CHANNEL_DOWNLOADER_PROGRESS) {
            setContentTitle(applicationContext.getString(R.string.download_notifier_downloader_title))
            setSmallIcon(android.R.drawable.stat_sys_download)
        }.build()
        return ForegroundInfo(
            Notifications.ID_DOWNLOAD_CHAPTER_PROGRESS,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            },
        )
    }

    override suspend fun doWork(): Result {
        var networkIssue = networkIssue()
        if (networkIssue != null) {
            downloader.stop(networkIssue)
            return Result.failure()
        }

        // A queue of nothing but paused chapters has nothing to do: the
        // downloader would start, find no runnable chapter, and stop
        // again. That is not a failure — a failure would make WorkManager
        // retry a queue the user deliberately paused — so return success
        // without starting it. start() itself is untouched: it still
        // returns true for a paused-only queue, because false means
        // failure to its caller here. An empty queue keeps the old path
        // (start() returns false, so failure) on purpose.
        val queue = downloader.queueState.value
        val hasRunnable = queue.any {
            it.status != Download.State.DOWNLOADED && it.status != Download.State.PAUSED
        }
        if (queue.isNotEmpty() && !hasRunnable) return Result.success()

        if (!downloader.start()) return Result.failure()

        try {
            setForegroundSafely()

            while (networkIssue == null && downloader.isRunning) {
                delay(1.seconds)
                networkIssue = networkIssue()
            }
        } finally {
            // Stopped by WorkManager means already canceled, and taking the lock would then throw instead of stopping
            if (downloader.isRunning && (networkIssue != null || isStopped)) {
                withContext(NonCancellable) { downloader.stop(networkIssue) }
            }
        }

        return Result.success()
    }

    private fun networkIssue(): String? {
        val state = applicationContext.activeNetworkState()
        return when (
            networkBlock(
                isOnline = state.isOnline,
                isWifi = state.isWifi,
                downloadOnlyOverWifi = downloadPreferences.downloadOnlyOverWifi.get(),
            )
        ) {
            NetworkBlock.NO_NETWORK -> applicationContext.getString(R.string.download_notifier_no_network)
            NetworkBlock.WIFI_ONLY -> applicationContext.getString(R.string.download_notifier_text_only_wifi)
            null -> null
        }
    }

    companion object {
        private const val TAG = "Downloader"

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .addTag(TAG)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(TAG, ExistingWorkPolicy.REPLACE, request)
        }

        fun isRunningFlow(context: Context): Flow<Boolean> {
            return WorkManager.getInstance(context)
                .getWorkInfosForUniqueWorkLiveData(TAG)
                .asFlow()
                .map { list -> list.count { it.state == WorkInfo.State.RUNNING } == 1 }
        }
    }
}

/**
 * Why a download cannot start on the current network, or null when it can.
 */
internal enum class NetworkBlock {
    NO_NETWORK,
    WIFI_ONLY,
}

/**
 * The WiFi-only rule, pure so it is testable without Android: offline always blocks, and a
 * metered connection blocks only when downloads are limited to WiFi.
 */
internal fun networkBlock(isOnline: Boolean, isWifi: Boolean, downloadOnlyOverWifi: Boolean): NetworkBlock? {
    return when {
        !isOnline -> NetworkBlock.NO_NETWORK
        downloadOnlyOverWifi && !isWifi -> NetworkBlock.WIFI_ONLY
        else -> null
    }
}
