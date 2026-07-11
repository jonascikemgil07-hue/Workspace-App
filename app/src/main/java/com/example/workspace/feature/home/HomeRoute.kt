package com.example.workspace.feature.home

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.workspace.R
import com.example.workspace.core.designsystem.LocalReduceMotion
import com.example.workspace.core.designsystem.PageIcon
import com.example.workspace.core.designsystem.QuietIconButton
import com.example.workspace.core.designsystem.SectionLabel
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.accentForIcon
import com.example.workspace.core.designsystem.pressScale
import com.example.workspace.core.designsystem.SheetActionRow
import com.example.workspace.core.designsystem.SheetGroup
import com.example.workspace.core.designsystem.SheetHandle
import com.example.workspace.core.designsystem.ThinDivider
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceDimens
import com.example.workspace.core.designsystem.WorkspaceIcons
import com.example.workspace.core.designsystem.WorkspaceMotion
import com.example.workspace.core.designsystem.WorkspacePill
import com.example.workspace.core.designsystem.workspaceEntrance
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.PageSummary
import com.example.workspace.core.model.PageTemplate
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.WorkspaceDatabase
import com.example.workspace.core.model.WorkspaceDatabaseType
import com.example.workspace.data.SettingsRepository
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeRoute(
    repository: WorkspaceRepository,
    settingsRepository: SettingsRepository,
    onOpenPage: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDatabase: (String) -> Unit,
) {
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(repository, settingsRepository),
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    var sheet by remember { mutableStateOf<HomeSheet?>(null) }

    HomeScreen(
        state = uiState,
        sheet = sheet,
        snackbarHostState = snackbarHostState,
        onDismissSheet = { sheet = null },
        onOpenSettings = onOpenSettings,
        onOpenSearch = onOpenSearch,
        onOpenAi = onOpenAi,
        onOpenAiChat = onOpenAiChat,
        onOpenActivity = onOpenActivity,
        onOpenDatabase = onOpenDatabase,
        onOpenPage = { pageId ->
            scope.launch {
                viewModel.openPage(pageId)
                onOpenPage(pageId)
            }
        },
        onCompleteTask = { itemId ->
            scope.launch {
                viewModel.completeTask(itemId)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val result = snackbarHostState.showSnackbar(
                    message = "Aufgabe erledigt.",
                    actionLabel = "Rückgängig",
                    withDismissAction = true,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.reopenTask(itemId)
                }
            }
        },
        onToggleExpanded = viewModel::toggleExpanded,
        onTogglePrivatePagesExpanded = viewModel::togglePrivatePagesExpanded,
        onShowPageMenu = { sheet = HomeSheet.PageActions(it) },
        onShowTemplateSheet = { parentId -> sheet = HomeSheet.Templates(parentId) },
        onCreateTemplate = { parentId, template ->
            scope.launch {
                val pageId = viewModel.createPage(parentId, template)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                sheet = null
                onOpenPage(pageId)
            }
        },
        onRename = { page, title ->
            scope.launch {
                viewModel.updatePageTitle(page.id, title)
                sheet = null
            }
        },
        onDuplicate = { page ->
            scope.launch {
                val newPageId = viewModel.duplicatePage(page.id)
                sheet = null
                if (newPageId != null) onOpenPage(newPageId)
            }
        },
        onMove = { page, parentId ->
            scope.launch {
                viewModel.movePage(page.id, parentId)
                sheet = null
            }
        },
        onToggleFavorite = { page ->
            scope.launch {
                viewModel.toggleFavorite(page.id)
                sheet = null
            }
        },
        onDelete = { page ->
            scope.launch {
                viewModel.deletePage(page.id)
                sheet = null
            }
        },
        onChangeSheet = { sheet = it },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    state: HomeUiState,
    sheet: HomeSheet?,
    snackbarHostState: SnackbarHostState,
    onDismissSheet: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenActivity: () -> Unit,
    onOpenDatabase: (String) -> Unit,
    onOpenPage: (String) -> Unit,
    onCompleteTask: (String) -> Unit,
    onToggleExpanded: (String) -> Unit,
    onTogglePrivatePagesExpanded: () -> Unit,
    onShowPageMenu: (Page) -> Unit,
    onShowTemplateSheet: (String?) -> Unit,
    onCreateTemplate: (String?, PageTemplate) -> Unit,
    onRename: (Page, String) -> Unit,
    onDuplicate: (Page) -> Unit,
    onMove: (Page, String?) -> Unit,
    onToggleFavorite: (Page) -> Unit,
    onDelete: (Page) -> Unit,
    onChangeSheet: (HomeSheet?) -> Unit,
) {
    val sheetScope = rememberCoroutineScope()
    val pageTreeRows by remember(state.pages, state.expandedPageIds) {
        derivedStateOf { buildPageTreeRows(state.pages, state.expandedPageIds) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top)),
    ) {
        Column(Modifier.fillMaxSize()) {
            TopWorkspaceNav(
                selected = HomeTab.Home,
                onOpenSettings = onOpenSettings,
                onOpenHome = {},
                onOpenAi = onOpenAi,
                onOpenActivity = onOpenActivity,
            )
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 130.dp),
                userScrollEnabled = state.privatePagesExpanded,
            ) {
            item(key = "dashboard", contentType = "dashboard") {
                DashboardSection(
                    state = state,
                    onOpenPage = onOpenPage,
                    onOpenDatabase = onOpenDatabase,
                    onCompleteTask = onCompleteTask,
                )
                Spacer(Modifier.height(18.dp))
            }
            item(key = "recent-label", contentType = "section-label") {
                SectionLabel("Kürzlich verwendet")
                Spacer(Modifier.height(10.dp))
            }
            item(key = "recent-pages", contentType = "recent-pages") {
                RecentPagesRow(
                    pages = state.recentPages,
                    onOpenPage = onOpenPage,
                )
                Spacer(Modifier.height(22.dp))
            }
            item(key = "private-header", contentType = "section-header") {
                PrivateSectionHeader(
                    pageCount = state.rootPages.size,
                    expanded = state.privatePagesExpanded,
                    onToggleExpanded = onTogglePrivatePagesExpanded,
                    onShowTemplateSheet = { onShowTemplateSheet(null) },
                )
            }
            if (state.privatePagesExpanded) {
            items(
                items = pageTreeRows,
                key = { it.key },
                contentType = {
                    when (it) {
                        is PageTreeListRow.Empty -> "page-tree-empty"
                        is PageTreeListRow.PageRow -> "page-tree-row"
                    }
                },
            ) { row ->
                when (row) {
                    is PageTreeListRow.Empty -> Text(
                        text = "Enthält keine Seiten",
                        modifier = Modifier.padding(start = (86 + row.depth * 18).dp, top = 2.dp, bottom = 8.dp),
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    is PageTreeListRow.PageRow -> PageTreeRow(
                        page = row.page,
                        depth = row.depth,
                        hasChildren = row.hasChildren,
                        expanded = row.page.id in state.expandedPageIds,
                        favorite = row.page.id in state.favoriteIds,
                        onOpenPage = onOpenPage,
                        onToggleExpanded = onToggleExpanded,
                        onShowPageMenu = onShowPageMenu,
                        onShowTemplateSheet = onShowTemplateSheet,
                    )
                }
            }
            item(key = "template-browse", contentType = "template-browse") {
                Spacer(Modifier.height(26.dp))
                TemplateBrowseRow(onClick = { onShowTemplateSheet(null) })
            }
            }
            }
        }

        DashboardBottomFade(
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 78.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(14.dp),
                containerColor = WorkspaceColors.TextPrimary,
                contentColor = WorkspaceColors.Surface,
                actionColor = WorkspaceAccent.Teal,
            )
        }

        HomeBottomBar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            onOpenSearch = onOpenSearch,
            onOpenAi = onOpenAiChat,
            onNewPage = { onShowTemplateSheet(null) },
        )
    }

    if (sheet != null) {
        var allowSheetHide by remember(sheet) { mutableStateOf(false) }
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { value ->
                value != SheetValue.Hidden || allowSheetHide
            },
        )
        val dismissFromHandle: () -> Unit = {
            sheetScope.launch {
                allowSheetHide = true
                sheetState.hide()
                onDismissSheet()
            }
            Unit
        }
        ModalBottomSheet(
            onDismissRequest = onDismissSheet,
            sheetState = sheetState,
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle(onDismiss = dismissFromHandle) },
        ) {
            when (sheet) {
                is HomeSheet.PageActions -> PageActionsSheet(
                    page = sheet.page,
                    isFavorite = sheet.page.id in state.favoriteIds,
                    onRename = { onChangeSheet(HomeSheet.Rename(sheet.page)) },
                    onDuplicate = { onDuplicate(sheet.page) },
                    onMove = { onChangeSheet(HomeSheet.Move(sheet.page)) },
                    onToggleFavorite = { onToggleFavorite(sheet.page) },
                    onDelete = { onChangeSheet(HomeSheet.ConfirmDelete(sheet.page)) },
                )
                is HomeSheet.Templates -> TemplateSheet(
                    parentPageId = sheet.parentPageId,
                    onCreateTemplate = onCreateTemplate,
                )
                is HomeSheet.Rename -> RenameSheet(
                    page = sheet.page,
                    onRename = onRename,
                )
                is HomeSheet.Move -> MoveSheet(
                    page = sheet.page,
                    pages = state.pages,
                    onMove = onMove,
                )
                is HomeSheet.ConfirmDelete -> ConfirmDeleteSheet(
                    page = sheet.page,
                    onCancel = { onChangeSheet(HomeSheet.PageActions(sheet.page)) },
                    onConfirm = { onDelete(sheet.page) },
                )
            }
        }
    }
}

