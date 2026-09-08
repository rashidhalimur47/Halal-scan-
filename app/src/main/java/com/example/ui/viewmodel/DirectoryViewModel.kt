package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.HalalRepository
import com.example.model.ECode
import com.example.model.IngredientStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ECodeFilter {
    ALL,
    HALAL,
    HARAM,
    MASHBUH
}

class DirectoryViewModel(
    private val repository: HalalRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ECodeFilter.ALL)
    val selectedFilter: StateFlow<ECodeFilter> = _selectedFilter.asStateFlow()

    private val _selectedECode = MutableStateFlow<ECode?>(null)
    val selectedECode: StateFlow<ECode?> = _selectedECode.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val eCodesList: StateFlow<List<ECode>> = combine(
        _searchQuery.flatMapLatest { query -> repository.searchECodes(query) },
        _selectedFilter
    ) { list, filter ->
        when (filter) {
            ECodeFilter.ALL -> list
            ECodeFilter.HALAL -> list.filter { it.status == IngredientStatus.HALAL }
            ECodeFilter.HARAM -> list.filter { it.status == IngredientStatus.HARAM }
            ECodeFilter.MASHBUH -> list.filter { it.status == IngredientStatus.MASHBUH }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            repository.ensureECodesLoaded()
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(filter: ECodeFilter) {
        _selectedFilter.value = filter
    }

    fun selectECode(eCode: ECode?) {
        _selectedECode.value = eCode
    }

    class Factory(private val repository: HalalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DirectoryViewModel(repository) as T
        }
    }
}
