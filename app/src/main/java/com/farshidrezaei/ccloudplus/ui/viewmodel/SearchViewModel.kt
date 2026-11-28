package com.farshidrezaei.ccloudplus.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farshidrezaei.ccloudplus.data.model.Country
import com.farshidrezaei.ccloudplus.data.model.Poster
import com.farshidrezaei.ccloudplus.data.repository.CountryRepository
import com.farshidrezaei.ccloudplus.data.repository.SearchRepository
import com.farshidrezaei.ccloudplus.core.utils.LanguageUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel : ViewModel() {
    private val repository = SearchRepository()
    private val countryRepository = CountryRepository()
    
    var searchResults by mutableStateOf<List<Poster>>(emptyList())
        private set
    
    var countries by mutableStateOf<List<Country>>(emptyList())
        private set
    
    var isLoading by mutableStateOf(false)
        private set
    
    var isCountriesLoading by mutableStateOf(false)
        private set
    
    var errorMessage by mutableStateOf<String?>(null)
        private set
    
    var searchQuery by mutableStateOf("")
        private set
    
    // New state to track if a search has been performed
    var hasSearched by mutableStateOf(false)
        private set

    // Newest first; restored from disk by the screen through [loadRecentSearches]
    var recentSearches by mutableStateOf<List<String>>(emptyList())
        private set
    
    private var searchJob: Job? = null
    
    init {
        loadCountries()
    }
    
    fun updateSearchQuery(query: String) {
        searchQuery = query
        // Don't auto-search anymore - only search when explicitly triggered
        // Reset search state when query changes
        if (!hasSearched) {
            searchResults = emptyList()
        }
    }
    
    // New function to explicitly trigger search
    fun triggerSearch() {
        if (searchQuery.isNotEmpty()) {
            hasSearched = true
            search(searchQuery)
        }
    }

    /**
     * A search the viewer asked for: it also lands in the history file. Kept
     * separate from [triggerSearch] so retries do not rewrite the history.
     */
    fun submitSearch(context: Context) {
        if (searchQuery.isNotEmpty()) {
            recentSearches = StorageUtils.saveRecentSearch(context, searchQuery)
        }
        triggerSearch()
    }

    fun loadRecentSearches(context: Context) {
        recentSearches = StorageUtils.loadRecentSearches(context)
    }

    fun removeRecentSearch(context: Context, query: String) {
        recentSearches = StorageUtils.removeRecentSearch(context, query)
    }

    fun clearRecentSearches(context: Context) {
        StorageUtils.clearRecentSearches(context)
        recentSearches = emptyList()
    }
    
    private fun search(query: String) {
        viewModelScope.launch {
            try {
                isLoading = true
                errorMessage = null
                
                val result = repository.search(query)
                
                // Filter out posters with Farsi titles
                val filteredPosters = result.posters.filter { poster ->
                    LanguageUtils.shouldDisplayTitle(poster.title)
                }
                
                searchResults = filteredPosters
            } catch (e: Exception) {
                errorMessage = e.message
                searchResults = emptyList()
            } finally {
                isLoading = false
            }
        }
    }
    
    private fun loadCountries() {
        viewModelScope.launch {
            try {
                isCountriesLoading = true
                countries = countryRepository.getAllCountries()
            } catch (e: Exception) {
                // Handle error silently for countries
                countries = emptyList()
            } finally {
                isCountriesLoading = false
            }
        }
    }
    
    fun clearSearch() {
        searchQuery = ""
        searchResults = emptyList()
        errorMessage = null
        hasSearched = false
    }
}