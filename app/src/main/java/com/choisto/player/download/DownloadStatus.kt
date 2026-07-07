package com.choisto.player.download

/** Stable, UI-facing download state (decoupled from Media3's internal Download constants). */
enum class DownloadStatus {
    NONE,
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
}
