package br.com.mediainfo.playback

enum class EvidenceStatus {
    CONFIRMED,
    ESTIMATED,
    UNAVAILABLE
}

data class TechnicalValue<T>(
    val value: T?,
    val status: EvidenceStatus,
    val source: String? = null
)

data class PlaybackSnapshot(
    val packageName: String,
    val appLabel: String,
    val title: TechnicalValue<String>,
    val artist: TechnicalValue<String>,
    val album: TechnicalValue<String>,
    val durationMs: TechnicalValue<Long>,
    val positionMs: TechnicalValue<Long>,
    val playbackState: String,
    val observedAtEpochMs: Long
)
