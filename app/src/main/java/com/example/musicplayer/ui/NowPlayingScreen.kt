package com.example.musicplayer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.musicplayer.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    nowPlaying: NowPlaying,
    positionMs: Long,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.now_playing)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    PlayerButton(R.drawable.ic_arrow_back, R.string.cd_back, onBack)
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Takes the leftover height, so the controls still fit in landscape.
            Artwork(
                uri = nowPlaying.metadata.artworkUri,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(1f),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = nowPlaying.metadata.title?.toString().orEmpty(),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = nowPlaying.metadata.artist?.toString()
                    ?: stringResource(R.string.unknown_artist),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(16.dp))
            SeekBar(nowPlaying.mediaId, positionMs, nowPlaying.durationMs, onSeek)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerButton(
                    icon = R.drawable.ic_shuffle,
                    description = if (nowPlaying.shuffleEnabled) {
                        R.string.cd_shuffle_on
                    } else {
                        R.string.cd_shuffle_off
                    },
                    onClick = onToggleShuffle,
                    highlighted = nowPlaying.shuffleEnabled,
                )
                PlayerButton(
                    icon = R.drawable.ic_skip_previous,
                    description = R.string.cd_previous,
                    onClick = onPrevious,
                    modifier = Modifier.size(64.dp),
                    iconModifier = Modifier.size(40.dp),
                )
                FilledIconButton(onClick = onTogglePlayPause, modifier = Modifier.size(80.dp)) {
                    Icon(
                        painter = painterResource(
                            if (nowPlaying.showPlayButton) R.drawable.ic_play else R.drawable.ic_pause
                        ),
                        contentDescription = stringResource(
                            if (nowPlaying.showPlayButton) R.string.cd_play else R.string.cd_pause
                        ),
                        modifier = Modifier.size(48.dp),
                    )
                }
                PlayerButton(
                    icon = R.drawable.ic_skip_next,
                    description = R.string.cd_next,
                    onClick = onNext,
                    modifier = Modifier.size(64.dp),
                    iconModifier = Modifier.size(40.dp),
                    enabled = nowPlaying.hasNext,
                )
                PlayerButton(
                    icon = if (nowPlaying.repeatMode == Player.REPEAT_MODE_ONE) {
                        R.drawable.ic_repeat_one
                    } else {
                        R.drawable.ic_repeat
                    },
                    description = when (nowPlaying.repeatMode) {
                        Player.REPEAT_MODE_ALL -> R.string.cd_repeat_all
                        Player.REPEAT_MODE_ONE -> R.string.cd_repeat_one
                        else -> R.string.cd_repeat_off
                    },
                    onClick = onCycleRepeatMode,
                    highlighted = nowPlaying.repeatMode != Player.REPEAT_MODE_OFF,
                )
            }
        }
    }
}

@Composable
private fun SeekBar(mediaId: String, positionMs: Long, durationMs: Long, onSeek: (Long) -> Unit) {
    // Non-null while the user drags, so position updates do not move the thumb.
    var dragPosition by remember(mediaId) { mutableStateOf<Float?>(null) }
    val shown = dragPosition ?: positionMs.coerceIn(0L, durationMs).toFloat()
    val description = stringResource(R.string.cd_seek)

    Column(Modifier.fillMaxWidth()) {
        Slider(
            value = shown,
            onValueChange = { dragPosition = it },
            onValueChangeFinished = {
                dragPosition?.let { onSeek(it.toLong()) }
                dragPosition = null
            },
            valueRange = 0f..durationMs.coerceAtLeast(1L).toFloat(),
            enabled = durationMs > 0,
            modifier = Modifier.semantics { contentDescription = description },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatDuration(shown.toLong()), style = MaterialTheme.typography.bodySmall)
            Text(formatDuration(durationMs), style = MaterialTheme.typography.bodySmall)
        }
    }
}
