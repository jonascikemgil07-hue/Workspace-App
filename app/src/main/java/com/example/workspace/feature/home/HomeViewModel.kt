package com.example.workspace.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.PageSummary
import com.example.workspace.core.model.PageTemplate
import com.example.workspace.core.model.Settings
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.WorkspaceDatabase
import com.example.workspace.core.model.WorkspaceDatabaseType
import com.example.workspace.data.SettingsRepository
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val settings: Settings = Settings(),
    val pages: List<Page> = emptyList(),
    val recentPages: List<PageSummary> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val databases: List<WorkspaceDatabase> = emptyList(),
    val openTasks: List<DatabaseItemSummary> = emptyList(),
    val activeProjects: List<DatabaseItemSummary> = emptyList(),
    val expandedPageIds: Set<String> = setOf("page-dashboard", "page-school", "page-projects"),
    val privatePagesExpanded: Boolean = false,
) {
    val rootPages: List<Page> = pages
        .filter { it.parentPageId == null }
        .sortedWith(compareBy<Page> { it.sortOrder }.thenByDescending { it.updatedAt })
}

class HomeViewModel(
    private val repository: WorkspaceRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {
    private val expandedPageIds = MutableStateFlow(
        setOf("page-dashboard", "page-school", "page-projects"),
    )
    private val privatePagesExpanded = MutableStateFlow(false)

    private val pageState = combine(
        settingsRepository.settings,
        repository.observePages(),
        repository.observeRecentPages(),
        repository.observeFavoriteIds(),
    ) { settings, pages, recentPages, favoriteIds ->
        PageHomeState(settings, pages, recentPages, favoriteIds)
    }

    private val dashboardState = combine(
        repository.observeDatabases(),
        repository.observeDatabaseItemCounts(),
        repository.observeTaskItems(),
        repository.observeProjectItems(),
    ) { databases, databaseItemCounts, openTasks, activeProjects ->
        DashboardHomeState(databases, databaseItemCounts, openTasks, activeProjects)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        pageState,
        dashboardState,
        expandedPageIds,
        privatePagesExpanded,
    ) { pageState, dashboardState, expanded, privateExpanded ->
        val openTasks = dashboardState.openTasks.filter { it.status != "Erledigt" }
        val activeProjects = dashboardState.activeProjects.filter { it.status != "Erledigt" }
        HomeUiState(
            settings = pageState.settings,
            pages = pageState.pages,
            recentPages = pageState.recentPages,
            favoriteIds = pageState.favoriteIds,
            databases = dashboardState.databases.deduplicateDashboardDatabases(
                itemCounts = dashboardState.databaseItemCounts,
                tasks = openTasks,
                projects = activeProjects,
            ),
            openTasks = openTasks,
            activeProjects = activeProjects,
            expandedPageIds = expanded,
            privatePagesExpanded = privateExpanded,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun toggleExpanded(pageId: String) {
        expandedPageIds.value = if (pageId in expandedPageIds.value) {
            expandedPageIds.value - pageId
        } else {
            expandedPageIds.value + pageId
        }
    }

    fun togglePrivatePagesExpanded() {
        privatePagesExpanded.value = !privatePagesExpanded.value
    }

    suspend fun openPage(pageId: String) {
        repository.openPage(pageId)
    }

    suspend fun createPage(parentPageId: String?, template: PageTemplate): String =
        repository.createPage(parentPageId = parentPageId, template = template)

    suspend fun updatePageTitle(pageId: String, title: String) {
        repository.updatePageTitle(pageId, title)
    }

    suspend fun duplicatePage(pageId: String): String? =
        repository.duplicatePage(pageId)

    suspend fun movePage(pageId: String, parentPageId: String?) {
        repository.movePage(pageId, parentPageId)
    }

    suspend fun toggleFavorite(pageId: String) {
        repository.toggleFavorite(pageId)
    }

    suspend fun completeTask(itemId: String) {
        repository.completeItem(itemId)
    }

    suspend fun reopenTask(itemId: String) {
        repository.updateItemStatus(itemId, "Nicht begonnen")
    }

    suspend fun deletePage(pageId: String) {
        repository.softDeletePage(pageId)
    }

    class Factory(
        private val repository: WorkspaceRepository,
        private val settingsRepository: SettingsRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository, settingsRepository) as T
        }
    }
}

private fun List<WorkspaceDatabase>.deduplicateDashboardDatabases(
    itemCounts: Map<String, Int>,
    tasks: List<DatabaseItemSummary>,
    projects: List<DatabaseItemSummary>,
): List<WorkspaceDatabase> {
    val visibleItemCountsByDatabase = (tasks + projects)
        .groupingBy { it.databaseId }
        .eachCount()

    fun dashboardKey(database: WorkspaceDatabase): String = when (database.type) {
        WorkspaceDatabaseType.Tasks -> "type:tasks"
        WorkspaceDatabaseType.Projects -> "type:projects"
        WorkspaceDatabaseType.Habits -> "type:habits"
        WorkspaceDatabaseType.Custom -> "custom:${database.name.trim().lowercase()}"
    }

    fun rank(database: WorkspaceDatabase): Long {
        val visibleItemWeight = (visibleItemCountsByDatabase[database.id] ?: 0).toLong() * 1_000_000_000_000L
        val totalItemWeight = (itemCounts[database.id] ?: 0).toLong() * 1_000_000_000L
        val canonicalWeight = if (database.id in setOf("db-tasks", "db-projects", "db-habits")) 100_000_000L else 0L
        val stableAgeWeight = -database.createdAt / 1_000L
        return visibleItemWeight + totalItemWeight + canonicalWeight + stableAgeWeight
    }

    return groupBy(::dashboardKey)
        .values
        .mapNotNull { group -> group.maxByOrNull(::rank) }
        .sortedWith(
            compareBy<WorkspaceDatabase> {
                when (it.type) {
                    WorkspaceDatabaseType.Tasks -> 0
                    WorkspaceDatabaseType.Projects -> 1
                    WorkspaceDatabaseType.Habits -> 2
                    WorkspaceDatabaseType.Custom -> 3
                }
            }.thenBy { it.name.lowercase() },
        )
}

private data class PageHomeState(
    val settings: Settings,
    val pages: List<Page>,
    val recentPages: List<PageSummary>,
    val favoriteIds: Set<String>,
)

private data class DashboardHomeState(
    val databases: List<WorkspaceDatabase>,
    val databaseItemCounts: Map<String, Int>,
    val openTasks: List<DatabaseItemSummary>,
    val activeProjects: List<DatabaseItemSummary>,
)
