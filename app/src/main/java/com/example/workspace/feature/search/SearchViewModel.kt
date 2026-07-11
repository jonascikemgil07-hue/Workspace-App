package com.example.workspace.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workspace.core.model.PageSummary
import com.example.workspace.core.model.SearchResult
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class SearchUiState(
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val recentPages: List<PageSummary> = emptyList(),
)

class SearchViewModel(
    private val repository: WorkspaceRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<SearchUiState> = combine(
        query,
        query
            .debounce(220)
            .distinctUntilChanged()
            .flatMapLatest { value ->
                if (value.isBlank()) flowOf(emptyList()) else repository.searchPages(value)
            },
        repository.observeRecentPages(limit = 8),
    ) { value, results, recentPages ->
        SearchUiState(
            query = value,
            results = results,
            recentPages = recentPages,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun updateQuery(value: String) {
        query.value = value
    }

    suspend fun openPage(pageId: String) {
        repository.openPage(pageId)
    }

    class Factory(
        private val repository: WorkspaceRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SearchViewModel(repository) as T
        }
    }
}
