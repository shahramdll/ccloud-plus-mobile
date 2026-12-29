package com.farshidrezaei.ccloudplus.core.utils

import android.content.Context
import android.util.Log
import com.farshidrezaei.ccloudplus.data.model.ContinueWatchingItem
import com.farshidrezaei.ccloudplus.data.model.FavoriteGroup
import com.farshidrezaei.ccloudplus.data.model.FavoriteItem
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.SubtitleSettings
import com.farshidrezaei.ccloudplus.data.model.VideoPlayerSettings
import com.farshidrezaei.ccloudplus.data.model.FontSettings
import com.farshidrezaei.ccloudplus.data.model.WatchedEpisode
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Date

object StorageUtils {
    private const val TAG = "StorageUtils"

    private const val RECENT_SEARCHES_FILE = "recent_searches.json"
    private const val RECENT_SEARCHES_LIMIT = 12
    private const val TV_MODE_FILE = "tv_mode_override.json"
    private const val CONTINUE_WATCHING_FILE = "continue_watching.json"
    private const val CONTINUE_WATCHING_LIMIT = 20

    // How much of the runtime counts as having seen a title through.
    private const val FINISHED_PROGRESS_RATIO = 0.95f

    // Caption style files written by an older build can carry fields that no
    // longer exist (the sync offset became a per-film value); they must still
    // load instead of falling back to the defaults.
    private val subtitleJson = Json { ignoreUnknownKeys = true }

    // The continue watching row is written by the player and read back by the
    // catalogue pages. A strict decode throws on a field this build does not
    // know, the row then reads as empty and the very next save writes a file
    // holding one item, so everything else silently leaves the row.
    private val continueJson = Json { ignoreUnknownKeys = true }
    
    // Favorites functions - using a single JSON file for all favorites
    fun saveFavorite(context: Context, favorite: FavoriteItem) {
        try {
            val favorites = loadAllFavorites(context).toMutableList()
            
            // Remove existing favorite with same id and type if it exists
            favorites.removeAll { it.id == favorite.id && it.type == favorite.type }
            
            // Add the new favorite at the beginning of the list (newest first)
            favorites.add(0, favorite)
            
            // Save all favorites to a single file
            val jsonString = Json.encodeToString(favorites)
            val file = File(context.filesDir, "favorites.json")
            file.writeText(jsonString)
            Log.d(TAG, "Favorite saved: ${favorite.title}")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving favorite", e)
        }
    }
    
    fun removeFavorite(context: Context, id: Int, type: String) {
        try {
            val favorites = loadAllFavorites(context).toMutableList()
            
            // Remove the favorite with matching id and type
            favorites.removeAll { it.id == id && it.type == type }
            
            // Save updated favorites list
            val jsonString = Json.encodeToString(favorites)
            val file = File(context.filesDir, "favorites.json")
            file.writeText(jsonString)
            Log.d(TAG, "Favorite removed: $id ($type)")
        } catch (e: Exception) {
            Log.e(TAG, "Error removing favorite", e)
        }
    }
    
    fun clearAllFavorites(context: Context) {
        try {
            val file = File(context.filesDir, "favorites.json")
            if (file.exists()) {
                file.delete()
            }
            Log.d(TAG, "All favorites cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all favorites", e)
        }
    }
    
    fun isFavorite(context: Context, id: Int, type: String): Boolean {
        return try {
            val favorites = loadAllFavorites(context)
            favorites.any { it.id == id && it.type == type }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if favorite exists", e)
            false
        }
    }
    
    fun loadAllFavorites(context: Context): List<FavoriteItem> {
        return try {
            val file = File(context.filesDir, "favorites.json")
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<List<FavoriteItem>>(jsonString)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading all favorites", e)
            emptyList()
        }
    }
    
