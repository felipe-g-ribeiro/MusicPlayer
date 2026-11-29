package com.example.musicplayer.playback

import android.app.PendingIntent
import android.content.ContentUris
import android.content.Intent
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.musicplayer.MainActivity
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlin.random.Random

/** Owns the player, so playback continues while the UI is in the background. */
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(ShuffleFromCurrentSong(player))
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .setCallback(SessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    /** Reshuffles when shuffle is turned on or the queue is replaced while it is on. */
    @OptIn(UnstableApi::class)
    private class ShuffleFromCurrentSong(private val player: ExoPlayer) : Player.Listener {
        private var queue: List<Any> = emptyList()

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            // setShuffleOrder also reports a timeline change, so only act on new queue
            // entries. Otherwise reshuffling would trigger itself forever.
            val window = Timeline.Window()
            val entries = List(timeline.windowCount) { timeline.getWindow(it, window).uid }
            if (entries == queue) return
            queue = entries
            if (player.shuffleModeEnabled) reshuffle()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            if (shuffleModeEnabled) reshuffle()
        }

        private fun reshuffle() {
            val order = shuffledOrder(player.mediaItemCount, player.currentMediaItemIndex)
            if (order.isNotEmpty()) {
                player.setShuffleOrder(DefaultShuffleOrder(order, Random.nextLong()))
            }
        }
    }

    private class SessionCallback : MediaSession.Callback {
        // The service is exported, so the audio URI is built here from the MediaStore id
        // instead of trusting a URI sent by a controller.
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>,
        ): ListenableFuture<List<MediaItem>> {
            val resolved = mediaItems.mapNotNull { item ->
                val id = item.mediaId.toLongOrNull() ?: return@mapNotNull null
                val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                item.buildUpon().setUri(uri).build()
            }
            return Futures.immediateFuture(resolved)
        }
    }
}
