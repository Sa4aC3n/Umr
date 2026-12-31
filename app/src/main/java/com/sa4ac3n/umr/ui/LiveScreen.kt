package com.sa4ac3n.umr.ui

import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.sa4ac3n.umr.R

/** Each channel lists its primary stream first, then the backup. */
private enum class LiveChannel(@StringRes val label: Int, val urls: List<String>) {
    MAKKAH(
        R.string.channel_makkah,
        listOf(
            "http://m.live.net.sa:1935/live/quran/playlist.m3u8",
            "https://cdn-globecast.akamaized.net/live/eds/saudi_quran/hls_roku/index.m3u8"
        )
    ),
    MADINAH(
        R.string.channel_madinah,
        listOf(
            "http://m.live.net.sa:1935/live/sunnah/playlist.m3u8",
            "https://cdn-globecast.akamaized.net/live/eds/saudi_sunnah/hls_roku/index.m3u8"
        )
    )
}

@Composable
fun LiveScreen(contentPadding: PaddingValues) {
    var channel by rememberSaveable { mutableStateOf(LiveChannel.MAKKAH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.card_live_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LiveChannel.entries.forEach {
                FilterChip(
                    selected = channel == it,
                    onClick = { channel = it },
                    label = { Text(stringResource(it.label)) }
                )
            }
        }
        LivePlayer(channel)
        Text(
            text = stringResource(R.string.live_needs_network),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LivePlayer(channel: LiveChannel) {
    val context = LocalContext.current
    var started by remember(channel) { mutableStateOf(false) }
    var failed by remember(channel) { mutableStateOf(false) }
    var urlIndex by remember(channel) { mutableStateOf(0) }

    val player = remember {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(AudioAttributes.DEFAULT, true)
            setHandleAudioBecomingNoisy(true)
        }
    }

    fun play(index: Int) {
        urlIndex = index
        failed = false
        started = true
        player.setMediaItem(MediaItem.fromUri(channel.urls[index]))
        player.prepare()
        player.play()
    }

    // Release the player when leaving the screen, and pause it in the background.
    DisposableEffect(player) {
        val lifecycle = context.findLifecycleOwner()?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            player.release()
        }
    }

    DisposableEffect(channel) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                when {
                    error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW -> {
                        player.seekToDefaultPosition()
                        player.prepare()
                    }
                    urlIndex < channel.urls.lastIndex -> play(urlIndex + 1)
                    else -> failed = true
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.stop()
            player.clearMediaItems()
        }
    }

    AndroidView(
        factory = { PlayerView(it).apply { keepScreenOn = true } },
        update = { it.player = player },
        onRelease = { it.player = null },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    )

    if (failed) {
        Text(
            text = stringResource(R.string.live_error),
            color = MaterialTheme.colorScheme.error
        )
    }
    if (!started || failed) {
        Button(onClick = { play(0) }) {
            Text(stringResource(if (failed) R.string.live_retry else R.string.live_play))
        }
    }
}

private tailrec fun Context.findLifecycleOwner(): LifecycleOwner? = when (this) {
    is LifecycleOwner -> this
    is ContextWrapper -> baseContext.findLifecycleOwner()
    else -> null
}
