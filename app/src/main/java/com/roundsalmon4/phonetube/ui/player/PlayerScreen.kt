package com.roundsalmon4.phonetube.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.util.Log
import android.util.Rational
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.ui.compose.PlayerSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

import com.roundsalmon4.phonetube.core.engine.model.bestCastUrl
import com.roundsalmon4.phonetube.core.cast.toCastSubtitles
import com.roundsalmon4.phonetube.ui.cast.CastViewModel
import com.roundsalmon4.phonetube.ui.components.AddToPlaylistDialog
import com.roundsalmon4.phonetube.ui.components.CastDeviceDialog
import com.roundsalmon4.phonetube.ui.components.WebViewDialog
import com.roundsalmon4.phonetube.ui.components.formatDuration
import com.roundsalmon4.phonetube.ui.components.openLink

@Composable
fun PlayerScreen(
    videoId: String,
    onBackClick: () -> Unit,
    onChannelClick: ((String) -> Unit)? = null,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val sponsorSegments by viewModel.sponsorSegments.collectAsStateWithLifecycle()
    val showSpeedPicker by viewModel.showSpeedPicker.collectAsStateWithLifecycle()
    val showQualityPicker by viewModel.showQualityPicker.collectAsStateWithLifecycle()
    val showSubtitlePicker by viewModel.showSubtitlePicker.collectAsStateWithLifecycle()
    val showAudioPicker by viewModel.showAudioPicker.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val description by viewModel.description.collectAsStateWithLifecycle()
    val chapters by viewModel.chapters.collectAsStateWithLifecycle()
    val showChapterPicker by viewModel.showChapterPicker.collectAsStateWithLifecycle()
    val viewCount by viewModel.viewCount.collectAsStateWithLifecycle()
    val likeCount by viewModel.likeCount.collectAsStateWithLifecycle()
    val subscriberCount by viewModel.subscriberCount.collectAsStateWithLifecycle()
    val openLinksIn by viewModel.openLinksIn.collectAsStateWithLifecycle()
    val showAddToPlaylist by viewModel.showAddToPlaylist.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var controlsVisible by remember { mutableStateOf(true) }
    var expanded by remember { mutableStateOf(false) }
    var webViewUrl by remember { mutableStateOf<String?>(null) }
    var webViewTitle by remember { mutableStateOf("") }

    val context = LocalContext.current
    val activity = context as? Activity
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val landscapeLock by viewModel.landscapeLock.collectAsStateWithLifecycle()
    val screenProtection by viewModel.screenProtection.collectAsStateWithLifecycle()
    val pipEnabled by viewModel.pipEnabled.collectAsStateWithLifecycle()
    val volume by viewModel.volume.collectAsStateWithLifecycle()
    val muted by viewModel.muted.collectAsStateWithLifecycle()
    val doubleTapSeekForwardSeconds by viewModel.doubleTapSeekForwardSeconds.collectAsStateWithLifecycle()
    val doubleTapSeekRewindSeconds by viewModel.doubleTapSeekRewindSeconds.collectAsStateWithLifecycle()

    // Casting to a companion PhoneTV receiver over WebSocket
    val castViewModel: CastViewModel = hiltViewModel()
    val castDevices by castViewModel.devices.collectAsStateWithLifecycle()
    val nearbyDevices by castViewModel.nearby.collectAsStateWithLifecycle()
    val discoveryState by castViewModel.discoveryState.collectAsStateWithLifecycle()
    val pendingSave by castViewModel.pendingSave.collectAsStateWithLifecycle()
    val castConnection by castViewModel.connectionState.collectAsStateWithLifecycle()
    val isCasting by castViewModel.isCasting.collectAsStateWithLifecycle()
    val tvStatus by castViewModel.tvStatus.collectAsStateWithLifecycle()
    var showCastDialog by remember { mutableStateOf(false) }
    var avSyncMs by remember { mutableStateOf(0) }
    val castScope = rememberCoroutineScope()

    // Find PhoneTV receivers over mDNS while the player is open.
    LaunchedEffect(Unit) { castViewModel.startDiscovery() }
    DisposableEffect(Unit) {
        onDispose { castViewModel.stopDiscovery() }
    }

    // While casting, the phone UI mirrors the TV's playback (position,
    // duration, playing state) so the timeline stays in sync even when the TV
    // is controlled from its own remote.
    val displayState = if (isCasting) {
        playbackState.copy(
            currentPosition = tvStatus.position,
            duration = tvStatus.duration,
            isPlaying = tvStatus.state == "playing",
            isBuffering = tvStatus.state == "buffering"
        )
    } else {
        playbackState
    }

    // If the TV ends the cast (e.g. via its remote), pick playback back up
    // on the phone from where the TV stopped.
    var wasCasting by remember { mutableStateOf(isCasting) }
    LaunchedEffect(isCasting) {
        if (wasCasting && !isCasting) {
            val tvPos = castViewModel.tvStatus.value.position
            if (tvPos > 0L) viewModel.seekTo(tvPos)
            viewModel.resumePlayback()
        }
        wasCasting = isCasting
    }

    // Surface a cast connection problem (e.g. the phone's VPN/network blocking
    // the local path to the TV) instead of failing silently.
    LaunchedEffect(castViewModel.lastError.value) {
        castViewModel.lastError.value?.let { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
            castViewModel.consumeError()
        }
    }

// Mirrors transport actions to the TV while casting: the phone's own player
// stays paused (it's only primed for resume), so a tap toggles the TV only.
val mirrorTogglePlayPause: () -> Unit = {
    if (isCasting) {
        if (tvStatus.state == "playing") {
            castViewModel.pause()
            viewModel.pausePlayback()
        } else {
            castViewModel.resume()
        }
    } else {
        viewModel.togglePlayPause()
    }
}

    val seekByWithCast: (Long) -> Unit = { offset ->
        viewModel.seekBy(offset)
        if (isCasting) castViewModel.seekTo(displayState.currentPosition + offset)
    }

    // PiP button available while actively playing (or rebuffering). Reused for
    // both orientations; null hides the button.
    val onPipClick: (() -> Unit)? = if (pipEnabled && (playbackState.isPlaying || playbackState.isBuffering)) {
        {
            val width = playbackState.videoWidth
            val height = playbackState.videoHeight
            val ratio = if (width > 0 && height > 0) Rational(width, height) else Rational(16, 9)
            activity?.enterPictureInPictureMode(
                PictureInPictureParams.Builder().setAspectRatio(ratio).build()
            )
        }
    } else null

    // Portrait videos (e.g. Shorts) should stay in portrait; otherwise respect the landscape lock.
    val isPortraitVideo = playbackState.videoHeight > playbackState.videoWidth
    LaunchedEffect(landscapeLock, isPortraitVideo) {
        activity?.requestedOrientation = when {
            isPortraitVideo -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            landscapeLock -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Hide system bars while player is visible, restore on exit
    // Apply FLAG_SECURE when screen protection is enabled
    LaunchedEffect(screenProtection) {
        activity?.window?.let { win ->
            if (screenProtection) {
                win.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            } else {
                win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    // Keep the screen awake while playback is actually playing (music or IPTV)
    // so the device does not auto-lock mid-stream.
    LaunchedEffect(playbackState.isPlaying) {
        val window = activity?.window
        if (playbackState.isPlaying) {
            window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(Unit) {
        val controller = activity?.let {
            WindowCompat.getInsetsController(it.window, it.window.decorView)
        }
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Auto-hide controls
    LaunchedEffect(controlsVisible, playbackState.isPlaying) {
        if (controlsVisible && playbackState.isPlaying) {
            delay(4000)
            controlsVisible = false
        }
    }

    BackHandler { onBackClick() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                controlsVisible = !controlsVisible
            }
    ) {
        when (val state = uiState) {
            is PlayerUiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }
            is PlayerUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            is PlayerUiState.MobileDataConfirm -> {
                MobileDataWarningDialog(
                    onPlay = { viewModel.confirmMobilePlayback() },
                    onDontAskAgain = {
                        viewModel.disableMobileWarning()
                        viewModel.confirmMobilePlayback()
                    },
                    onCancel = onBackClick
                )
            }
            is PlayerUiState.Ready -> {
                val player = viewModel.playerController.exoPlayer

                if (isLandscape) {
                    // Landscape: full screen player
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        PlayerSurface(
                            player = player,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = Color.White
                            )
                        }
                        DoubleTapSeekOverlay(
                            forwardSeekStepMs = doubleTapSeekForwardSeconds * 1000L,
                            rewindSeekStepMs = doubleTapSeekRewindSeconds * 1000L,
                            onTap = { controlsVisible = !controlsVisible },
                            onSeekBy = seekByWithCast,
                            modifier = Modifier.fillMaxSize()
                        )
                        PlayerControls(
                            state = displayState,
                            title = state.streamInfo.title,
                            sponsorSegments = sponsorSegments,
                            chapters = chapters,
                            onBackClick = onBackClick,
                            onTogglePlayPause = mirrorTogglePlayPause,
                            onSeekTo = { viewModel.seekTo(it); if (isCasting) castViewModel.seekTo(it) },
                            onSeekBy = seekByWithCast,
                            onSpeedClick = if (state.streamInfo.isLive || state.streamInfo.isLiveContent) null else ({ viewModel.showSpeedPicker() }),
                            onQualityClick = { viewModel.showQualityPicker() },
                            onPipClick = onPipClick,
                            volume = volume,
                            muted = muted,
                            onVolumeChange = { viewModel.setVolume(it); if (isCasting) castViewModel.setVolume(it) },
                            onToggleMute = { viewModel.toggleMute(); if (isCasting) castViewModel.setVolume(if (muted) volume else 0f) },
                            onSubtitleClick = { viewModel.showSubtitlePicker() },
                            onAudioClick = { viewModel.showAudioPicker() },
                            onAddToPlaylistClick = { viewModel.showAddToPlaylist() },
                            onChannelClick = state.streamInfo.channelId.takeIf { it.isNotBlank() }
                                ?.let { channelId -> onChannelClick?.let { { it(channelId) } } },
                            onCastClick = { showCastDialog = true },
                            isCasting = isCasting,
                            visible = controlsVisible,
                            modifier = Modifier.fillMaxSize()
                        )
                        SubtitleOverlay(
                            player = player,
                            fontSizeSp = (maxWidth.value / 30f).coerceIn(14f, 32f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = if (controlsVisible) 120.dp else 16.dp)
                        )
                    }
                } else {
                    // Portrait: player at top with dynamic aspect ratio, info below
                    Column(modifier = Modifier.fillMaxSize()) {
                        val videoWidth = playbackState.videoWidth
                        val videoHeight = playbackState.videoHeight
                        val aspectRatio = if (videoWidth > 0 && videoHeight > 0) {
                            videoWidth.toFloat() / videoHeight.toFloat()
                        } else {
                            16f / 9f
                        }

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspectRatio),
                            contentAlignment = Alignment.Center
                        ) {
                            PlayerSurface(
                                player = player,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.align(Alignment.Center),
                                    color = Color.White
                                )
                            }
                            DoubleTapSeekOverlay(
                                forwardSeekStepMs = doubleTapSeekForwardSeconds * 1000L,
                                rewindSeekStepMs = doubleTapSeekRewindSeconds * 1000L,
                                onTap = { controlsVisible = !controlsVisible },
                                onSeekBy = seekByWithCast,
                                modifier = Modifier.fillMaxSize()
                            )
PlayerControls(
                            state = displayState,
                            title = state.streamInfo.title,
                            sponsorSegments = sponsorSegments,
                            chapters = chapters,
                            onBackClick = onBackClick,
                            onTogglePlayPause = mirrorTogglePlayPause,
                            onSeekTo = { viewModel.seekTo(it); if (isCasting) castViewModel.seekTo(it) },
                            onSeekBy = seekByWithCast,
                            onSpeedClick = if (state.streamInfo.isLive || state.streamInfo.isLiveContent) null else ({ viewModel.showSpeedPicker() }),
                            onQualityClick = { viewModel.showQualityPicker() },
                            onPipClick = onPipClick,
                            volume = volume,
                            muted = muted,
                            onVolumeChange = { viewModel.setVolume(it); if (isCasting) castViewModel.setVolume(it) },
                            onToggleMute = { viewModel.toggleMute(); if (isCasting) castViewModel.setVolume(if (muted) volume else 0f) },
                            onSubtitleClick = { viewModel.showSubtitlePicker() },
                            onAudioClick = { viewModel.showAudioPicker() },
                            onCastClick = { showCastDialog = true },
                            isCasting = isCasting,
                            visible = controlsVisible,
                            modifier = Modifier.fillMaxSize()
                        )
                        SubtitleOverlay(
                                player = player,
                                fontSizeSp = (maxWidth.value / 30f).coerceIn(14f, 32f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = if (controlsVisible) 120.dp else 16.dp)
                            )
                        }

                        // Video info below player in portrait
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = state.streamInfo.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = state.streamInfo.author,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            val stats = listOfNotNull(
                                viewCount?.takeIf { it.isNotBlank() },
                                likeCount?.takeIf { it.isNotBlank() },
                                subscriberCount?.takeIf { it.isNotBlank() }
                            )
                            if (stats.isNotEmpty()) {
                                Text(
                                    text = stats.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            if (chapters.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    items(chapters) { chapter ->
                                        AssistChip(
                                            onClick = { viewModel.seekTo(chapter.startMs); if (isCasting) castViewModel.seekTo(chapter.startMs) },
                                            label = {
                                                Text(
                                                    text = "${chapter.title} • ${formatDuration(chapter.startMs)}",
                                                    maxLines = 1
                                                )
                                            }
                                        )
                                    }
                                }
                                TextButton(onClick = { viewModel.showChapterPicker() }) {
                                    Text("Chapters")
                                }
                            }
                            description?.let { desc ->
                                DescriptionSection(
                                    description = desc,
                                    expanded = expanded,
                                    onToggleExpand = { expanded = !expanded },
                                    onTimestampClick = { seconds ->
                                        viewModel.seekTo(seconds * 1000)
                                        if (isCasting) castViewModel.seekTo(seconds * 1000)
                                    },
                                    onUrlClick = { url ->
                                        openLink(url, openLinksIn, context) { u, title ->
                                            webViewUrl = u
                                            webViewTitle = title
                                        }
                                    }
                                )
                            }
                            Row {
                                TextButton(onClick = { viewModel.showAddToPlaylist() }) {
                                    Text("Add to playlist")
                                }
                                val rawChannelId = state.streamInfo.channelId
                                if (rawChannelId.isNotBlank() && onChannelClick != null) {
                                    val channelId = if (videoId.startsWith("peertube:")) {
                                        videoId.removePrefix("peertube:").substringBefore(":").let { host ->
                                            if (host.isNotBlank()) "peertube:$host:${rawChannelId.removePrefix("peertube:")}" else rawChannelId
                                        }
                                    } else {
                                        rawChannelId
                                    }
                                    if (channelId.isNotBlank()) {
                                        TextButton(onClick = { onChannelClick(channelId) }) {
                                            Text("Go to channel")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    }

    // Bottom sheets
    if (showSpeedPicker) {
        SpeedPickerSheet(
            currentSpeed = playbackState.playbackSpeed,
            onSpeedSelected = { speed -> viewModel.setPlaybackSpeed(speed); if (isCasting) castViewModel.setSpeed(speed) },
            onDismiss = { viewModel.hideSpeedPicker() }
        )
    }

    if (showChapterPicker) {
        ChapterPickerSheet(
            chapters = chapters,
            currentPositionMs = playbackState.currentPosition,
            onChapterSelected = { chapter -> viewModel.seekTo(chapter.startMs); if (isCasting) castViewModel.seekTo(chapter.startMs) },
            onDismiss = { viewModel.hideChapterPicker() }
        )
    }

    if (showQualityPicker) {
        val streamInfo = (uiState as? PlayerUiState.Ready)?.streamInfo
        if (streamInfo != null) {
            QualityPickerSheet(
                formats = streamInfo.adaptiveFormats,
                currentQualityLabel = playbackState.currentQualityLabel,
                onQualitySelected = { height, fps -> viewModel.selectVideoTrack(height, fps) },
                onDismiss = { viewModel.hideQualityPicker() }
            )
        }
    }

    if (showSubtitlePicker) {
        SubtitlePickerSheet(
            subtitles = playbackState.availableSubtitleTracks,
            isSubtitlesEnabled = playbackState.isSubtitlesEnabled,
            onSubtitleSelected = { viewModel.selectSubtitle(it) },
            onDismiss = { viewModel.hideSubtitlePicker() }
        )
    }

    if (showAudioPicker) {
        AudioTrackPickerSheet(
            audioTracks = playbackState.availableAudioTracks,
            selectedAudioTrackIndex = playbackState.selectedAudioTrackIndex,
            onAudioTrackSelected = { viewModel.selectAudioTrack(it) },
            onDismiss = { viewModel.hideAudioPicker() }
        )
    }

    if (showAddToPlaylist) {
        AddToPlaylistDialog(
            videoTitle = (viewModel.uiState.value as? PlayerUiState.Ready)?.streamInfo?.title ?: "",
            playlists = playlists,
            onDismiss = { viewModel.hideAddToPlaylist() },
            onAddToPlaylist = { viewModel.addToPlaylist(it) },
            onCreatePlaylist = { viewModel.createPlaylistAndAdd(it) }
        )
    }

    if (showCastDialog) {
        CastDeviceDialog(
            devices = castDevices,
            nearbyDevices = nearbyDevices,
            scanState = discoveryState,
            connectionState = castConnection,
            avSyncMs = avSyncMs,
            onAvSyncChange = { avSyncMs = it; castViewModel.setAvSync(it) },
            onConnect = { device ->
                val readyState = viewModel.uiState.value as? PlayerUiState.Ready
                val info = readyState?.streamInfo
                val url = info?.bestCastUrl()
                if (url != null) {
                    Log.d("CastScreen", "Casting '${info.title}' from ${device.name}")
                    viewModel.pausePlayback()
                    viewModel.markCurrentVideoCasted()
                    castScope.launch {
                        castViewModel.startCast(
                            device = device,
                            url = url,
                            title = info.title,
                            positionMs = playbackState.currentPosition,
                            subtitles = info.subtitles.takeIf { it.isNotEmpty() }?.toCastSubtitles(),
                            quality = viewModel.defaultQualityHeight(),
                            speed = viewModel.sessionPlaybackSpeed,
                            activeSubtitleIndex = viewModel.activeCastSubtitleIndex(info.subtitles)
                        )
                    }
                }
                showCastDialog = false
            },
            onDisconnect = {
                val tvPos = castViewModel.tvStatus.value.position
                if (tvPos > 0L) viewModel.seekTo(tvPos)
                viewModel.resumePlayback()
                castViewModel.stopCasting()
                showCastDialog = false
            },
            onAddDevice = { name, host, port -> castViewModel.addDevice(name, host, port) },
            onRemoveDevice = { host -> castViewModel.removeDevice(host) },
            onDismiss = { showCastDialog = false }
        )
    }

    pendingSave?.let { pending ->
        AlertDialog(
            onDismissRequest = { castViewModel.dismissPendingSave() },
            title = { Text("Save this TV?") },
            text = {
                Text(
                    "Save ${pending.device.name.ifBlank { pending.device.host }} to your devices? " +
                        "Saved devices are included in import/export backups."
                )
            },
            confirmButton = {
                TextButton(onClick = { castViewModel.confirmPendingSave() }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { castViewModel.dismissPendingSave() }) { Text("Not now") }
            }
        )
    }

    webViewUrl?.let { url ->
        WebViewDialog(
            url = url,
            title = webViewTitle,
            onDismiss = { webViewUrl = null }
        )
    }
}

@Composable
private fun DescriptionSection(
    description: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onTimestampClick: (Long) -> Unit,
    onUrlClick: (String) -> Unit
) {
    val timestampRegex = Regex("""(\d{1,2}:)?(\d{1,2}):(\d{2})""")
    val urlRegex = Regex("""https?://[^\s()]+(?:\.[^\s()]+)*""")
    val annotatedString = buildAnnotatedString {
        val text = if (expanded) description else description.lines().take(2).joinToString("\n")
        var lastIndex = 0
        val allMatches = (timestampRegex.findAll(text).map { Triple(it.range, "timestamp", it.value) } +
                urlRegex.findAll(text).map { Triple(it.range, "url", it.value) })
            .sortedBy { it.first.first }
        for ((range, type, value) in allMatches) {
            if (range.first > lastIndex) {
                append(text.substring(lastIndex, range.first))
            }
            when (type) {
                "timestamp" -> {
                    val groups = timestampRegex.find(value)?.groupValues ?: continue
                    val hours = groups[1].trimEnd(':').toIntOrNull() ?: 0
                    val minutes = groups[2].toInt()
                    val seconds = groups[3].toInt()
                    val totalSeconds = hours * 3600L + minutes * 60L + seconds
                    pushStringAnnotation("ts_$totalSeconds", value)
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)) {
                        append(value)
                    }
                    pop()
                }
                "url" -> {
                    pushStringAnnotation("url", value)
                    withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                        append(value)
                    }
                    pop()
                }
            }
            lastIndex = range.last + 1
        }
        if (lastIndex < text.length) {
            append(text.substring(lastIndex))
        }
    }

    Column(modifier = Modifier.padding(top = 8.dp)) {
        ClickableText(
            text = annotatedString,
            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.7f)),
            maxLines = if (expanded) Int.MAX_VALUE else 2,
            onClick = { offset ->
                annotatedString.getStringAnnotations(offset, offset).firstOrNull()?.let { annotation ->
                    when (annotation.tag) {
                        "url" -> onUrlClick(annotation.item)
                        else -> {
                            val seconds = annotation.tag.removePrefix("ts_").toLongOrNull()
                            if (seconds != null) onTimestampClick(seconds)
                        }
                    }
                }
            }
        )
        if (description.lines().size > 2) {
            TextButton(onClick = onToggleExpand) {
                Text(if (expanded) "Show less" else "Show more")
            }
        }
    }
}

@Composable
private fun MobileDataWarningDialog(
    onPlay: () -> Unit,
    onDontAskAgain: () -> Unit,
    onCancel: () -> Unit
) {
    var dontAskAgain by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Mobile data") },
        text = {
            Column {
                Text("Playing over mobile data can use a lot of your data plan.")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dontAskAgain = !dontAskAgain }
                        .padding(top = 12.dp)
                ) {
                    Checkbox(checked = dontAskAgain, onCheckedChange = { dontAskAgain = it })
                    Text("Don't ask again")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (dontAskAgain) onDontAskAgain() else onPlay() }) {
                Text("Play")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel") }
        }
    )
}
