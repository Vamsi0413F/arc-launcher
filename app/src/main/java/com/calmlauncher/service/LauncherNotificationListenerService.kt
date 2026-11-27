package com.calmlauncher.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.calmlauncher.data.model.LauncherNotification
import com.calmlauncher.data.model.MediaPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LauncherNotificationListenerService : NotificationListenerService() {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        updateMediaState(controllers)
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            activeController?.let { updateFromController(it) }
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            activeController?.let { updateFromController(it) }
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        _isConnected.value = true
        refreshNotifications()

        runCatching {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            mediaSessionManager = msm
            val component = ComponentName(this, LauncherNotificationListenerService::class.java)
            msm.addOnActiveSessionsChangedListener(sessionsListener, component)
            updateMediaState(msm.getActiveSessions(component))
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        instance = null
        runCatching {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
            activeController?.unregisterCallback(controllerCallback)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    fun refreshNotifications() {
        val list = runCatching { activeNotifications?.toList() }.getOrNull() ?: return
        val pm = packageManager

        val parsed = list.mapNotNull { sbn ->
            if (sbn.isOngoing && sbn.notification.category == Notification.CATEGORY_TRANSPORT) {
                return@mapNotNull null
            }
            val extras = sbn.notification.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            if (title.isEmpty() && text.isEmpty()) return@mapNotNull null

            val appName = runCatching {
                val ai = pm.getApplicationInfo(sbn.packageName, 0)
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(sbn.packageName)

            val hasReply = sbn.notification.actions?.any { action ->
                action.remoteInputs?.isNotEmpty() == true
            } == true

            LauncherNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifEmpty { appName },
                text = text,
                timestampMillis = sbn.postTime,
                canReply = hasReply
            )
        }.sortedByDescending { it.timestampMillis }

        _notifications.value = parsed

        val counts = mutableMapOf<String, Int>()
        for (n in parsed) {
            counts[n.packageName] = (counts[n.packageName] ?: 0) + 1
        }
        _unreadCounts.value = counts
    }

    private fun updateMediaState(controllers: List<MediaController>?) {
        activeController?.unregisterCallback(controllerCallback)
        val chosen = controllers?.firstOrNull { controller ->
            val state = controller.playbackState?.state
            state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_PAUSED
        } ?: controllers?.firstOrNull()

        activeController = chosen
        if (chosen != null) {
            chosen.registerCallback(controllerCallback)
            updateFromController(chosen)
        } else {
            // Keep last played song info with hasActiveSession = false and isPlaying = false
            val prev = _mediaState.value
            _mediaState.value = prev.copy(isPlaying = false, hasActiveSession = false)
        }
    }

    private fun updateFromController(controller: MediaController) {
        val meta = controller.metadata
        val pb = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: _mediaState.value.title
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: _mediaState.value.artist
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)
            ?: _mediaState.value.durationMs
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val pos = pb?.position ?: _mediaState.value.positionMs

        _mediaState.value = MediaPlaybackState(
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            positionMs = pos.coerceAtLeast(0L),
            durationMs = duration.coerceAtLeast(1L),
            packageName = controller.packageName,
            hasActiveSession = true
        )
    }

    companion object {
        @Volatile
        private var instance: LauncherNotificationListenerService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _notifications = MutableStateFlow<List<LauncherNotification>>(emptyList())
        val notifications: StateFlow<List<LauncherNotification>> = _notifications.asStateFlow()

        private val _unreadCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val unreadCounts: StateFlow<Map<String, Int>> = _unreadCounts.asStateFlow()

        private val _mediaState = MutableStateFlow(
            MediaPlaybackState(
                title = "Nothing playing",
                artist = "Tap Resume to start music",
                isPlaying = false,
                positionMs = 0L,
                durationMs = 100L,
                hasActiveSession = false
            )
        )
        val mediaState: StateFlow<MediaPlaybackState> = _mediaState.asStateFlow()

        fun dismissNotification(key: String) {
            runCatching { instance?.cancelNotification(key) }
            _notifications.value = _notifications.value.filterNot { it.key == key }
        }

        fun clearNotifications(keys: List<String>) {
            val svc = instance ?: return
            keys.forEach { key -> runCatching { svc.cancelNotification(key) } }
            val keySet = keys.toSet()
            _notifications.value = _notifications.value.filterNot { it.key in keySet }
        }

        fun openNotification(context: Context, key: String): Boolean {
            val svc = instance ?: return false
            val sbn = runCatching { svc.activeNotifications?.firstOrNull { it.key == key } }.getOrNull()
                ?: return false
            return runCatching {
                sbn.notification.contentIntent?.send()
                true
            }.getOrDefault(false)
        }

        fun replyToNotification(context: Context, key: String, message: String): Boolean {
            val svc = instance ?: return false
            val sbn = runCatching { svc.activeNotifications?.firstOrNull { it.key == key } }.getOrNull()
                ?: return false
            val action = sbn.notification.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true }
                ?: return false
            val remoteInputs = action.remoteInputs ?: return false
            val intent = Intent()
            val bundle = Bundle()
            for (ri in remoteInputs) {
                bundle.putCharSequence(ri.resultKey, message)
            }
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            return runCatching {
                action.actionIntent.send(context, 0, intent)
                true
            }.getOrDefault(false)
        }

        fun togglePlayPause(context: Context) {
            val svc = instance
            val ctrl = svc?.activeController
            if (ctrl != null) {
                val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
                if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
            } else {
                // Resume last played app if available
                val pkg = _mediaState.value.packageName
                if (!pkg.isNullOrBlank()) {
                    val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(launch) }
                    }
                }
            }
        }

        fun skipNext() {
            instance?.activeController?.transportControls?.skipToNext()
        }

        fun skipPrevious() {
            instance?.activeController?.transportControls?.skipToPrevious()
        }

        fun seekTo(positionMs: Long) {
            instance?.activeController?.transportControls?.seekTo(positionMs)
        }
    }
}