@Composable
private fun DashboardBottomFade(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(WorkspaceDimens.dashboardBottomOverlayHeight)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        WorkspaceColors.Background.copy(alpha = 0.48f),
                        WorkspaceColors.Background.copy(alpha = 0.82f),
                        WorkspaceColors.Background.copy(alpha = 0.96f),
                    ),
                ),
            ),
    )
}

@Composable
internal fun TopWorkspaceNav(
    selected: HomeTab,
    onOpenSettings: () -> Unit,
    onOpenHome: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenActivity: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "Einstellungen öffnen" },
            shape = CircleShape,
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
            onClick = onOpenSettings,
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedProfileFace()
            }
        }
        WorkspacePill(
            modifier = Modifier.weight(1f),
            selected = selected == HomeTab.Home,
            onClick = onOpenHome,
        ) {
            Icon(
                WorkspaceIcons.Home,
                contentDescription = "Home",
                tint = if (selected == HomeTab.Home) WorkspaceColors.TextPrimary else WorkspaceColors.TextSecondary,
                modifier = Modifier.size(23.dp),
            )
        }
        WorkspacePill(
            modifier = Modifier.weight(1f),
            selected = selected == HomeTab.Ai,
            onClick = onOpenAi,
        ) {
            Icon(
                WorkspaceIcons.Ai,
                contentDescription = "KI",
                tint = if (selected == HomeTab.Ai) WorkspaceColors.TextPrimary else WorkspaceColors.TextSecondary,
                modifier = Modifier.size(23.dp),
            )
        }
        WorkspacePill(
            modifier = Modifier.weight(1f),
            selected = selected == HomeTab.Activity,
            onClick = onOpenActivity,
        ) {
            Icon(
                WorkspaceIcons.Inbox,
                contentDescription = "Aktivität",
                tint = if (selected == HomeTab.Activity) WorkspaceColors.TextPrimary else WorkspaceColors.TextSecondary,
                modifier = Modifier.size(23.dp),
            )
        }
    }
}

@Composable
private fun AnimatedProfileFace() {
    val reduceMotion = LocalReduceMotion.current
    val eyeHeightScale = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "profileBlink")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 8200
                    1f at 0
                    1f at 7960
                    0.12f at 8080
                    1f at 8200
                },
            ),
            label = "blink",
        ).value
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(7.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.profile_face_base),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val mark = Color.Black
            val eyeRadius = size.minDimension * 0.047f
            listOf(
                Offset(size.width * 0.371f, size.height * 0.369f),
                Offset(size.width * 0.590f, size.height * 0.402f),
            ).forEach { center ->
                drawOval(
                    color = mark,
                    topLeft = Offset(
                        x = center.x - eyeRadius,
                        y = center.y - eyeRadius * eyeHeightScale,
                    ),
                    size = Size(eyeRadius * 2f, eyeRadius * 2f * eyeHeightScale),
                )
            }
        }
    }
}

@Composable
private fun DashboardSection(
    state: HomeUiState,
    onOpenPage: (String) -> Unit,
    onOpenDatabase: (String) -> Unit,
    onCompleteTask: (String) -> Unit,
) {
    val displayName = state.settings.ownerName.trim()
    val dashboardTitle = remember(displayName, state.settings.greetingsEnabled) {
        dashboardGreeting(displayName, state.settings.greetingsEnabled)
    }
    val dateLine = remember(state.settings.greetingsEnabled) { dashboardDateLine() }

    // Ruhiger Auftritt beim ersten Anzeigen: das Dashboard blendet sanft ein und steigt leicht auf.
    val reduceMotion = LocalReduceMotion.current
    var appeared by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { appeared = true }
    val enter by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(
            durationMillis = WorkspaceMotion.Deliberate,
            easing = WorkspaceMotion.EaseOut,
        ),
        label = "dashboardEnter",
    )

    Column(
        modifier = Modifier
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding)
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * 26f
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.settings.greetingsEnabled) {
            Text(
                text = dateLine,
                color = WorkspaceAccent.Amber,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = dashboardTitle,
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
        )
        if (state.openTasks.isNotEmpty()) {
            DashboardList(
                title = "Heute",
                items = state.openTasks.take(4),
                onOpenPage = onOpenPage,
                onCompleteTask = onCompleteTask,
            )
        } else if (state.settings.greetingsEnabled) {
            DashboardQuietMoment()
        }
        if (state.activeProjects.isNotEmpty()) {
            DashboardList(
                title = "Aktive Projekte",
                items = state.activeProjects.take(3),
                onOpenPage = onOpenPage,
            )
        }
        if (state.databases.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(end = WorkspaceDimens.pageHorizontalPadding),
            ) {
                items(state.databases, key = { it.id }, contentType = { "database-chip" }) { database ->
                    DatabaseChip(database = database, onOpen = { onOpenDatabase(database.id) })
                }
            }
        }
    }
}

private fun dashboardGreeting(displayName: String, enabled: Boolean): String {
    if (!enabled) return "Mein Dashboard"
    val nameSuffix = displayName.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty()
    val greetings = listOf(
        "Willkommen zurück$nameSuffix",
        "Woran möchtest du weiterarbeiten$nameSuffix?",
        "Hier ist Raum für deinen nächsten Schritt$nameSuffix",
        "Was ist gerade wichtig$nameSuffix?",
        "Zurück an deinem Platz$nameSuffix",
        "Was darf heute leichter werden$nameSuffix?",
        "Bereit für den nächsten Gedanken$nameSuffix?",
    )
    val threeHourBucket = System.currentTimeMillis() / (3L * 60L * 60L * 1000L)
    val offset = displayName.hashCode().let { if (it == Int.MIN_VALUE) 0 else kotlin.math.abs(it) }
    return greetings[((threeHourBucket + offset) % greetings.size).toInt()]
}

