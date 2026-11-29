package com.example.musicplayer.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.musicplayer.R
import com.example.musicplayer.data.Song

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
    navigation: LibraryNavigation,
    stateHolder: SaveableStateHolder,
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

        state is LibraryState.Loaded -> LibraryContent(
            songs = state.songs,
            currentMediaId = currentMediaId,
            navigation = navigation,
            stateHolder = stateHolder,
            onSongClick = onSongClick,
            // Consuming the Scaffold insets keeps imePadding from counting them twice.
            modifier = fill
                .consumeWindowInsets(contentPadding)
                .imePadding(),
        )
    }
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
