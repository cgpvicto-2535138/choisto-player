package com.choisto.player.download

import android.app.Notification
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Scheduler
import androidx.media3.exoplayer.workmanager.WorkManagerScheduler
import com.choisto.player.ChoistoApplication
import com.choisto.player.R

/**
 * Foreground service that hosts Media3's [DownloadManager]. The actual queueing, parallelism,
 * resume-after-reboot and persistence are handled by Media3 + WorkManager; this class only wires
 * the manager, the scheduler and the progress notification.
 */
@OptIn(markerClass = [UnstableApi::class])
class ChoistoDownloadService : DownloadService(
    FOREGROUND_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    DOWNLOAD_CHANNEL_ID,
    R.string.download_channel_name,
    /* channelDescriptionResourceId = */ 0,
) {
    override fun getDownloadManager(): DownloadManager =
        (application as ChoistoApplication).container.downloadManager

    override fun getScheduler(): Scheduler =
        WorkManagerScheduler(this, WORK_NAME)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMethodFlags: Int,
    ): Notification {
        val container = (application as ChoistoApplication).container
        return container.downloadNotificationHelper.buildProgressNotification(
            /* context = */ this,
            /* smallIcon = */ android.R.drawable.stat_sys_download,
            /* contentIntent = */ null,
            /* message = */ null,
            downloads,
            notMethodFlags,
        )
    }

    companion object {
        const val DOWNLOAD_CHANNEL_ID = "choisto_downloads"
        const val FOREGROUND_NOTIFICATION_ID = 1
        private const val WORK_NAME = "choisto-downloads"
    }
}
