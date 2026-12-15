package com.farshidrezaei.ccloudplus.player

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Forward
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.farshidrezaei.ccloudplus.MainActivity
import com.farshidrezaei.ccloudplus.data.model.Season
import com.farshidrezaei.ccloudplus.data.model.SubtitleSettings
import com.farshidrezaei.ccloudplus.data.model.VideoPlayerSettings
import com.farshidrezaei.ccloudplus.data.model.FontSettings
import com.farshidrezaei.ccloudplus.data.model.WatchedEpisode
import com.farshidrezaei.ccloudplus.data.repository.SeasonsRepository
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.FontManager
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.theme.Typography
import com.farshidrezaei.ccloudplus.ui.components.RequestInitialTvFocus
import com.farshidrezaei.ccloudplus.ui.components.TvFocusIndication
import com.farshidrezaei.ccloudplus.ui.components.TvTextButton
import com.farshidrezaei.ccloudplus.ui.components.tvFocusFrame
import com.farshidrezaei.ccloudplus.ui.components.tvFocusScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Extension function to set subtitle text size on PlayerView
fun PlayerView.setSubtitleTextSize(spSize: Float) {
    // Convert sp to pixels
    val displayMetrics = context.resources.displayMetrics
    val pixels = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, spSize, displayMetrics)
    
    // Set the subtitle text size
    subtitleView?.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, pixels)
}

// Extension function to move the captions away from the bottom edge
fun PlayerView.setSubtitlePosition(bottomPaddingPercent: Int) {
    // The fraction is of the view height, so one setting behaves the same on a
    // phone and on the 1080p box the user actually watches on.
    subtitleView?.setBottomPaddingFraction(bottomPaddingPercent.coerceIn(0, 100) / 100f)
}

// Extension function to set subtitle colors and font
fun PlayerView.setSubtitleColors(settings: SubtitleSettings, typeface: Typeface? = null) {
    // Create a custom CaptionStyleCompat with the typeface
    val style = CaptionStyleCompat(
        settings.textColor,
        settings.backgroundColor,
        settings.borderColor,
        CaptionStyleCompat.EDGE_TYPE_OUTLINE,
        settings.borderColor,
        typeface
    )
    subtitleView?.setStyle(style)
    
    // Note: ExoPlayer's subtitle rendering has limited support for custom fonts.
    // The font may not be applied to all subtitle formats or on all Android versions.
    // This is a known limitation of ExoPlayer's subtitle rendering system.
}

