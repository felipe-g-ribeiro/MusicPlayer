package com.example.musicplayer.ui

import android.app.Application
import android.content.ComponentName
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicplayer.data.Song
import com.example.musicplayer.data.SongRepository
import com.example.musicplayer.playback.PlaybackService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LibraryState {
    data object Loading : LibraryState
    data class Loaded(val songs: List<Song>) : LibraryState
    data object Error : LibraryState
}

data class NowPlaying(
    val mediaId: String,
    val metadata: MediaMetadata,
    val showPlayButton: Boolean,
    val durationMs: Long,
    val hasNext: Boolean,
    val shuffleEnabled: Boolean,
    @Player.RepeatMode val repeatMode: Int,
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SongRepository(application.contentResolver)
    private var loadJob: Job? = null

    private val _library = MutableStateFlow<LibraryState>(LibraryState.Loading)
    val library: StateFlow<LibraryState> = _library.asStateFlow()

    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()

    private val _playbackFailed = MutableStateFlow(false)
    val playbackFailed: StateFlow<Boolean> = _playbackFailed.asStateFlow()

    private val controllerFuture = MediaController.Builder(
        application,
        SessionToken(application, ComponentName(application, PlaybackService::class.java)),
    ).buildAsync()
    private var controller: MediaController? = null

    /** Polled only while the UI is collecting it. */
    val positionMs: StateFlow<Long> = flow {
        while (true) {
            emit(controller?.currentPosition ?: 0L)
            delay(500)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), 0L)

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish(player)

        override fun onPlayerError(error: PlaybackException) {
            Log.w(TAG, "Playback failed", error)
            _playbackFailed.value = true
        }
    }

    init {
        controllerFuture.addListener(
            {
                if (controllerFuture.isCancelled) return@addListener
                try {
                    val connected = controllerFuture.get()
                    controller = connected
                    connected.addListener(playerListener)
                    publish(connected)
                } catch (e: Exception) {
                    Log.e(TAG, "Could not connect to the playback service", e)
                    _playbackFailed.value = true
                }
            },
            ContextCompat.getMainExecutor(application),
        )
    }

    fun loadLibrary() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_library.value !is LibraryState.Loaded) _library.value = LibraryState.Loading
            _library.value = try {
                LibraryState.Loaded(repository.loadSongs())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not load songs", e)
                LibraryState.Error
            }
        }
    }

    /** Plays [songs] as the queue, starting at [index]. */
    fun play(songs: List<Song>, index: Int) {
        val player = controller ?: return
        player.setMediaItems(songs.map { it.toMediaItem() }, index, 0L)
        player.prepare()
        player.play()
    }

    @OptIn(UnstableApi::class)
    fun togglePlayPause() {
        Util.handlePlayPauseButtonAction(controller)
    }

    fun skipToPrevious() {
        controller?.seekToPrevious()
    }

    fun skipToNext() {
        controller?.seekToNextMediaItem()
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    /** Off, then all songs, then the current song. */
    fun cycleRepeatMode() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun onPlaybackErrorShown() {
        _playbackFailed.value = false
    }

    @OptIn(UnstableApi::class)
    private fun publish(player: Player) {
        _nowPlaying.value = player.currentMediaItem?.let { item ->
            NowPlaying(
                mediaId = item.mediaId,
                metadata = player.mediaMetadata,
                showPlayButton = Util.shouldShowPlayButton(player),
                durationMs = player.duration.coerceAtLeast(0L),
                hasNext = player.hasNextMediaItem(),
                shuffleEnabled = player.shuffleModeEnabled,
                repeatMode = player.repeatMode,
            )
        }
    }

    private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(id.toString())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUri)
                .build()
        )
        .build()

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controller = null
        MediaController.releaseFuture(controllerFuture)
    }

    private companion object {
        const val TAG = "PlayerViewModel"
    }
}
