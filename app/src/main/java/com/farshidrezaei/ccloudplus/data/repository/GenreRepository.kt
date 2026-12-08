package com.farshidrezaei.ccloudplus.data.repository

import com.farshidrezaei.ccloudplus.data.model.Genre
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

class GenreRepository : BaseRepository() {
    private val GENRE_URL = com.farshidrezaei.ccloudplus.core.config.ApiConfig.GENRES_ENDPOINT

    suspend fun getGenres(): List<Genre> {
        // The list is the same request for every catalogue screen, and Home alone
        // used to ask for it once per ViewModel while showing no genre at all. It
        // is fetched for the process the first time it is wanted; a caller that
        // arrives while it is in flight waits on the same answer instead of
        // opening a second connection.
        cached?.let { return it }

        return mutex.withLock {
            cached?.let { return it }
            val genres = fetchGenres().also { if (it.isNotEmpty()) cached = it }
            genres
        }
    }

    private suspend fun fetchGenres(): List<Genre> {
        return withContext(Dispatchers.IO) {
            try {
                val url = "$GENRE_URL/$API_KEY"
                
                val jsonData = executeRequest(url) { Request.Builder().url(it).build() }
                
                parseGenres(jsonData)
            } catch (e: Exception) {
                throw Exception("Error fetching genres: ${e.message}")
            }
        }
    }
    
    private fun parseGenres(jsonData: String): List<Genre> {
        val genres = mutableListOf<Genre>()
        val jsonArray = JSONArray(jsonData)
        
        for (i in 0 until jsonArray.length()) {
            try {
                val genreObj = jsonArray.getJSONObject(i)
                val genre = Genre(
                    id = genreObj.optInt("id", 0),
                    title = genreObj.optString("title", "نامشخص")
                )
                genres.add(genre)
            } catch (e: Exception) {
                // Skip genres that fail to parse
                continue
            }
        }
        
        return genres.sortedBy { it.title }
    }

    companion object {
        /**
         * Genres of the catalogue, shared by every instance. The API edits them
         * rarely and no screen lets the user refresh them, so one answer per
         * process is enough.
         */
        @Volatile
        private var cached: List<Genre>? = null

        private val mutex = Mutex()
    }
}