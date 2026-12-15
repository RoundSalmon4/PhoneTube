package com.roundsalmon4.phonetube.core.database

import com.roundsalmon4.phonetube.core.cast.CastDevice
import com.roundsalmon4.phonetube.core.datastore.PlayerPreferences
import kotlinx.serialization.Serializable

@Serializable
data class ExportData(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val preferences: PreferencesExport? = null,
    val playlists: List<LocalPlaylistExport>? = null,
    val subscriptions: List<LocalSubscriptionExport>? = null,
    val peerTubeInstances: List<PeerTubeInstanceExport>? = null,
    val iptvProviders: List<IptvProviderExport>? = null,
    val iptvFavorites: List<IptvFavoriteExport>? = null,
    val castDevices: List<CastDevice>? = null
)

@Serializable
data class PreferencesExport(
    val playbackSpeed: Float = 1.0f,
    val defaultQuality: String = "AUTO",
    val resumePlayback: Boolean = true,
    val landscapeLock: Boolean = false,
    val showMiniPlayer: Boolean = true,
    val sponsorBlockEnabled: Boolean = true,
    val sponsorBlockCategories: Map<String, String> = emptyMap(),
    val feedHome: Boolean = true,
    val feedTrending: Boolean = true,
    val feedWhatToWatch: Boolean = true,
    val feedMusic: Boolean = true,
    val feedSports: Boolean = true,
    val feedLive: Boolean = true,
    val feedNews: Boolean = true,
    val feedGaming: Boolean = true,
    val feedKids: Boolean = true,
    val feedSubscriptions: Boolean = true,
    val feedPeerTube: Boolean = false,
    val themeMode: String = "SYSTEM",
    val useAmoledTheme: Boolean = false,
    val primaryColor: Int = 0xFFFF0000.toInt(),
    val secondaryColor: Int = 0xFF282828.toInt(),
    val colorSchemeMode: String = "STANDARD",
    val videoSearchLimit: Int = 50,
    val channelSearchLimit: Int = 20,
    val peerTubeVideoSearchLimit: Int = 10,
    val peerTubeChannelSearchLimit: Int = 10,
    val pipEnabled: Boolean = true,
    val openLinksIn: String = "browser",
    val playlistSearchLimit: Int = 10,
    val feedOrder: List<String> = PlayerPreferences.DEFAULT_FEED_ORDER,
    val continuePlaying: Boolean = false,
    val duplicatePlaylistWarning: Boolean = true,
    val screenProtection: Boolean = false,
    val incognitoMode: Boolean = false,
    val warnMobilePlayback: Boolean = true,
    val saveCastedDevices: Boolean = false,
    val clearVisitorOnExit: Boolean = false,
    val doubleTapSeekForwardSeconds: Int = 10,
    val doubleTapSeekRewindSeconds: Int = 10
)

@Serializable
data class PeerTubeInstanceExport(
    val host: String,
    val name: String,
    val enabled: Boolean
)

@Serializable
data class IptvProviderExport(
    val host: String,
    val username: String,
    val name: String,
    val scheme: String = "https",
    val timezone: String = ""
)

@Serializable
data class IptvFavoriteExport(
    val videoId: String,
    val title: String,
    val providerName: String,
    val iconUrl: String,
    val addedAt: Long
)

@Serializable
data class LocalPlaylistExport(
    val name: String,
    val createdAt: Long,
    val videos: List<PlaylistVideoExport>,
    val sourcePlaylistId: String? = null
)

@Serializable
data class PlaylistVideoExport(
    val videoId: String,
    val title: String,
    val channelName: String,
    val thumbnailUrl: String,
    val durationMs: Long,
    val position: Int
)

@Serializable
data class LocalSubscriptionExport(
    val channelId: String,
    val channelName: String,
    val thumbnailUrl: String,
    val subscribedAt: Long
)
