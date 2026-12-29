package com.farshidrezaei.ccloudplus.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farshidrezaei.ccloudplus.core.error.AppError
import com.farshidrezaei.ccloudplus.core.error.ErrorHandler
import com.farshidrezaei.ccloudplus.data.model.*
import com.farshidrezaei.ccloudplus.data.repository.GenreRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.launch

abstract class BaseMediaListViewModel<T> : ViewModel() {
    private val genreRepository = GenreRepository()

    var allItems by mutableStateOf<List<T>>(emptyList())
        protected set

    var filteredItems by mutableStateOf<List<T>>(emptyList())
        protected set

    var isLoading by mutableStateOf(false)
        protected set

    var isLoadingMore by mutableStateOf(false)
        protected set

    var error by mutableStateOf<AppError?>(null)
        protected set

    var currentPage by mutableStateOf(0)
        protected set

    var canLoadMore by mutableStateOf(true)
        protected set

    var genres by mutableStateOf<List<Genre>>(emptyList())
        protected set

    /**
     * Ordering the very first request asks for. Ranking instances override it
     * with a getter (no backing field) so the value is already correct while the
     * base constructor runs.
     */
    protected open val initialFilterType: FilterType get() = FilterType.DEFAULT

    /**
     * Genre the very first request asks for, so a screen can open straight on one
     * curated collection instead of pulling the whole feed and narrowing it here.
     * Overridden the same way as [initialFilterType]: a getter without a backing
     * field, so an override is already correct while the base constructor runs.
     */
    protected open val initialGenreId: Int get() = 0

    var selectedGenreId by mutableStateOf(initialGenreId)
        protected set

    /**
     * Origin the feed is narrowed to, [CountryFilter.ALL_ID] standing for "همه".
     * It is the second filter row of the catalogue pages and composes with the
     * genre above it, so one request carries both.
     */
    var selectedCountryId by mutableStateOf(CountryFilter.ALL_ID)
        protected set

    /**
     * Whether the instance needs the genre list. Screens that offer no genre
     * filter say so, and their start-up stops paying for a catalogue nobody
     * reads. Like [initialFilterType] it is a getter without a backing field, so
     * an override is already correct while the base constructor runs.
     */
    protected open val wantsGenres: Boolean get() = true

    var selectedFilterType by mutableStateOf(initialFilterType)
        protected set

    var advancedFilter by mutableStateOf(AdvancedFilter())
        protected set

    abstract val featuredItems: List<Movie>

    /**
     * Bumped by [refresh]. A response that belongs to an older generation is
     * dropped instead of being mixed into the freshly requested feed.
     */
    private var requestGeneration = 0

    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        error = ErrorHandler.parseException(throwable)
        isLoading = false
        isLoadingMore = false
    }

    protected fun initialize() {
        if (wantsGenres) loadGenres()
        loadItems()
    }

    private fun loadGenres() {
        viewModelScope.launch(exceptionHandler) {
            try {
                genres = genreRepository.getGenres()
            } catch (ignored: Throwable) {}
        }
    }

    open fun selectGenre(genreId: Int) {
        if (selectedGenreId != genreId) {
            selectedGenreId = genreId
            refresh()
        }
    }

    fun selectCountry(countryId: Int) {
        if (selectedCountryId != countryId) {
            selectedCountryId = countryId
            refresh()
        }
    }

    fun selectFilterType(filterType: FilterType) {
        if (selectedFilterType != filterType) {
            selectedFilterType = filterType
            refresh()
        }
    }

    fun applyAdvancedFilter(filter: AdvancedFilter) {
        advancedFilter = filter
        applyFilterInternal()
    }

    protected abstract suspend fun fetchItems(
        page: Int,
        genreId: Int,
        countryId: Int,
        filterType: FilterType
    ): List<T>
    protected abstract fun matchesFilter(item: T, filter: AdvancedFilter): Boolean

    private fun applyFilterInternal() {
        filteredItems = allItems.filter { matchesFilter(it, advancedFilter) }
    }

    fun loadItems() {
        if (isLoading || isLoadingMore || !canLoadMore) return

        val generation = requestGeneration
        val page = currentPage

        viewModelScope.launch(exceptionHandler) {
            if (page == 0) {
                isLoading = true
            } else {
                isLoadingMore = true
            }
            error = null

            try {
                val newItems = fetchItems(page, selectedGenreId, selectedCountryId, selectedFilterType)
                if (generation != requestGeneration) return@launch
                if (newItems.isEmpty()) {
                    canLoadMore = false
                } else {
                    allItems = if (page == 0) newItems else allItems + newItems
                    applyFilterInternal()
                    currentPage = page + 1
                }
            } catch (e: AppError) {
                if (generation == requestGeneration) error = e
            } catch (e: Throwable) {
                if (generation == requestGeneration) error = ErrorHandler.parseException(e)
            } finally {
                if (generation == requestGeneration) {
                    isLoading = false
                    isLoadingMore = false
                }
            }
        }
    }

    /**
     * Pulls pages until [targetPages] are in memory. Home's ranked shelves need a
     * wider window than one page to fill three rows without repeating posters.
     */
    fun ensurePages(targetPages: Int) {
        if (currentPage < targetPages) loadItems()
    }

    fun loadMore() {
        if (canLoadMore && !isLoading && !isLoadingMore) {
            loadItems()
        }
    }

    fun refresh() {
        // A genre/sort change while a request is still in flight used to return
        // one page of the old feed under the new label; start a new generation
        // and let the stale response die in the check inside loadItems.
        requestGeneration++
        currentPage = 0
        canLoadMore = true
        allItems = emptyList()
        filteredItems = emptyList()
        isLoading = false
        isLoadingMore = false
        loadItems()
    }

    fun retry() {
        loadItems()
    }
}
