package com.example.musicplayer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.musicplayer.R
import com.example.musicplayer.data.Song
import com.example.musicplayer.data.matches
import kotlinx.coroutines.flow.first

private const val PAGE_SIZE = 15

private val audioPermission =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

@Composable
fun LibraryScreen(
    state: LibraryState,
    currentMediaId: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onLoad: () -> Unit,
    onSongClick: (songs: List<Song>, index: Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    fun isGranted() = ContextCompat.checkSelfPermission(context, audioPermission) ==
        PackageManager.PERMISSION_GRANTED

    var hasPermission by remember { mutableStateOf(isGranted()) }
    var wasDenied by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        wasDenied = !granted
        if (granted) onLoad()
    }

    // Also picks up a permission granted in Settings and songs added while the app was away.
    LifecycleResumeEffect(Unit) {
        hasPermission = isGranted()
        if (hasPermission) onLoad()
        onPauseOrDispose {}
    }

    val fill = modifier.fillMaxSize().padding(contentPadding)
    when {
        !hasPermission -> Message(R.string.permission_rationale, fill) {
            Button(onClick = { permissionLauncher.launch(audioPermission) }) {
                Text(stringResource(R.string.permission_grant))
            }
            // After repeated denials Android stops showing the dialog, so offer Settings too.
            if (wasDenied) {
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                "package:${context.packageName}".toUri(),
                            )
                        )
                    }
                ) {
                    Text(stringResource(R.string.permission_settings))
                }
            }
        }

        state is LibraryState.Loading -> Box(fill, contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        state is LibraryState.Error -> Message(R.string.library_error, fill) {
            Button(onClick = onLoad) { Text(stringResource(R.string.retry)) }
        }

        state is LibraryState.Loaded && state.songs.isEmpty() ->
            Message(R.string.library_empty, fill) {
                Button(onClick = onLoad) { Text(stringResource(R.string.retry)) }
            }

        state is LibraryState.Loaded -> SearchableSongList(
            songs = state.songs,
            currentMediaId = currentMediaId,
            query = query,
            onQueryChange = onQueryChange,
            onSongClick = onSongClick,
            // Consuming the Scaffold insets keeps imePadding from counting them twice.
            modifier = fill
                .consumeWindowInsets(contentPadding)
                .imePadding(),
        )
    }
}

@Composable
private fun SearchableSongList(
    songs: List<Song>,
    currentMediaId: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onSongClick: (songs: List<Song>, index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    // The original index travels with each result, because the whole library is the queue.
    val results = remember(songs, query) {
        songs.withIndex().filter { it.value.matches(query) }
    }
    // The list starts with one page and grows when its last row is reached.
    var visibleCount by remember(query) { mutableIntStateOf(PAGE_SIZE) }
    val visibleResults = results.take(visibleCount)
    LaunchedEffect(listState, query, results.size, visibleCount) {
        if (visibleCount >= results.size) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo }.first { layout ->
            // The item count check skips a layout that predates the current page.
            layout.totalItemsCount == visibleCount &&
                layout.visibleItemsInfo.lastOrNull()?.index == visibleCount - 1
        }
        visibleCount += PAGE_SIZE
    }
    fun changeQuery(newQuery: String) {
        onQueryChange(newQuery)
        listState.requestScrollToItem(0)
    }

    Column(modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = ::changeQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = if (query.isEmpty()) {
                null
            } else {
                {
                    PlayerButton(
                        icon = R.drawable.ic_close,
                        description = R.string.cd_clear_search,
                        onClick = { changeQuery("") },
                    )
                }
            },
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        )
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.search_no_results),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                textAlign = TextAlign.Center,
            )
        } else {
            LazyColumn(state = listState, modifier = Modifier.weight(1f)) {
                items(visibleResults, key = { it.value.id }) { (index, song) ->
                    SongRow(
                        song = song,
                        isCurrent = song.id.toString() == currentMediaId,
                        onClick = {
                            focusManager.clearFocus()
                            onSongClick(songs, index)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SongRow(song: Song, isCurrent: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { Artwork(song.artworkUri, Modifier.size(48.dp)) },
        headlineContent = {
            Text(
                text = song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        },
        supportingContent = {
            Text(
                text = song.artist ?: stringResource(R.string.unknown_artist),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = { Text(formatDuration(song.durationMs)) },
    )
}

@Composable
private fun Message(textRes: Int, modifier: Modifier, actions: @Composable () -> Unit) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(textRes), textAlign = TextAlign.Center)
        actions()
    }
}
