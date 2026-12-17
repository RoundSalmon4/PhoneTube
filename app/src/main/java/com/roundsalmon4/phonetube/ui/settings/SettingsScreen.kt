package com.roundsalmon4.phonetube.ui.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.roundsalmon4.phonetube.core.datastore.PlayerPreferences
import com.roundsalmon4.phonetube.core.datastore.PreferencesUiState
import com.roundsalmon4.phonetube.core.cast.CastDiscoveryState
import com.roundsalmon4.phonetube.core.cast.ProbeResult
import com.roundsalmon4.phonetube.ui.components.WebViewDialog
import com.roundsalmon4.phonetube.ui.components.openLink
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onLicenseClick: () -> Unit,
    onCreditsClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val showClearHistoryDialog by viewModel.showClearHistoryDialog.collectAsState()
    val showClearPlaylistsDialog by viewModel.showClearPlaylistsDialog.collectAsState()
    val importResult by viewModel.importResult.collectAsState()
    var webViewUrl by remember { mutableStateOf<String?>(null) }
    var webViewTitle by remember { mutableStateOf("") }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = { Text("Settings") },
                scrollBehavior = scrollBehavior
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
        ) {
            PlayerSection(uiState, viewModel)
            SponsorBlockSection(uiState, viewModel)
            FeedsSection(uiState, viewModel)
            SearchSection(uiState, viewModel)
            AppearanceSection(uiState, viewModel)
            CastSection(viewModel)
            DataSection(viewModel, importResult)
            AboutSection(
                onLicenseClick = onLicenseClick,
                onCreditsClick = onCreditsClick,
                openLinksIn = uiState.openLinksIn,
                onWebView = { url, title ->
                    webViewUrl = url
                    webViewTitle = title
                }
            )

            val context = LocalContext.current
            val versionName = remember {
                try {
                    context.packageManager
                        .getPackageInfo(context.packageName, 0).versionName ?: ""
                } catch (_: Exception) { "" }
            }
            Box(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                contentAlignment = Alignment.BottomEnd
            ) {
                Text(
                    text = "v$versionName",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissClearHistoryDialog() },
            title = { Text("Clear History") },
            text = { Text("Are you sure you want to clear your watch history? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearHistory() }) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissClearHistoryDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearPlaylistsDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissClearPlaylistsDialog() },
            title = { Text("Clear Playlists") },
            text = { Text("Are you sure you want to delete all playlists? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.clearPlaylists() }) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissClearPlaylistsDialog() }) {
                    Text("Cancel")
                }
            }
        )
    }

    webViewUrl?.let { url ->
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { webViewUrl = null },
            sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            WebViewDialog(
                url = url,
                title = webViewTitle,
                onDismiss = { webViewUrl = null }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerSection(uiState: PreferencesUiState, viewModel: SettingsViewModel) {
    Column {
        SettingsCategory("Player")

        var speedExpanded by remember { mutableStateOf(false) }
        val speeds = PlayerPreferences.PLAYBACK_SPEEDS.map { "${it}x" }
        val currentSpeed = "${uiState.playbackSpeed}x"

        ExposedDropdownMenuBox(
            expanded = speedExpanded,
            onExpandedChange = { speedExpanded = it }
        ) {
            OutlinedTextField(
                value = currentSpeed,
                onValueChange = {},
                readOnly = true,
                label = { Text("Default Speed") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = speedExpanded) }
            )
            ExposedDropdownMenu(expanded = speedExpanded, onDismissRequest = { speedExpanded = false }) {
                speeds.forEach { speed ->
                    DropdownMenuItem(
                        text = { Text(speed) },
                        onClick = {
                            viewModel.setPlaybackSpeed(speed.removeSuffix("x").toFloat())
                            speedExpanded = false
                        }
                    )
                }
            }
        }

        var qualityExpanded by remember { mutableStateOf(false) }
        val qualities = listOf("AUTO", "2160p", "1080p", "720p", "480p", "360p")

        ExposedDropdownMenuBox(
            expanded = qualityExpanded,
            onExpandedChange = { qualityExpanded = it }
        ) {
            OutlinedTextField(
                value = uiState.defaultQuality,
                onValueChange = {},
                readOnly = true,
                label = { Text("Default Quality") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = qualityExpanded) }
            )
            ExposedDropdownMenu(expanded = qualityExpanded, onDismissRequest = { qualityExpanded = false }) {
                qualities.forEach { quality ->
                    DropdownMenuItem(
                        text = { Text(quality) },
                        onClick = {
                            viewModel.setDefaultQuality(quality)
                            qualityExpanded = false
                        }
                    )
                }
            }
        }

        var forwardExpanded by remember { mutableStateOf(false) }
        val forwardOptions = PlayerPreferences.DOUBLE_TAP_SEEK_OPTIONS
        val currentForward = "${uiState.doubleTapSeekForwardSeconds}s"

        ExposedDropdownMenuBox(
            expanded = forwardExpanded,
            onExpandedChange = { forwardExpanded = it }
        ) {
            OutlinedTextField(
                value = currentForward,
                onValueChange = {},
                readOnly = true,
                label = { Text("Double Tap Forward") },
                supportingText = { Text("Time jumped forward per double tap on the player") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = forwardExpanded) }
            )
            ExposedDropdownMenu(expanded = forwardExpanded, onDismissRequest = { forwardExpanded = false }) {
                forwardOptions.forEach { seconds ->
                    DropdownMenuItem(
                        text = { Text("${seconds}s") },
                        onClick = {
                            viewModel.setDoubleTapSeekForwardSeconds(seconds)
                            forwardExpanded = false
                        }
                    )
                }
            }
        }

        var rewindExpanded by remember { mutableStateOf(false) }
        val rewindOptions = PlayerPreferences.DOUBLE_TAP_SEEK_OPTIONS
        val currentRewind = "${uiState.doubleTapSeekRewindSeconds}s"

        ExposedDropdownMenuBox(
            expanded = rewindExpanded,
            onExpandedChange = { rewindExpanded = it }
        ) {
            OutlinedTextField(
                value = currentRewind,
                onValueChange = {},
                readOnly = true,
                label = { Text("Double Tap Rewind") },
                supportingText = { Text("Time jumped back per double tap on the player") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rewindExpanded) }
            )
            ExposedDropdownMenu(expanded = rewindExpanded, onDismissRequest = { rewindExpanded = false }) {
                rewindOptions.forEach { seconds ->
                    DropdownMenuItem(
                        text = { Text("${seconds}s") },
                        onClick = {
                            viewModel.setDoubleTapSeekRewindSeconds(seconds)
                            rewindExpanded = false
                        }
                    )
                }
            }
        }

        SwitchItem(
            name = "Resume Playback",
            description = "Remember position and resume where you left off",
            checked = uiState.resumePlayback,
            onCheckedChange = { viewModel.setResumePlayback(it) }
        )

        SwitchItem(
            name = "Landscape Lock",
            description = "Force landscape orientation during playback",
            checked = uiState.landscapeLock,
            onCheckedChange = { viewModel.setLandscapeLock(it) }
        )

        SwitchItem(
            name = "Mini Player",
            description = "Show mini player bar when playback continues in background",
            checked = uiState.showMiniPlayer,
            onCheckedChange = { viewModel.setShowMiniPlayer(it) }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            SwitchItem(
                name = "Picture-in-Picture",
                description = "Auto-enter PiP when leaving the player screen",
                checked = uiState.pipEnabled,
                onCheckedChange = { viewModel.setPiPEnabled(it) }
            )
        }

        SwitchItem(
            name = "Screen Protection",
            description = "Prevent screenshots and screen recording during playback",
            checked = uiState.screenProtection,
            onCheckedChange = { viewModel.setScreenProtection(it) }
        )

        SwitchItem(
            name = "Incognito Mode",
            description = "Don't save watched videos to history",
            checked = uiState.incognitoMode,
            onCheckedChange = { viewModel.setIncognitoMode(it) }
        )

        SwitchItem(
            name = "Warn on Mobile Data",
            description = "Confirm before playing videos over mobile data",
            checked = uiState.warnMobilePlayback,
            onCheckedChange = { viewModel.setWarnMobilePlayback(it) }
        )

        val clearVisitorOnExit by viewModel.clearVisitorOnExit.collectAsState()

        SwitchItem(
            name = "No Persistent Visitor",
            description = "Clear YouTube visitor data on each app launch",
            checked = clearVisitorOnExit,
            onCheckedChange = { viewModel.setClearVisitorOnExit(it) }
        )

        var linkModeExpanded by remember { mutableStateOf(false) }
        val linkModes = listOf("browser" to "Browser", "webview" to "WebView")
        val currentLinkMode = linkModes.firstOrNull { it.first == uiState.openLinksIn }?.second ?: "Browser"

        ExposedDropdownMenuBox(
            expanded = linkModeExpanded,
            onExpandedChange = { linkModeExpanded = it }
        ) {
            OutlinedTextField(
                value = currentLinkMode,
                onValueChange = {},
                readOnly = true,
                label = { Text("Open Links In") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = linkModeExpanded) }
            )
            ExposedDropdownMenu(expanded = linkModeExpanded, onDismissRequest = { linkModeExpanded = false }) {
                linkModes.forEach { (key, label) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            viewModel.setOpenLinksIn(key)
                            linkModeExpanded = false
                        }
                    )
                }
            }
        }

        SwitchItem(
            name = "Continue Playing",
            description = "Automatically play the next suggested video when the current one ends",
            checked = uiState.continuePlaying,
            onCheckedChange = { viewModel.setContinuePlaying(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SponsorBlockSection(uiState: PreferencesUiState, viewModel: SettingsViewModel) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("SponsorBlock")

        SwitchItem(
            name = "SponsorBlock",
            description = "Skip sponsor segments and other interruptions",
            checked = uiState.sponsorBlockEnabled,
            onCheckedChange = { viewModel.setSponsorBlockEnabled(it) }
        )

        if (uiState.sponsorBlockEnabled) {
            val categories = listOf(
                "sponsor" to "Sponsor",
                "intro" to "Intro",
                "outro" to "Outro",
                "interaction" to "Interaction Reminder",
                "selfpromo" to "Self-Promotion",
                "music_offtopic" to "Non-Music Section",
                "preview" to "Preview",
                "poi_highlight" to "Highlight",
                "filler" to "Filler"
            )

            categories.forEach { (key, label) ->
                var expanded by remember { mutableStateOf(false) }
                val currentAction = uiState.sponsorBlockCategories[key] ?: "skip"
                val displayAction = currentAction.replaceFirstChar { it.uppercase() }

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = displayAction,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(label) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        listOf("skip" to "Skip", "toast" to "Toast", "none" to "None").forEach { (action, display) ->
                            DropdownMenuItem(
                                text = { Text(display) },
                                onClick = {
                                    viewModel.setSponsorBlockCategory(key, action)
                                    expanded = false
                                }
                            )
        }
            }
        }
    }
        }
    }
}
 
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedsSection(uiState: PreferencesUiState, viewModel: SettingsViewModel) {
    val feedLabels = mapOf(
        "home" to "Home",
        "what_to_watch" to "What to Watch",
        "subscriptions" to "Subscriptions",
        "trending" to "Trending",
        "music" to "Music",
        "sports" to "Sports",
        "live" to "Live",
        "news" to "News",
        "gaming" to "Gaming",
        "kids" to "Kids",
        "peertube" to "PeerTube"
    )

    val orderedFeeds = feedLabels.keys.toList().let { all ->
        uiState.feedOrder.filter { it in all } + all.filter { it !in uiState.feedOrder }
    }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var draggedOffset by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val itemHeightPx = with(density) { 56.dp.toPx() }

    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("Feeds")

        orderedFeeds.forEachIndexed { index, key ->
            val label = feedLabels[key] ?: key
            val enabled = when (key) {
                "home" -> uiState.feedHome
                "trending" -> uiState.feedTrending
                "what_to_watch" -> uiState.feedWhatToWatch
                "music" -> uiState.feedMusic
                "sports" -> uiState.feedSports
                "live" -> uiState.feedLive
                "news" -> uiState.feedNews
                "gaming" -> uiState.feedGaming
                "kids" -> uiState.feedKids
                "subscriptions" -> uiState.feedSubscriptions
                "peertube" -> uiState.feedPeerTube
                else -> true
            }
            val isDragged = index == draggedIndex

            Box(
                modifier = Modifier
                    .zIndex(if (isDragged) 1f else 0f)
                    .then(if (isDragged) Modifier.shadow(4.dp) else Modifier)
                    .offset { IntOffset(0, if (isDragged) draggedOffset.roundToInt() else 0) }
            ) {
                ListItem(
                    colors = androidx.compose.material3.ListItemDefaults.colors(
                        containerColor = if (isDragged) MaterialTheme.colorScheme.surfaceContainer else androidx.compose.ui.graphics.Color.Transparent
                    ),
                    headlineContent = { Text(label, fontWeight = FontWeight.SemiBold) },
                    leadingContent = {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = "Drag to reorder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .pointerInput(Unit) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { draggedIndex = index; draggedOffset = 0f },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            draggedOffset += dragAmount.y
                                            val currentIndex = draggedIndex
                                            if (currentIndex >= 0) {
                                                val targetIndex = (currentIndex + (draggedOffset / itemHeightPx).roundToInt())
                                                    .coerceIn(0, orderedFeeds.size - 1)
                                                if (targetIndex != currentIndex) {
                                                    val mutable = orderedFeeds.toMutableList()
                                                    val item = mutable.removeAt(currentIndex)
                                                    mutable.add(targetIndex, item)
                                                    viewModel.setFeedOrder(mutable)
                                                    draggedIndex = targetIndex
                                                    draggedOffset = 0f
                                                }
                                            }
                                        },
                                        onDragEnd = { draggedIndex = -1; draggedOffset = 0f },
                                        onDragCancel = { draggedIndex = -1; draggedOffset = 0f }
                                    )
                                }
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = enabled,
                            onCheckedChange = { viewModel.setFeedEnabled(key, it) }
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchSection(uiState: PreferencesUiState, viewModel: SettingsViewModel) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("Search")

        var videoLimitExpanded by remember { mutableStateOf(false) }
        val videoLimits = listOf(10, 20, 30, 50, 100)
        val currentVideoLimit = uiState.videoSearchLimit

        ExposedDropdownMenuBox(
            expanded = videoLimitExpanded,
            onExpandedChange = { videoLimitExpanded = it }
        ) {
            OutlinedTextField(
                value = "$currentVideoLimit results",
                onValueChange = {},
                readOnly = true,
                label = { Text("Video Results Limit") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = videoLimitExpanded) }
            )
            ExposedDropdownMenu(expanded = videoLimitExpanded, onDismissRequest = { videoLimitExpanded = false }) {
                videoLimits.forEach { limit ->
                    DropdownMenuItem(
                        text = { Text("$limit results") },
                        onClick = {
                            viewModel.setVideoSearchLimit(limit)
                            videoLimitExpanded = false
                        }
                    )
                }
            }
        }

        var channelLimitExpanded by remember { mutableStateOf(false) }
        val channelLimits = listOf(5, 10, 20, 30, 50)
        val currentChannelLimit = uiState.channelSearchLimit

        ExposedDropdownMenuBox(
            expanded = channelLimitExpanded,
            onExpandedChange = { channelLimitExpanded = it }
        ) {
            OutlinedTextField(
                value = "$currentChannelLimit results",
                onValueChange = {},
                readOnly = true,
                label = { Text("Channel Results Limit") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = channelLimitExpanded) }
            )
            ExposedDropdownMenu(expanded = channelLimitExpanded, onDismissRequest = { channelLimitExpanded = false }) {
                channelLimits.forEach { limit ->
                    DropdownMenuItem(
                        text = { Text("$limit results") },
                        onClick = {
                            viewModel.setChannelSearchLimit(limit)
                            channelLimitExpanded = false
                        }
                    )
                }
            }
        }
        
        var playlistLimitExpanded by remember { mutableStateOf(false) }
        val playlistLimits = listOf(5, 10, 20, 30, 50)
        val currentPlaylistLimit = uiState.playlistSearchLimit

        ExposedDropdownMenuBox(
            expanded = playlistLimitExpanded,
            onExpandedChange = { playlistLimitExpanded = it }
        ) {
            OutlinedTextField(
                value = "$currentPlaylistLimit results",
                onValueChange = {},
                readOnly = true,
                label = { Text("Playlist Results Limit") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = playlistLimitExpanded) }
            )
            ExposedDropdownMenu(expanded = playlistLimitExpanded, onDismissRequest = { playlistLimitExpanded = false }) {
                playlistLimits.forEach { limit ->
                    DropdownMenuItem(
                        text = { Text("$limit results") },
                        onClick = {
                            viewModel.setPlaylistSearchLimit(limit)
                            playlistLimitExpanded = false
                        }
                    )
                }
            }
        }

        // PeerTube search limits (separate from YouTube limits)
        SettingsCategory("PeerTube Search")

        var ptVideoLimitExpanded by remember { mutableStateOf(false) }
        val currentPtVideoLimit = uiState.peerTubeVideoSearchLimit

        ExposedDropdownMenuBox(
            expanded = ptVideoLimitExpanded,
            onExpandedChange = { ptVideoLimitExpanded = it }
        ) {
            OutlinedTextField(
                value = "$currentPtVideoLimit results",
                onValueChange = {},
                readOnly = true,
                label = { Text("PeerTube Video Results Limit") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ptVideoLimitExpanded) }
            )
            ExposedDropdownMenu(expanded = ptVideoLimitExpanded, onDismissRequest = { ptVideoLimitExpanded = false }) {
                listOf(5, 10, 20, 30, 50).forEach { limit ->
                    DropdownMenuItem(
                        text = { Text("$limit results") },
                        onClick = {
                            viewModel.setPeerTubeVideoSearchLimit(limit)
                            ptVideoLimitExpanded = false
                        }
                    )
                }
            }
        }

        var ptChannelLimitExpanded by remember { mutableStateOf(false) }
        val currentPtChannelLimit = uiState.peerTubeChannelSearchLimit

        ExposedDropdownMenuBox(
            expanded = ptChannelLimitExpanded,
            onExpandedChange = { ptChannelLimitExpanded = it }
        ) {
            OutlinedTextField(
                value = "$currentPtChannelLimit results",
                onValueChange = {},
                readOnly = true,
                label = { Text("PeerTube Channel Results Limit") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).menuAnchor(MenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = ptChannelLimitExpanded) }
            )
            ExposedDropdownMenu(expanded = ptChannelLimitExpanded, onDismissRequest = { ptChannelLimitExpanded = false }) {
                listOf(5, 10, 20, 30, 50).forEach { limit ->
                    DropdownMenuItem(
                        text = { Text("$limit results") },
                        onClick = {
                            viewModel.setPeerTubeChannelSearchLimit(limit)
                            ptChannelLimitExpanded = false
                        }
                    )
                }
            }
        }

        SwitchItem(
            name = "Duplicate Playlist Warning",
            description = "Ask before saving a playlist that is already in your library",
            checked = uiState.duplicatePlaylistWarning,
            onCheckedChange = { viewModel.setDuplicatePlaylistWarning(it) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceSection(uiState: PreferencesUiState, viewModel: SettingsViewModel) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("Appearance")

        val themeModeOptions = listOf("Follow System" to "SYSTEM", "Light" to "LIGHT", "Dark" to "DARK")
        val selectedThemeIndex = themeModeOptions.indexOfFirst { it.second == uiState.themeMode }.coerceAtLeast(0)

        Text(
            text = "Theme Mode",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            themeModeOptions.forEachIndexed { index, (label, _) ->
                SegmentedButton(
                    selected = selectedThemeIndex == index,
                    onClick = { viewModel.setThemeMode(themeModeOptions[index].second) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = themeModeOptions.size),
                    icon = {
                        Icon(
                            imageVector = when (themeModeOptions[index].second) {
                                "LIGHT" -> Icons.Filled.LightMode
                                "DARK" -> Icons.Filled.DarkMode
                                else -> Icons.Filled.BrightnessAuto
                            },
                            contentDescription = null
                        )
                    }
                ) {
                    Text(label)
                }
            }
        }

        val isDarkModeActive = uiState.themeMode == "DARK" ||
            (uiState.themeMode == "SYSTEM" && isSystemInDarkTheme())

        if (isDarkModeActive) {
            SwitchItem(
                name = "AMOLED Dark",
                description = "Pure black background for OLED screens",
                checked = uiState.useAmoledTheme,
                onCheckedChange = { viewModel.setUseAmoledTheme(it) }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val colorSchemeOptions = listOf("Standard" to "STANDARD", "Dynamic Color" to "DYNAMIC_COLOR")
            val selectedColorSchemeIndex = colorSchemeOptions.indexOfFirst { it.second == uiState.colorSchemeMode }.coerceAtLeast(0)

            Text(
                text = "Color Scheme",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                colorSchemeOptions.forEachIndexed { index, (label, _) ->
                    SegmentedButton(
                        selected = selectedColorSchemeIndex == index,
                        onClick = { viewModel.setColorSchemeMode(colorSchemeOptions[index].second) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = colorSchemeOptions.size)
                    ) {
                        Text(label)
                    }
                }
            }
        }

        if (uiState.colorSchemeMode == "STANDARD") {
            val presetPrimaryColors = listOf(
                0xFFFF0000.toInt() to "Red",
                0xFF1A237E.toInt() to "Blue",
                0xFF1B5E20.toInt() to "Green",
                0xFF4A148C.toInt() to "Purple",
                0xFF006064.toInt() to "Teal",
                0xFFE65100.toInt() to "Orange",
                0xFF880E4F.toInt() to "Pink",
                0xFF0D47A1.toInt() to "Indigo",
                0xFF33691E.toInt() to "Olive",
                0xFFBF360C.toInt() to "Deep Orange",
                0xFF311B92.toInt() to "Deep Purple",
                0xFF004D40.toInt() to "Dark Teal"
            )
            val presetSecondaryColors = listOf(
                0xFF282828.toInt() to "Dark Gray",
                0xFFFFD54F.toInt() to "Gold",
                0xFF00BCD4.toInt() to "Cyan",
                0xFFCDDC39.toInt() to "Lime",
                0xFFFFC107.toInt() to "Amber",
                0xFFFF5722.toInt() to "Deep Orange",
                0xFF9C27B0.toInt() to "Purple",
                0xFF03A9F4.toInt() to "Light Blue",
                0xFF66BB6A.toInt() to "Green",
                0xFFFF7043.toInt() to "Peach",
                0xFFAB47BC.toInt() to "Mauve",
                0xFF26A69A.toInt() to "Teal"
            )

            var showPrimaryColorDialog by remember { mutableStateOf(false) }
            var showSecondaryColorDialog by remember { mutableStateOf(false) }

            ListItem(
                headlineContent = { Text("Primary Color", fontWeight = FontWeight.SemiBold) },
                leadingContent = {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(uiState.primaryColor))
                    )
                },
                modifier = Modifier.clickable { showPrimaryColorDialog = true }
            )

            ListItem(
                headlineContent = { Text("Secondary Color", fontWeight = FontWeight.SemiBold) },
                leadingContent = {
                    Box(
                        modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(uiState.secondaryColor))
                    )
                },
                modifier = Modifier.clickable { showSecondaryColorDialog = true }
            )

            if (showPrimaryColorDialog) {
                AlertDialog(
                    onDismissRequest = { showPrimaryColorDialog = false },
                    title = { Text("Select Color") },
                    text = {
                        ColorSwatchGrid(
                            colors = presetPrimaryColors,
                            selectedColor = uiState.primaryColor,
                            onColorSelected = { color ->
                                viewModel.setPrimaryColor(color)
                                showPrimaryColorDialog = false
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showPrimaryColorDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            if (showSecondaryColorDialog) {
                AlertDialog(
                    onDismissRequest = { showSecondaryColorDialog = false },
                    title = { Text("Select Color") },
                    text = {
                        ColorSwatchGrid(
                            colors = presetSecondaryColors,
                            selectedColor = uiState.secondaryColor,
                            onColorSelected = { color ->
                                viewModel.setSecondaryColor(color)
                                showSecondaryColorDialog = false
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showSecondaryColorDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchGrid(
    colors: List<Pair<Int, String>>,
    selectedColor: Int,
    onColorSelected: (Int) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(colors) { (colorInt, name) ->
            val isSelected = colorInt == selectedColor
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(colorInt))
                    .clickable { onColorSelected(colorInt) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = name,
                        tint = if (Color(colorInt).luminance() > 0.5f) Color.Black else Color.White
                    )
                }
            }
        }
    }
}

private fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

@Composable
private fun CastSection(viewModel: SettingsViewModel) {
    val devices by viewModel.castDevices.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8484") }
    val scope = rememberCoroutineScope()
    var probeTarget by remember { mutableStateOf<String?>(null) }
    var probeResult by remember { mutableStateOf<ProbeResult?>(null) }

    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("Cast (PhoneTV)")

        devices.forEach { device ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(device.name.ifBlank { device.host }, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "${device.host}:${device.port}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        probeTarget = device.host
                        probeResult = null
                        scope.launch {
                            probeResult = viewModel.probeCastDevice(device.host, device.port)
                            probeTarget = null
                        }
                    }
                ) {
                    Text(if (probeTarget == device.host) "Testing..." else "Test")
                }
                TextButton(onClick = { viewModel.removeCastDevice(device.host) }) {
                    Text("Remove")
                }
            }
        }

        if (devices.isEmpty()) {
            Text(
                text = "No cast devices paired. Tap \"Add\" to pair a TV running the PhoneTV app.",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        probeResult?.let { result ->
            Text(
                text = result.message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = if (result.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }

        TextButton(onClick = { showAddDialog = true }, modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Add Cast Device")
        }

        SwitchItem(
            name = "Automatically save casted devices",
            description = "When casting to a discovered TV, save it to your devices without asking",
            checked = uiState.saveCastedDevices,
            onCheckedChange = { viewModel.setSaveCastedDevices(it) }
        )

        LaunchedEffect(Unit) { viewModel.startCastDiscovery() }
        DisposableEffect(Unit) {
            onDispose { viewModel.stopCastDiscovery() }
        }

        val nearbyCastDevices by viewModel.nearbyCastDevices.collectAsState()
        val castScanState by viewModel.castScanState.collectAsState()

        when (val scan = castScanState) {
            is CastDiscoveryState.Scanning ->
                if (nearbyCastDevices.isEmpty()) {
                    Text(
                        "Scanning for TVs on this network...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            is CastDiscoveryState.Failed -> Text(
                scan.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            else -> Unit
        }

        if (nearbyCastDevices.isNotEmpty()) {
            Text(
                "Nearby",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            nearbyCastDevices.forEach { device ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(device.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${device.host}:${device.port} - discovered",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = { viewModel.addCastDevice(device.name, device.host, device.port) }
                    ) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                name = ""
                host = ""
                port = "8484"
            },
            title = { Text("Add Cast Device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Open PhoneTV on your TV and enter the IP address shown on screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name (optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("IP address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = port,
                        onValueChange = { port = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addCastDevice(name, host, port.toIntOrNull() ?: 8484)
                        showAddDialog = false
                        name = ""
                        host = ""
                        port = "8484"
                    },
                    enabled = host.isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showAddDialog = false
                    name = ""
                    host = ""
                    port = "8484"
                }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DataSection(
    viewModel: SettingsViewModel,
    importResult: String?
) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // PeerTube instance state
    val instances by viewModel.peerTubeInstancesState.collectAsState()
    var showAddPeerTubeDialog by remember { mutableStateOf(false) }
    var peerTubeInput by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.buildExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    Toast.makeText(context, "Export complete", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "Export failed: ${e.message?.take(100)}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = try {
                    val input = context.contentResolver.openInputStream(uri)
                    if (input == null) {
                        Toast.makeText(context, "Import failed: could not open that file", Toast.LENGTH_SHORT).show()
                        null
                    } else {
                        val bytes = readFileWithLimit(input, MAX_IMPORT_BYTES)
                        if (bytes == null) {
                            Toast.makeText(context, "Import failed: file is too large (over 25 MB)", Toast.LENGTH_SHORT).show()
                            null
                        } else {
                            String(bytes, Charsets.UTF_8)
                        }
                    }
                } catch (t: Throwable) {
                    Toast.makeText(context, "Import failed: could not read that file", Toast.LENGTH_SHORT).show()
                    null
                }
                if (json != null) {
                    viewModel.importFromJson(json)
                }
            }
        }
    }

    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("Data")

        if (importResult != null) {
            LaunchedEffect(importResult) {
                Toast.makeText(context, importResult, Toast.LENGTH_SHORT).show()
                viewModel.clearImportResult()
            }
        }

        ListItem(
            modifier = Modifier.clickable { exportLauncher.launch("PhoneTube_backup.json") },
            headlineContent = { Text("Export Data", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Save settings, playlists, and subscriptions to a JSON file") }
        )

        ListItem(
            modifier = Modifier.clickable { importLauncher.launch(arrayOf("application/json", "*/*")) },
            headlineContent = { Text("Import Data", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Restore settings, playlists, and subscriptions from a JSON file") }
        )

        ListItem(
            modifier = Modifier.clickable { viewModel.showClearHistoryDialog() },
            headlineContent = { Text("Clear History", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Remove all watch history") }
        )

        ListItem(
            modifier = Modifier.clickable { viewModel.showClearPlaylistsDialog() },
            headlineContent = { Text("Clear Playlists", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Delete all playlists and their videos") }
        )

        ListItem(
            modifier = Modifier.clickable {
                val coilDir = java.io.File(context.cacheDir, "coil")
                if (coilDir.exists()) coilDir.deleteRecursively()
                Toast.makeText(context, "Cached images cleared", Toast.LENGTH_SHORT).show()
            },
            headlineContent = { Text("Clear Cached Images", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Delete downloaded thumbnails and images") }
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("PeerTube Instances")

        // Track which instances we've checked connectivity for
        val checkedHosts = remember { mutableStateOf(setOf<String>()) }
        val reachableHosts = remember { mutableStateOf(setOf<String>()) }

        instances.forEach { instance ->
            // Launch connectivity check once per host on a background thread
            LaunchedEffect(instance.host) {
                if (instance.host !in checkedHosts.value) {
                    checkedHosts.value = checkedHosts.value + instance.host
                    try {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val url = java.net.URL("https://${instance.host}/api/v1/videos?count=1")
                            val conn = url.openConnection() as java.net.HttpURLConnection
                            conn.requestMethod = "GET"
                            conn.connectTimeout = 10000
                            conn.readTimeout = 10000
                            conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                            conn.setRequestProperty("Accept", "application/json")
                            val code = conn.responseCode
                            conn.disconnect()
                            if (code in 200..399) {
                                reachableHosts.value = reachableHosts.value + instance.host
                            }
                        }
                    } catch (_: Exception) { }
                }
            }

            ListItem(
                headlineContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (instance.host in reachableHosts.value) Color(0xFF4CAF50)
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                )
                        )
                        Spacer(modifier = Modifier.padding(start = 8.dp))
                        Text(instance.name, fontWeight = FontWeight.SemiBold)
                    }
                },
                supportingContent = { Text(instance.host) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Switch(
                            checked = instance.enabled,
                            onCheckedChange = { viewModel.setPeerTubeEnabled(instance.host, it) },
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Remove",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { viewModel.removePeerTubeInstance(instance.host) }
                                .padding(start = 4.dp)
                        )
                    }
                }
            )
        }

        ListItem(
            modifier = Modifier.clickable { showAddPeerTubeDialog = true },
            headlineContent = { Text("Add Instance", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Add a PeerTube instance URL") }
        )
    }

    if (showAddPeerTubeDialog) {
        var addError by remember { mutableStateOf("") }
        var validating by remember { mutableStateOf(false) }
        var validHost by remember { mutableStateOf<String?>(null) }

        if (validating && validHost != null) {
            LaunchedEffect(validHost) {
                val error = viewModel.validatePeerTubeInstance(validHost!!)
                validating = false
                if (error == null) {
                    viewModel.addPeerTubeInstance(validHost!!, validHost!!)
                    peerTubeInput = ""
                    showAddPeerTubeDialog = false
                } else {
                    addError = error
                }
            }
        }

        AlertDialog(
            onDismissRequest = { if (!validating) { showAddPeerTubeDialog = false; peerTubeInput = ""; addError = "" } },
            title = { Text("Add PeerTube Instance") },
            text = {
                Column {
                    OutlinedTextField(
                        value = peerTubeInput,
                        onValueChange = { peerTubeInput = it; addError = "" },
                        label = { Text("Instance URL (e.g. neat.tube)") },
                        singleLine = true,
                        isError = addError.isNotEmpty(),
                        supportingText = if (addError.isNotEmpty()) {{ Text(addError) }} else null,
                        enabled = !validating,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (validating) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                            CircularProgressIndicator(
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Checking PeerTube server...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !validating && peerTubeInput.isNotBlank(),
                    onClick = {
                        val trimmed = peerTubeInput.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
                        if (trimmed.isBlank()) {
                            addError = "Please enter a URL"
                        } else if (!trimmed.contains(".") || trimmed.startsWith(".") || trimmed.contains(" ")) {
                            addError = "Enter a valid domain like neat.tube"
                        } else if (instances.any { it.host == trimmed }) {
                            addError = "Instance already added"
                        } else {
                            addError = ""
                            validHost = trimmed
                            validating = true
                        }
                    }
                ) { Text(if (validating) "Checking..." else "Add") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (!validating) { showAddPeerTubeDialog = false; peerTubeInput = ""; addError = "" }
                }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AboutSection(
    onLicenseClick: () -> Unit,
    onCreditsClick: () -> Unit,
    openLinksIn: String,
    onWebView: (url: String, title: String) -> Unit
) {
    val context = LocalContext.current

    Column {
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        SettingsCategory("About")

        ListItem(
            modifier = Modifier.clickable {
                openLink("https://github.com/RoundSalmon4/PhoneTube", openLinksIn, context, onWebView)
            },
            headlineContent = { Text("Source Code", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("View the project on GitHub") },
            trailingContent = {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
            }
        )

        ListItem(
            modifier = Modifier.clickable { onLicenseClick() },
            headlineContent = { Text("License", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("MIT License") },
            trailingContent = {
                Icon(Icons.Filled.Info, contentDescription = null)
            }
        )

        ListItem(
            modifier = Modifier.clickable { onCreditsClick() },
            headlineContent = { Text("Credits", fontWeight = FontWeight.SemiBold) },
            supportingContent = { Text("Third-party libraries and attributions") },
            trailingContent = {
                Icon(Icons.Filled.Info, contentDescription = null)
            }
        )
    }
}

@Composable
private fun SettingsCategory(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
private fun SwitchItem(
    name: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        modifier = Modifier.clickable { onCheckedChange(!checked) },
        headlineContent = { Text(name, fontWeight = FontWeight.SemiBold) },
        supportingContent = { Text(description) },
        trailingContent = {
            Switch(checked = checked, onCheckedChange = null)
        }
    )
}

// Bounded file read so a huge or random file can't exhaust memory on import.
private fun readFileWithLimit(stream: java.io.InputStream, limit: Int): ByteArray? {
    val buffer = java.io.ByteArrayOutputStream()
    val chunk = ByteArray(8192)
    var total = 0
    while (true) {
        val n = stream.read(chunk)
        if (n < 0) break
        total += n
        if (total > limit) return null
        buffer.write(chunk, 0, n)
    }
    return buffer.toByteArray()
}

private const val MAX_IMPORT_BYTES = 25 * 1024 * 1024
