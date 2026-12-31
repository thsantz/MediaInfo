package br.com.mediainfo.playback

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

/**
 * Observes media sessions exposed by Android after the user grants notification-listener access.
 * This does not expose private decoder or DRM-protected stream internals.
 */
class PlaybackNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i(TAG, "Notification listener connected")
        refreshActiveSessions()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        refreshActiveSessions()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        refreshActiveSessions()
    }

    private fun refreshActiveSessions() {
        try {
            val manager = getSystemService(MediaSessionManager::class.java)
            val sessions = manager?.getActiveSessions(
                ComponentName(this, PlaybackNotificationListener::class.java)
            ).orEmpty()

            val snapshots = sessions.map { controller ->
                val metadata = controller.metadata
                val state = controller.playbackState
                val position = state?.position?.takeIf { it >= 0L }

                PlaybackSnapshot(
                    packageName = controller.packageName,
                    appLabel = resolveAppLabel(controller.packageName),
                    title = metadata.stringValue(MediaMetadata.METADATA_KEY_TITLE),
                    artist = metadata.stringValue(MediaMetadata.METADATA_KEY_ARTIST),
                    album = metadata.stringValue(MediaMetadata.METADATA_KEY_ALBUM),
                    durationMs = metadata.longValue(MediaMetadata.METADATA_KEY_DURATION),
                    positionMs = TechnicalValue(
                        value = position,
                        status = if (position != null) EvidenceStatus.CONFIRMED
                            else EvidenceStatus.UNAVAILABLE,
                        source = "Android MediaSession"
                    ),
                    playbackState = state.toReadableState(),
                    observedAtEpochMs = System.currentTimeMillis()
                )
            }

            PlaybackSessionStore.publish(snapshots)
            snapshots.forEach { Log.d(TAG, "Session observed: $it") }
        } catch (security: SecurityException) {
            Log.w(TAG, "Media session access unavailable", security)
            PlaybackSessionStore.publish(emptyList())
        } catch (error: Exception) {
            Log.e(TAG, "Unable to inspect active media sessions", error)
            PlaybackSessionStore.publish(emptyList())
        }
    }

    private fun resolveAppLabel(packageName: String): String =
        try {
            val app = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(app).toString()
        } catch (_: Exception) {
            packageName
        }

    private fun MediaMetadata?.stringValue(key: String): TechnicalValue<String> {
        val value = this?.getString(key)?.takeIf { it.isNotBlank() }
        return TechnicalValue(
            value = value,
            status = if (value != null) EvidenceStatus.CONFIRMED else EvidenceStatus.UNAVAILABLE,
            source = "Android MediaSession metadata"
        )
    }

    private fun MediaMetadata?.longValue(key: String): TechnicalValue<Long> {
        val value = this?.getLong(key)?.takeIf { it > 0L }
        return TechnicalValue(
            value = value,
            status = if (value != null) EvidenceStatus.CONFIRMED else EvidenceStatus.UNAVAILABLE,
            source = "Android MediaSession metadata"
        )
    }

    private fun PlaybackState?.toReadableState(): String = when (this?.state) {
        PlaybackState.STATE_PLAYING -> "Reproduzindo"
        PlaybackState.STATE_PAUSED -> "Pausado"
        PlaybackState.STATE_BUFFERING -> "Carregando"
        PlaybackState.STATE_CONNECTING -> "Conectando"
        PlaybackState.STATE_STOPPED -> "Parado"
        PlaybackState.STATE_ERROR -> "Erro"
        PlaybackState.STATE_NONE, null -> "Estado indisponível"
        else -> "Outro estado"
    }

    private companion object {
        const val TAG = "MediaInfoPlayback"
    }
}
