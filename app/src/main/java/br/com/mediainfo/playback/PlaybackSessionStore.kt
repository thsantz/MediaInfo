package br.com.mediainfo.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-process state shared by the notification listener and the UI.
 * Values are observations only; absent metadata remains unavailable.
 */
object PlaybackSessionStore {
    private val mutableSessions = MutableStateFlow<List<PlaybackSnapshot>>(emptyList())
    val sessions: StateFlow<List<PlaybackSnapshot>> = mutableSessions.asStateFlow()

    fun publish(snapshots: List<PlaybackSnapshot>) {
        mutableSessions.value = snapshots
    }
}
