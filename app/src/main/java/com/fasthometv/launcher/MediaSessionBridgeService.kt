package com.fasthometv.launcher

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.KeyEvent
import java.util.concurrent.CopyOnWriteArrayList

data class NowPlayingSnapshot(
    val packageName: String,
    val appDisplayName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val artwork: Bitmap?
)

/**
 * Puente universal de sesiones multimedia (MediaSessionManager + NotificationListenerService)
 * Compatible con Spotify, SoundCloud, YouTube Music, Tidal, Deezer, Plex, Kodi, VLC y cualquier app de audio/video.
 */
class MediaSessionBridgeService : NotificationListenerService() {

    companion object {
        private val listeners = CopyOnWriteArrayList<(NowPlayingSnapshot?) -> Unit>()

        @Volatile
        private var activeController: MediaController? = null

        @Volatile
        private var currentSnapshot: NowPlayingSnapshot? = null

        @Volatile
        private var pausedFromLauncherPkg: String? = null

        @Volatile
        private var pausedFromLauncherUntilMs: Long = 0L

        private val IGNORED_SYSTEM_PACKAGES = setOf(
            "com.android.bluetooth",
            "com.android.systemui",
            "com.google.android.tvrecommendations",
            "com.google.android.gms"
        )

        fun clearLauncherPauseGrace() {
            pausedFromLauncherPkg = null
            pausedFromLauncherUntilMs = 0L
        }

        fun isNotificationAccessGranted(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: ""
                val cn = ComponentName(context, MediaSessionBridgeService::class.java)
                flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString())
            } catch (_: Exception) {
                false
            }
        }

        fun registerListener(context: Context, listener: (NowPlayingSnapshot?) -> Unit) {
            if (!listeners.contains(listener)) {
                listeners.add(listener)
            }
            refreshSessions(context)
            listener(currentSnapshot)
        }

        fun unregisterListener(listener: (NowPlayingSnapshot?) -> Unit) {
            listeners.remove(listener)
        }

        fun getLatestSnapshot(): NowPlayingSnapshot? = currentSnapshot

        fun refreshSessions(context: Context) {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
            val cn = ComponentName(context, MediaSessionBridgeService::class.java)
            val controllers: List<MediaController> = try {
                if (isNotificationAccessGranted(context)) {
                    msm.getActiveSessions(cn)
                } else {
                    msm.getActiveSessions(null)
                }
            } catch (_: SecurityException) {
                try {
                    msm.getActiveSessions(null)
                } catch (_: Exception) {
                    emptyList()
                }
            } catch (_: Exception) {
                emptyList()
            }

            if (controllers.isEmpty()) {
                activeController = null
                updateSnapshot(null)
                return
            }

            val now = System.currentTimeMillis()
            // Mostrar el reproductor SOLO cuando una app multimedia está reproduciendo activamente
            // (o si el usuario acaba de ponerle Pausa directamente desde el mini reproductor del launcher)
            val validControllers = controllers.filter { ctrl ->
                val pkg = ctrl.packageName
                if (pkg == context.packageName || pkg in IGNORED_SYSTEM_PACKAGES) {
                    return@filter false
                }
                val state = ctrl.playbackState?.state
                val isActivelyRunning = state == PlaybackState.STATE_PLAYING ||
                    state == PlaybackState.STATE_BUFFERING ||
                    state == PlaybackState.STATE_CONNECTING ||
                    state == PlaybackState.STATE_FAST_FORWARDING ||
                    state == PlaybackState.STATE_REWINDING ||
                    state == PlaybackState.STATE_SKIPPING_TO_NEXT ||
                    state == PlaybackState.STATE_SKIPPING_TO_PREVIOUS
                if (isActivelyRunning) {
                    if (pausedFromLauncherPkg == pkg) {
                        clearLauncherPauseGrace()
                    }
                    return@filter true
                }
                val isRecentlyPausedFromLauncher = state == PlaybackState.STATE_PAUSED &&
                    pkg == pausedFromLauncherPkg &&
                    now < pausedFromLauncherUntilMs
                isRecentlyPausedFromLauncher
            }

            if (validControllers.isEmpty()) {
                activeController = null
                updateSnapshot(null)
                return
            }

            // Priorizar la sesión que esté reproduciendo actualmente, o aplicaciones de música como Spotify / SoundCloud
            val chosen = validControllers.firstOrNull { ctrl ->
                ctrl.playbackState?.state == PlaybackState.STATE_PLAYING ||
                    ctrl.playbackState?.state == PlaybackState.STATE_BUFFERING
            } ?: validControllers.firstOrNull { ctrl ->
                val p = ctrl.packageName.lowercase()
                p.contains("spotify") || p.contains("soundcloud") || p.contains("music") ||
                    p.contains("deezer") || p.contains("tidal")
            } ?: validControllers.first()

            activeController = chosen
            val snap = extractSnapshot(context, chosen)
            updateSnapshot(snap)
        }

        private fun extractSnapshot(context: Context, controller: MediaController): NowPlayingSnapshot? {
            val meta = controller.metadata
            val pb = controller.playbackState
            val isPlaying = pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING

            val rawTitle = meta?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString()?.trim()
                ?: meta?.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.toString()?.trim()
                ?: ""
            val rawArtist = meta?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString()?.trim()
                ?: meta?.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.toString()?.trim()
                ?: meta?.getText(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.toString()?.trim()
                ?: ""

            val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

            val pkg = controller.packageName
            val appName = resolveFriendlyPlayerName(context, pkg)

            if (rawTitle.isBlank() && rawArtist.isBlank() && !isPlaying) {
                return null
            }

            val safeArt = if (art != null && !art.isRecycled && (art.width > 160 || art.height > 160)) {
                try {
                    Bitmap.createScaledBitmap(art, 128, 128, true)
                } catch (_: Exception) {
                    art
                }
            } else {
                art
            }

            return NowPlayingSnapshot(
                packageName = pkg,
                appDisplayName = appName,
                title = rawTitle.ifBlank { appName },
                artist = rawArtist.ifBlank { if (isPlaying) "Reproduciendo ahora" else "En pausa" },
                isPlaying = isPlaying,
                artwork = safeArt
            )
        }

        private fun resolveFriendlyPlayerName(context: Context, pkg: String): String {
            val lower = pkg.lowercase()
            when {
                lower.contains("spotify") -> return "Spotify"
                lower.contains("soundcloud") -> return "SoundCloud"
                lower.contains("youtube.tvmusic") || lower.contains("apps.youtube.music") -> return "YouTube Music"
                lower.contains("youtube") -> return "YouTube"
                lower.contains("deezer") -> return "Deezer"
                lower.contains("tidal") -> return "TIDAL"
                lower.contains("apple.android.music") -> return "Apple Music"
                lower.contains("vlc") -> return "VLC"
                lower.contains("kodi") -> return "Kodi"
                lower.contains("plex") -> return "Plex"
            }
            return try {
                val pm = context.packageManager
                val ai = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(ai).toString()
            } catch (_: Exception) {
                "Reproductor"
            }
        }

        private fun updateSnapshot(snapshot: NowPlayingSnapshot?) {
            currentSnapshot = snapshot
            for (l in listeners) {
                try {
                    l(snapshot)
                } catch (_: Exception) {
                }
            }
        }

        fun togglePlayPause(context: Context) {
            val ctrl = activeController
            if (ctrl != null) {
                try {
                    val state = ctrl.playbackState?.state
                    val isCurrentlyPlaying = state == PlaybackState.STATE_PLAYING ||
                        state == PlaybackState.STATE_BUFFERING
                    if (isCurrentlyPlaying) {
                        pausedFromLauncherPkg = ctrl.packageName
                        pausedFromLauncherUntilMs = System.currentTimeMillis() + 5 * 60_000L
                        ctrl.transportControls.pause()
                    } else {
                        clearLauncherPauseGrace()
                        ctrl.transportControls.play()
                    }
                    return
                } catch (_: Exception) {
                }
            }
            refreshSessions(context)
            SystemCommandRunner.dispatchMediaKeyFallback(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }

        fun skipToNext(context: Context) {
            refreshSessions(context)
            val ctrl = activeController
            if (ctrl != null) {
                try {
                    ctrl.transportControls.skipToNext()
                    return
                } catch (_: Exception) {
                }
            }
            SystemCommandRunner.dispatchMediaKeyFallback(context, KeyEvent.KEYCODE_MEDIA_NEXT)
        }

        fun skipToPrevious(context: Context) {
            refreshSessions(context)
            val ctrl = activeController
            if (ctrl != null) {
                try {
                    ctrl.transportControls.skipToPrevious()
                    return
                } catch (_: Exception) {
                }
            }
            SystemCommandRunner.dispatchMediaKeyFallback(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
    }

    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        val cn = ComponentName(this, MediaSessionBridgeService::class.java)
        val listener = MediaSessionManager.OnActiveSessionsChangedListener {
            refreshSessions(this@MediaSessionBridgeService)
        }
        sessionListener = listener
        try {
            msm.addOnActiveSessionsChangedListener(listener, cn)
        } catch (_: Exception) {
        }
        refreshSessions(this)
    }

    override fun onListenerDisconnected() {
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val listener = sessionListener
        if (msm != null && listener != null) {
            try {
                msm.removeOnActiveSessionsChangedListener(listener)
            } catch (_: Exception) {
            }
        }
        sessionListener = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshSessions(this)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshSessions(this)
    }
}