    // Function to save favorite to movie or series database when navigating to it
    fun saveFavoriteToDatabase(context: Context, favorite: FavoriteItem) {
        try {
            when (favorite.type) {
                "movie" -> {
                    // Convert FavoriteItem to Movie
                    val movie = Movie(
                        id = favorite.id,
                        type = favorite.type,
                        title = favorite.title,
                        description = favorite.description,
                        year = favorite.year,
                        imdb = favorite.imdb,
                        rating = favorite.rating,
                        duration = favorite.duration,
                        image = favorite.image,
                        cover = favorite.cover,
                        genres = favorite.genres,
                        sources = favorite.sources, // Include sources from favorites
                        country = favorite.country
                    )
                    saveMovieToFile(context, movie)
                }
                "series" -> {
                    // Convert FavoriteItem to Series
                    val series = Series(
                        id = favorite.id,
                        type = favorite.type,
                        title = favorite.title,
                        description = favorite.description,
                        year = favorite.year,
                        imdb = favorite.imdb,
                        rating = favorite.rating,
                        duration = favorite.duration,
                        image = favorite.image,
                        cover = favorite.cover,
                        genres = favorite.genres,
                        country = favorite.country
                    )
                    saveSeriesToFile(context, series)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving favorite to database", e)
        }
    }
    
    fun saveMovieToFile(context: Context, movie: Movie) {
        try {
            // Clear all existing movie files first
            clearAllMovies(context)
            
            val jsonString = Json.encodeToString(movie)
            val fileName = "movie_${movie.id}.json"
            val file = File(context.filesDir, fileName)
            file.writeText(jsonString)
            Log.d(TAG, "Movie saved to file: $fileName")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving movie to file", e)
        }
    }
    
    fun loadMovieFromFile(context: Context, movieId: Int): Movie? {
        return try {
            val fileName = "movie_$movieId.json"
            val file = File(context.filesDir, fileName)
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<Movie>(jsonString)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading movie from file", e)
            null
        }
    }
    
    /**
     * Delete all movie files from storage
     */
    fun clearAllMovies(context: Context) {
        try {
            val filesDir = context.filesDir
            val movieFiles = filesDir.listFiles { file ->
                file.name.startsWith("movie_") && file.name.endsWith(".json")
            }
            
            movieFiles?.forEach { file ->
                file.delete()
                Log.d(TAG, "Deleted movie file: ${file.name}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all movies", e)
        }
    }
    
    // Series functions
    fun saveSeriesToFile(context: Context, series: Series) {
        try {
            // Clear all existing series files first
            clearAllSeries(context)
            
            val jsonString = Json.encodeToString(series)
            val fileName = "series_${series.id}.json"
            val file = File(context.filesDir, fileName)
            file.writeText(jsonString)
            Log.d(TAG, "Series saved to file: $fileName")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving series to file", e)
        }
    }
    
    fun loadSeriesFromFile(context: Context, seriesId: Int): Series? {
        return try {
            val fileName = "series_$seriesId.json"
            val file = File(context.filesDir, fileName)
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<Series>(jsonString)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading series from file", e)
            null
        }
    }
    
    /**
     * Delete all series files from storage
     */
    fun clearAllSeries(context: Context) {
        try {
            val filesDir = context.filesDir
            val seriesFiles = filesDir.listFiles { file ->
                file.name.startsWith("series_") && file.name.endsWith(".json")
            }
            
            seriesFiles?.forEach { file ->
                file.delete()
                Log.d(TAG, "Deleted series file: ${file.name}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all series", e)
        }
    }
    
    // Group functions
    fun saveFavoriteGroup(context: Context, group: FavoriteGroup) {
        try {
            val groups = loadAllFavoriteGroups(context).toMutableList()
            
            // Remove existing group with same id if it exists
            groups.removeAll { it.id == group.id }
            
            // Add the new group
            groups.add(group)
            
            // Save all groups to a single file
            val jsonString = Json.encodeToString(groups)
            val file = File(context.filesDir, "favorite_groups.json")
            file.writeText(jsonString)
            Log.d(TAG, "Favorite group saved: ${group.name}")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving favorite group", e)
        }
    }
    
    fun removeFavoriteGroup(context: Context, groupId: String) {
        try {
            val groups = loadAllFavoriteGroups(context).toMutableList()
            
            // Remove the group with matching id (but don't allow removing default group)
            groups.removeAll { it.id == groupId && !it.isDefault }
            
            // Save updated groups list
            val jsonString = Json.encodeToString(groups)
            val file = File(context.filesDir, "favorite_groups.json")
            file.writeText(jsonString)
            Log.d(TAG, "Favorite group removed: $groupId")
        } catch (e: Exception) {
            Log.e(TAG, "Error removing favorite group", e)
        }
    }
    
    fun loadAllFavoriteGroups(context: Context): List<FavoriteGroup> {
        return try {
            val file = File(context.filesDir, "favorite_groups.json")
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<List<FavoriteGroup>>(jsonString)
            } else {
                // Return a default group if no groups exist
                listOf(FavoriteGroup(id = "default", name = "Favorites", isDefault = true))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading all favorite groups", e)
            // Return a default group if there's an error
            listOf(FavoriteGroup(id = "default", name = "Favorites", isDefault = true))
        }
    }
    
    fun getDefaultGroup(context: Context): FavoriteGroup {
        val groups = loadAllFavoriteGroups(context)
        return groups.find { it.isDefault } ?: FavoriteGroup(id = "default", name = "Favorites", isDefault = true)
    }
    
    fun addFavoriteToGroup(context: Context, groupId: String, favoriteId: Int, type: String) {
        try {
            val groups = loadAllFavoriteGroups(context).toMutableList()
            val group = groups.find { it.id == groupId }
            
            if (group != null) {
                // Add to the specified group (allowing multiple groups)
                if (type == "movie") {
                    group.addMovie(favoriteId)
                } else if (type == "series") {
                    group.addSeries(favoriteId)
                }
                
                // Save updated groups
                val jsonString = Json.encodeToString(groups)
                val file = File(context.filesDir, "favorite_groups.json")
                file.writeText(jsonString)
                Log.d(TAG, "Favorite added to group: $groupId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error adding favorite to group", e)
        }
    }
    
    fun removeFavoriteFromGroup(context: Context, groupId: String, favoriteId: Int, type: String) {
        try {
            val groups = loadAllFavoriteGroups(context).toMutableList()
            val group = groups.find { it.id == groupId }
            
            if (group != null) {
                if (type == "movie") {
                    group.removeMovie(favoriteId)
                } else if (type == "series") {
                    group.removeSeries(favoriteId)
                }
                
                // Save updated groups
                val jsonString = Json.encodeToString(groups)
                val file = File(context.filesDir, "favorite_groups.json")
                file.writeText(jsonString)
                Log.d(TAG, "Favorite removed from group: $groupId")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error removing favorite from group", e)
        }
    }
    
    // New function to get all groups for a specific favorite
    fun getGroupsForFavorite(context: Context, favoriteId: Int, type: String): List<FavoriteGroup> {
        return try {
            val groups = loadAllFavoriteGroups(context)
            groups.filter { group ->
                if (type == "movie") {
                    group.containsMovie(favoriteId)
                } else if (type == "series") {
                    group.containsSeries(favoriteId)
                } else {
                    false
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting groups for favorite", e)
            emptyList()
        }
    }
    
    // New function to check if a favorite is in a specific group
    fun isFavoriteInGroup(context: Context, groupId: String, favoriteId: Int, type: String): Boolean {
        return try {
            val groups = loadAllFavoriteGroups(context)
            val group = groups.find { it.id == groupId }
            if (group != null) {
                if (type == "movie") {
                    group.containsMovie(favoriteId)
                } else if (type == "series") {
                    group.containsSeries(favoriteId)
                } else {
                    false
                }
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if favorite is in group", e)
            false
        }
    }
    
    fun getFavoritesInGroup(context: Context, groupId: String): List<FavoriteItem> {
        return try {
            val allFavorites = loadAllFavorites(context)
            val groups = loadAllFavoriteGroups(context)
            val group = groups.find { it.id == groupId }
            
            if (group != null) {
                val movieFavorites = allFavorites.filter { favorite ->
                    favorite.type == "movie" && group.movieIds.contains(favorite.id)
                }
                
                val seriesFavorites = allFavorites.filter { favorite ->
                    favorite.type == "series" && group.seriesIds.contains(favorite.id)
                }
                
                // Combine and sort by insertion order (newest first)
                (movieFavorites + seriesFavorites).sortedByDescending { favorite ->
                    // We don't have timestamps, so we'll just return them as is
                    favorite.id
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting favorites in group", e)
            emptyList()
        }
    }
    
    // Subtitle settings functions
    fun saveSubtitleSettings(context: Context, settings: SubtitleSettings) {
        try {
            val jsonString = subtitleJson.encodeToString(settings)
            val file = File(context.filesDir, "subtitle_settings.json")
            file.writeText(jsonString)
            Log.d(TAG, "Subtitle settings saved to file")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving subtitle settings to file", e)
        }
    }
    
    fun loadSubtitleSettings(context: Context): SubtitleSettings {
        return try {
            val file = File(context.filesDir, "subtitle_settings.json")
            if (file.exists()) {
                val jsonString = file.readText()
                subtitleJson.decodeFromString<SubtitleSettings>(jsonString)
            } else {
                SubtitleSettings.getDefaultSettings(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading subtitle settings from file", e)
            SubtitleSettings.getDefaultSettings(context)
        }
    }
    
    // Video player settings functions
    fun saveVideoPlayerSettings(context: Context, settings: VideoPlayerSettings) {
        try {
            val jsonString = Json.encodeToString(settings)
            val file = File(context.filesDir, "video_player_settings.json")
            file.writeText(jsonString)
            Log.d(TAG, "Video player settings saved to file")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving video player settings to file", e)
        }
    }
    
    fun loadVideoPlayerSettings(context: Context): VideoPlayerSettings {
        return try {
            val file = File(context.filesDir, "video_player_settings.json")
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<VideoPlayerSettings>(jsonString)
            } else {
                VideoPlayerSettings.DEFAULT
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading video player settings from file", e)
            VideoPlayerSettings.DEFAULT
        }
    }
    
    // Font settings functions
    fun saveFontSettings(context: Context, settings: FontSettings) {
        try {
            val jsonString = Json.encodeToString(settings)
            val file = File(context.filesDir, "font_settings.json")
            file.writeText(jsonString)
            Log.d(TAG, "Font settings saved to file")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving font settings to file", e)
        }
    }
    
    fun loadFontSettings(context: Context): FontSettings {
        return try {
            val file = File(context.filesDir, "font_settings.json")
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<FontSettings>(jsonString)
            } else {
                FontSettings.DEFAULT
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading font settings from file", e)
            FontSettings.DEFAULT
        }
    }
    
    // Welcome screen state functions
    fun saveWelcomeCompleted(context: Context) {
        try {
            val file = File(context.filesDir, "welcome_completed.flag")
            file.writeText("completed")
            Log.d(TAG, "Welcome screen marked as completed")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving welcome completed state", e)
        }
    }
    
    fun isWelcomeCompleted(context: Context): Boolean {
        return try {
            val file = File(context.filesDir, "welcome_completed.flag")
            file.exists()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking welcome completed state", e)
            false
        }
    }
    
    // Watched episodes functions
    fun saveWatchedEpisode(context: Context, watchedEpisode: WatchedEpisode) {
        try {
            val watchedEpisodes = loadAllWatchedEpisodes(context).toMutableList()
            
            // Remove existing entry for the same episode if it exists
            watchedEpisodes.removeAll { 
                it.seriesId == watchedEpisode.seriesId && 
                it.seasonId == watchedEpisode.seasonId && 
                it.episodeId == watchedEpisode.episodeId 
            }
            
            // Add the new watched episode
            watchedEpisodes.add(watchedEpisode)
            
            // Save all watched episodes to a single file
            val jsonString = Json.encodeToString(watchedEpisodes)
            val file = File(context.filesDir, "watched_episodes.json")
            file.writeText(jsonString)
            Log.d(TAG, "Watched episode saved: Series ${watchedEpisode.seriesId}, Season ${watchedEpisode.seasonId}, Episode ${watchedEpisode.episodeId}")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving watched episode", e)
        }
    }
    
    fun removeWatchedEpisode(context: Context, seriesId: Int, seasonId: Int, episodeId: Int) {
        try {
            val watchedEpisodes = loadAllWatchedEpisodes(context).toMutableList()
            
            // Remove the watched episode with matching ids
            watchedEpisodes.removeAll { 
                it.seriesId == seriesId && 
                it.seasonId == seasonId && 
                it.episodeId == episodeId 
            }
            
            // Save updated watched episodes list
            val jsonString = Json.encodeToString(watchedEpisodes)
            val file = File(context.filesDir, "watched_episodes.json")
            file.writeText(jsonString)
            Log.d(TAG, "Watched episode removed: Series $seriesId, Season $seasonId, Episode $episodeId")
        } catch (e: Exception) {
            Log.e(TAG, "Error removing watched episode", e)
        }
    }
    
    fun isEpisodeWatched(context: Context, seriesId: Int, seasonId: Int, episodeId: Int): Boolean {
        return try {
            val watchedEpisodes = loadAllWatchedEpisodes(context)
            watchedEpisodes.any { 
                it.seriesId == seriesId && 
                it.seasonId == seasonId && 
                it.episodeId == episodeId 
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking if episode is watched", e)
            false
        }
    }
    
    fun loadAllWatchedEpisodes(context: Context): List<WatchedEpisode> {
        return try {
            val file = File(context.filesDir, "watched_episodes.json")
            if (file.exists()) {
                val jsonString = file.readText()
                Json.decodeFromString<List<WatchedEpisode>>(jsonString)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading all watched episodes", e)
            emptyList()
        }
    }
    
    fun clearAllWatchedEpisodes(context: Context) {
        try {
            val file = File(context.filesDir, "watched_episodes.json")
            if (file.exists()) {
                file.delete()
            }
            Log.d(TAG, "All watched episodes cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing all watched episodes", e)
        }
    }

    /**
     * Episodes of one series the viewer has opened at least once.
     *
     * The series page ticks them and the player's episode list ticks them too, so
     * both need the whole set at once instead of one lookup per episode.
     */
    fun watchedEpisodeIds(context: Context, seriesId: Int): Set<Int> {
        if (seriesId <= 0) return emptySet()
        return try {
            loadAllWatchedEpisodes(context)
                .filter { it.seriesId == seriesId }
                .map { it.episodeId }
                .toSet()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading watched episodes of series $seriesId", e)
            emptySet()
        }
    }

    // Continue Watching Functions
    fun savePlaybackPosition(
        context: Context,
        id: Int,
        type: String,
        title: String,
        poster: String,
        videoUrl: String,
        positionMs: Long,
        durationMs: Long,
        seriesId: Int = 0,
        seasonId: Int = 0,
        episodeId: Int = 0,
        seasonNumber: Int = 0,
        episodeNumber: Int = 0
    ) {
        if (durationMs <= 0 || positionMs < 5000) return
        val finished = positionMs.toFloat() / durationMs.toFloat() >= FINISHED_PROGRESS_RATIO

        try {
            val items = getContinueWatchingList(context).toMutableList()
            items.removeAll { it.id == id && it.type == type }

            val item = ContinueWatchingItem(
                id = id,
                type = type,
                title = title,
                poster = poster,
                videoUrl = videoUrl,
                positionMs = positionMs,
                durationMs = durationMs,
                seriesId = seriesId,
                seasonId = seasonId,
                episodeId = episodeId,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                // A film watched through stays in the history as the record that it
                // was seen; only the home row, which promises a continuation, hides
                // it. A series is never finished: one part ending is not the show
                // ending, and a viewer in his third episode of a long series would
                // lose the whole show because he finished that part.
                finished = finished && type != "series",
                timestamp = System.currentTimeMillis()
            )
            items.add(0, item)
            writeContinueWatching(context, items.take(CONTINUE_WATCHING_LIMIT))
        } catch (e: Exception) {
            Log.e(TAG, "Error saving continue watching", e)
        }
    }

    /** Stores the row in the order it was handed over, newest first. */
    private fun writeContinueWatching(context: Context, items: List<ContinueWatchingItem>) {
        File(context.filesDir, CONTINUE_WATCHING_FILE).writeText(continueJson.encodeToString(items))
    }

    fun getContinueWatchingList(context: Context): List<ContinueWatchingItem> {
        return try {
            val file = File(context.filesDir, CONTINUE_WATCHING_FILE)
            if (file.exists()) {
                val jsonString = file.readText()
                continueJson.decodeFromString<List<ContinueWatchingItem>>(jsonString)
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading continue watching", e)
            emptyList()
        }
    }

    /**
     * The history minus the films whose end was reached: what home's continue row
     * shows. The watched page still lists everything, because a finished film is
     * the one thing a history is meant to remember.
     */
    fun getResumeWatchingList(context: Context): List<ContinueWatchingItem> {
        return getContinueWatchingList(context).filterNot { it.finished }
    }

    /**
     * Position a title should resume from when the player is opened without an
     * explicit `seek_to`.
     *
     * A movie resumes by id, because the viewer picked the same film even when
     * the source or the quality changed. An episode only resumes when the
     * stored entry belongs to that same episode: a series keeps one entry, so
     * opening another episode would otherwise jump into the previous one.
     */
    fun findResumePosition(
        context: Context,
        mediaId: Int,
        mediaType: String,
        videoUrl: String?
    ): Long {
        if (mediaId <= 0) return 0L
        val item = getContinueWatchingList(context)
            .firstOrNull { it.id == mediaId && it.type == mediaType } ?: return 0L
        // Replaying a film that was seen through starts from its first frame.
        if (item.finished) return 0L
        if (mediaType == "series" && (videoUrl == null || item.videoUrl != videoUrl)) return 0L
        return item.positionMs
    }

    fun removeContinueWatching(context: Context, id: Int, type: String) {
        try {
            val items = getContinueWatchingList(context).toMutableList()
            items.removeAll { it.id == id && it.type == type }
            writeContinueWatching(context, items)
        } catch (e: Exception) {
            Log.e(TAG, "Error removing continue watching", e)
        }
    }

    /**
     * Empties the whole watch history. Resume positions live in the same file,
     * so a cleared history also stops a title from opening where it was left.
     */
    fun clearContinueWatching(context: Context) {
        try {
            val file = File(context.filesDir, CONTINUE_WATCHING_FILE)
            if (file.exists()) {
                file.delete()
            }
            Log.d(TAG, "Continue watching cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing continue watching", e)
        }
    }

    // Recent search history functions
    /**
     * Prepends the query to the history and returns the updated list: newest
     * first, de-duplicated case-insensitively, capped at [RECENT_SEARCHES_LIMIT].
     */
    fun saveRecentSearch(context: Context, query: String): List<String> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return loadRecentSearches(context)

        return try {
            val queries = loadRecentSearches(context)
                .filterNot { it.equals(cleaned, ignoreCase = true) }
                .toMutableList()
            queries.add(0, cleaned)

            val limited = queries.take(RECENT_SEARCHES_LIMIT)
            File(context.filesDir, RECENT_SEARCHES_FILE).writeText(Json.encodeToString(limited))
            limited
        } catch (e: Exception) {
            Log.e(TAG, "Error saving recent search", e)
            loadRecentSearches(context)
        }
    }

    fun removeRecentSearch(context: Context, query: String): List<String> {
        return try {
            val queries = loadRecentSearches(context)
                .filterNot { it.equals(query.trim(), ignoreCase = true) }
            File(context.filesDir, RECENT_SEARCHES_FILE).writeText(Json.encodeToString(queries))
            queries
        } catch (e: Exception) {
            Log.e(TAG, "Error removing recent search", e)
            emptyList()
        }
    }

    fun clearRecentSearches(context: Context) {
        try {
            val file = File(context.filesDir, RECENT_SEARCHES_FILE)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing recent searches", e)
        }
    }

    fun loadRecentSearches(context: Context): List<String> {
        return try {
            val file = File(context.filesDir, RECENT_SEARCHES_FILE)
            if (file.exists()) {
                Json.decodeFromString<List<String>>(file.readText())
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading recent searches", e)
            emptyList()
        }
    }

    // TV mode override
    /**
     * The layout the viewer picked in Settings, or `null` when they never picked
     * one and the device detection decides.
     *
     * Stored as a single JSON boolean: an explicit `false` has to stay
     * distinguishable from "never chosen", which a default value cannot express.
     */
    fun loadTvModeOverride(context: Context): Boolean? {
        return try {
            val file = File(context.filesDir, TV_MODE_FILE)
            if (file.exists()) Json.decodeFromString<Boolean>(file.readText()) else null
        } catch (e: Exception) {
            Log.e(TAG, "Error loading TV mode override", e)
            null
        }
    }

    fun saveTvModeOverride(context: Context, enabled: Boolean) {
        try {
            File(context.filesDir, TV_MODE_FILE).writeText(Json.encodeToString(enabled))
            Log.d(TAG, "TV mode override saved: $enabled")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving TV mode override", e)
        }
    }
}