class VideoPlayerActivity : ComponentActivity() {
    companion object {
        const val EXTRA_VIDEO_URL = "video_url"
        const val EXTRA_SERIES_ID = "series_id"
        const val EXTRA_SEASON_ID = "season_id"
        const val EXTRA_EPISODE_ID = "episode_id"
        const val EXTRA_SEASON_NUMBER = "season_number"
        const val EXTRA_EPISODE_NUMBER = "episode_number"

        // A series hands over its whole playlist, so the player can walk to the
        // previous and next part on its own without going back to its page.
        const val EXTRA_EPISODE_PLAYLIST = "episode_playlist"
        const val EXTRA_PLAYLIST_INDEX = "playlist_index"

        /** Keys of one [EXTRA_EPISODE_PLAYLIST] entry. */
        internal const val PLAYLIST_ID = "episode_id"
        internal const val PLAYLIST_URL = "url"
        internal const val PLAYLIST_TITLE = "title"
        internal const val PLAYLIST_POSTER = "poster"
        internal const val PLAYLIST_MEDIA_ID = "media_id"
        internal const val PLAYLIST_SEASON_NUMBER = "season_number"
        internal const val PLAYLIST_EPISODE_NUMBER = "episode_number"

        const val REQUEST_WRITE_SETTINGS = 1001

        /** How far the remote jumps while the bottom time bar holds it. */
        const val SEEK_BAR_JUMP_MS = 3 * 60 * 1000L
        
        /**
         * Player intent for one entry of a series playlist. The series page opens
         * an episode with it and the player reaches its neighbours with the very
         * same function, so the title and the history fields of an episode never
         * depend on how it was reached.
         */
        fun episodeIntent(context: Context, playlist: ArrayList<Bundle>, index: Int): Intent? {
            val entry = playlist.getOrNull(index) ?: return null
            return Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_VIDEO_URL, entry.getString(PLAYLIST_URL))
                putExtra("video_title", entry.getString(PLAYLIST_TITLE))
                putExtra("media_id", entry.getInt(PLAYLIST_MEDIA_ID))
                putExtra("media_type", "series")
                putExtra("media_poster", entry.getString(PLAYLIST_POSTER))
                putExtra(EXTRA_SERIES_ID, entry.getInt(PLAYLIST_MEDIA_ID))
                putExtra(EXTRA_EPISODE_ID, entry.getInt(PLAYLIST_ID))
                putExtra(EXTRA_SEASON_NUMBER, entry.getInt(PLAYLIST_SEASON_NUMBER))
                putExtra(EXTRA_EPISODE_NUMBER, entry.getInt(PLAYLIST_EPISODE_NUMBER))
                putParcelableArrayListExtra(EXTRA_EPISODE_PLAYLIST, playlist)
                putExtra(EXTRA_PLAYLIST_INDEX, index)
            }
        }

        /**
         * One bundle per playable episode of the series, in viewing order. The
         * player reads it to step to a neighbour; an episode without a source is
         * left out, because there is nothing to play.
         */
        fun episodePlaylist(
            seriesId: Int,
            seriesTitle: String,
            seriesPoster: String,
            seasons: List<Season>
        ): ArrayList<Bundle> {
            val playlist = ArrayList<Bundle>()
            seasons.forEachIndexed { seasonIndex, season ->
                season.episodes.forEachIndexed { episodeIndex, episode ->
                    val source = episode.sources.firstOrNull() ?: return@forEachIndexed
                    playlist += Bundle().apply {
                        putInt(PLAYLIST_ID, episode.id)
                        putString(PLAYLIST_URL, source.url)
                        putString(
                            PLAYLIST_TITLE,
                            episodeTitle(
                                seriesTitle,
                                seasonIndex + 1,
                                episodeIndex + 1,
                                episode.title
                            )
                        )
                        putString(PLAYLIST_POSTER, episode.image.ifBlank { seriesPoster })
                        putInt(PLAYLIST_MEDIA_ID, seriesId)
                        putInt(PLAYLIST_SEASON_NUMBER, seasonIndex + 1)
                        putInt(PLAYLIST_EPISODE_NUMBER, episodeIndex + 1)
                    }
                }
            }
            return playlist
        }

        /** Top-bar label of one episode: the series name, then the season and the part. */
        fun episodeTitle(
            seriesTitle: String,
            seasonNumber: Int,
            episodeNumber: Int,
            fallback: String
        ): String {
            val position = listOfNotNull(
                if (seasonNumber > 0) "فصل $seasonNumber" else null,
                if (episodeNumber > 0) "قسمت $episodeNumber" else null
            )
            return if (position.isEmpty()) {
                "$seriesTitle - $fallback"
            } else {
                (listOf(seriesTitle) + position).joinToString(" - ")
            }
        }

        fun start(context: Context, videoUrl: String) {
            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_VIDEO_URL, videoUrl)
            }
            context.startActivity(intent)
        }
        
        fun startWithEpisodeInfo(context: Context, videoUrl: String, seriesId: Int, seasonId: Int, episodeId: Int) {
            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_VIDEO_URL, videoUrl)
                putExtra(EXTRA_SERIES_ID, seriesId)
                putExtra(EXTRA_SEASON_ID, seasonId)
                putExtra(EXTRA_EPISODE_ID, episodeId)
            }
            context.startActivity(intent)
        }
    }
    
    private var exoPlayer: ExoPlayer? = null
    private var videoUrl: String? = null
    private var seriesId: Int? = null
    private var seasonId: Int? = null
    private var episodeId: Int? = null

    /**
     * Place of the episode inside its series. The history cards read it back as
     * "season - episode", which the ids alone cannot tell a viewer.
     */
    private var seasonNumber = 0
    private var episodeNumber = 0

    /** Identity of the title on screen: the back button opens its own page. */
    private var mediaId = 0
    private var mediaType = "movie"
    private var mediaPoster = ""

    /**
     * Playlist of the series on screen and where this part sits in it. They are
     * state, because a history card opens an episode without one: the list arrives
     * from the season feed a moment later and the two arrows follow it.
     */
    private val episodePlaylist = mutableStateOf<ArrayList<Bundle>>(arrayListOf())
    private val playlistIndex = mutableIntStateOf(-1)
    private var playerInitialized = false
    private var isActivityResumed = false
    private var hasMarkedAsWatched = false

    /** True once the activity left the foreground; see [onResume]. */
    private var hasPausedOnce = false

    /** Mirrors the Compose overlay state so key handling knows who owns the D-pad. */
    private var controlsVisible = false

    /** Bumped to ask the overlay to appear after a D-pad press on a bare video. */
    private var showControlsSignal by mutableIntStateOf(0)

    /**
     * Step of the remote's fast-forward and rewind keys, read once in onCreate
     * because the key handler runs on the UI thread for every repeat.
     */
    private var seekStepMs = VideoPlayerSettings.DEFAULT.seekTimeSeconds * 1000L

    /** Mirrors the seek bar's focus: while it holds the remote its keys take over. */
    private var seekBarFocused = false

    /** Bumped on every remote press, so the overlay's fade counts from the last one. */
    private var interactionSignal by mutableIntStateOf(0)
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Set fullscreen landscape mode
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        
        // Enable immersive full-screen mode
        enableFullScreenMode()
        
        // Keep screen on while in video player
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        
        videoUrl = intent.getStringExtra(EXTRA_VIDEO_URL) ?: intent.getStringExtra("video_url")
        val mediaTitle = intent.getStringExtra("video_title") ?: ""
        mediaId = intent.getIntExtra("media_id", 0)
        mediaType = intent.getStringExtra("media_type") ?: "movie"
        mediaPoster = intent.getStringExtra("media_poster") ?: ""
        // The strip above the timeline carries the name of what is playing, and a
        // title the viewer renamed is read under the name he gave it.
        val shownTitle = TitleOverrides.nameFor(mediaId, mediaType, mediaTitle)
        // A film the viewer already started opens where he left it. The
        // continue-watching card passes an explicit position, which wins over
        // the stored one.
        val seekTo = intent.getLongExtra("seek_to", 0L).takeIf { it > 0L }
            ?: StorageUtils.findResumePosition(this, mediaId, mediaType, videoUrl)
        seriesId = intent.getIntExtra(EXTRA_SERIES_ID, -1).takeIf { it != -1 }
        seasonId = intent.getIntExtra(EXTRA_SEASON_ID, -1).takeIf { it != -1 }
        episodeId = intent.getIntExtra(EXTRA_EPISODE_ID, -1).takeIf { it != -1 }
        seasonNumber = intent.getIntExtra(EXTRA_SEASON_NUMBER, 0)
        episodeNumber = intent.getIntExtra(EXTRA_EPISODE_NUMBER, 0)
        @Suppress("DEPRECATION")
        episodePlaylist.value =
            intent.getParcelableArrayListExtra(EXTRA_EPISODE_PLAYLIST) ?: arrayListOf()
        playlistIndex.value = intent.getIntExtra(EXTRA_PLAYLIST_INDEX, -1)
        // A history card opens an episode with nothing but its numbers, so the
        // neighbours are looked up in the season feed instead of being lost.
        if (episodePlaylist.value.isEmpty() && mediaType == "series" && seasonNumber > 0) {
            loadPlaylistFromApi(mediaId, shownTitle)
        }

        try {
            seekStepMs = StorageUtils.loadVideoPlayerSettings(this).seekTimeSeconds * 1000L
        } catch (e: Exception) {
            // Keep the default step when the settings cannot be read.
        }
        
        if (videoUrl != null) {
            // Only the film in front of the viewer is worth keeping on disk: a
            // different stream wipes the previous cache before the player opens
            // it, so the box never fills up with episodes nobody replays.
            try {
                ExoPlayerManager.openMediaSession(this, videoUrl!!)
            } catch (e: Exception) {
                // A cache that cannot be prepared must not stop playback.
            }

            setContent {
                // The player is its own activity, so it needs the app-wide focus
                // cue: without it the rows of the track dialog and the dropdown
                // items could take the remote without showing where it went.
                CompositionLocalProvider(LocalIndication provides TvFocusIndication) {
                    // Only the type scale is handed over: the player has never run
                    // inside the app theme, and its dialogs carry their own colors.
                    // Without the scale its menus and dialogs drew Persian text in
                    // the system face while the rest of the screen used Vazirmatn.
                    MaterialTheme(typography = Typography) {
                        VideoPlayerScreen(
                            videoUrl = videoUrl!!,
                            videoTitle = shownTitle,
                            mediaId = mediaId,
                            mediaType = mediaType,
                            mediaPoster = mediaPoster,
                            seekTo = seekTo,
                            seriesId = seriesId,
                            seasonId = seasonId,
                            episodeId = episodeId,
                            seasonNumber = seasonNumber,
                            episodeNumber = episodeNumber,
                            onBack = this::finish,
                            onOpenDetails = this::openDetails,
                            onPlayPreviousEpisode = if (playlistIndex.value > 0) {
                                { playEpisode(playlistIndex.value - 1) }
                            } else null,
                            onPlayNextEpisode = if (
                                playlistIndex.value in 0 until episodePlaylist.value.lastIndex
                            ) {
                                { playEpisode(playlistIndex.value + 1) }
                            } else null,
                            onControlsVisibilityChanged = { controlsVisible = it },
                            onSeekBarFocusChanged = { seekBarFocused = it },
                            showControlsSignal = showControlsSignal,
                            interactionSignal = interactionSignal,
                        ) { player ->
                            exoPlayer = player
                            playerInitialized = true
                        }
                    }
                }
            }
        } else {
            finish()
        }
    }
    
    /** Leaves this part for its neighbour, the way a disc player would. */
    private fun playEpisode(index: Int) {
        val next = episodeIntent(this, episodePlaylist.value, index) ?: return
        startActivity(next)
        finish()
    }

    /**
     * A series opened from a history card carries no playlist, and its season feed
     * is the only source of the neighbours. It is fetched while the film plays; the
     * two arrows appear as soon as it lands, and the episode keeps playing if it
     * cannot be fetched.
     */
    private fun loadPlaylistFromApi(series: Int, title: String) {
        if (series <= 0) return
        lifecycleScope.launch {
            val seasons = try {
                SeasonsRepository().getSeasons(series)
            } catch (e: Exception) {
                return@launch
            }
            val playlist = episodePlaylist(
                seriesId = series,
                seriesTitle = title.substringBefore(" - ").trim(),
                seriesPoster = mediaPoster,
                seasons = seasons
            )
            val current = playlist.indexOfFirst {
                it.getInt(PLAYLIST_SEASON_NUMBER) == seasonNumber &&
                    it.getInt(PLAYLIST_EPISODE_NUMBER) == episodeNumber
            }
            if (current >= 0) {
                episodePlaylist.value = playlist
                playlistIndex.value = current
            }
        }
    }

    /**
     * The back button of the player leads to the title's own page, whatever the
     * player was opened from: a bare finish would land on Home after a hero or a
     * continue-watching card.
     */
    private fun openDetails() {
        val target = Intent(this, MainActivity::class.java).apply {
            if (mediaType == "series") {
                putExtra(MainActivity.EXTRA_OPEN_SERIES_ID, mediaId)
            } else {
                putExtra(MainActivity.EXTRA_OPEN_MOVIE_ID, mediaId)
            }
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(target)
        finish()
    }

    /**
     * The bottom time bar owns the side keys while the remote rests on it: a
     * press jumps three minutes instead of nudging the slider by a pixel, and
     * Compose never sees the key, so focus cannot drift off the bar.
     */
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN && controlsVisible) {
            // Every press restarts the fade, so the overlay never disappears
            // from under a viewer who is still walking through it.
            interactionSignal++
            if (seekBarFocused) {
                when (event.keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                        seekBy(-SEEK_BAR_JUMP_MS)
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        seekBy(SEEK_BAR_JUMP_MS)
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /** Moves the film by [deltaMs], never past either end. */
    private fun seekBy(deltaMs: Long) {
        val player = exoPlayer ?: return
        try {
            val target = (player.currentPosition + deltaMs).coerceAtLeast(0L)
            val duration = player.duration
            player.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
        } catch (e: Exception) {
            // A seek that cannot be applied must not break key handling.
        }
    }

    // Handle TV remote control key events
    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        try {
            val player = exoPlayer
            if (player != null) {
                // Playback keys act on the film and on nothing else: pressing
                // play/pause or ff/rw must not summon the overlay or a seek
                // badge, so the viewer keeps the picture he is watching.
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        player.playWhenReady = !player.playWhenReady
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        player.playWhenReady = true
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        player.playWhenReady = false
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        // Holding the key repeats this, so the film advances step
                        // by step instead of one leap.
                        val duration = player.duration
                        val target = player.currentPosition + seekStepMs
                        player.seekTo(if (duration > 0) target.coerceAtMost(duration) else target)
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        player.seekTo((player.currentPosition - seekStepMs).coerceAtLeast(0L))
                        return true
                    }
                }

                // While the overlay is on screen the D-pad belongs to Compose:
                // swallowing it here would make the focused buttons unreachable
                // and would stop the user from ever leaving "play".
                if (controlsVisible) return super.onKeyDown(keyCode, event)

                // Overlay hidden: the side keys scrub the film silently, the way
                // a dedicated player does. Nothing is drawn on top of the
                // picture: the viewer asked for a different moment, not for a
                // badge over the one he is watching.
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_LEFT -> {
                        seekBy(-seekStepMs)
                        return true
                    }
                    android.view.KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        seekBy(seekStepMs)
                        return true
                    }
                    // With no controls on screen the OK key of the remote is the
                    // play/pause key: it pauses and resumes where the viewer is,
                    // and the overlay stays away so the picture is never covered.
                    android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                    android.view.KeyEvent.KEYCODE_ENTER,
                    android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                        // A held key repeats; only the first press toggles.
                        if ((event?.repeatCount ?: 0) == 0) {
                            player.playWhenReady = !player.playWhenReady
                        }
                        return true
                    }
                }

                // Any other press brings the overlay back.
                when (keyCode) {
                    android.view.KeyEvent.KEYCODE_DPAD_UP,
                    android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                        showControlsSignal++
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore key event errors
        }
        return super.onKeyDown(keyCode, event)
    }
    
    private fun enableFullScreenMode() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // For Android 11 and above
                window.insetsController?.let { controller ->
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                // For Android 4.4 to Android 10
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = (
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
            } else {
                // For even older versions
                @Suppress("DEPRECATION")
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }
        } catch (e: Exception) {
            // Fallback to basic fullscreen if there's an issue
            try {
                @Suppress("DEPRECATION")
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)
            } catch (e2: Exception) {
                // Ignore fullscreen errors
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        try {
            exoPlayer?.release()
        } catch (e: Exception) {
            // Ignore any exceptions during release
        }
        exoPlayer = null
        playerInitialized = false
        
        // Remove keep screen on flag to conserve battery
        try {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } catch (e: Exception) {
            // Ignore flag clear errors
        }
    }
    
    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        // Re-enable full-screen mode when resuming
        try {
            enableFullScreenMode()
        } catch (e: Exception) {
            // Ignore fullscreen errors
        }
        
        // A film opens on the frame the viewer left it on and keeps playing.
        // Only a return from the background waits for the remote, so switching
        // apps does not restart the sound on top of whatever comes back.
        try {
            if (hasPausedOnce && playerInitialized && exoPlayer != null) {
                exoPlayer?.playWhenReady = false
            }
        } catch (e: Exception) {
            // Ignore player state errors
        }
    }
    
    override fun onPause() {
        super.onPause()
        isActivityResumed = false
        hasPausedOnce = true
        
        // Stop player completely when activity pauses (app switch or screen off)
        try {
            if (playerInitialized && exoPlayer != null) {
                exoPlayer?.playWhenReady = false
                // Note: currentPosition is managed in the Composable scope
                // Player will remain paused until user manually starts it
            }
        } catch (e: Exception) {
            // Ignore player stop errors
        }
    }
}

