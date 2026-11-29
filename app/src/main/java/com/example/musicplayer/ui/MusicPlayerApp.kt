package com.example.musicplayer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.musicplayer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerApp(viewModel: PlayerViewModel = viewModel()) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val nowPlaying by viewModel.nowPlaying.collectAsStateWithLifecycle()
    val playbackFailed by viewModel.playbackFailed.collectAsStateWithLifecycle()
    var showNowPlaying by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.playback_error)
    LaunchedEffect(playbackFailed) {
        if (playbackFailed) {
            snackbarHostState.showSnackbar(errorMessage)
            viewModel.onPlaybackErrorShown()
        }
    }

    // showNowPlaying stays set while the controller reconnects after the activity is recreated.
    val current = nowPlaying
    if (showNowPlaying && current != null) {
        BackHandler { showNowPlaying = false }
        val positionMs by viewModel.positionMs.collectAsStateWithLifecycle()
        NowPlayingScreen(
            nowPlaying = current,
            positionMs = positionMs,
            onBack = { showNowPlaying = false },
            onTogglePlayPause = viewModel::togglePlayPause,
            onPrevious = viewModel::skipToPrevious,
            onNext = viewModel::skipToNext,
            onSeek = viewModel::seekTo,
        )
    } else {
        Scaffold(
            topBar = { TopAppBar(title = { Text(stringResource(R.string.library_title)) }) },
            bottomBar = {
                if (current != null) {
                    // Read only by the progress bar, so each tick redraws just that.
                    val position = viewModel.positionMs.collectAsStateWithLifecycle()
                    MiniPlayer(
                        nowPlaying = current,
                        progress = {
                            if (current.durationMs > 0) {
                                (position.value.toFloat() / current.durationMs).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                        },
                        onClick = { showNowPlaying = true },
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onPrevious = viewModel::skipToPrevious,
                        onNext = viewModel::skipToNext,
                    )
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            LibraryScreen(
                state = library,
                currentMediaId = current?.mediaId,
                onLoad = viewModel::loadLibrary,
                onSongClick = viewModel::play,
                contentPadding = innerPadding,
            )
        }
    }
}
