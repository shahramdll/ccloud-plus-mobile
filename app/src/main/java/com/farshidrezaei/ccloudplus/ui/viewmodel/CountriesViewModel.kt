package com.farshidrezaei.ccloudplus.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.farshidrezaei.ccloudplus.data.model.Country
import com.farshidrezaei.ccloudplus.data.repository.CountryRepository
import kotlinx.coroutines.launch

/**
 * Country names for the origin row of the catalogue pages.
 *
 * The list belongs to the screen rather than to a feed: one request answers both
 * catalogue pages and never changes, while a feed is re-requested on every filter
 * tap. A screen whose row cannot be built yet simply draws no row, so a slow
 * request costs a row of chips and nothing else.
 */
class CountriesViewModel : ViewModel() {
    private val repository = CountryRepository()

    var countries by mutableStateOf<List<Country>>(emptyList())
        private set

    init {
        viewModelScope.launch {
            try {
                countries = repository.getAllCountries()
            } catch (ignored: Throwable) {}
        }
    }
}
