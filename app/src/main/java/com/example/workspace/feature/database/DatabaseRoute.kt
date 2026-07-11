package com.example.workspace.feature.database

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.workspace.core.designsystem.PageIcon
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.WorkspaceEmptyState
import com.example.workspace.core.designsystem.WorkspaceIcons
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.DatabaseViewType
import com.example.workspace.data.WorkspaceRepository

@Composable
fun DatabaseRoute(
    databaseId: String,
    repository: WorkspaceRepository,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    initialView: DatabaseViewType = DatabaseViewType.Table,
) {
    val viewModel: DatabaseViewModel = viewModel(
        key = "database-$databaseId",
        factory = DatabaseViewModel.Factory(databaseId, repository, initialView),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current

    DatabaseScreen(
        state = state,
        onBack = onBack,
        onSelectView = { view ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.selectView(view)
        },
        onCreateItem = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.createItem(onOpenPage)
        },
        onOpenPage = onOpenPage,
        onUpdateStatus = { itemId, status ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.updateStatus(itemId, status)
        },
        onCycleStatus = { itemId ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.cycleStatus(itemId)
        },
        onCheckedChange = { itemId, checked ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.updateChecked(itemId, checked)
        },
    )
}

@Composable
private fun DatabaseScreen(
    state: DatabaseUiState,
    onBack: () -> Unit,
    onSelectView: (DatabaseViewType) -> Unit,
    onCreateItem: () -> Unit,
    onOpenPage: (String) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onCycleStatus: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top)),
    ) {
        DatabaseTopBar(
            title = state.database?.name ?: "Datenbank",
            onBack = onBack,
            onCreateItem = onCreateItem,
        )
        ViewSwitch(
            selected = state.selectedView,
            onSelect = onSelectView,
        )
        when (state.selectedView) {
            DatabaseViewType.Table -> TableView(
                items = state.items,
                onOpenPage = onOpenPage,
                onCycleStatus = onCycleStatus,
                onCheckedChange = onCheckedChange,
            )
            DatabaseViewType.List -> ListView(
                items = state.items,
                onOpenPage = onOpenPage,
                onCycleStatus = onCycleStatus,
                onCheckedChange = onCheckedChange,
            )
            DatabaseViewType.Kanban -> BoardView(
                items = state.items,
                onOpenPage = onOpenPage,
                onUpdateStatus = onUpdateStatus,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

@Composable
private fun DatabaseTopBar(
    title: String,
    onBack: () -> Unit,
    onCreateItem: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(54.dp)) {
            Icon(WorkspaceIcons.Back, contentDescription = "Zurück", tint = WorkspaceColors.TextPrimary)
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        IconButton(onClick = onCreateItem, modifier = Modifier.size(54.dp)) {
            Icon(WorkspaceIcons.Add, contentDescription = "Neuer Eintrag", tint = WorkspaceColors.TextPrimary)
        }
    }
}

@Composable
private fun ViewSwitch(
    selected: DatabaseViewType,
    onSelect: (DatabaseViewType) -> Unit,
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(DatabaseViewType.entries, key = { it.name }, contentType = { "view-switch" }) { type ->
            Surface(
                shape = CircleShape,
                color = if (type == selected) WorkspaceColors.SurfacePressed else WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
                onClick = { onSelect(type) },
            ) {
                Text(
                    text = type.label,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun TableView(
    items: List<DatabaseItemSummary>,
    onOpenPage: (String) -> Unit,
    onCycleStatus: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    val scrollState = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(scrollState),
    ) {
        LazyColumn(
            modifier = Modifier
                .width(804.dp)
                .fillMaxHeight(),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        item {
            Row(
                modifier = Modifier
                    .width(760.dp)
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TableHeader("Name", 230)
                TableHeader("Status", 120)
                TableHeader("Priorität", 120)
                TableHeader("Tags", 140)
                TableHeader("Datum", 110)
            }
        }
        items(items, key = { it.id }, contentType = { "table-item" }) { item ->
            Row(
                modifier = Modifier.width(760.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TableCell(width = 230) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        DatabaseCheckButton(
                            checked = item.checked,
                            onClick = { onCheckedChange(item.id, !item.checked) },
                        )
                        Text(
                            text = item.title,
                            modifier = Modifier.clickable { onOpenPage(item.pageId) },
                            color = WorkspaceColors.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                TableCell(width = 120) { StatusPill(item.status ?: "Nicht begonnen", onClick = { onCycleStatus(item.id) }) }
                TableCell(width = 100) { QuietPill(item.priority ?: "Mittel") }
                TableCell(width = 140) { Text(item.tags.orEmpty(), color = WorkspaceColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                TableCell(width = 110) { Text(item.date.orEmpty(), color = WorkspaceColors.TextSecondary, maxLines = 1) }
            }
        }
        if (items.isEmpty()) {
            item { EmptyDatabaseState() }
        }
    }
}
}

@Composable
private fun ListView(
    items: List<DatabaseItemSummary>,
    onOpenPage: (String) -> Unit,
    onCycleStatus: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(items, key = { it.id }, contentType = { "list-item" }) { item ->
            DatabaseListCard(
                item = item,
                onOpenPage = onOpenPage,
                onCycleStatus = onCycleStatus,
                onCheckedChange = onCheckedChange,
            )
        }
        if (items.isEmpty()) {
            item { EmptyDatabaseState() }
        }
    }
}

@Composable
private fun BoardView(
    items: List<DatabaseItemSummary>,
    onOpenPage: (String) -> Unit,
    onUpdateStatus: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    val statuses = WorkspaceRepository.statusOptions
    val itemsByStatus = remember(items) {
        items.groupBy { it.status ?: "Nicht begonnen" }
    }
    LazyRow(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(statuses, key = { it }, contentType = { "status-column" }) { status ->
            val columnItems = itemsByStatus[status].orEmpty()
            Surface(
                modifier = Modifier
                    .width(312.dp)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = WorkspaceColors.SurfaceMuted,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = status,
                            modifier = Modifier.weight(1f),
                            color = WorkspaceColors.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        QuietPill("${columnItems.size}")
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 18.dp),
                    ) {
                        if (columnItems.isEmpty()) {
                            item(key = "empty-$status") {
                                Text(
                                    text = "Hier ist noch Platz.",
                                    modifier = Modifier.padding(vertical = 20.dp),
                                    color = WorkspaceColors.TextTertiary,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                        items(columnItems, key = { it.id }, contentType = { "board-card" }) { item ->
                            BoardCard(
                                item = item,
                                onOpenPage = onOpenPage,
                                onCheckedChange = onCheckedChange,
                                onMove = { target -> onUpdateStatus(item.id, target) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatabaseListCard(
    item: DatabaseItemSummary,
    onOpenPage: (String) -> Unit,
    onCycleStatus: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = { onOpenPage(item.pageId) },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DatabaseCheckButton(
                checked = item.checked,
                onClick = { onCheckedChange(item.id, !item.checked) },
            )
            PageIcon(icon = item.icon)
            Column(Modifier.weight(1f)) {
                Text(item.title, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuietPill(item.priority ?: "Mittel")
                    if (!item.tags.isNullOrBlank()) QuietPill(item.tags)
                }
            }
            StatusPill(item.status ?: "Nicht begonnen", onClick = { onCycleStatus(item.id) })
        }
    }
}

@Composable
private fun BoardCard(
    item: DatabaseItemSummary,
    onOpenPage: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onMove: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = { onOpenPage(item.pageId) },
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DatabaseCheckButton(
                    checked = item.checked,
                    onClick = { onCheckedChange(item.id, !item.checked) },
                )
                Text(
                    text = item.title,
                    modifier = Modifier.weight(1f),
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuietPill(item.priority ?: "Mittel")
                if (!item.tags.isNullOrBlank()) QuietPill(item.tags)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WorkspaceRepository.statusOptions.forEach { status ->
                    if (status != item.status) {
                        Surface(
                            shape = CircleShape,
                            color = WorkspaceColors.SurfaceMuted,
                            border = BorderStroke(1.dp, WorkspaceColors.Divider),
                            onClick = { onMove(status) },
                        ) {
                            Text(
                                text = status,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                color = WorkspaceColors.TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatabaseCheckButton(
    checked: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(42.dp),
    ) {
        Icon(
            imageVector = if (checked) WorkspaceIcons.Checkbox else WorkspaceIcons.CheckboxEmpty,
            contentDescription = if (checked) "Als offen markieren" else "Als erledigt markieren",
            tint = if (checked) WorkspaceColors.TextPrimary else WorkspaceColors.TextSecondary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TableHeader(text: String, width: Int) {
    Text(
        text = text,
        modifier = Modifier.width(width.dp),
        color = WorkspaceColors.TextSecondary,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun TableCell(width: Int, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .width(width.dp)
            .height(48.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        content()
    }
}

@Composable
private fun QuietPill(text: String) {
    Surface(
        shape = CircleShape,
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun StatusPill(text: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = WorkspaceColors.SurfacePressed,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyDatabaseState() {
    WorkspaceEmptyState(
        icon = WorkspaceIcons.Inbox,
        title = "Noch keine Einträge",
        body = "Mit dem Plus oben kannst du den ersten Eintrag anlegen.",
        accent = WorkspaceAccent.Teal,
    )
}
