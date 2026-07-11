package com.example.workspace.feature.database

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.DatabaseProperty
import com.example.workspace.core.model.DatabaseView
import com.example.workspace.core.model.DatabaseViewType
import com.example.workspace.core.model.WorkspaceDatabase
import com.example.workspace.core.model.WorkspaceDatabaseType
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DatabaseUiState(
    val database: WorkspaceDatabase? = null,
    val properties: List<DatabaseProperty> = emptyList(),
    val views: List<DatabaseView> = emptyList(),
    val items: List<DatabaseItemSummary> = emptyList(),
    val selectedView: DatabaseViewType = DatabaseViewType.Table,
)

class DatabaseViewModel(
    private val databaseId: String,
    private val repository: WorkspaceRepository,
    initialView: DatabaseViewType = DatabaseViewType.Table,
) : ViewModel() {
    private val selectedView = MutableStateFlow(initialView)

    val uiState: StateFlow<DatabaseUiState> = combine(
        repository.observeDatabase(databaseId),
        repository.observeDatabaseProperties(databaseId),
        repository.observeDatabaseViews(databaseId),
        repository.observeDatabaseItems(databaseId),
        selectedView,
    ) { database, properties, views, items, view ->
        DatabaseUiState(
            database = database,
            properties = properties,
            views = views,
            items = items,
            selectedView = view,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DatabaseUiState(),
    )

    fun selectView(type: DatabaseViewType) {
        selectedView.value = type
    }

    fun createItem(onCreated: (String) -> Unit) {
        val title = when (uiState.value.database?.type) {
            WorkspaceDatabaseType.Tasks -> "Neue Aufgabe"
            WorkspaceDatabaseType.Projects -> "Neues Projekt"
            WorkspaceDatabaseType.Habits -> "Neue Gewohnheit"
            WorkspaceDatabaseType.Custom, null -> "Neuer Eintrag"
        }
        viewModelScope.launch {
            repository.createDatabaseItem(databaseId, title)?.let(onCreated)
        }
    }

    fun updateStatus(itemId: String, status: String) {
        viewModelScope.launch {
            repository.updateItemStatus(itemId, status)
        }
    }

    fun cycleStatus(itemId: String) {
        viewModelScope.launch {
            repository.cycleItemStatus(itemId)
        }
    }

    fun updateChecked(itemId: String, checked: Boolean) {
        viewModelScope.launch {
            repository.updateItemChecked(itemId, checked)
        }
    }

    class Factory(
        private val databaseId: String,
        private val repository: WorkspaceRepository,
        private val initialView: DatabaseViewType = DatabaseViewType.Table,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DatabaseViewModel(databaseId, repository, initialView) as T
        }
    }
}
