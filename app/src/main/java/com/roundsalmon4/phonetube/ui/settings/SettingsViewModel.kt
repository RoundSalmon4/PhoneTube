package com.roundsalmon4.phonetube.ui.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.roundsalmon4.phonetube.core.database.ExportData
import com.roundsalmon4.phonetube.core.database.HistoryDao
import com.roundsalmon4.phonetube.core.database.LocalPlaylistExport
import com.roundsalmon4.phonetube.core.database.LocalSubscriptionExport
import com.roundsalmon4.phonetube.core.database.PlaylistDao
import com.roundsalmon4.phonetube.core.database.PlaylistVideoExport
import com.roundsalmon4.phonetube.core.database.PreferencesExport
import com.roundsalmon4.phonetube.core.database.SubscriptionDao
import com.roundsalmon4.phonetube.core.database.entity.LocalPlaylist
import com.roundsalmon4.phonetube.core.datastore.PlayerPreferences
import com.roundsalmon4.phonetube.core.datastore.PreferencesUiState
import com.roundsalmon4.phonetube.core.database.PeerTubeDao
import com.roundsalmon4.phonetube.core.database.IptvDao
import com.roundsalmon4.phonetube.core.database.IptvFavoriteDao
import com.roundsalmon4.phonetube.core.cast.CastDevice
import com.roundsalmon4.phonetube.core.cast.CastDiscoveryState
import com.roundsalmon4.phonetube.core.cast.CastRepository
import com.roundsalmon4.phonetube.core.cast.ProbeResult
import com.roundsalmon4.phonetube.core.database.entity.PeerTubeInstance
import com.roundsalmon4.phonetube.core.database.entity.IptvFavorite
import com.roundsalmon4.phonetube.core.database.entity.IptvProvider
import com.roundsalmon4.phonetube.core.engine.YouTubeEngine
import com.roundsalmon4.phonetube.core.engine.VideoIdParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    private val playerPreferences: PlayerPreferences,
    private val historyDao: HistoryDao,
    private val playlistDao: PlaylistDao,
    private val subscriptionDao: SubscriptionDao,
    private val engine: YouTubeEngine,
    private val peerTubeDao: PeerTubeDao,
    private val iptvDao: IptvDao,
    private val iptvFavoriteDao: IptvFavoriteDao,
    private val castRepository: CastRepository,
    private val castDiscoverer: com.roundsalmon4.phonetube.core.cast.CastDiscoverer
) : ViewModel() {

    private val _uiState = MutableStateFlow(PreferencesUiState())
    val uiState: StateFlow<PreferencesUiState> = _uiState.asStateFlow()

    private val peerTubeInstances = MutableStateFlow<List<PeerTubeInstance>>(emptyList())
    val peerTubeInstancesState: StateFlow<List<PeerTubeInstance>> = peerTubeInstances.asStateFlow()

    companion object {
        private const val TAG = "SettingsVM"
    }

    private val _showClearHistoryDialog = MutableStateFlow(false)
    val showClearHistoryDialog: StateFlow<Boolean> = _showClearHistoryDialog.asStateFlow()

    private val _showClearPlaylistsDialog = MutableStateFlow(false)
    val showClearPlaylistsDialog: StateFlow<Boolean> = _showClearPlaylistsDialog.asStateFlow()

    private val _importResult = MutableStateFlow<String?>(null)
    val importResult: StateFlow<String?> = _importResult.asStateFlow()

    init {
        viewModelScope.launch {
            playerPreferences.uiState.collect { _uiState.value = it }
        }
        viewModelScope.launch {
            peerTubeDao.getAll().collect { peerTubeInstances.value = it }
        }
    }

    fun clearImportResult() { _importResult.value = null }

    suspend fun buildExportJson(): String {
        val prefs = playerPreferences.uiState.first()
        val playlists = playlistDao.getAllPlaylists().first()
        val subscriptions = subscriptionDao.getAll().first()
        val peerTubeInstances = peerTubeDao.getAll().first()
        val iptvProviders = iptvDao.getAll().first()
        val iptvFavorites = iptvFavoriteDao.getAll().first()

        val visitorPrefs = context.getSharedPreferences("phonetube_prefs", android.content.Context.MODE_PRIVATE)
        val clearVisitorOnExit = visitorPrefs.getBoolean("clear_visitor_on_exit", false)

        val exportData = ExportData(
            preferences = PreferencesExport(
                playbackSpeed = prefs.playbackSpeed,
                defaultQuality = prefs.defaultQuality,
                resumePlayback = prefs.resumePlayback,
                landscapeLock = prefs.landscapeLock,
                showMiniPlayer = prefs.showMiniPlayer,
                sponsorBlockEnabled = prefs.sponsorBlockEnabled,
                sponsorBlockCategories = prefs.sponsorBlockCategories,
                feedHome = prefs.feedHome,
                feedTrending = prefs.feedTrending,
                feedWhatToWatch = prefs.feedWhatToWatch,
                feedMusic = prefs.feedMusic,
                feedSports = prefs.feedSports,
                feedLive = prefs.feedLive,
                feedNews = prefs.feedNews,
                feedGaming = prefs.feedGaming,
                feedKids = prefs.feedKids,
                feedSubscriptions = prefs.feedSubscriptions,
                themeMode = prefs.themeMode,
                useAmoledTheme = prefs.useAmoledTheme,
                primaryColor = prefs.primaryColor,
                secondaryColor = prefs.secondaryColor,
                colorSchemeMode = prefs.colorSchemeMode,
                videoSearchLimit = prefs.videoSearchLimit,
                channelSearchLimit = prefs.channelSearchLimit,
                peerTubeVideoSearchLimit = prefs.peerTubeVideoSearchLimit,
                peerTubeChannelSearchLimit = prefs.peerTubeChannelSearchLimit,
                pipEnabled = prefs.pipEnabled,
                openLinksIn = prefs.openLinksIn,
                playlistSearchLimit = prefs.playlistSearchLimit,
                feedOrder = prefs.feedOrder,
                continuePlaying = prefs.continuePlaying,
                duplicatePlaylistWarning = prefs.duplicatePlaylistWarning,
                screenProtection = prefs.screenProtection,
                incognitoMode = prefs.incognitoMode,
                feedPeerTube = prefs.feedPeerTube,
                warnMobilePlayback = prefs.warnMobilePlayback,
                saveCastedDevices = prefs.saveCastedDevices,
                clearVisitorOnExit = clearVisitorOnExit,
                doubleTapSeekForwardSeconds = prefs.doubleTapSeekForwardSeconds,
                doubleTapSeekRewindSeconds = prefs.doubleTapSeekRewindSeconds
            ),
            playlists = playlists.map { playlist ->
                val videos = playlistDao.getPlaylistVideosSync(playlist.id)
                LocalPlaylistExport(
                    name = playlist.name,
                    createdAt = playlist.createdAt,
                    videos = videos.map { v ->
                        PlaylistVideoExport(
                            videoId = v.videoId,
                            title = v.title,
                            channelName = v.channelName,
                            thumbnailUrl = v.thumbnailUrl,
                            durationMs = v.durationMs,
                            position = v.position
                        )
                    },
                    sourcePlaylistId = playlist.sourcePlaylistId
                )
            },
            subscriptions = subscriptions.map { sub ->
                LocalSubscriptionExport(
                    channelId = sub.channelId,
                    channelName = sub.channelName,
                    thumbnailUrl = sub.thumbnailUrl,
                    subscribedAt = sub.subscribedAt
                )
            },
            peerTubeInstances = peerTubeInstances.map { inst ->
                com.roundsalmon4.phonetube.core.database.PeerTubeInstanceExport(
                    host = inst.host,
                    name = inst.name,
                    enabled = inst.enabled
                )
            },
            iptvProviders = iptvProviders.map { provider ->
                com.roundsalmon4.phonetube.core.database.IptvProviderExport(
                    host = provider.host,
                    username = provider.username,
                    name = provider.name,
                    scheme = provider.scheme,
                    timezone = provider.timezone
                )
            },
            iptvFavorites = iptvFavorites.map { favorite ->
                com.roundsalmon4.phonetube.core.database.IptvFavoriteExport(
                    videoId = favorite.videoId,
                    title = favorite.title,
                    providerName = favorite.providerName,
                    iconUrl = favorite.iconUrl,
                    addedAt = favorite.addedAt
                )
            },
            castDevices = castRepository.devices.value
        )
        Log.d(TAG, "buildExportJson: exporting ${peerTubeInstances.size} peertube instances, ${iptvProviders.size} iptv providers, ${iptvFavorites.size} iptv favorites, ${exportData.castDevices?.size ?: 0} cast devices")

        return withContext(Dispatchers.IO) {
            Json { prettyPrint = true }.encodeToString(ExportData.serializer(), exportData)
        }
    }

    fun importFromJson(json: String) {
        viewModelScope.launch {
            playerPreferences.setImportInProgress(true)
            try {
                val data = withContext(Dispatchers.IO) {
                    Json { ignoreUnknownKeys = true }.decodeFromString(ExportData.serializer(), json)
                }

                if (data.preferences != null) {
                    val p = data.preferences
                    Log.d(
                        TAG,
                        "importFromJson: importing preferences, feeds=[home=${p.feedHome},what_to_watch=${p.feedWhatToWatch}," +
                            "trending=${p.feedTrending},music=${p.feedMusic},sports=${p.feedSports},live=${p.feedLive}," +
                            "news=${p.feedNews},gaming=${p.feedGaming},kids=${p.feedKids}," +
                            "subscriptions=${p.feedSubscriptions},peertube=${p.feedPeerTube}] order=${p.feedOrder}"
                    )
                    playerPreferences.setPlaybackSpeed(p.playbackSpeed)
                    playerPreferences.setDefaultQuality(p.defaultQuality)
                    playerPreferences.setResumePlayback(p.resumePlayback)
                    playerPreferences.setLandscapeLock(p.landscapeLock)
                    playerPreferences.setShowMiniPlayer(p.showMiniPlayer)
                    playerPreferences.setSponsorBlockEnabled(p.sponsorBlockEnabled)
                    p.sponsorBlockCategories.forEach { (cat, action) ->
                        playerPreferences.setSponsorBlockCategory(cat, action)
                    }
                    // Write all feed toggles in a single DataStore transaction so
                    // the home feed refreshes once with the final imported state
                    // instead of reacting to each intermediate toggle.
                    playerPreferences.batchSetFeedPreferences(
                        feedHome = p.feedHome,
                        feedTrending = p.feedTrending,
                        feedWhatToWatch = p.feedWhatToWatch,
                        feedMusic = p.feedMusic,
                        feedSports = p.feedSports,
                        feedLive = p.feedLive,
                        feedNews = p.feedNews,
                        feedGaming = p.feedGaming,
                        feedKids = p.feedKids,
                        feedSubscriptions = p.feedSubscriptions,
                        feedPeerTube = p.feedPeerTube,
                        feedOrder = p.feedOrder
                    )
                    playerPreferences.setThemeMode(p.themeMode)
                    playerPreferences.setUseAmoledTheme(p.useAmoledTheme)
                    playerPreferences.setPrimaryColor(p.primaryColor)
                    playerPreferences.setSecondaryColor(p.secondaryColor)
                    playerPreferences.setColorSchemeMode(p.colorSchemeMode)
                    playerPreferences.setVideoSearchLimit(p.videoSearchLimit)
                    playerPreferences.setChannelSearchLimit(p.channelSearchLimit)
                    playerPreferences.setPeerTubeVideoSearchLimit(p.peerTubeVideoSearchLimit)
                    playerPreferences.setPeerTubeChannelSearchLimit(p.peerTubeChannelSearchLimit)
                    playerPreferences.setPiPEnabled(p.pipEnabled)
                    playerPreferences.setOpenLinksIn(p.openLinksIn)
                    playerPreferences.setPlaylistSearchLimit(p.playlistSearchLimit)
                    playerPreferences.setContinuePlaying(p.continuePlaying)
                    playerPreferences.setDuplicatePlaylistWarning(p.duplicatePlaylistWarning)
                    playerPreferences.setScreenProtection(p.screenProtection)
                    playerPreferences.setIncognitoMode(p.incognitoMode)
                    playerPreferences.setWarnMobilePlayback(p.warnMobilePlayback)
                    playerPreferences.setSaveCastedDevices(p.saveCastedDevices)
                    playerPreferences.setDoubleTapSeekForwardSeconds(p.doubleTapSeekForwardSeconds)
                    playerPreferences.setDoubleTapSeekRewindSeconds(p.doubleTapSeekRewindSeconds)

                    val visitorPrefs = context.getSharedPreferences("phonetube_prefs", android.content.Context.MODE_PRIVATE)
                    visitorPrefs.edit().putBoolean("clear_visitor_on_exit", p.clearVisitorOnExit).apply()
                }

                if (data.subscriptions != null) {
                    Log.d(TAG, "importFromJson: importing ${data.subscriptions.size} subscriptions")
                    for (sub in data.subscriptions) {
                        subscriptionDao.subscribe(
                            com.roundsalmon4.phonetube.core.database.entity.LocalSubscription(
                                channelId = sub.channelId,
                                channelName = sub.channelName,
                                thumbnailUrl = sub.thumbnailUrl,
                                subscribedAt = sub.subscribedAt
                            )
                        )
                    }
                }

                if (data.playlists != null) {
                    // Restore is idempotent: match existing playlists by their
                    // saved source id (YouTube playlists) or by name (free-form),
                    // merge their videos, and keep one copy instead of duplicating
                    // the whole list on a repeat import.
                    val existingPlaylists = playlistDao.getAllPlaylistsSync()
                    var imported = 0
                    var merged = 0
                    for (playlistData in data.playlists) {
                        val existing = playlistData.sourcePlaylistId
                            ?.let { source -> existingPlaylists.firstOrNull { it.sourcePlaylistId == source } }
                            ?: existingPlaylists.firstOrNull { it.sourcePlaylistId == null && it.name == playlistData.name }
                        val createdAt = existing?.createdAt ?: playlistData.createdAt
                        val id = existing?.id ?: playlistDao.insertPlaylist(
                            LocalPlaylist(
                                name = playlistData.name,
                                createdAt = createdAt,
                                sourcePlaylistId = playlistData.sourcePlaylistId
                            )
                        )
                        val known = playlistDao.getPlaylistVideosSync(id).mapTo(HashSet()) { it.videoId }
                        for (video in playlistData.videos) {
                            if (video.videoId in known) continue
                            playlistDao.insertVideo(
                                com.roundsalmon4.phonetube.core.database.entity.PlaylistVideo(
                                    playlistId = id,
                                    videoId = video.videoId,
                                    title = video.title,
                                    channelName = video.channelName,
                                    thumbnailUrl = video.thumbnailUrl,
                                    durationMs = video.durationMs,
                                    position = video.position
                                )
                            )
                        }
                        val allVideos = playlistDao.getPlaylistVideosSync(id)
                        playlistDao.updatePlaylist(
                            LocalPlaylist(
                                id = id,
                                name = playlistData.name,
                                createdAt = createdAt,
                                sourcePlaylistId = playlistData.sourcePlaylistId,
                                videoCount = allVideos.size
                            )
                        )
                        allVideos.forEachIndexed { index, v ->
                            playlistDao.updateVideoPosition(id, v.videoId, index)
                        }
                        if (existing != null) merged++ else imported++
                    }
                    Log.d(TAG, "importFromJson: playlists imported=$imported merged=$merged")
                }

                if (data.peerTubeInstances != null) {
                    Log.d(TAG, "importFromJson: importing ${data.peerTubeInstances.size} peertube instances")
                    for (inst in data.peerTubeInstances) {
                        peerTubeDao.insert(
                            PeerTubeInstance(
                                host = inst.host,
                                name = inst.name,
                                enabled = inst.enabled
                            )
                        )
                    }
                }

                if (data.iptvProviders != null) {
                    Log.d(TAG, "importFromJson: importing ${data.iptvProviders.size} iptv providers")
                    for (provider in data.iptvProviders) {
                        iptvDao.insert(
                            IptvProvider(
                                id = IptvProvider.makeId(provider.host, provider.username),
                                host = provider.host,
                                username = provider.username,
                                password = "",
                                name = provider.name,
                                scheme = provider.scheme,
                                timezone = provider.timezone
                            )
                        )
                    }
                }

                if (data.iptvFavorites != null) {
                    Log.d(TAG, "importFromJson: importing ${data.iptvFavorites.size} iptv favorites")
                    var skipped = 0
                    for (favorite in data.iptvFavorites) {
                        val providerKey = VideoIdParser.parseIptv(favorite.videoId)?.first.orEmpty()
                        if (iptvDao.getById(providerKey) == null) {
                            skipped++
                            Log.w(TAG, "importFromJson: skipping favorite ${favorite.videoId} (provider $providerKey not found)")
                            continue
                        }
                        iptvFavoriteDao.insert(
                            IptvFavorite(
                                videoId = favorite.videoId,
                                title = favorite.title,
                                providerName = favorite.providerName,
                                iconUrl = favorite.iconUrl,
                                addedAt = favorite.addedAt
                            )
                        )
                    }
                    if (skipped > 0) {
                        Log.d(TAG, "importFromJson: skipped $skipped favorites without a matching provider")
                    }
                }

                if (data.castDevices != null) {
                    Log.d(TAG, "importFromJson: importing ${data.castDevices.size} cast devices")
                    castRepository.replaceDevices(data.castDevices)
                }

                _importResult.value = "Import complete"
            } catch (t: Throwable) {
                Log.w(TAG, "importFromJson: failed to import", t)
                // A user-picked file can be anything; never crash on it. Empty
                // message hides technical noise while still being informative.
                _importResult.value = "Import failed: that file isn't a valid PhoneTube backup"
            } finally {
                // Always released: a failed import must not leave the home screen
                // permanently refusing to load feeds.
                playerPreferences.setImportInProgress(false)
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) = viewModelScope.launch {
        playerPreferences.setPlaybackSpeed(speed)
    }

    fun setDefaultQuality(quality: String) = viewModelScope.launch {
        playerPreferences.setDefaultQuality(quality)
    }

    fun setResumePlayback(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setResumePlayback(enabled)
    }

    fun setLandscapeLock(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setLandscapeLock(enabled)
    }

    fun setShowMiniPlayer(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setShowMiniPlayer(enabled)
    }

    fun setSponsorBlockEnabled(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setSponsorBlockEnabled(enabled)
    }

    fun setSponsorBlockCategory(category: String, action: String) = viewModelScope.launch {
        playerPreferences.setSponsorBlockCategory(category, action)
    }

    fun setFeedEnabled(feed: String, enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setFeedEnabled(feed, enabled)
    }

    fun setThemeMode(mode: String) = viewModelScope.launch {
        playerPreferences.setThemeMode(mode)
    }

    fun setUseAmoledTheme(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setUseAmoledTheme(enabled)
    }

    fun setPrimaryColor(color: Int) = viewModelScope.launch {
        playerPreferences.setPrimaryColor(color)
    }

    fun setSecondaryColor(color: Int) = viewModelScope.launch {
        playerPreferences.setSecondaryColor(color)
    }

    fun setColorSchemeMode(mode: String) = viewModelScope.launch {
        playerPreferences.setColorSchemeMode(mode)
    }

    fun setVideoSearchLimit(limit: Int) = viewModelScope.launch {
        playerPreferences.setVideoSearchLimit(limit)
    }

    fun setChannelSearchLimit(limit: Int) = viewModelScope.launch {
        playerPreferences.setChannelSearchLimit(limit)
    }

    fun setPlaylistSearchLimit(limit: Int) = viewModelScope.launch {
        playerPreferences.setPlaylistSearchLimit(limit)
    }

    fun setPeerTubeVideoSearchLimit(limit: Int) = viewModelScope.launch {
        playerPreferences.setPeerTubeVideoSearchLimit(limit)
    }

    fun setPeerTubeChannelSearchLimit(limit: Int) = viewModelScope.launch {
        playerPreferences.setPeerTubeChannelSearchLimit(limit)
    }

    fun setPiPEnabled(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setPiPEnabled(enabled)
    }

    fun setOpenLinksIn(mode: String) = viewModelScope.launch {
        playerPreferences.setOpenLinksIn(mode)
    }

    fun setFeedOrder(order: List<String>) = viewModelScope.launch {
        playerPreferences.setFeedOrder(order)
    }

    fun setContinuePlaying(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setContinuePlaying(enabled)
    }

    fun setDuplicatePlaylistWarning(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setDuplicatePlaylistWarning(enabled)
    }

    fun setScreenProtection(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setScreenProtection(enabled)
    }

    fun setIncognitoMode(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setIncognitoMode(enabled)
    }

    fun setWarnMobilePlayback(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setWarnMobilePlayback(enabled)
    }

    fun setSaveCastedDevices(enabled: Boolean) = viewModelScope.launch {
        playerPreferences.setSaveCastedDevices(enabled)
    }

    fun setDoubleTapSeekForwardSeconds(seconds: Int) = viewModelScope.launch {
        playerPreferences.setDoubleTapSeekForwardSeconds(seconds)
    }

    fun setDoubleTapSeekRewindSeconds(seconds: Int) = viewModelScope.launch {
        playerPreferences.setDoubleTapSeekRewindSeconds(seconds)
    }

    private val _clearVisitorOnExit = kotlinx.coroutines.flow.MutableStateFlow(
        context.getSharedPreferences("phonetube_prefs", android.content.Context.MODE_PRIVATE)
            .getBoolean("clear_visitor_on_exit", false)
    )
    val clearVisitorOnExit: kotlinx.coroutines.flow.StateFlow<Boolean> = _clearVisitorOnExit.asStateFlow()

    fun setClearVisitorOnExit(enabled: Boolean) {
        context.getSharedPreferences("phonetube_prefs", android.content.Context.MODE_PRIVATE)
            .edit().putBoolean("clear_visitor_on_exit", enabled).apply()
        _clearVisitorOnExit.value = enabled
    }

    val castDevices: StateFlow<List<CastDevice>> = castRepository.devices

    val nearbyCastDevices: StateFlow<List<CastDevice>> = castDiscoverer.nearby
    val castScanState: StateFlow<CastDiscoveryState> = castDiscoverer.discoveryState

    fun startCastDiscovery() = castDiscoverer.start()

    fun stopCastDiscovery() = castDiscoverer.stop()

    fun addCastDevice(name: String, host: String, port: Int) {
        castRepository.addDevice(CastDevice(name = name, host = host, port = port))
    }

    fun removeCastDevice(host: String) {
        castRepository.removeDevice(host)
    }

    suspend fun probeCastDevice(host: String, port: Int): ProbeResult =
        castRepository.probe(CastDevice(name = "", host = host, port = port))

    fun addPeerTubeInstance(host: String, name: String) = viewModelScope.launch {
        val normalized = host.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
        if (normalized.isNotBlank()) {
            Log.d(TAG, "addPeerTubeInstance: adding '$normalized' (name='$name')")
            peerTubeDao.insert(PeerTubeInstance(host = normalized, name = name.ifBlank { normalized }))
        } else {
            Log.w(TAG, "addPeerTubeInstance: empty host after normalization (input='$host')")
        }
    }

    /**
     * Verifies the host actually exposes a working PeerTube API before the instance is saved.
     * Returns null when valid, otherwise a human-readable error message.
     */
    suspend fun validatePeerTubeInstance(host: String): String? = withContext(Dispatchers.IO) {
        val normalized = host.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
        if (normalized.isBlank()) return@withContext "Please enter a URL"
        var connection: java.net.HttpURLConnection? = null
        try {
            val url = java.net.URL("https://$normalized/api/v1/videos?count=1")
            connection = url.openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            Log.d(TAG, "validatePeerTubeInstance($normalized): HTTP $status")
            if (status !in 200..399) {
                return@withContext "Not a valid PeerTube server (HTTP $status)"
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = org.json.JSONObject(body)
            if (root.has("data")) {
                null
            } else {
                Log.w(TAG, "validatePeerTubeInstance($normalized): response has no data array")
                "Not a valid PeerTube server (no API data)"
            }
        } catch (e: java.net.ConnectException) {
            Log.w(TAG, "validatePeerTubeInstance($normalized): connect failed", e)
            "Could not connect to server"
        } catch (e: java.net.SocketTimeoutException) {
            Log.w(TAG, "validatePeerTubeInstance($normalized): timed out", e)
            "Connection timed out"
        } catch (e: Exception) {
            Log.w(TAG, "validatePeerTubeInstance($normalized): unexpected error", e)
            "Could not reach server"
        } finally {
            connection?.disconnect()
        }
    }

    fun removePeerTubeInstance(host: String) = viewModelScope.launch {
        Log.d(TAG, "removePeerTubeInstance: removing '$host'")
        peerTubeDao.delete(host)
    }

    fun setPeerTubeEnabled(host: String, enabled: Boolean) = viewModelScope.launch {
        Log.d(TAG, "setPeerTubeEnabled: '$host' -> $enabled")
        peerTubeDao.setEnabled(host, enabled)
    }

    fun showClearHistoryDialog() { _showClearHistoryDialog.value = true }
    fun dismissClearHistoryDialog() { _showClearHistoryDialog.value = false }

    fun showClearPlaylistsDialog() { _showClearPlaylistsDialog.value = true }
    fun dismissClearPlaylistsDialog() { _showClearPlaylistsDialog.value = false }

    fun clearHistory() = viewModelScope.launch {
        historyDao.clearAll()
        withContext(Dispatchers.IO) {
            engine.clearWatchHistory()
        }
        _showClearHistoryDialog.value = false
    }

    fun clearPlaylists() = viewModelScope.launch {
        val playlists = playlistDao.getAllPlaylists().first()
        for (playlist in playlists) {
            playlistDao.clearPlaylist(playlist.id)
            playlistDao.deletePlaylist(playlist)
        }
        _showClearPlaylistsDialog.value = false
    }
}
