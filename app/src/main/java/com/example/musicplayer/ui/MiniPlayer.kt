package com.example.musicplayer.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.musicplayer.R
import com.example.musicplayer.ui.theme.CardGradient

/** Floating card with the current song, shown above the library. */
@Composable
fun MiniPlayer(
    nowPlaying: NowPlaying,
    progress: () -> Float,
    onClick: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.background(CardGradient)) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Keyed by song, so play/pause updates do not restart the animation.
                AnimatedContent(
                    targetState = nowPlaying.mediaId to nowPlaying.metadata,
                    contentKey = { it.first },
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith
                            (slideOutVertically { -it / 2 } + fadeOut())
                    },
                    modifier = Modifier.weight(1f),
                    label = "miniPlayerSong",
                ) { (_, metadata) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Artwork(metadata.artworkUri, Modifier.size(56.dp))
                        Column(Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = metadata.title?.toString().orEmpty(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(),
                            )
                            Text(
                                text = metadata.artist?.toString()
                                    ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee(),
                            )
                        }
                    }
                }
                PlayerButton(
                    icon = R.drawable.ic_skip_previous,
                    description = R.string.cd_previous,
                    onClick = onPrevious,
                    iconModifier = Modifier.size(28.dp),
                )
                FilledIconButton(onClick = onTogglePlayPause, modifier = Modifier.size(52.dp)) {
                    Icon(
                        painter = painterResource(
                            if (nowPlaying.showPlayButton) R.drawable.ic_play else R.drawable.ic_pause
                        ),
                        contentDescription = stringResource(
                            if (nowPlaying.showPlayButton) R.string.cd_play else R.string.cd_pause
                        ),
                        modifier = Modifier.size(32.dp),
                    )
                }
                PlayerButton(
                    icon = R.drawable.ic_skip_next,
                    description = R.string.cd_next,
                    onClick = onNext,
                    iconModifier = Modifier.size(28.dp),
                    enabled = nowPlaying.hasNext,
                )
            }
            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                    .height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}
