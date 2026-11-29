package com.example.musicplayer.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.musicplayer.R
import com.example.musicplayer.data.Song
import com.example.musicplayer.data.SongGroup
import com.example.musicplayer.data.albumGroups
import com.example.musicplayer.data.artistGroups
import com.example.musicplayer.data.matches
import com.example.musicplayer.data.matchesQuery
import kotlinx.coroutines.flow.first

private const val PAGE_SIZE = 15

enum class LibraryTab(@StringRes val label: Int) {
    SONGS(R.string.tab_songs),
    ALBUMS(R.string.tab_albums),
    ARTISTS(R.string.tab_artists),
}

/** What the user is looking at in the library. */
data class LibraryNavigation(
    val tab: LibraryTab,
    /** Key of the open album or artist, or null while a tab's list is shown. */
    val openGroupKey: String?,
    val query: String,
    val onTabChange: (LibraryTab) -> Unit,
    val onOpenGroup: (String?) -> Unit,
    val onQueryChange: (String) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(
    songs: List<Song>,
    currentMediaId: String?,
    navigation: LibraryNavigation,
    stateHolder: SaveableStateHolder,
    onSongClick: (queue: List<Song>, index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tab = navigation.tab
    val groups = remember(songs, tab) {
        when (tab) {
            LibraryTab.SONGS -> emptyList()
            LibraryTab.ALBUMS -> albumGroups(songs)
            LibraryTab.ARTISTS -> artistGroups(songs)
        }
    }
    // Null again if the open group disappeared from the device.
    val openGroup = groups.firstOrNull { it.key == navigation.openGroupKey }

    Column(modifier) {
        if (openGroup != null) {
            BackHandler { navigation.onOpenGroup(null) }
            // Each screen keeps its own scroll position while the user moves around.
            stateHolder.SaveableStateProvider("$tab/${openGroup.key}") {
                GroupDetail(
                    group = openGroup,
                    tab = tab,
                    currentMediaId = currentMediaId,
                    onBack = { navigation.onOpenGroup(null) },
                    onSongClick = onSongClick,
                )
            }
        } else {
            PrimaryTabRow(selectedTabIndex = tab.ordinal, containerColor = Color.Transparent) {
                LibraryTab.entries.forEach { entry ->
                    Tab(
                        selected = entry == tab,
                        onClick = { navigation.onTabChange(entry) },
                        text = { Text(stringResource(entry.label)) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            stateHolder.SaveableStateProvider(tab.name) {
                if (tab == LibraryTab.SONGS) {
                    SongTab(songs, currentMediaId, navigation, onSongClick)
                } else {
                    GroupTab(groups, tab, navigation)
                }
            }
        }
    }
}

@Composable
private fun SongTab(
    songs: List<Song>,
    currentMediaId: String?,
    navigation: LibraryNavigation,
    onSongClick: (queue: List<Song>, index: Int) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    // The original index travels with each result, because the whole library is the queue.
    val results = remember(songs, navigation.query) {
        songs.withIndex().filter { it.value.matches(navigation.query) }
    }
    SearchField(navigation.query, R.string.search_hint, navigation.onQueryChange)
    PagedList(results, key = { it.value.id }, resetKey = navigation.query) { (index, song) ->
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

@Composable
private fun GroupTab(groups: List<SongGroup>, tab: LibraryTab, navigation: LibraryNavigation) {
    val focusManager = LocalFocusManager.current
    val results = remember(groups, navigation.query) {
        groups.filter { matchesQuery(navigation.query, it.name, it.artist) }
    }
    SearchField(
        query = navigation.query,
        hint = if (tab == LibraryTab.ALBUMS) R.string.search_albums_hint else R.string.search_artists_hint,
        onQueryChange = navigation.onQueryChange,
    )
    PagedList(results, key = { it.key }, resetKey = navigation.query) { group ->
        val count = pluralStringResource(R.plurals.song_count, group.songs.size, group.songs.size)
        val subtitle = if (tab == LibraryTab.ALBUMS) "${albumArtist(group)} · $count" else count
        ListItem(
            modifier = Modifier.clickable {
                focusManager.clearFocus()
                navigation.onOpenGroup(group.key)
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = { Artwork(group.songs.first().artworkUri, Modifier.size(56.dp)) },
            headlineContent = { SingleLine(groupName(group, tab)) },
            supportingContent = { SingleLine(subtitle) },
        )
    }
}

/** The songs of one album or artist. Playing from here queues only these. */
@Composable
private fun GroupDetail(
    group: SongGroup,
    tab: LibraryTab,
    currentMediaId: String?,
    onBack: () -> Unit,
    onSongClick: (queue: List<Song>, index: Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerButton(R.drawable.ic_arrow_back, R.string.cd_back, onBack)
        Artwork(group.songs.first().artworkUri, Modifier.size(72.dp))
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(
                text = groupName(group, tab),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (tab == LibraryTab.ALBUMS) SingleLine(albumArtist(group))
            SingleLine(
                pluralStringResource(R.plurals.song_count, group.songs.size, group.songs.size)
            )
        }
    }
    Button(
        onClick = { onSongClick(group.songs, 0) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Icon(painterResource(R.drawable.ic_play), contentDescription = null)
        Text(stringResource(R.string.play_all), Modifier.padding(start = 8.dp))
    }
    PagedList(group.songs.withIndex().toList(), key = { it.value.id }) { (index, song) ->
        SongRow(
            song = song,
            isCurrent = song.id.toString() == currentMediaId,
            onClick = { onSongClick(group.songs, index) },
        )
    }
}

@Composable
private fun groupName(group: SongGroup, tab: LibraryTab): String = group.name
    ?: stringResource(
        if (tab == LibraryTab.ALBUMS) R.string.unknown_album else R.string.unknown_artist
    )

@Composable
private fun albumArtist(group: SongGroup): String = group.artist
    ?: stringResource(
        if (group.hasSeveralArtists) R.string.various_artists else R.string.unknown_artist
    )

@Composable
private fun SearchField(query: String, @StringRes hint: Int, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        placeholder = { SingleLine(stringResource(hint)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = if (query.isEmpty()) {
            null
        } else {
            {
                PlayerButton(
                    icon = R.drawable.ic_close,
                    description = R.string.cd_clear_search,
                    onClick = { onQueryChange("") },
                )
            }
        },
        singleLine = true,
        shape = CircleShape,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    )
}

/** Starts with one page and grows when its last row is reached. */
@Composable
private fun <T> PagedList(
    items: List<T>,
    key: (T) -> Any,
    resetKey: String = "",
    row: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) {
        Text(
            text = stringResource(R.string.search_no_results),
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            textAlign = TextAlign.Center,
        )
        return
    }
    // Saved with the scroll position, so coming back lands on the same row.
    var visibleCount by rememberSaveable(resetKey) { mutableIntStateOf(PAGE_SIZE) }
    val listState = rememberSaveable(resetKey, saver = LazyListState.Saver) { LazyListState() }
    LaunchedEffect(listState, items.size, visibleCount) {
        if (visibleCount >= items.size) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo }.first { layout ->
            // The item count check skips a layout that predates the current page.
            layout.totalItemsCount == visibleCount &&
                layout.visibleItemsInfo.lastOrNull()?.index == visibleCount - 1
        }
        visibleCount += PAGE_SIZE
    }
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        items(items.take(visibleCount), key = key) { row(it) }
    }
}

@Composable
private fun SingleLine(text: String) {
    Text(text = text, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        supportingContent = { SingleLine(song.artist ?: stringResource(R.string.unknown_artist)) },
        trailingContent = { Text(formatDuration(song.durationMs)) },
    )
}