@Composable
private fun DashboardQuietMoment() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WorkspaceAccent.Teal.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = WorkspaceIcons.Check,
            contentDescription = null,
            tint = WorkspaceAccent.Teal,
            modifier = Modifier.size(18.dp),
        )
        Column {
            Text(
                text = "Heute ist noch nichts offen.",
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "Du kannst ganz in Ruhe anfangen.",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun dashboardDateLine(): String {
    val today = Date()
    val weekday = SimpleDateFormat("EEEE", Locale.GERMAN).format(today)
    val dayMonth = SimpleDateFormat("d. MMMM", Locale.GERMAN).format(today)
    val daypart = daypartLabel()
    return "$weekday · $daypart · $dayMonth"
}

private fun daypartLabel(): String {
    val hour = SimpleDateFormat("H", Locale.GERMAN).format(Date()).toIntOrNull() ?: 12
    return when (hour) {
        in 5..10 -> "Morgen"
        in 11..13 -> "Mittag"
        in 14..17 -> "Nachmittag"
        in 18..22 -> "Abend"
        else -> "Nacht"
    }
}

@Composable
private fun DashboardList(
    title: String,
    items: List<DatabaseItemSummary>,
    onOpenPage: (String) -> Unit,
    onCompleteTask: ((String) -> Unit)? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Text(
                text = title,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.titleMedium,
            )
            items.forEachIndexed { index, item ->
                if (index > 0) ThinDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPage(item.pageId) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val accent = accentForIcon(item.icon)
                    if (onCompleteTask != null) {
                        // Echte, abhakbare Checkbox: standardmäßig leer (offene Aufgabe). Antippen
                        // markiert die Aufgabe als erledigt und entfernt sie aus dieser Liste.
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { onCompleteTask(item.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (item.checked) WorkspaceIcons.Checkbox else WorkspaceIcons.CheckboxEmpty,
                                contentDescription = if (item.checked) "Erledigt" else "Als erledigt markieren",
                                tint = if (item.checked) accent else WorkspaceColors.TextSecondary,
                                modifier = Modifier.size(23.dp),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(accent.copy(alpha = 0.14f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(WorkspaceIcons.page(item.icon), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(item.title, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.status ?: "Nicht begonnen", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (!item.priority.isNullOrBlank()) {
                        Text(item.priority, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun DatabaseChip(
    database: WorkspaceDatabase,
    onOpen: () -> Unit,
) {
    val iconName = when (database.type) {
        WorkspaceDatabaseType.Tasks -> "tasks"
        WorkspaceDatabaseType.Projects -> "projects"
        WorkspaceDatabaseType.Habits -> "calendar"
        WorkspaceDatabaseType.Custom -> "database"
    }
    val accent = accentForIcon(iconName)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier.pressScale(interaction),
        shape = CircleShape,
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onOpen,
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(accent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    WorkspaceIcons.page(iconName),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(database.name, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun RecentPagesRow(
    pages: List<PageSummary>,
    onOpenPage: (String) -> Unit,
) {
    if (pages.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(WorkspaceIcons.Inbox, contentDescription = null, tint = WorkspaceColors.TextTertiary)
            Text(
                text = "Geöffnete Seiten findest du später hier wieder.",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        return
    }
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(pages, key = { it.id }, contentType = { "recent-page" }) { page ->
            RecentPageCard(page = page, onClick = { onOpenPage(page.id) })
        }
    }
}

@Composable
private fun RecentPageCard(
    page: PageSummary,
    onClick: () -> Unit,
) {
    val accent = accentForIcon(page.icon)
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .width(150.dp)
            .height(132.dp)
            .pressScale(interaction),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
        interactionSource = interaction,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = WorkspaceDimens.compactCardPadding)
                        .size(34.dp)
                        .background(accent.copy(alpha = 0.20f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        WorkspaceIcons.page(page.icon),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.padding(WorkspaceDimens.compactCardPadding),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = page.title,
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private sealed interface PageTreeListRow {
    val key: String

    data class PageRow(
        val page: Page,
        val depth: Int,
        val hasChildren: Boolean,
    ) : PageTreeListRow {
        override val key: String = "page-${page.id}"
    }

    data class Empty(
        val parentId: String,
        val depth: Int,
    ) : PageTreeListRow {
        override val key: String = "empty-$parentId"
    }
}

private fun buildPageTreeRows(
    pages: List<Page>,
    expandedIds: Set<String>,
): List<PageTreeListRow> {
    val childrenByParent = pages
        .groupBy { it.parentPageId }
        .mapValues { (_, children) ->
            children.sortedWith(compareBy<Page> { it.sortOrder }.thenByDescending { it.updatedAt })
        }
    val rows = mutableListOf<PageTreeListRow>()

    fun append(parentId: String?, depth: Int) {
        childrenByParent[parentId].orEmpty().forEach { page ->
            val children = childrenByParent[page.id].orEmpty()
            rows += PageTreeListRow.PageRow(
                page = page,
                depth = depth,
                hasChildren = children.isNotEmpty(),
            )
            if (page.id in expandedIds) {
                if (children.isEmpty()) {
                    rows += PageTreeListRow.Empty(page.id, depth)
                } else {
                    append(page.id, depth + 1)
                }
            }
        }
    }

    append(parentId = null, depth = 0)
    return rows
}

@Composable
private fun PrivateSectionHeader(
    pageCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onShowTemplateSheet: () -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(WorkspaceMotion.Standard, easing = WorkspaceMotion.EaseOut),
        label = "privateChevron",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clickable(onClick = onToggleExpanded)
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = WorkspaceIcons.Chevron,
            contentDescription = if (expanded) "Privat einklappen" else "Privat ausklappen",
            tint = WorkspaceColors.TextSecondary,
            modifier = Modifier
                .size(24.dp)
                .rotate(chevronRotation),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Privat",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = pageCount.toString(),
            color = WorkspaceColors.TextTertiary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onShowTemplateSheet, modifier = Modifier.size(40.dp)) {
            Icon(WorkspaceIcons.Add, contentDescription = "Neue Seite", tint = WorkspaceColors.TextSecondary)
        }
    }
}

@Composable
private fun PageTreeRow(
    page: Page,
    depth: Int,
    hasChildren: Boolean,
    expanded: Boolean,
    favorite: Boolean,
    onOpenPage: (String) -> Unit,
    onToggleExpanded: (String) -> Unit,
    onShowPageMenu: (Page) -> Unit,
    onShowTemplateSheet: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(WorkspaceDimens.compactRowHeight)
            .clickable { onOpenPage(page.id) }
            .padding(start = (16 + depth * 14).dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { onToggleExpanded(page.id) },
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = if (expanded) WorkspaceIcons.Expand else WorkspaceIcons.Chevron,
                contentDescription = if (expanded) "Zuklappen" else "Aufklappen",
                tint = WorkspaceColors.TextSecondary,
            )
        }
        Icon(
            imageVector = WorkspaceIcons.page(page.icon),
            contentDescription = null,
            tint = accentForIcon(page.icon),
            modifier = Modifier.size(23.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = page.title,
            modifier = Modifier.weight(1f),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (favorite) {
            Icon(
                WorkspaceIcons.Star,
                contentDescription = "Favorit",
                tint = WorkspaceColors.TextTertiary,
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        IconButton(onClick = { onShowPageMenu(page) }, modifier = Modifier.size(40.dp)) {
            Icon(WorkspaceIcons.More, contentDescription = "Aktionen", tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(21.dp))
        }
        IconButton(onClick = { onShowTemplateSheet(page.id) }, modifier = Modifier.size(40.dp)) {
            Icon(WorkspaceIcons.Add, contentDescription = "Unterseite", tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(21.dp))
        }
    }
}

@Composable
private fun TemplateBrowseRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageIcon(icon = "project")
        Text(
            text = "Vorlagen durchsuchen",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun HomeBottomBar(
    modifier: Modifier,
    onOpenSearch: () -> Unit,
    onOpenAi: () -> Unit,
    onNewPage: () -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuietIconButton(
            icon = WorkspaceIcons.Search,
            contentDescription = "Suchen",
            size = 50.dp,
            onClick = onOpenSearch,
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(50.dp),
            shape = CircleShape,
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
            onClick = onOpenAi,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Icon(WorkspaceIcons.Ai, contentDescription = null, tint = WorkspaceAccent.Violet, modifier = Modifier.size(20.dp))
                Text(
                    text = "Frag die KI",
                    color = WorkspaceColors.TextTertiary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
            }
        }
        QuietIconButton(
            icon = WorkspaceIcons.Edit,
            contentDescription = "Neue Seite",
            size = 50.dp,
            onClick = onNewPage,
        )
    }
}

@Composable
private fun PageActionsSheet(
    page: Page,
    isFavorite: Boolean,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onMove: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 6.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            PageIcon(icon = page.icon)
            Column {
                Text(page.title, style = MaterialTheme.typography.titleLarge, color = WorkspaceColors.TextPrimary)
                Text("in Privat", style = MaterialTheme.typography.bodyMedium, color = WorkspaceColors.TextSecondary)
            }
        }
        SheetGroup {
            SheetActionRow(WorkspaceIcons.Edit, "Umbenennen", onClick = onRename)
            ThinDivider()
            SheetActionRow(
                icon = if (isFavorite) WorkspaceIcons.Star else WorkspaceIcons.StarBorder,
                label = if (isFavorite) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen",
                onClick = onToggleFavorite,
            )
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Copy, "Duplizieren", onClick = onDuplicate)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Move, "Verschieben nach", trailing = WorkspaceIcons.Chevron, onClick = onMove)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Delete, "Löschen", destructive = true, onClick = onDelete)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ConfirmDeleteSheet(
    page: Page,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Seite in den Papierkorb?",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        SheetGroup {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = page.title,
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Die Seite bleibt im Papierkorb und kann dort wiederhergestellt werden.",
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        SheetGroup {
            SheetActionRow(WorkspaceIcons.Back, "Abbrechen", onClick = onCancel)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Delete, "In den Papierkorb", destructive = true, onClick = onConfirm)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TemplateSheet(
    parentPageId: String?,
    onCreateTemplate: (String?, PageTemplate) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TemplateCategory.All) }
    var selectedTemplate by remember { mutableStateOf<PageTemplate?>(null) }
    val selectedItem = remember(selectedTemplate) {
        selectedTemplate?.let { template -> templateBrowserItems.firstOrNull { it.template == template } }
    }

    BackHandler(enabled = selectedItem != null) {
        selectedTemplate = null
    }

    if (selectedItem != null) {
        TemplateDetailSheet(
            item = selectedItem,
            onBack = { selectedTemplate = null },
            onUseTemplate = { onCreateTemplate(parentPageId, selectedItem.template) },
        )
    } else {
        TemplateBrowserSheet(
            query = query,
            selectedCategory = selectedCategory,
            onQueryChange = { query = it },
            onSelectCategory = { selectedCategory = it },
            onOpenTemplate = { selectedTemplate = it.template },
        )
    }
}

@Composable
private fun TemplateBrowserSheet(
    query: String,
    selectedCategory: TemplateCategory,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (TemplateCategory) -> Unit,
    onOpenTemplate: (TemplateBrowserItem) -> Unit,
) {
    val filteredTemplates = remember(query, selectedCategory) {
        val cleanQuery = query.trim().lowercase()
        templateBrowserItems.filter { item ->
            val categoryMatches = selectedCategory == TemplateCategory.All || selectedCategory in item.categories
            val queryMatches = cleanQuery.isBlank() || item.matches(cleanQuery)
            categoryMatches && queryMatches
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxHeight(0.86f)
            .padding(horizontal = 18.dp, vertical = 2.dp),
        contentPadding = PaddingValues(bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "template-header", contentType = "template-header") { TemplateBrowserHeader() }
        item(key = "template-search", contentType = "template-search") {
            TemplateSearchField(query = query, onQueryChange = onQueryChange)
        }
        item(key = "template-categories", contentType = "template-categories") {
            TemplateCategoryRow(selectedCategory = selectedCategory, onSelectCategory = onSelectCategory)
        }
        item(key = "template-list-label", contentType = "template-list-label") {
            TemplateListLabel(selectedCategory = selectedCategory, resultCount = filteredTemplates.size, query = query)
        }
        if (filteredTemplates.isEmpty()) {
            item(key = "template-empty", contentType = "template-empty") {
                TemplateEmptyState(query = query, selectedCategory = selectedCategory)
            }
        } else {
            items(filteredTemplates, key = { it.template.name }, contentType = { "template-card" }) { item ->
                TemplateCard(item = item, onClick = { onOpenTemplate(item) })
            }
        }
    }
}

@Composable
private fun TemplateBrowserHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            text = "Vorlagen",
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Wähle eine Struktur, die zu deinem nächsten Schritt passt.",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TemplateSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = CircleShape,
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = WorkspaceColors.TextPrimary),
            cursorBrush = SolidColor(WorkspaceColors.Accent),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        WorkspaceIcons.Search,
                        contentDescription = null,
                        tint = WorkspaceColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (query.isBlank()) {
                            Text(
                                text = "Vorlage suchen",
                                color = WorkspaceColors.TextTertiary,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        innerTextField()
                    }
                    if (query.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                WorkspaceIcons.Close,
                                contentDescription = "Suche leeren",
                                tint = WorkspaceColors.TextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun TemplateCategoryRow(
    selectedCategory: TemplateCategory,
    onSelectCategory: (TemplateCategory) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 1.dp),
    ) {
        items(templateCategories, key = { it.name }, contentType = { "template-category" }) { category ->
            TemplateCategoryChip(
                category = category,
                selected = category == selectedCategory,
                count = templateCountFor(category),
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun TemplateCategoryChip(
    category: TemplateCategory,
    selected: Boolean,
    count: Int,
    onClick: () -> Unit,
) {
    val accent = category.accent
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else WorkspaceColors.Surface,
        border = BorderStroke(1.dp, if (selected) accent.copy(alpha = 0.42f) else WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(accent, CircleShape),
            )
            Icon(
                WorkspaceIcons.page(category.icon),
                contentDescription = null,
                tint = if (selected) accent else WorkspaceColors.TextSecondary,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = category.label,
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = count.toString(),
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun TemplateListLabel(
    selectedCategory: TemplateCategory,
    resultCount: Int,
    query: String,
) {
    val title = when {
        query.isNotBlank() -> "Suchergebnisse"
        selectedCategory == TemplateCategory.All -> "Kuratierte Vorlagen"
        else -> selectedCategory.label
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "$resultCount",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun TemplateCard(
    item: TemplateBrowserItem,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
        interactionSource = interaction,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TemplatePreview(
                item = item,
                modifier = Modifier.size(width = 124.dp, height = 124.dp),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 118.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(item.primaryCategory.accent, CircleShape),
                        )
                        Text(
                            text = item.primaryCategory.label,
                            color = WorkspaceColors.TextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = item.template.title,
                        color = WorkspaceColors.TextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.summary,
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TemplateTag(label = item.hint, accent = item.primaryCategory.accent)
                    Icon(
                        WorkspaceIcons.Chevron,
                        contentDescription = null,
                        tint = WorkspaceColors.TextTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateEmptyState(
    query: String,
    selectedCategory: TemplateCategory,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PageIcon(icon = "note", modifier = Modifier.size(42.dp), tint = WorkspaceColors.TextSecondary)
            Text(
                text = "Keine passende Vorlage",
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            val detail = if (query.isBlank()) {
                "In ${selectedCategory.label} ist gerade nichts vorbereitet."
            } else {
                "Für \"$query\" gibt es in dieser Auswahl noch keinen Treffer."
            }
            Text(
                text = detail,
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TemplateDetailSheet(
    item: TemplateBrowserItem,
    onBack: () -> Unit,
    onUseTemplate: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxHeight(0.86f)
            .workspaceEntrance(distancePx = 12f)
            .padding(horizontal = 18.dp, vertical = 2.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "detail-top", contentType = "template-detail-top") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuietIconButton(
                    icon = WorkspaceIcons.Back,
                    contentDescription = "Zurück",
                    onClick = onBack,
                )
                Spacer(Modifier.weight(1f))
                val interaction = remember { MutableInteractionSource() }
                Surface(
                    modifier = Modifier.pressScale(interaction),
                    shape = CircleShape,
                    color = WorkspaceColors.TextPrimary,
                    onClick = onUseTemplate,
                    interactionSource = interaction,
                ) {
                    Text(
                        text = "Vorlage verwenden",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = WorkspaceColors.Surface,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        item(key = "detail-title", contentType = "template-detail-title") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PageIcon(
                        icon = templateIcon(item.template),
                        modifier = Modifier.size(38.dp),
                        tint = item.primaryCategory.accent,
                    )
                    TemplateTag(label = item.primaryCategory.label, accent = item.primaryCategory.accent)
                }
                Text(
                    text = item.template.title,
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = item.summary,
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        item(key = "detail-preview", contentType = "template-detail-preview") {
            TemplatePreview(
                item = item,
                large = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.72f),
            )
        }
        item(key = "detail-chips", contentType = "template-detail-chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 1.dp),
            ) {
                items(item.chips, key = { it }, contentType = { "template-chip" }) { chip ->
                    TemplateTag(label = chip, accent = item.primaryCategory.accent)
                }
            }
        }
        item(key = "detail-intent", contentType = "template-detail-section") {
            TemplateInfoSection(
                title = "Wofür ist diese Vorlage gedacht?",
                text = item.intent,
            )
        }
        item(key = "detail-prepared", contentType = "template-detail-section") {
            TemplatePreparedSection(item = item)
        }
    }
}

@Composable
private fun TemplateInfoSection(
    title: String,
    text: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = text,
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun TemplatePreparedSection(item: TemplateBrowserItem) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Das ist bereits vorbereitet",
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            item.prepared.forEach { prepared ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 7.dp)
                            .size(6.dp)
                            .background(item.primaryCategory.accent, CircleShape),
                    )
                    Text(
                        text = prepared,
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateTag(
    label: String,
    accent: Color,
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f)),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TemplatePreview(
    item: TemplateBrowserItem,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val accent = item.primaryCategory.accent
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (large) 20.dp else 15.dp),
        color = accent.copy(alpha = if (large) 0.09f else 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.18f)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (large) 18.dp else 12.dp),
        ) {
            drawTemplatePreview(
                style = item.previewStyle,
                accent = accent,
                ink = WorkspaceColors.TextPrimary,
                muted = WorkspaceColors.TextTertiary,
                paper = WorkspaceColors.Surface,
                large = large,
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTemplatePreview(
    style: TemplatePreviewStyle,
    accent: Color,
    ink: Color,
    muted: Color,
    paper: Color,
    large: Boolean,
) {
    val w = size.width
    val h = size.height
    val radius = if (large) 24f else 18f
    drawRoundRect(
        color = paper,
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius),
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.13f),
        topLeft = Offset(w * 0.08f, h * 0.08f),
        size = Size(w * 0.38f, h * 0.055f),
        cornerRadius = CornerRadius(18f, 18f),
    )
    when (style) {
        TemplatePreviewStyle.Blank -> drawBlankPreview(accent, ink, muted)
        TemplatePreviewStyle.Note -> drawNotePreview(accent, ink, muted)
        TemplatePreviewStyle.Tasks -> drawTasksPreview(accent, ink, muted)
        TemplatePreviewStyle.Project -> drawProjectPreview(accent, ink, muted)
        TemplatePreviewStyle.Weekly -> drawWeeklyPreview(accent, ink, muted)
        TemplatePreviewStyle.Habit -> drawHabitPreview(accent, ink, muted)
        TemplatePreviewStyle.Database -> drawDatabasePreview(accent, ink, muted)
        TemplatePreviewStyle.Learning -> drawLearningPreview(accent, ink, muted)
        TemplatePreviewStyle.Training -> drawTrainingPreview(accent, ink, muted)
        TemplatePreviewStyle.Journal -> drawJournalPreview(accent, ink, muted)
        TemplatePreviewStyle.Meeting -> drawMeetingPreview(accent, ink, muted)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.previewLine(
    x: Float,
    y: Float,
    width: Float,
    color: Color,
    height: Float = size.height * 0.028f,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(x, y),
        size = Size(width, height.coerceAtLeast(3f)),
        cornerRadius = CornerRadius(12f, 12f),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBlankPreview(accent: Color, ink: Color, muted: Color) {
    previewLine(size.width * 0.08f, size.height * 0.24f, size.width * 0.72f, ink.copy(alpha = 0.18f))
    previewLine(size.width * 0.08f, size.height * 0.34f, size.width * 0.54f, muted.copy(alpha = 0.25f))
    previewLine(size.width * 0.08f, size.height * 0.46f, size.width * 0.66f, muted.copy(alpha = 0.18f))
    drawRoundRect(
        color = accent.copy(alpha = 0.12f),
        topLeft = Offset(size.width * 0.08f, size.height * 0.62f),
        size = Size(size.width * 0.84f, size.height * 0.18f),
        cornerRadius = CornerRadius(18f, 18f),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawNotePreview(accent: Color, ink: Color, muted: Color) {
    drawRoundRect(
        color = accent.copy(alpha = 0.10f),
        topLeft = Offset(size.width * 0.08f, size.height * 0.22f),
        size = Size(size.width * 0.84f, size.height * 0.2f),
        cornerRadius = CornerRadius(18f, 18f),
    )
    previewLine(size.width * 0.13f, size.height * 0.28f, size.width * 0.32f, ink.copy(alpha = 0.22f))
    previewLine(size.width * 0.13f, size.height * 0.52f, size.width * 0.70f, muted.copy(alpha = 0.26f))
    previewLine(size.width * 0.13f, size.height * 0.61f, size.width * 0.58f, muted.copy(alpha = 0.20f))
    previewLine(size.width * 0.13f, size.height * 0.70f, size.width * 0.44f, muted.copy(alpha = 0.16f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTasksPreview(accent: Color, ink: Color, muted: Color) {
    repeat(5) { index ->
        val y = size.height * (0.23f + index * 0.12f)
        drawRoundRect(
            color = if (index == 0) accent.copy(alpha = 0.22f) else muted.copy(alpha = 0.22f),
            topLeft = Offset(size.width * 0.1f, y),
            size = Size(size.width * 0.07f, size.width * 0.07f),
            cornerRadius = CornerRadius(4f, 4f),
        )
        previewLine(
            size.width * 0.22f,
            y + size.width * 0.014f,
            size.width * (0.56f - index * 0.04f),
            ink.copy(alpha = if (index == 0) 0.24f else 0.16f),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawProjectPreview(accent: Color, ink: Color, muted: Color) {
    drawRoundRect(
        color = accent.copy(alpha = 0.16f),
        topLeft = Offset(size.width * 0.08f, size.height * 0.24f),
        size = Size(size.width * 0.84f, size.height * 0.12f),
        cornerRadius = CornerRadius(16f, 16f),
    )
    repeat(3) { index ->
        val x = size.width * (0.17f + index * 0.28f)
        drawCircle(color = accent.copy(alpha = 0.35f), radius = size.width * 0.035f, center = Offset(x, size.height * 0.52f))
        if (index < 2) {
            drawLine(
                color = muted.copy(alpha = 0.26f),
                start = Offset(x + size.width * 0.05f, size.height * 0.52f),
                end = Offset(x + size.width * 0.23f, size.height * 0.52f),
                strokeWidth = size.height * 0.018f,
            )
        }
    }
    previewLine(size.width * 0.1f, size.height * 0.68f, size.width * 0.64f, ink.copy(alpha = 0.18f))
    previewLine(size.width * 0.1f, size.height * 0.78f, size.width * 0.48f, muted.copy(alpha = 0.18f))
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawWeeklyPreview(accent: Color, ink: Color, muted: Color) {
    repeat(3) { row ->
        val y = size.height * (0.22f + row * 0.2f)
        drawRoundRect(
            color = if (row == 0) accent.copy(alpha = 0.14f) else muted.copy(alpha = 0.11f),
            topLeft = Offset(size.width * 0.08f, y),
            size = Size(size.width * 0.84f, size.height * 0.14f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        previewLine(size.width * 0.13f, y + size.height * 0.048f, size.width * 0.18f, ink.copy(alpha = 0.22f))
        previewLine(size.width * 0.42f, y + size.height * 0.052f, size.width * 0.34f, muted.copy(alpha = 0.2f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHabitPreview(accent: Color, ink: Color, muted: Color) {
    previewLine(size.width * 0.1f, size.height * 0.23f, size.width * 0.38f, ink.copy(alpha = 0.22f))
    repeat(4) { row ->
        val y = size.height * (0.36f + row * 0.11f)
        previewLine(size.width * 0.1f, y, size.width * 0.22f, muted.copy(alpha = 0.2f), height = size.height * 0.022f)
        repeat(5) { column ->
            val x = size.width * (0.42f + column * 0.09f)
            drawRoundRect(
                color = if ((row + column) % 3 == 0) accent.copy(alpha = 0.28f) else muted.copy(alpha = 0.16f),
                topLeft = Offset(x, y - size.height * 0.01f),
                size = Size(size.width * 0.045f, size.width * 0.045f),
                cornerRadius = CornerRadius(6f, 6f),
            )
        }
    }
    drawRoundRect(
        color = accent.copy(alpha = 0.12f),
        topLeft = Offset(size.width * 0.1f, size.height * 0.82f),
        size = Size(size.width * 0.76f, size.height * 0.07f),
        cornerRadius = CornerRadius(12f, 12f),
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDatabasePreview(accent: Color, ink: Color, muted: Color) {
    repeat(3) { column ->
        val x = size.width * (0.08f + column * 0.29f)
        drawRoundRect(
            color = muted.copy(alpha = 0.12f),
            topLeft = Offset(x, size.height * 0.22f),
            size = Size(size.width * 0.24f, size.height * 0.58f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        previewLine(x + size.width * 0.04f, size.height * 0.29f, size.width * 0.13f, ink.copy(alpha = 0.18f), height = size.height * 0.022f)
        repeat(2) { row ->
            drawRoundRect(
                color = if (row == 0 && column == 1) accent.copy(alpha = 0.22f) else muted.copy(alpha = 0.18f),
                topLeft = Offset(x + size.width * 0.035f, size.height * (0.4f + row * 0.18f)),
                size = Size(size.width * 0.17f, size.height * 0.09f),
                cornerRadius = CornerRadius(10f, 10f),
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLearningPreview(accent: Color, ink: Color, muted: Color) {
    drawRoundRect(
        color = accent.copy(alpha = 0.13f),
        topLeft = Offset(size.width * 0.08f, size.height * 0.22f),
        size = Size(size.width * 0.84f, size.height * 0.16f),
        cornerRadius = CornerRadius(16f, 16f),
    )
    repeat(3) { index ->
        val y = size.height * (0.49f + index * 0.11f)
        drawCircle(color = accent.copy(alpha = 0.28f), radius = size.width * 0.025f, center = Offset(size.width * 0.14f, y + size.height * 0.014f))
        previewLine(size.width * 0.22f, y, size.width * (0.58f - index * 0.08f), ink.copy(alpha = 0.18f))
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTrainingPreview(accent: Color, ink: Color, muted: Color) {
    repeat(3) { index ->
        val x = size.width * (0.08f + index * 0.28f)
        drawRoundRect(
            color = if (index == 1) accent.copy(alpha = 0.18f) else muted.copy(alpha = 0.12f),
            topLeft = Offset(x, size.height * 0.22f),
            size = Size(size.width * 0.24f, size.height * 0.18f),
            cornerRadius = CornerRadius(14f, 14f),
        )
    }
    val points = listOf(
        Offset(size.width * 0.12f, size.height * 0.72f),
        Offset(size.width * 0.3f, size.height * 0.58f),
        Offset(size.width * 0.5f, size.height * 0.66f),
        Offset(size.width * 0.72f, size.height * 0.48f),
        Offset(size.width * 0.88f, size.height * 0.55f),
    )
    points.zipWithNext().forEach { (start, end) ->
        drawLine(color = accent.copy(alpha = 0.45f), start = start, end = end, strokeWidth = size.height * 0.02f)
    }
    points.forEach { point -> drawCircle(color = accent.copy(alpha = 0.7f), radius = size.width * 0.018f, center = point) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJournalPreview(accent: Color, ink: Color, muted: Color) {
    drawRoundRect(
        color = accent.copy(alpha = 0.12f),
        topLeft = Offset(size.width * 0.08f, size.height * 0.22f),
        size = Size(size.width * 0.84f, size.height * 0.13f),
        cornerRadius = CornerRadius(16f, 16f),
    )
    repeat(3) { index ->
        val y = size.height * (0.46f + index * 0.13f)
        previewLine(size.width * 0.12f, y, size.width * (0.62f - index * 0.08f), ink.copy(alpha = 0.18f))
        previewLine(size.width * 0.12f, y + size.height * 0.06f, size.width * 0.46f, muted.copy(alpha = 0.16f), height = size.height * 0.018f)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMeetingPreview(accent: Color, ink: Color, muted: Color) {
    previewLine(size.width * 0.1f, size.height * 0.25f, size.width * 0.42f, ink.copy(alpha = 0.22f))
    repeat(3) { index ->
        val y = size.height * (0.4f + index * 0.11f)
        drawCircle(color = if (index == 1) accent.copy(alpha = 0.34f) else muted.copy(alpha = 0.26f), radius = size.width * 0.021f, center = Offset(size.width * 0.13f, y + size.height * 0.012f))
        previewLine(size.width * 0.2f, y, size.width * (0.62f - index * 0.1f), muted.copy(alpha = 0.2f))
    }
    drawRoundRect(
        color = accent.copy(alpha = 0.12f),
        topLeft = Offset(size.width * 0.1f, size.height * 0.78f),
        size = Size(size.width * 0.78f, size.height * 0.08f),
        cornerRadius = CornerRadius(12f, 12f),
    )
}

private data class TemplateBrowserItem(
    val template: PageTemplate,
    val primaryCategory: TemplateCategory,
    val categories: Set<TemplateCategory>,
    val summary: String,
    val hint: String,
    val intent: String,
    val prepared: List<String>,
    val chips: List<String>,
    val previewStyle: TemplatePreviewStyle,
    val searchTerms: List<String> = emptyList(),
) {
    fun matches(query: String): Boolean {
        val text = buildString {
            append(template.title).append(' ')
            append(template.description).append(' ')
            append(summary).append(' ')
            append(hint).append(' ')
            append(intent).append(' ')
            categories.forEach { append(it.label).append(' ') }
            chips.forEach { append(it).append(' ') }
            searchTerms.forEach { append(it).append(' ') }
        }
        return text.lowercase().contains(query)
    }
}

private enum class TemplatePreviewStyle {
    Blank,
    Note,
    Tasks,
    Project,
    Weekly,
    Habit,
    Database,
    Learning,
    Training,
    Journal,
    Meeting,
}

private enum class TemplateCategory(
    val label: String,
    val icon: String,
    val accent: Color,
) {
    All("Alle", "page", Color(0xFF6F6A62)),
    Everyday("Alltag", "home", Color(0xFF9C7A3A)),
    School("Schule", "note", Color(0xFF4F7C9A)),
    Projects("Projekte", "project", Color(0xFF6D7F45)),
    Planning("Planung", "calendar", Color(0xFF8B6F9E)),
    Learning("Lernen", "note", Color(0xFF5E7E70)),
    Training("Training", "calendar", Color(0xFF9A6A52)),
    Reflection("Reflexion", "note", Color(0xFF7B748C)),
    Work("Arbeit", "database", Color(0xFF54748D)),
}

private val templateCategories = listOf(
    TemplateCategory.All,
    TemplateCategory.Everyday,
    TemplateCategory.School,
    TemplateCategory.Projects,
    TemplateCategory.Planning,
    TemplateCategory.Learning,
    TemplateCategory.Training,
    TemplateCategory.Reflection,
    TemplateCategory.Work,
)

private val templateBrowserItems = listOf(
    TemplateBrowserItem(
        template = PageTemplate.Empty,
        primaryCategory = TemplateCategory.Everyday,
        categories = setOf(TemplateCategory.Everyday, TemplateCategory.Reflection),
        summary = "Ein freier Startpunkt für Gedanken, Listen oder eine neue Seite ohne Vorgabe.",
        hint = "Schnell loslegen",
        intent = "Für Momente, in denen du noch keine feste Struktur brauchst, aber direkt schreiben und später formen möchtest.",
        prepared = listOf("Leerer Schreibbereich", "Ruhiger Seiteneinstieg", "Platz für eigene Blöcke"),
        chips = listOf("Notizen", "Freiraum"),
        previewStyle = TemplatePreviewStyle.Blank,
        searchTerms = listOf("leer", "start", "blank"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.Note,
        primaryCategory = TemplateCategory.Reflection,
        categories = setOf(TemplateCategory.Everyday, TemplateCategory.Reflection),
        summary = "Eine kompakte Seite für schnelle Gedanken, Beobachtungen und nächste Ideen.",
        hint = "Gedanken festhalten",
        intent = "Für kurze Notizen, die später wachsen dürfen, ohne dass du vorher eine große Struktur wählen musst.",
        prepared = listOf("Notizbereich für den Einstieg", "Platz für Details", "Abschnitt für nächste Schritte"),
        chips = listOf("Notizen", "Reflexion"),
        previewStyle = TemplatePreviewStyle.Note,
        searchTerms = listOf("journal", "gedanken", "notiz"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.Tasks,
        primaryCategory = TemplateCategory.Everyday,
        categories = setOf(TemplateCategory.Everyday, TemplateCategory.Planning),
        summary = "Eine klare To-do-Struktur für heute, diese Woche und später.",
        hint = "Für klare To-dos",
        intent = "Für kleine Aufgabenlisten, die schnell scanbar bleiben und nicht sofort eine Datenbank brauchen.",
        prepared = listOf("Bereiche für heute und später", "To-dos als echte Checkboxen", "Platz für kurze Notizen"),
        chips = listOf("Aufgaben", "Planung"),
        previewStyle = TemplatePreviewStyle.Tasks,
        searchTerms = listOf("todo", "to-do", "liste", "aufgaben"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.Project,
        primaryCategory = TemplateCategory.Projects,
        categories = setOf(TemplateCategory.Projects, TemplateCategory.Work),
        summary = "Eine Übersicht für Ziel, nächsten Schritt, Aufgaben und offene Punkte.",
        hint = "Für laufende Vorhaben",
        intent = "Für Projekte, bei denen du zuerst Orientierung brauchst: Was ist das Ziel, was ist offen, was passiert als Nächstes?",
        prepared = listOf("Zielbereich", "Nächster sinnvoller Schritt", "Aufgaben und offene Fragen"),
        chips = listOf("Ziele", "Aufgaben", "Fortschritt"),
        previewStyle = TemplatePreviewStyle.Project,
        searchTerms = listOf("projekt", "ziel", "milestone"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.Weekly,
        primaryCategory = TemplateCategory.Planning,
        categories = setOf(TemplateCategory.Planning, TemplateCategory.Everyday),
        summary = "Fokus, Termine und Aufgaben für eine übersichtliche Woche.",
        hint = "Für deine Woche",
        intent = "Für Wochen, in denen du Prioritäten, Termine und kleine Aufgaben an einem ruhigen Ort sammeln möchtest.",
        prepared = listOf("Fokusbereich", "Tagesstruktur", "To-dos und Rückblick"),
        chips = listOf("Termine", "Aufgaben", "Reflexion"),
        previewStyle = TemplatePreviewStyle.Weekly,
        searchTerms = listOf("woche", "weekly", "kalender", "planung"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.HabitTracker,
        primaryCategory = TemplateCategory.Training,
        categories = setOf(TemplateCategory.Training, TemplateCategory.Everyday, TemplateCategory.Reflection),
        summary = "Gewohnheiten für eine Woche klar verfolgen, ohne daraus ein schweres System zu machen.",
        hint = "Check-ins im Blick",
        intent = "Für Wochen, in denen du wenige wichtige Routinen sichtbar machen und am Ende kurz auswerten möchtest.",
        prepared = listOf("Wochenfokus", "Wiederkehrende Check-ins", "Kurzer Rückblick auf die Woche"),
        chips = listOf("Gewohnheiten", "Woche", "Reflexion"),
        previewStyle = TemplatePreviewStyle.Habit,
        searchTerms = listOf("habit", "tracker", "gewohnheit", "routine", "check-in"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.ProjectPlan,
        primaryCategory = TemplateCategory.Projects,
        categories = setOf(TemplateCategory.Projects, TemplateCategory.Work),
        summary = "Ein kompakter Rahmen für Ziel, Schritte, Entscheidungen und Fortschritt.",
        hint = "Für mehrere Schritte",
        intent = "Für Projekte mit mehreren Etappen, bei denen Aufgaben, Entscheidungen und Meilensteine zusammen sichtbar bleiben sollen.",
        prepared = listOf("Projektziel", "Meilensteine", "Entscheidungen und nächste Schritte"),
        chips = listOf("Ziele", "Fortschritt", "Notizen"),
        previewStyle = TemplatePreviewStyle.Project,
        searchTerms = listOf("projektplan", "roadmap", "meilensteine"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.TaskDatabase,
        primaryCategory = TemplateCategory.Planning,
        categories = setOf(TemplateCategory.Planning, TemplateCategory.Work),
        summary = "Aufgaben mit Status, Priorität und einer ruhigen Board-Ansicht.",
        hint = "Mit Status und Board",
        intent = "Für wiederkehrende oder umfangreichere Aufgaben, die du sortieren, gruppieren und später weiterführen möchtest.",
        prepared = listOf("Aufgaben-Datenbank", "Status und Priorität", "Mobile Board-Ansicht"),
        chips = listOf("Aufgaben", "Fortschritt", "Datenbank"),
        previewStyle = TemplatePreviewStyle.Database,
        searchTerms = listOf("kanban", "board", "datenbank", "task"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.LearningPlan,
        primaryCategory = TemplateCategory.Learning,
        categories = setOf(TemplateCategory.Learning, TemplateCategory.School),
        summary = "Thema, Lernziele, Material und Wiederholung in einer klaren Struktur.",
        hint = "Für konzentriertes Lernen",
        intent = "Für Lernphasen, in denen Ziele, Material und Wiederholung nicht in losen Notizen verschwinden sollen.",
        prepared = listOf("Lernziel und Thema", "Materialliste", "Wiederholung und nächster Lernschritt"),
        chips = listOf("Ziele", "Lernen", "Notizen"),
        previewStyle = TemplatePreviewStyle.Learning,
        searchTerms = listOf("schule", "lernen", "lernplan", "studium"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.TrainingLog,
        primaryCategory = TemplateCategory.Training,
        categories = setOf(TemplateCategory.Training, TemplateCategory.Reflection),
        summary = "Trainingseinheit, Belastung, Gefühl und nächste Idee sauber festhalten.",
        hint = "Einheiten nachvollziehen",
        intent = "Für Trainingstage, bei denen du nicht nur Zahlen, sondern auch Gefühl und Entwicklung dokumentieren möchtest.",
        prepared = listOf("Einheit und Belastung", "Notizen zum Gefühl", "Nächste Trainingsidee"),
        chips = listOf("Training", "Fortschritt", "Reflexion"),
        previewStyle = TemplatePreviewStyle.Training,
        searchTerms = listOf("lauf", "sport", "training", "log"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.Journal,
        primaryCategory = TemplateCategory.Reflection,
        categories = setOf(TemplateCategory.Reflection, TemplateCategory.Everyday),
        summary = "Ein ruhiger Rahmen, um den Tag zu sortieren und morgen klarer weiterzumachen.",
        hint = "Für den Tagesabschluss",
        intent = "Für kurze Tagesreflexionen ohne Pathos: festhalten, was beschäftigt, was gut lief und was du mitnehmen möchtest.",
        prepared = listOf("Offene Reflexionsfragen", "Rückblick auf gute und schwierige Momente", "Ausblick auf morgen"),
        chips = listOf("Reflexion", "Notizen", "Morgen"),
        previewStyle = TemplatePreviewStyle.Journal,
        searchTerms = listOf("journal", "tagebuch", "reflexion", "tagesreflexion"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.MeetingNote,
        primaryCategory = TemplateCategory.Work,
        categories = setOf(TemplateCategory.Work),
        summary = "Agenda, Entscheidungen und nächste Schritte an einem Ort.",
        hint = "Entscheidungen sichern",
        intent = "Für Gespräche, bei denen du schnell erfassen willst, worum es ging, was entschieden wurde und wer als Nächstes handelt.",
        prepared = listOf("Agenda", "Entscheidungen", "Nächste Schritte"),
        chips = listOf("Arbeit", "Notizen", "Aufgaben"),
        previewStyle = TemplatePreviewStyle.Meeting,
        searchTerms = listOf("meeting", "agenda", "entscheidungen"),
    ),
    TemplateBrowserItem(
        template = PageTemplate.CustomDatabase,
        primaryCategory = TemplateCategory.Work,
        categories = setOf(TemplateCategory.Work, TemplateCategory.Projects),
        summary = "Eine freie Sammlung mit Eigenschaften, Ansichten und eigenen Einträgen.",
        hint = "Eigene Sammlung",
        intent = "Für Listen oder Sammlungen, die mehr Struktur als eine Seite brauchen, aber noch kein festes Schema haben.",
        prepared = listOf("Freie Datenbank", "Eigenschaften und Ansichten", "Startpunkt für eigene Einträge"),
        chips = listOf("Datenbank", "Notizen", "Struktur"),
        previewStyle = TemplatePreviewStyle.Database,
        searchTerms = listOf("sammlung", "datenbank", "liste"),
    ),
)

private fun templateCountFor(category: TemplateCategory): Int =
    if (category == TemplateCategory.All) {
        templateBrowserItems.size
    } else {
        templateBrowserItems.count { category in it.categories }
    }

@Composable
private fun RenameSheet(
    page: Page,
    onRename: (Page, String) -> Unit,
) {
    var title by remember(page.id) { mutableStateOf(page.title) }
    Column(
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "Seite umbenennen",
            style = MaterialTheme.typography.titleLarge,
            color = WorkspaceColors.TextPrimary,
            fontWeight = FontWeight.Bold,
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { onRename(page, title) }) {
                Text("Speichern")
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun MoveSheet(
    page: Page,
    pages: List<Page>,
    onMove: (Page, String?) -> Unit,
) {
    val targets = pages.filter { it.id != page.id }
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Verschieben nach",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.titleLarge,
            color = WorkspaceColors.TextPrimary,
            fontWeight = FontWeight.Bold,
        )
        SheetGroup {
            SheetActionRow(
                icon = WorkspaceIcons.Private,
                label = "Privat",
                onClick = { onMove(page, null) },
            )
            targets.forEach { target ->
                ThinDivider()
                SheetActionRow(
                    icon = WorkspaceIcons.page(target.icon),
                    label = target.title,
                    onClick = { onMove(page, target.id) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

private fun templateIcon(template: PageTemplate): String = when (template) {
    PageTemplate.Empty -> "page"
    PageTemplate.Note -> "note"
    PageTemplate.Tasks -> "tasks"
    PageTemplate.Project, PageTemplate.ProjectPlan -> "project"
    PageTemplate.Weekly, PageTemplate.HabitTracker, PageTemplate.TrainingLog -> "calendar"
    PageTemplate.TaskDatabase -> "tasks"
    PageTemplate.LearningPlan, PageTemplate.Journal, PageTemplate.MeetingNote -> "note"
    PageTemplate.CustomDatabase -> "database"
}

internal enum class HomeTab {
    Home,
    Ai,
    Activity,
}

private sealed interface HomeSheet {
    data class PageActions(val page: Page) : HomeSheet
    data class Templates(val parentPageId: String?) : HomeSheet
    data class Rename(val page: Page) : HomeSheet
    data class Move(val page: Page) : HomeSheet
    data class ConfirmDelete(val page: Page) : HomeSheet
}