@Composable
fun VideoPlayerScreen(
    videoUrl: String,
    videoTitle: String = "",
    mediaId: Int = 0,
    mediaType: String = "movie",
    mediaPoster: String = "",
    seekTo: Long = 0L,
    seriesId: Int?,
    seasonId: Int?,
    episodeId: Int?,
    // Where the episode sits in its series; the history card reads it back.
    seasonNumber: Int = 0,
    episodeNumber: Int = 0,
    onBack: () -> Unit,
    /** The player's own back button: the title's page, not the screen behind. */
    onOpenDetails: () -> Unit = onBack,
    /** A series offers its neighbours here; a film leaves these empty. */
    onPlayPreviousEpisode: (() -> Unit)? = null,
    onPlayNextEpisode: (() -> Unit)? = null,
    onControlsVisibilityChanged: (Boolean) -> Unit = {},
    onSeekBarFocusChanged: (Boolean) -> Unit = {},
    showControlsSignal: Int = 0,
    interactionSignal: Int = 0,
    onPlayerReady: (ExoPlayer) -> Unit
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }
    var isPlaying by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableStateOf(0L) }
    var duration by remember { mutableStateOf(0L) }
    // The overlay starts hidden: the picture is what the viewer came for, and
    // the first D-pad press is what asks for the controls.
    var showControls by remember { mutableStateOf(false) }
    /** The overlay's default landing spot for the remote's focus. */
    val playPauseFocusRequester = remember { FocusRequester() }
    var isSeeking by remember { mutableStateOf(false) }
    /** The seek bar takes the remote too, so it needs a focus cue of its own. */
    val seekInteractionSource = remember { MutableInteractionSource() }
    val seekBarFocused by seekInteractionSource.collectIsFocusedAsState()

    // The activity takes the side keys over while the bar holds the remote.
    LaunchedEffect(seekBarFocused) {
        onSeekBarFocusChanged(seekBarFocused)
    }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isRetrying by remember { mutableStateOf(false) }
    var showForwardIndicator by remember { mutableStateOf(false) }
    var showRewindIndicator by remember { mutableStateOf(false) }
    var wasPlayingBeforeSeek by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableStateOf(1.0f) }
    var showSpeedDropdown by remember { mutableStateOf(false) }
    var playerInitialized by remember { mutableStateOf(false) }
    var hasMarkedAsWatched by remember { mutableStateOf(false) }
    var hasResumedSeek by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    
    // Track selection state
    var showTrackSelectionDialog by remember { mutableStateOf(false) }
    var showSubtitleStyleDialog by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var trackSelector by remember { mutableStateOf<DefaultTrackSelector?>(null) }
    
    // Predefined playback speed options
    val speedOptions = remember {
        listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f, 3.5f)
    }
    
    // Load font settings
    val fontSettings = remember(context) {
        try {
            StorageUtils.loadFontSettings(context)
        } catch (e: Exception) {
            com.farshidrezaei.ccloudplus.data.model.FontSettings.DEFAULT
        }
    }
    
    // Load custom font typeface
    val customTypeface = remember(fontSettings.fontType) {
        try {
            when (fontSettings.fontType) {
                com.farshidrezaei.ccloudplus.data.model.FontType.DEFAULT -> null
                com.farshidrezaei.ccloudplus.data.model.FontType.VAZIRMATN -> {
                    try {
                        // Load the Vazirmatn font from assets
                        Typeface.createFromAsset(context.assets, "font/vazirmatn_regular.ttf")
                    } catch (e: Exception) {
                        null
                    }
                }
            }
        } catch (e: Exception) {
            null
        }
    }
    
    // Load video player settings (without affecting playback speed)
    val videoPlayerSettings = remember(context) {
        try {
            StorageUtils.loadVideoPlayerSettings(context)
        } catch (e: Exception) {
            com.farshidrezaei.ccloudplus.data.model.VideoPlayerSettings.DEFAULT
        }
    }
    
    // Load subtitle settings
    var subtitleSettings by remember(context) {
        mutableStateOf(
            try {
                StorageUtils.loadSubtitleSettings(context)
            } catch (e: Exception) {
                SubtitleSettings.getDefaultSettings(context)
            }
        )
    }

    // Persists a subtitle change and applies it to the captions right away.
    val applySubtitleSettings: (SubtitleSettings) -> Unit = { updated ->
        subtitleSettings = updated
        try {
            StorageUtils.saveSubtitleSettings(context, updated)
        } catch (e: Exception) {
            // A failed save must not interrupt playback.
        }
    }
    
    val exoPlayer = remember(context) {
        try {
            // Create track selector for track selection
            val selector = DefaultTrackSelector(context)
            trackSelector = selector
            
            ExoPlayer.Builder(context)
                .setTrackSelector(selector)
                .let { builder ->
                    // Draw the stream from the disk cache so seeking back or
                    // replaying costs no traffic. Best effort: when the cache
                    // cannot be opened the plain player still plays.
                    runCatching { ExoPlayerManager.withMediaCache(builder, context) }
                        .getOrDefault(builder)
                }
                .build().apply {
                    try {
                        setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
                        prepare()
                        // If we're retrying, seek to the current position
                        if (isRetrying && currentPosition > 0) {
                            seekTo(currentPosition)
                        }
                        playWhenReady = isPlaying // Start with current play state
                        // Set initial playback speed
                        setPlaybackSpeed(playbackSpeed)
                    } catch (e: Exception) {
                        // Don't show error, just mark as retrying
                        isRetrying = true
                    }
                }
        } catch (e: Exception) {
            // Don't show error, just mark as retrying
            isRetrying = true
            null
        }
    }
    
    // Caption sync belongs to the film in front of the viewer, not to the app:
    // every video opens aligned and the value dies with the screen.
    var subtitleSyncMs by remember(exoPlayer) { mutableStateOf(0L) }
    var parsedSyncMs by remember(exoPlayer) { mutableStateOf(0L) }

    LaunchedEffect(exoPlayer, subtitleSyncMs) {
        // Both directions are shifted where the track is parsed. Delaying the
        // cues on the listener side instead needs a wrapped player, and a
        // wrapper around PlayerView loses the video surface: sound but no picture.
        SubtitleSync.offsetMs = subtitleSyncMs
        if (SubtitleSync.offsetMs == parsedSyncMs) return@LaunchedEffect
        // Stepping happens in bursts: re-reading the track on every press would
        // hiccup, so the refresh waits for the remote to settle.
        delay(SUBTITLE_SYNC_REFRESH_DELAY_MS)
        parsedSyncMs = SubtitleSync.offsetMs
        try {
            exoPlayer?.let { player ->
                if (player.playbackState == Player.STATE_IDLE) return@let
                // A seek to the very same position can be dropped as redundant,
                // while a single millisecond back forces the track to be read
                // again with the new offset and is invisible to the viewer.
                player.seekTo((player.currentPosition - 1L).coerceAtLeast(0L))
            }
        } catch (e: Exception) {
            // A failed refresh keeps the old timing on screen; the next press retries.
        }
    }
    
    // Listen to track changes
    val trackListener = remember(exoPlayer) {
        object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
        }
    }
    
    LaunchedEffect(exoPlayer) {
        if (exoPlayer == null) return@LaunchedEffect
        
        try {
            exoPlayer.addListener(trackListener)
        } catch (e: Exception) {
            // Ignore listener errors
        }
    }
    
    LaunchedEffect(duration) {
        if (!hasResumedSeek && seekTo > 0 && duration > 0) {
            hasResumedSeek = true
            exoPlayer?.seekTo(seekTo)
            // Resuming means playing: the seek itself starves the buffer for a
            // moment, and a paused player would leave the viewer looking at the
            // frame he came back for instead of watching from it.
            exoPlayer?.playWhenReady = true
            isPlaying = true
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                exoPlayer?.let { p ->
                    val pos = p.currentPosition
                    val dur = p.duration
                    if (mediaId > 0 && dur > 0) {
                        StorageUtils.savePlaybackPosition(
                            context, mediaId, mediaType, videoTitle, mediaPoster, videoUrl,
                            pos, dur, seriesId ?: 0, seasonId ?: 0, episodeId ?: 0,
                            seasonNumber, episodeNumber
                        )
                    }
                }
                // The offset is global to the parser, so it must not leak into
                // the next film opened after this one.
                SubtitleSync.offsetMs = 0L
                exoPlayer?.removeListener(trackListener)
            } catch (e: Exception) {
                // Ignore listener removal errors
            }
        }
    }

    // Periodic continue watching progress saver
    LaunchedEffect(isPlaying, exoPlayer) {
        while (isPlaying) {
            delay(5000)
            exoPlayer?.let { p ->
                val pos = p.currentPosition
                val dur = p.duration
                if (mediaId > 0 && dur > 0) {
                    StorageUtils.savePlaybackPosition(
                        context, mediaId, mediaType, videoTitle, mediaPoster, videoUrl,
                        pos, dur, seriesId ?: 0, seasonId ?: 0, episodeId ?: 0,
                        seasonNumber, episodeNumber
                    )
                }
            }
        }
    }
    
    // Notify activity of player reference
    LaunchedEffect(Unit) {
        try {
            exoPlayer?.let { onPlayerReady(it) }
            playerInitialized = true
        } catch (e: Exception) {
            // Ignore callback errors
        }
    }
    
    // Update player state and mark episode as watched
    LaunchedEffect(isPlaying, exoPlayer) {
        try {
            exoPlayer?.playWhenReady = isPlaying
            
            // Mark episode as watched when playback starts (only once)
            if (isPlaying && !hasMarkedAsWatched && seriesId != null && seasonId != null && episodeId != null) {
                try {
                    val watchedEpisode = WatchedEpisode(
                        seriesId = seriesId!!,
                        seasonId = seasonId!!,
                        episodeId = episodeId!!
                    )
                    StorageUtils.saveWatchedEpisode(context, watchedEpisode)
                    hasMarkedAsWatched = true
                } catch (e: Exception) {
                    // Ignore storage errors
                }
            }
        } catch (e: Exception) {
            // Ignore player state errors
        }
    }
    
    // Update playback speed when it changes
    LaunchedEffect(playbackSpeed, exoPlayer) {
        try {
            exoPlayer?.setPlaybackSpeed(playbackSpeed)
        } catch (e: Exception) {
            // Ignore playback speed errors
        }
    }
    
    // Listen to player events and handle cleanup
    val playerListener = remember(exoPlayer) {
        object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                // Only update isPlaying if we're not currently seeking
                if (isSeeking) return
                // A buffer starve (right after the resume seek, for instance)
                // reports "not playing" although the viewer asked for
                // playback; mirroring it would stop the film on the frame it
                // was resumed from.
                if (!playing && exoPlayer?.playbackState == Player.STATE_BUFFERING) return
                isPlaying = playing
            }
            
            override fun onPlaybackStateChanged(playbackState: Int) {
                try {
                    if (playbackState == Player.STATE_READY) {
                        duration = exoPlayer?.duration ?: 0L
                        
                        // After the player is ready (especially after a retry), 
                        // ensure the playWhenReady state is consistent with our UI state
                        if (exoPlayer != null && !isRetrying) {
                            exoPlayer?.playWhenReady = isPlaying
                        }
                    } else if (playbackState == Player.STATE_ENDED) {
                        // Video ended, pause the player
                        isPlaying = false
                    }
                } catch (e: Exception) {
                    // Ignore duration errors
                }
            }
            
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                try {
                    if (!isSeeking) {
                        currentPosition = exoPlayer?.currentPosition ?: 0L
                    }
                } catch (e: Exception) {
                    // Ignore position errors
                }
            }
            
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                // Don't show error message, just mark as retrying
                isRetrying = true
                playerError = error.message
                
                // Store current position before retrying
                val retryPosition = currentPosition
                val wasPlaying = isPlaying // Store whether it was playing before the error
                
                // Attempt to retry after a delay
                CoroutineScope(Dispatchers.Main).launch {
                    delay(3000) // Wait 3 seconds before retrying
                    try {
                        exoPlayer?.let { player ->
                            // Retry loading the media
                            player.setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
                            player.prepare()
                            // Seek to the stored position after preparing
                            player.seekTo(retryPosition)
                            
                            // Resume playback if it was playing before the error
                            player.playWhenReady = wasPlaying
                            
                            // Update the UI state to match the player state
                            isPlaying = wasPlaying
                            isRetrying = false
                            playerError = null
                        }
                    } catch (e: Exception) {
                        // If retry fails, keep isRetrying true
                    }
                }
            }
        }
    }
    
    LaunchedEffect(exoPlayer) {
        if (exoPlayer == null) return@LaunchedEffect
        
        try {
            exoPlayer.addListener(playerListener)
        } catch (e: Exception) {
            // Ignore listener errors
        }
    }
    
    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                exoPlayer?.removeListener(playerListener)
            } catch (e: Exception) {
                // Ignore listener removal errors
            }
        }
    }
    
    // Periodically update the current position for real-time progress tracking
    LaunchedEffect(exoPlayer, isPlaying) {
        if (exoPlayer == null) return@LaunchedEffect
        
        try {
            while (true) {
                delay(100) // Update every 100ms for smooth progress tracking
                if (isPlaying && !isSeeking) {
                    try {
                        exoPlayer?.let { player ->
                            if (player.isPlaying) {
                                currentPosition = player.currentPosition
                                duration = player.duration
                            }
                        }
                    } catch (e: Exception) {
                        // Ignore position/duration errors
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore coroutine errors
        }
    }
    
    // Keep the activity informed, so it knows whether the D-pad belongs to Compose.
    LaunchedEffect(showControls) {
        onControlsVisibilityChanged(showControls)
    }

    // The activity asks for the overlay back after a D-pad press on a bare video.
    LaunchedEffect(showControlsSignal) {
        if (showControlsSignal > 0) showControls = true
    }

    // A dialog owns the remote, so the overlay it sits on must stay on screen
    // for the whole edit instead of timing out underneath it.
    LaunchedEffect(showSubtitleStyleDialog) {
        if (showSubtitleStyleDialog) showControls = true
    }

    // Land the remote on play/pause every time the overlay appears.
    RequestInitialTvFocus(playPauseFocusRequester, enabled = isTv && showControls)

    // BACK hides the overlay first; only a second press leaves the player.
    BackHandler(enabled = isTv && showControls) {
        showControls = false
    }

    // Hide controls after a delay. Three seconds of inactivity, and never while
    // the time bar or a dialog holds the remote: a viewer lining up a moment
    // would lose the bar under his own thumb.
    LaunchedEffect(
        showControls,
        isPlaying,
        isSeeking,
        showSubtitleStyleDialog,
        showTrackSelectionDialog,
        seekBarFocused,
        interactionSignal
    ) {
        try {
            val busy = isSeeking || showSubtitleStyleDialog || showTrackSelectionDialog || seekBarFocused
            if (showControls && isPlaying && !busy) {
                delay(3000)
                showControls = false
            }
        } catch (e: Exception) {
            // Ignore delay errors
        }
    }
    
    // Hide forward/rewind indicators after a delay
    LaunchedEffect(showForwardIndicator) {
        try {
            if (showForwardIndicator) {
                delay(500) // Hide after 500ms
                showForwardIndicator = false
            }
        } catch (e: Exception) {
            // Ignore delay errors
        }
    }
    
    LaunchedEffect(showRewindIndicator) {
        try {
            if (showRewindIndicator) {
                delay(500) // Hide after 500ms
                showRewindIndicator = false
            }
        } catch (e: Exception) {
            // Ignore delay errors
        }
    }
    
    // Clean up player
    DisposableEffect(exoPlayer) {
        onDispose {
            try {
                exoPlayer?.release()
            } catch (e: Exception) {
                // Ignore release errors
            }
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                try {
                    detectTapGestures(
                        onDoubleTap = { offset -> 
                            // Calculate if the tap is on the left or right side
                            val screenWidth = size.width
                            val tapX = offset.x
                            
                            // Store the playing state before seeking
                            wasPlayingBeforeSeek = isPlaying
                            isSeeking = true
                            
                            if (tapX < screenWidth / 2) {
                                // Left side - rewind specified seconds
                                try {
                                    exoPlayer?.let { player ->
                                        val seekTimeMs = videoPlayerSettings.seekTimeSeconds * 1000L
                                        val newPosition = (player.currentPosition - seekTimeMs).coerceAtLeast(0L)
                                        player.seekTo(newPosition)
                                        currentPosition = newPosition
                                        showRewindIndicator = true
                                        // Keep the player playing during seeking if it was playing before
                                        if (wasPlayingBeforeSeek) {
                                            player.playWhenReady = true
                                        }
                                    }
                                } catch (e: Exception) {
                                    // Ignore seek errors
                                }
                            } else {
                                // Right side - forward specified seconds
                                try {
                                    exoPlayer?.let { player ->
                                        val seekTimeMs = videoPlayerSettings.seekTimeSeconds * 1000L
                                        val newPosition = (player.currentPosition + seekTimeMs).coerceAtMost(player.duration)
                                        player.seekTo(newPosition)
                                        currentPosition = newPosition
                                        showForwardIndicator = true
                                        // Keep the player playing during seeking if it was playing before
                                        if (wasPlayingBeforeSeek) {
                                            player.playWhenReady = true
                                        }
                                    }
                                } catch (e: Exception) {
                                    // Ignore seek errors
                                }
                            }
                            
                            // Reset seeking state after a short delay using a coroutine scope
                            CoroutineScope(Dispatchers.Main).launch {
                                try {
                                    delay(500) // Reset after 500ms
                                    isSeeking = false
                                    // Restore the playing state after seeking is finished
                                    try {
                                        exoPlayer?.playWhenReady = wasPlayingBeforeSeek
                                        // Update isPlaying state to match the player's actual state
                                        isPlaying = wasPlayingBeforeSeek
                                    } catch (e: Exception) {
                                        // Ignore errors
                                    }
                                } catch (e: Exception) {
                                    // Ignore delay errors
                                }
                            }
                        },
                        onTap = {
                            showControls = !showControls
                            // Reset the auto-hide timer when controls are shown
                            if (showControls && isPlaying) {
                                // The LaunchedEffect above will handle the auto-hide
                            }
                        }
                    )
                } catch (e: Exception) {
                    // Ignore gesture detection errors
                }
            }
    ) {
        // Check if player is initialized
        if (exoPlayer == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Initializing player...",
                    color = Color.White,
                    modifier = Modifier.padding(16.dp)
                )
            }
            return@Box
        }
        
        // Video player
        AndroidView(
            factory = { ctx ->
                try {
                    PlayerView(ctx).apply {
                        // The real player, never a wrapper: PlayerView hands the
                        // video surface to the player it is given, and a forwarding
                        // player drops it, which plays the film black.
                        player = exoPlayer
                        useController = false // We're using our own controls
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        // Make the player view fill the entire screen
                        this.resizeMode = resizeMode
                        
                        // Apply subtitle settings to the player view
                        // Set subtitle styling with custom font
                        setSubtitleTextSize(subtitleSettings.textSize)
                        setSubtitleColors(subtitleSettings, customTypeface)
                        setSubtitlePosition(subtitleSettings.bottomPaddingPercent)
                    }
                } catch (e: Exception) {
                    // Return a simple view if PlayerView fails to initialize
                    View(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
            update = { playerView ->
                try {
                    if (playerView is PlayerView) {
                        playerView.resizeMode = resizeMode
                        playerView.setSubtitleTextSize(subtitleSettings.textSize)
                        playerView.setSubtitleColors(subtitleSettings, customTypeface)
                        playerView.setSubtitlePosition(subtitleSettings.bottomPaddingPercent)
                    }
                } catch (e: Exception) {
                    // Ignore update errors
                }
            }
        )
        
        // Rewind indicator
        if (showRewindIndicator) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Rewind ${videoPlayerSettings.seekTimeSeconds} seconds",
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "${videoPlayerSettings.seekTimeSeconds}s",
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        
        // Forward indicator
        if (showForwardIndicator) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward,
                        contentDescription = "Forward ${videoPlayerSettings.seekTimeSeconds} seconds",
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "${videoPlayerSettings.seekTimeSeconds}s",
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        
        // Custom controls overlay
        if (showControls) {
            // The controls keep a left-to-right order whatever the system
            // language is: elapsed time belongs in the physical left corner
            // and the seek arrows in the same seats a media player always
            // puts them in, so a Persian device does not mirror the remote.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    // Top bar with back button, video title and settings. It starts a
                    // little lower so the permanent progress strip owns the very top
                    // edge instead of sharing the corner with the settings button.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 16.dp)
                    ) {
                        PlayerIconButton(
                            onClick = onOpenDetails,
                            contentDescription = "توضیحات",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )

                        if (videoTitle.isNotBlank()) {
                            Text(
                                text = videoTitle,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 56.dp)
                            )
                        }

                        // Settings button in top right corner
                        PlayerIconButton(
                            onClick = { showTrackSelectionDialog = true },
                            contentDescription = "Settings",
                            icon = Icons.Default.Settings,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }

                    // Middle 10s Rewind - Play/Pause - 10s Forward controls
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(40.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // A series adds the previous part on the far side; the
                            // ten-second nudges stay where they are.
                            onPlayPreviousEpisode?.let { playPrevious ->
                                PlayerIconButton(
                                    onClick = playPrevious,
                                    contentDescription = "قسمت قبل",
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    backgroundColor = EpisodeArrowBlue
                                )
                            }

                            // Rewind 10s
                            PlayerIconButton(
                                onClick = {
                                    exoPlayer?.let { p ->
                                        val newPos = (p.currentPosition - 10000L).coerceAtLeast(0L)
                                        p.seekTo(newPos)
                                        currentPosition = newPos
                                    }
                                },
                                contentDescription = "Rewind 10s",
                                icon = Icons.Default.Replay
                            )

                            // Play / Pause in signature CCloud+ Red
                            PlayerIconButton(
                                onClick = { isPlaying = !isPlaying },
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                buttonSize = 64.dp,
                                iconSize = 34.dp,
                                backgroundColor = CCloudColors.AccentRed,
                                focusRequester = playPauseFocusRequester
                            )

                            // Forward 10s
                            PlayerIconButton(
                                onClick = {
                                    exoPlayer?.let { p ->
                                        val newPos = (p.currentPosition + 10000L).coerceAtMost(duration)
                                        p.seekTo(newPos)
                                        currentPosition = newPos
                                    }
                                },
                                contentDescription = "Forward 10s",
                                icon = Icons.Default.Forward
                            )

                            // The next part joins the row after the nudges, and only
                            // when the series has one.
                            onPlayNextEpisode?.let { playNext ->
                                PlayerIconButton(
                                    onClick = playNext,
                                    contentDescription = "قسمت بعد",
                                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    backgroundColor = EpisodeArrowBlue
                                )
                            }
                        }
                    }

                    // Bottom controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(16.dp)
                    ) {
                        // Progress slider with retry animation
                        if (isRetrying) {
                            androidx.compose.material3.LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                color = CCloudColors.AccentRed
                            )
                        } else {
                            Slider(
                                value = if (duration > 0) currentPosition.toFloat() / duration.toFloat() else 0f,
                                onValueChange = { progress ->
                                    if (!isSeeking) {
                                        wasPlayingBeforeSeek = isPlaying
                                    }
                                    isSeeking = true
                                    val newPosition = (progress * duration).toLong()
                                    try {
                                        exoPlayer?.seekTo(newPosition)
                                        currentPosition = newPosition
                                        if (wasPlayingBeforeSeek) {
                                            exoPlayer?.playWhenReady = true
                                        }
                                    } catch (e: Exception) {
                                        // Ignore seek errors
                                    }
                                },
                                onValueChangeFinished = {
                                    isSeeking = false
                                    try {
                                        exoPlayer?.playWhenReady = wasPlayingBeforeSeek
                                        isPlaying = wasPlayingBeforeSeek
                                    } catch (e: Exception) {
                                        // Ignore errors
                                    }
                                },
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = CCloudColors.AccentRed,
                                    activeTrackColor = CCloudColors.AccentRed,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                                ),
                                interactionSource = seekInteractionSource,
                                // The bar itself shows nothing while focused, so the
                                // remote would appear to have vanished between the
                                // play button and the bottom row.
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .tvFocusFrame(seekBarFocused, RoundedCornerShape(8.dp), washAlpha = 0f)
                            )
                        }

                        // Time and controls row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatTime(currentPosition),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontManager.appFontFamily
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            // Retry button when there's an error
                            if (isRetrying) {
                                Text(
                                    text = "Retrying...",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .clickable { 
                                            // Manual retry
                                            try {
                                                exoPlayer?.let { player ->
                                                    // Store current position and playback state before retrying
                                                    val retryPosition = currentPosition
                                                    val wasPlaying = isPlaying // Store whether it was playing before the retry
                                                    player.setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
                                                    player.prepare()
                                                    // Seek to the stored position after preparing
                                                    player.seekTo(retryPosition)
                                                    // Resume playback if it was playing before the retry
                                                    player.playWhenReady = wasPlaying
                                                    // Update the UI state to match the player state
                                                    isPlaying = wasPlaying
                                                    isRetrying = false
                                                    playerError = null
                                                }
                                            } catch (e: Exception) {
                                                // If manual retry fails, keep isRetrying true
                                            }
                                        }
                                        .padding(horizontal = 8.dp)
                                )
                            }

                            // Video speed controls
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box {
                                    PlayerChip(onClick = { showSpeedDropdown = true }) {
                                        Icon(
                                            imageVector = Icons.Default.Speed,
                                            contentDescription = "Playback speed",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )

                                        Text(
                                            text = TextUtils.format("%.2fx", playbackSpeed),
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                            fontFamily = FontManager.appFontFamily
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showSpeedDropdown,
                                        onDismissRequest = { showSpeedDropdown = false },
                                        modifier = Modifier.background(Color.Black)
                                    ) {
                                        speedOptions.forEach { speed ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = TextUtils.format("%.2fx", speed),
                                                        color = if (speed == playbackSpeed) MaterialTheme.colorScheme.primary else Color.White,
                                                        fontFamily = FontManager.appFontFamily
                                                    )
                                                },
                                                onClick = {
                                                    playbackSpeed = speed
                                                    showSpeedDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                // Normal speed button
                                PlayerChip(onClick = { playbackSpeed = 1.0f }) {
                                    Text(
                                        text = "Normal",
                                        color = if (playbackSpeed == 1.0f) MaterialTheme.colorScheme.primary else Color.White,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (playbackSpeed == 1.0f) FontWeight.Bold else FontWeight.Normal,
                                        fontFamily = FontManager.appFontFamily
                                    )
                                }
                            }

                            // Subtitle look and position, changed live while playing
                            PlayerChip(onClick = { showSubtitleStyleDialog = true }) {
                                Icon(
                                    imageVector = Icons.Default.Subtitles,
                                    contentDescription = "Subtitle style",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "زیرنویس",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Aspect Ratio button
                            val aspectLabel = when (resizeMode) {
                                AspectRatioFrameLayout.RESIZE_MODE_FIT -> "تناسب"
                                AspectRatioFrameLayout.RESIZE_MODE_FILL -> "کشش"
                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "زوم"
                                else -> "تناسب"
                            }
                            PlayerChip(
                                onClick = {
                                    resizeMode = when (resizeMode) {
                                        AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                                        AspectRatioFrameLayout.RESIZE_MODE_FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                                    }
                                }
                            ) {
                                Text(
                                    text = aspectLabel,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = formatTime(duration),
                                color = Color.White,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontManager.appFontFamily
                            )
                        }
                    }
                }
            }
        }

        // Permanent playback strip. It is glued to the top edge and never fades:
        // where the film stands and how much of it is left have to be readable
        // without summoning the overlay first. Laid out left to right on purpose,
        // so the elapsed time sits in the physical left corner and what is left
        // of the film in the right one. The strip is thin and the captions small:
        // both are a hint over the picture, not a band across it.
        val progressFraction = if (duration > 0) {
            (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val stripTimeStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(2.dp)
                            .background(CCloudColors.AccentRed)
                    )
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = formatTime(currentPosition),
                        color = Color.White,
                        style = stripTimeStyle,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontManager.appFontFamily,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(top = 4.dp, start = 6.dp)
                            // Barely there: enough to lift the digits off a bright
                            // frame, too faint to read as a panel.
                            .background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )

                    Text(
                        text = "− " + formatTime((duration - currentPosition).coerceAtLeast(0L)),
                        color = Color.White,
                        style = stripTimeStyle,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontManager.appFontFamily,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 4.dp, end = 6.dp)
                            .background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
        }

        // Subtitle look dialog
        if (showSubtitleStyleDialog) {
            SubtitleStyleDialog(
                settings = subtitleSettings,
                syncDelayMs = subtitleSyncMs.toInt(),
                onChange = applySubtitleSettings,
                onSyncChange = { subtitleSyncMs = it.toLong() },
                onDismiss = { showSubtitleStyleDialog = false }
            )
        }

        // Track selection dialog
        if (showTrackSelectionDialog) {
            TrackSelectionDialog(
                tracks = currentTracks,
                trackSelector = trackSelector,
                onDismiss = { showTrackSelectionDialog = false }
            )
        }
    }
}

