package com.example.workspace.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.workspace.core.designsystem.QuietIconButton
import com.example.workspace.core.designsystem.ThinDivider
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceEmptyState
import com.example.workspace.core.designsystem.WorkspaceIcons
import com.example.workspace.core.designsystem.accentForIcon
import com.example.workspace.core.model.PageSummary
import com.example.workspace.core.model.SearchResult
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.launch

@Composable
fun SearchRoute(
    repository: WorkspaceRepository,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    onOpenAi: () -> Unit,
) {
    val viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory(repository))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    SearchScreen(
        state = state,
        onQueryChange = viewModel::updateQuery,
        onBack = onBack,
        onOpenAi = onOpenAi,
        onOpenPage = { pageId ->
            scope.launch {
                viewModel.openPage(pageId)
                onOpenPage(pageId)
            }
        },
    )
}

@Composable
private fun SearchScreen(
    state: SearchUiState,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenPage: (String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceColors.Background),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top)),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 116.dp),
        ) {
            item(key = "title") {
                Text(
                    text = "Suchen",
                    modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 44.dp, bottom = 34.dp),
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                )
                AiSearchPrompt(onClick = onOpenAi)
                Spacer(Modifier.height(28.dp))
            }
            if (state.query.isBlank()) {
                if (state.recentPages.isEmpty()) {
                    item(key = "recent-empty") {
                        WorkspaceEmptyState(
                            icon = WorkspaceIcons.Search,
                            title = "Hier kannst du alles wiederfinden",
                            body = "Sobald du Seiten geöffnet hast, erscheinen sie an dieser Stelle.",
                            accent = WorkspaceAccent.Blue,
                        )
                    }
                } else {
                    item(key = "recent-label") {
                        Text(
                            text = "Zuletzt geöffnet",
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp),
                            color = WorkspaceColors.TextSecondary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    items(state.recentPages, key = { it.id }, contentType = { "recent-page" }) { page ->
                        RecentSearchRow(page = page, onClick = { onOpenPage(page.id) })
                        ThinDivider()
                    }
                }
            } else if (state.results.isEmpty()) {
                item(key = "empty") {
                    EmptySearchState(query = state.query, onClear = { onQueryChange("") })
                }
            } else {
                items(state.results, key = { it.pageId }, contentType = { "search-result" }) { result ->
                    SearchResultRow(result = result, onClick = { onOpenPage(result.pageId) })
                    ThinDivider()
                }
            }
        }
        SearchInputBar(
            query = state.query,
            onQueryChange = onQueryChange,
            onBack = onBack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun AiSearchPrompt(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .semantics { contentDescription = "KI zu deinem Workspace fragen" }
            .padding(horizontal = 28.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Surface(
            modifier = Modifier.size(54.dp),
            shape = CircleShape,
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(WorkspaceIcons.Ai, contentDescription = null, tint = WorkspaceAccent.Violet)
            }
        }
        Text(
            text = "Frag die KI mit deinen Seiten als Kontext",
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RecentSearchRow(
    page: PageSummary,
    onClick: () -> Unit,
) {
    SearchLikeRow(
        icon = page.icon,
        title = page.title,
        location = page.parentTitle ?: "in Privat",
        snippet = page.snippet,
        onClick = onClick,
    )
}

@Composable
private fun SearchResultRow(
    result: SearchResult,
    onClick: () -> Unit,
) {
    SearchLikeRow(
        icon = result.icon,
        title = result.title,
        location = result.parentTitle ?: "in Privat",
        snippet = result.snippet,
        onClick = onClick,
    )
}

@Composable
private fun SearchLikeRow(
    icon: String?,
    title: String,
    location: String,
    snippet: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 28.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(accentForIcon(icon).copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(WorkspaceIcons.page(icon), contentDescription = null, tint = accentForIcon(icon), modifier = Modifier.size(22.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                location,
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
            if (!snippet.isNullOrBlank()) {
                Text(
                    snippet,
                    color = WorkspaceColors.TextTertiary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EmptySearchState(
    query: String,
    onClear: () -> Unit,
) {
    WorkspaceEmptyState(
        icon = WorkspaceIcons.Search,
        title = "Nichts gefunden",
        body = "Für „$query“ gibt es gerade keinen Treffer. Versuch es mit einem anderen Begriff.",
        accent = WorkspaceAccent.Blue,
        actionLabel = "Suche zurücksetzen",
        onAction = onClear,
    )
}

@Composable
private fun SearchInputBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(52.dp),
            shape = CircleShape,
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(WorkspaceIcons.Search, contentDescription = null, tint = WorkspaceColors.TextPrimary, modifier = Modifier.size(24.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary),
                    cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { inner ->
                        if (query.isBlank()) {
                            Text(
                                text = "Nach etwas suchen ...",
                                color = WorkspaceColors.TextTertiary,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        inner()
                    },
                )
                if (query.isNotBlank()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = WorkspaceIcons.Close,
                            contentDescription = "Suche leeren",
                            tint = WorkspaceColors.TextSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
        QuietIconButton(
            icon = WorkspaceIcons.Close,
            contentDescription = "Schließen",
            onClick = onBack,
        )
    }
}
