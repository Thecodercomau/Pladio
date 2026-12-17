package com.pladio.data

import android.app.Application
import com.pladio.data.account.AccountStore
import com.pladio.data.autoeq.AutoEq
import com.pladio.data.covers.AlbumCovers
import com.pladio.data.download.Downloads
import com.pladio.data.history.History
import com.pladio.data.innertube.InnerTubeXResolver
import com.pladio.data.innertube.UpgradedTracks
import com.pladio.data.lastfm.LastFm
import com.pladio.data.library.LibraryStore
import com.pladio.data.listenbrainz.ListenBrainz
import com.pladio.data.settings.AppSettings
import com.pladio.data.subsonic.Subsonic
import com.pladio.playback.QueueStore

/** Starts the shared services, in the order they depend on each other. */
object Core {
    /**
     * [phone] is false on the watch, which leaves out what only the phone
     * and TV app does: new-release alerts, update checks and usage counts.
     */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    fun init(app: Application, phone: Boolean = true, form: String = if (phone) "phone" else "tv") {
        // Media3's warnings and errors (a failed load, a decoder that won't
        // start) into the app's own log as well as logcat, for "Copy log".
        androidx.media3.common.util.Log.setLogger(object : androidx.media3.common.util.Log.Logger {
            private val system = androidx.media3.common.util.Log.Logger.DEFAULT
            override fun d(tag: String, message: String, throwable: Throwable?) = system.d(tag, message, throwable)
            override fun i(tag: String, message: String, throwable: Throwable?) = system.i(tag, message, throwable)
            override fun w(tag: String, message: String, throwable: Throwable?) {
                AppLog.add('W', tag, message, throwable)
                system.w(tag, message, throwable)
            }
            override fun e(tag: String, message: String, throwable: Throwable?) {
                AppLog.add('E', tag, message, throwable)
                system.e(tag, message, throwable)
            }
        })
        AppSettings.init(app)
        DataPolicy.init(app)
        com.pladio.data.lyrics.LyricsTranslator.init(app)
        com.pladio.data.config.RemoteConfig.init(app)
        com.pladio.data.addons.AddonStore.init(app)
        com.pladio.data.addons.AddonOutput.init(app)
        com.pladio.data.addons.AddonStore.onChanged = com.pladio.data.lossless.ExternalStreams::retryLookups
        History.init(app)
        com.pladio.data.history.ListenedCollections.init(app)
        com.pladio.data.covers.ArtistPhotos.init(app)
        com.pladio.data.metadata.ArtistGenres.init(app)
        com.pladio.data.history.MixSnapshots.init(app)
        com.pladio.data.reco.HomeEngagement.init(app)
        LoudnessStore.init(app)
        UpgradedTracks.init(app)
        QueueStore.init(app)
        com.pladio.data.together.Together.init(app)
        com.pladio.data.connect.Connect.init(app, form)
        LastFm.init(app)
        Subsonic.init(app)
        // Only where the app set a Telegram client (the phone); a no-op elsewhere.
        com.pladio.data.telegram.Telegram.init(app)
        ListenBrainz.init(app)
        com.pladio.data.discord.DiscordRpc.init(app)
        com.pladio.data.config.HomeDismissals.init(app)
        com.pladio.data.reco.TasteModel.init(app)
        com.pladio.data.reco.ListeningHabits.init(app)
        com.pladio.data.reco.SongTraitStore.init(app)
        com.pladio.data.reco.PlaylistListens.init(app)
        com.pladio.data.audiobooks.Audiobooks.init(app)
        com.pladio.data.radio.Radio.init(app)
        if (phone) {
            com.pladio.data.addons.AddonRefreshWorker.schedule(app)
            com.pladio.data.releases.NewReleases.init(app)
            com.pladio.data.UpdateCheck.init(app)
            com.pladio.data.UpdateLock.init(app)
            com.pladio.data.UpdateCheck.schedule(app)
            com.pladio.data.Usage.init(app)
        }
        // Spotify sign-in is gone; drop any tokens an earlier version kept.
        app.deleteSharedPreferences("spotify")
        // The waveform seek bar is gone; drop the waveforms an earlier version saved.
        java.io.File(app.filesDir, "waveforms").takeIf { it.exists() }?.let { dir -> Thread { dir.deleteRecursively() }.start() }
        com.pladio.data.podcasts.Podcasts.init(app)
        com.pladio.data.library.ResumePoints.init(app)
        com.pladio.data.innertube.VideoAvailability.init(app)
        AlbumCovers.init(app)
        com.pladio.data.spotify.SpotifyWebPlayer.init(app)
        com.pladio.data.spotify.SpotifySync.init(app)
        AutoEq.init(app)
        // Not on a watch: nothing there reads the kept covers, and at every start it went through the
        // whole library's (a hash and a file each) and fetched the missing ones at full size.
        if (form != "watch") com.pladio.data.library.LibraryArtwork.init(app)
        LibraryStore.init(app)
        Downloads.init(app)
        com.pladio.data.lyrics.LyricsDisk.init(app)
        com.pladio.data.lossless.SaavnMatches.init(app)
        com.pladio.playback.PreloadPlanner.init(app)
        if (phone) com.pladio.data.download.SmartDownloads.init(app)
        com.pladio.data.download.DownloadedLists.init(app)
        AccountStore.init(app, KeystoreSealer("pladio.account.session"))
        com.pladio.data.library.LibraryCache.init(app)
        // After library and account: it sends playlist changes still waiting, when signed in.
        com.pladio.data.library.PlaylistSync.init(app)
        // On a watch a little after it opens: the whole liked list, page by page, took the CPU from its first screens.
        com.pladio.data.library.LikedSync.init(startAfterMs = if (form == "watch") 20_000 else 0)
        // After the account and the followed artists: it keeps them in step with YouTube Music's subscriptions.
        if (phone) com.pladio.data.releases.ArtistSync.init(app)
        InnerTubeXResolver.init(app)
    }

    /**
     * Saves at once what's still waiting for its save (each store waits a moment
     * after a change, so a run of changes is written once): the app is leaving
     * the screen or the player is closing, and the process may go any moment.
     */
    fun flush() {
        LibraryStore.flush()
        History.flush()
        com.pladio.data.history.ListenedCollections.flush()
        Downloads.flush()
        com.pladio.data.telegram.Telegram.flush()
        com.pladio.data.settings.AppSettings.flush()
    }
}