/** Episode arrows of a series: blue, so they never read as film seek buttons. */
private val EpisodeArrowBlue = Color(0xFF2F6BFF)

/**
 * Circular player button that behaves on a remote.
 *
 * Material's IconButton draws no focus indicator, so a D-pad user cannot tell
 * which control is active. This one keeps a single focus target per button and
 * adds a ring plus a small scale while focused.
 */
@Composable
private fun PlayerIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    buttonSize: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    backgroundColor: Color = Color.Black.copy(alpha = 0.7f),
    focusRequester: FocusRequester? = null
) {
    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = modifier
            .size(buttonSize)
            .tvFocusScale(if (focused) TvDimens.FocusScaleButton else 1f)
            .clip(CircleShape)
            .background(if (focused) CCloudColors.GlassSurfaceHover else backgroundColor)
            // A `0.dp` stroke still paints a hairline, so the ring is only
            // appended while the remote is on the button.
            .then(
                if (focused) {
                    Modifier.border(TvDimens.FocusBorderWidth, CCloudColors.GlassBorderFocus, CircleShape)
                } else Modifier
            )
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = if (isTv) null else LocalIndication.current,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/** Small focusable pill used by the speed and aspect-ratio selectors. */
@Composable
private fun PlayerChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .tvFocusScale(if (focused) TvDimens.FocusScaleButton else 1f)
            .clip(shape)
            .background(if (focused) CCloudColors.GlassSurfaceHover else Color.Black.copy(alpha = 0.6f))
            .then(
                if (focused) {
                    Modifier.border(TvDimens.FocusBorderWidth, CCloudColors.GlassBorderFocus, shape)
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = if (isTv) null else LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
fun TrackSelectionDialog(
    tracks: Tracks,
    trackSelector: DefaultTrackSelector?,
    onDismiss: () -> Unit
) {
    val audioTrackGroups = remember(tracks) {
        tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    }
    
    val textTrackGroups = remember(tracks) {
        tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
    }
    
    // State for dropdown menus
    var showAudioDropdown by remember { mutableStateOf(false) }
    var showSubtitleDropdown by remember { mutableStateOf(false) }
    
    // Current selections
    val currentAudioSelection = remember(audioTrackGroups) {
        audioTrackGroups.firstOrNull { it.isSelected }?.let { group ->
            (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { index ->
                val format = group.getTrackFormat(index)
                format.language?.let { 
                    if (it.isNotEmpty()) it else format.label ?: "Track $index"
                } ?: format.label ?: "Track $index"
            }
        } ?: "None"
    }
    
    val currentSubtitleSelection = remember(textTrackGroups) {
        textTrackGroups.firstOrNull { it.isSelected }?.let { group ->
            (0 until group.length).firstOrNull { group.isTrackSelected(it) }?.let { index ->
                val format = group.getTrackFormat(index)
                format.language?.let { 
                    if (it.isNotEmpty()) it else format.label ?: "Subtitle $index"
                } ?: format.label ?: "Subtitle $index"
            }
        } ?: "None"
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Track Selection",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Audio track selection
                if (audioTrackGroups.isNotEmpty()) {
                    Text(
                        text = "Audio Tracks",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    // Audio dropdown
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAudioDropdown = true }
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentAudioSelection,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Expand audio tracks",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showAudioDropdown,
                            onDismissRequest = { showAudioDropdown = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // None option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "None",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    trackSelector?.setParameters(
                                        trackSelector.buildUponParameters()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                                    )
                                    showAudioDropdown = false
                                }
                            )
                            
                            // Audio track options
                            audioTrackGroups.forEachIndexed { groupIndex, trackGroup ->
                                for (i in 0 until trackGroup.length) {
                                    val format = trackGroup.getTrackFormat(i)
                                    val trackName = format.language?.let { 
                                        if (it.isNotEmpty()) it else format.label ?: "Track ${groupIndex + 1}.${i + 1}"
                                    } ?: format.label ?: "Track ${groupIndex + 1}.${i + 1}"
                                    
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = trackName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            trackSelector?.setParameters(
                                                trackSelector.buildUponParameters()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(trackGroup.mediaTrackGroup, i)
                                                    )
                                            )
                                            showAudioDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Subtitle track selection
                if (textTrackGroups.isNotEmpty()) {
                    Text(
                        text = "Subtitles",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    // Subtitle dropdown
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSubtitleDropdown = true }
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentSubtitleSelection,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Expand subtitle tracks",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showSubtitleDropdown,
                            onDismissRequest = { showSubtitleDropdown = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // None option
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "None",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    trackSelector?.setParameters(
                                        trackSelector.buildUponParameters()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                    )
                                    showSubtitleDropdown = false
                                }
                            )
                            
                            // Subtitle track options
                            textTrackGroups.forEachIndexed { groupIndex, trackGroup ->
                                for (i in 0 until trackGroup.length) {
                                    val format = trackGroup.getTrackFormat(i)
                                    val trackName = format.language?.let { 
                                        if (it.isNotEmpty()) it else format.label ?: "Subtitle ${groupIndex + 1}.${i + 1}"
                                    } ?: format.label ?: "Subtitle ${groupIndex + 1}.${i + 1}"
                                    
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = trackName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            trackSelector?.setParameters(
                                                trackSelector.buildUponParameters()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(trackGroup.mediaTrackGroup, i)
                                                    )
                                            )
                                            showSubtitleDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "No subtitles available",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TvTextButton(onClick = onDismiss) {
                Text("Close", color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

/** Caption sync steps by a quarter second, which is what the eye can judge. */
private const val SUBTITLE_SYNC_STEP_MS = 250

/** Ten seconds either way covers a badly muxed track without losing the picture. */
private const val MAX_SUBTITLE_SYNC_MS = 10_000

/** Quiet time after the last press before the track is re-read for a shift. */
private const val SUBTITLE_SYNC_REFRESH_DELAY_MS = 500L

/**
 * Signed label for the sync row: the sign is what the viewer reads first, and
 * quarter steps need the second decimal to stay distinguishable.
 */
private fun formatSubtitleSync(offsetMs: Int): String =
    if (offsetMs == 0) "0s" else TextUtils.format("%+.2fs", offsetMs / 1000f)

/** A caption color offered in the player's subtitle dialog. */
private data class SubtitleColorOption(val label: String, val argb: Int)

private val SubtitleTextColorOptions = listOf(
    SubtitleColorOption("زرد", android.graphics.Color.YELLOW),
    SubtitleColorOption("سفید", android.graphics.Color.WHITE),
    SubtitleColorOption("آبی", android.graphics.Color.CYAN),
    SubtitleColorOption("سبز", android.graphics.Color.GREEN),
    SubtitleColorOption("نارنجی", android.graphics.Color.rgb(255, 152, 0))
)

private val SubtitleBackgroundOptions = listOf(
    SubtitleColorOption("بی‌رنگ", android.graphics.Color.TRANSPARENT),
    SubtitleColorOption("مشکی ۵۰٪", android.graphics.Color.argb(128, 0, 0, 0)),
    SubtitleColorOption("مشکی ۷۵٪", android.graphics.Color.argb(191, 0, 0, 0)),
    SubtitleColorOption("مشکی ۹۰٪", android.graphics.Color.argb(230, 0, 0, 0))
)

/**
 * Caption look and position, edited on top of the playing film.
 *
 * Every change is applied to the captions immediately: judging a size or a
 * color against a real frame beats guessing from a preview. The rows are plain
 * focusable controls, so the remote walks through them like any other screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubtitleStyleDialog(
    settings: SubtitleSettings,
    syncDelayMs: Int,
    onChange: (SubtitleSettings) -> Unit,
    onSyncChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // The player has no Material theme around it, so the dialog is given the
        // app's night surface explicitly: a light sheet would flash a dark room.
        // The sheet is also a little see-through: the caption on the film below
        // stays visible, so a viewer can watch the line move while he tunes it.
        containerColor = Color(0xFF141418).copy(alpha = 0.70f),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        title = {
            Text(
                text = "زیرنویس",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Sync first: a track that runs ahead of the picture is what
                // usually sends a viewer into this dialog. The offset touches
                // only the running film and is never written to the prefs.
                SubtitleStepperRow(
                    label = "سینک زیرنویس",
                    value = formatSubtitleSync(syncDelayMs),
                    canDecrease = syncDelayMs > -MAX_SUBTITLE_SYNC_MS,
                    canIncrease = syncDelayMs < MAX_SUBTITLE_SYNC_MS,
                    onDecrease = {
                        onSyncChange(
                            (syncDelayMs - SUBTITLE_SYNC_STEP_MS).coerceAtLeast(-MAX_SUBTITLE_SYNC_MS)
                        )
                    },
                    onIncrease = {
                        onSyncChange(
                            (syncDelayMs + SUBTITLE_SYNC_STEP_MS).coerceAtMost(MAX_SUBTITLE_SYNC_MS)
                        )
                    }
                )

                SubtitleStepperRow(
                    label = "اندازه",
                    value = "${settings.textSize.roundToInt()}",
                    canDecrease = settings.textSize > SubtitleSettings.MIN_TEXT_SIZE,
                    canIncrease = settings.textSize < SubtitleSettings.MAX_TEXT_SIZE,
                    onDecrease = {
                        onChange(
                            settings.copy(
                                textSize = (settings.textSize - SubtitleSettings.TEXT_SIZE_STEP)
                                    .coerceAtLeast(SubtitleSettings.MIN_TEXT_SIZE)
                            )
                        )
                    },
                    onIncrease = {
                        onChange(
                            settings.copy(
                                textSize = (settings.textSize + SubtitleSettings.TEXT_SIZE_STEP)
                                    .coerceAtMost(SubtitleSettings.MAX_TEXT_SIZE)
                            )
                        )
                    }
                )

                SubtitleStepperRow(
                    label = "فاصله از پایین",
                    value = "${settings.bottomPaddingPercent}٪",
                    canDecrease = settings.bottomPaddingPercent > SubtitleSettings.MIN_BOTTOM_PADDING_PERCENT,
                    canIncrease = settings.bottomPaddingPercent < SubtitleSettings.MAX_BOTTOM_PADDING_PERCENT,
                    onDecrease = {
                        onChange(
                            settings.copy(
                                bottomPaddingPercent = settings.bottomPaddingPercent -
                                    SubtitleSettings.BOTTOM_PADDING_STEP_PERCENT
                            )
                        )
                    },
                    onIncrease = {
                        onChange(
                            settings.copy(
                                bottomPaddingPercent = settings.bottomPaddingPercent +
                                    SubtitleSettings.BOTTOM_PADDING_STEP_PERCENT
                            )
                        )
                    }
                )

                SubtitleColorRow(
                    title = "رنگ متن",
                    options = SubtitleTextColorOptions,
                    selected = settings.textColor,
                    onSelect = { onChange(settings.copy(textColor = it)) }
                )

                SubtitleColorRow(
                    title = "پس‌زمینه",
                    options = SubtitleBackgroundOptions,
                    selected = settings.backgroundColor,
                    onSelect = { onChange(settings.copy(backgroundColor = it)) }
                )
            }
        },
        confirmButton = {
            TvTextButton(onClick = onDismiss) {
                Text("بستن", color = Color.White)
            }
        }
    )
}

/** One labelled row of the subtitle dialog with − and + step buttons. */
@Composable
private fun SubtitleStepperRow(
    label: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = CCloudColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        SubtitleStepButton(
            icon = Icons.Default.Remove,
            contentDescription = "$label کمتر",
            enabled = canDecrease,
            onClick = onDecrease
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(56.dp)
        )
        SubtitleStepButton(
            icon = Icons.Default.Add,
            contentDescription = "$label بیشتر",
            enabled = canIncrease,
            onClick = onIncrease
        )
    }
}

/** Round − / + button of the subtitle dialog, big enough to see from a sofa. */
@Composable
private fun SubtitleStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
                if (focused) CCloudColors.GlassSurfaceHover else CCloudColors.GlassSurface
            )
            .then(
                if (focused) {
                    Modifier.border(TvDimens.FocusBorderWidth, CCloudColors.GlassBorderFocus, CircleShape)
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = if (isTv) null else LocalIndication.current,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Swatch chips for one caption color choice. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleColorRow(
    title: String,
    options: List<SubtitleColorOption>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = CCloudColors.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                SubtitleColorChip(
                    option = option,
                    selected = selected == option.argb,
                    onClick = { onSelect(option.argb) }
                )
            }
        }
    }
}

@Composable
private fun SubtitleColorChip(
    option: SubtitleColorOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) CCloudColors.AccentRed else CCloudColors.GlassSurface
            )
            .then(
                if (focused) {
                    Modifier.border(TvDimens.FocusBorderWidth, CCloudColors.GlassBorderFocus, shape)
                } else Modifier
            )
            .clickable(
                interactionSource = interactionSource,
                indication = if (isTv) null else LocalIndication.current,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(Color(option.argb))
                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
        )
        Text(
            text = option.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color.White else CCloudColors.TextSecondary
        )
    }
}

fun formatTime(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).toInt()
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    val hours = minutes / 60
    val remainingMinutes = minutes % 60
    
    return if (hours > 0) {
        TextUtils.format("%02d:%02d:%02d", hours, remainingMinutes, remainingSeconds)
    } else {
        TextUtils.format("%02d:%02d", remainingMinutes, remainingSeconds)
    }
}