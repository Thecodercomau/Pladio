package com.pladio

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.pladio.data.Http
import com.pladio.data.MusicRepository
import com.pladio.data.subsonic.Subsonic
import com.pladio.ui.ScreenCache
import okio.Path.Companion.toOkioPath

class PladioApp : Application(), SingletonImageLoader.Factory {
    /**
     * Artwork on the app's shared HTTP client (warm connections to Google's
     * image hosts), a fifth of memory for decoded images and 100 MB on disk,
     * with a short cross-fade as each one lands.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                // The same picture asked for several times at once is downloaded once.
                add(com.pladio.ui.components.OneFetchPerImage())
                add(OkHttpNetworkFetcherFactory(callFactory = { Http.client }))
                add(coil3.svg.SvgDecoder.Factory())
                add(coil3.map.Mapper<String, String> { data, _ -> com.pladio.data.library.LibraryArtwork.local(data) })
                // A cover on your own server is stored without credentials; sign it here.
                add(coil3.map.Mapper<String, String> { data, _ -> if (Subsonic.isCoverRef(data)) Subsonic.resolveCover(data) else null })
            }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.2).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(100L * 1024 * 1024)
                    .build()
            }
            .crossfade(200)
            .build()

    override fun onCreate() {
        super.onCreate()
        // First, so a crash anywhere after this is kept for Export diagnostics.
        com.pladio.data.CrashLog.install(this)
        // The listener's country for YouTube's suggestions, also when the app starts from
        // Android Auto or the widget and the activity (which sets it again) never opens.
        com.pladio.data.innertube.Innertube.regionOverride = com.pladio.data.UserCountry.quick(this)
        // The home-screen widget follows the shared player service.
        com.pladio.data.AppHooks.onPlayerChanged = { context, player ->
            com.pladio.widget.NowPlayingWidget.refresh(context, player)
            com.pladio.lyrics.LyricsOutside.onPlayer(player)
        }
        // The notification's covers through the app's image cache, shared with the player's.
        com.pladio.playback.PlaybackHooks.sessionArtwork = { SessionArtwork(it) }
        com.pladio.data.AppHooks.onPlayerStopped = { context ->
            com.pladio.widget.NowPlayingWidget.stopped(context)
            com.pladio.lyrics.LyricsOutside.onPlayer(null)
        }
        java.util.Locale.setDefault(com.pladio.ui.theme.AppLanguages.wrap(this).resources.configuration.locales[0])
        // The words on every screen, in the chosen language (the phone's own when none is chosen).
        com.pladio.i18n.Tr.use(this, com.pladio.ui.theme.AppLanguages.selected(this).tag)
        // Telegram as a music source runs on TDLib, which only the phone app carries, and only a
        // build with the library in it (see third_party/tdlib): without it Telegram shows as unavailable.
        if (com.pladio.telegram.TdlibPresence.packaged(this)) {
            com.pladio.data.telegram.Telegram.clientFactory = { com.pladio.telegram.TdlTelegramClient() }
        }
        com.pladio.data.Core.init(this)
        // Tips at first use: which were seen, and none while the welcome is up.
        com.pladio.data.tips.Tips.init(this)
        com.pladio.data.tips.Tips.welcoming = {
            com.pladio.data.settings.AppSettings.ui.value.welcome == com.pladio.data.settings.WelcomeState.DUE
        }
        // Settings › Equalizer › Each output its own: follows the output from now on.
        com.pladio.playback.OutputEqualizer.start(this)
        // A launcher icon that's no longer offered (Kitty, Chef, Ember) becomes Classic.
        com.pladio.ui.settings.retireAppIcons(this)
        // The icon's long-press shortcuts, published again only for a new version or language.
        com.pladio.ui.LauncherShortcuts.update(this)
        // The "What's this song?" widget's tap: the card over other apps, or the app, as allowed now.
        com.pladio.widget.RecognizeWidget.refresh(this)
        // Lyrics on widgets and floating over other apps; each does nothing until turned on.
        com.pladio.lyrics.FloatingLyrics.install(this)
        com.pladio.lyrics.LyricsOutside.install(this, com.pladio.widget.WidgetLyrics, com.pladio.lyrics.FloatingLyrics)
        // Spotify's personal song radio, when Spotify is connected; the cookie stays with the WebView.
        com.pladio.data.spotify.SpotifyWebPlayer.account = {
            if (com.pladio.ui.spotify.SpotifyConnection.connected.value) com.pladio.ui.spotify.SpotifyConnection.cookie() else null
        }
        // Last session's Home, shown at once and refreshed in the background.
        // Kept under the country and language it was made for: opened somewhere else, Home is fetched afresh.
        MusicRepository.init(this)?.let { saved ->
            ScreenCache.put(com.pladio.ui.home.homeCacheKey(locale = MusicRepository.savedHomeLocale ?: MusicRepository.homeLocale()), saved, at = MusicRepository.homeSavedAt)
        }
        // After history, library, downloads and account: they tell an existing user from a new one.
        com.pladio.data.Welcome.settle(this)
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // The phone's language changed: follow it, when the app is set to.
        com.pladio.i18n.Tr.use(this, com.pladio.ui.theme.AppLanguages.selected(this).tag)
        com.pladio.ui.LauncherShortcuts.update(this)
    }
}
