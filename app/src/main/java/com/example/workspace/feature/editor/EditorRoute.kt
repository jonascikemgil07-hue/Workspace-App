package com.example.workspace.feature.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.workspace.core.designsystem.PageIcon
import com.example.workspace.core.designsystem.SheetActionRow
import com.example.workspace.core.designsystem.SheetGroup
import com.example.workspace.core.designsystem.SheetHandle
import com.example.workspace.core.designsystem.LocalReduceMotion
import com.example.workspace.core.designsystem.TemplateVisual
import com.example.workspace.core.designsystem.ThinDivider
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.WorkspaceDimens
import com.example.workspace.core.designsystem.WorkspaceEmptyState
import com.example.workspace.core.designsystem.WorkspaceIcons
import com.example.workspace.core.designsystem.WorkspaceStatusBanner
import com.example.workspace.core.designsystem.templateVisualForIcon
import com.example.workspace.core.model.AiActionType
import com.example.workspace.core.model.AiChangeProposal
import com.example.workspace.core.model.Block
import com.example.workspace.core.model.BlockType
import com.example.workspace.core.model.DatabaseItemDetail
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.DatabasePagePanel
import com.example.workspace.core.model.DatabasePropertyType
import com.example.workspace.core.model.PropertyValue
import com.example.workspace.core.model.displayName
import com.example.workspace.core.model.slashHint
import com.example.workspace.data.AiRepository
import com.example.workspace.data.BackupRepository
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.launch

@Composable
fun EditorRoute(
    pageId: String,
    repository: WorkspaceRepository,
    aiRepository: AiRepository,
    backupRepository: BackupRepository,
    onBack: () -> Unit,
    onOpenDatabase: (String, String?) -> Unit = { _, _ -> },
    onOpenPage: (String) -> Unit = {},
    onOpenWorkspaceAi: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val viewModel: EditorViewModel = viewModel(
        key = "editor-$pageId",
        factory = EditorViewModel.Factory(pageId, repository, aiRepository),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var exportStatus by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            exportStatus = runCatching {
                val markdown = backupRepository.exportPageMarkdown(pageId)
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(markdown.toByteArray(Charsets.UTF_8))
                } ?: error("Die Datei konnte nicht geöffnet werden.")
                "Deine Seite wurde exportiert."
            }.getOrElse { error ->
                error.message ?: "Der Export hat nicht geklappt. Versuch es noch einmal."
            }
        }
    }

    LaunchedEffect(pageId) {
        viewModel.markOpened()
    }

    EditorScreen(
        state = state,
        onBack = onBack,
        onTitleChange = viewModel::updateTitle,
        onAddBlockAfter = { afterBlockId, type ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.addBlockAfter(afterBlockId, type)
        },
        onBlockContentChange = viewModel::updateBlockContent,
        onBlockCheckedChange = { blockId, checked ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.updateBlockChecked(blockId, checked)
        },
        onReplaceBlockType = viewModel::replaceBlockType,
        onBlockDelete = { blockId ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.deleteBlock(blockId)
        },
        onBlockDuplicate = viewModel::duplicateBlock,
        onBlockMove = viewModel::moveBlock,
        onPropertyValueChange = viewModel::updatePropertyValue,
        onPropertyCheckedChange = viewModel::updatePropertyChecked,
        onDuplicatePage = { viewModel.duplicatePage(onOpenPage) },
        onToggleFavorite = viewModel::toggleFavorite,
        onDeletePage = { viewModel.deletePage(onBack) },
        onAiPageAction = viewModel::requestAiPageAction,
        onOpenWorkspaceAi = { onOpenWorkspaceAi(pageId) },
        onAiBlockAction = viewModel::requestAiBlockAction,
        onAiProposalApply = viewModel::applyAiProposal,
        onAiProposalDismiss = viewModel::dismissAiProposal,
        onAiProposalEdit = viewModel::updateAiProposalContent,
        onUndo = viewModel::undo,
        onRedo = viewModel::redo,
        onClearAiError = viewModel::clearAiError,
        onQuickAddTask = { title ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.quickAddTask(title)
        },
        onTaskCheckedChange = { itemId, checked ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            viewModel.toggleTaskChecked(itemId, checked)
        },
        onTaskCycleStatus = viewModel::cycleTaskStatus,
        onTaskCyclePriority = viewModel::cycleTaskPriority,
        onOpenDatabase = onOpenDatabase,
        onOpenPage = onOpenPage,
        exportStatus = exportStatus,
        onClearExportStatus = { exportStatus = null },
        onExportPage = {
            val fileName = "${state.page?.title?.ifBlank { "seite" } ?: "seite"}.md"
                .replace(Regex("""[\\/:*?"<>|]"""), "-")
            exportLauncher.launch(fileName)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorScreen(
    state: EditorUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onAddBlockAfter: (String?, BlockType) -> Unit,
    onBlockContentChange: (String, String) -> Unit,
    onBlockCheckedChange: (String, Boolean) -> Unit,
    onReplaceBlockType: (String, BlockType) -> Unit,
    onBlockDelete: (String) -> Unit,
    onBlockDuplicate: (String) -> Unit,
    onBlockMove: (String, Int) -> Unit,
    onPropertyValueChange: (String, String, String) -> Unit,
    onPropertyCheckedChange: (String, String, Boolean) -> Unit,
    onDuplicatePage: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeletePage: () -> Unit,
    onAiPageAction: (AiActionType) -> Unit,
    onOpenWorkspaceAi: () -> Unit,
    onAiBlockAction: (String, AiActionType) -> Unit,
    onAiProposalApply: () -> Unit,
    onAiProposalDismiss: () -> Unit,
    onAiProposalEdit: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClearAiError: () -> Unit,
    onQuickAddTask: (String) -> Unit,
    onTaskCheckedChange: (String, Boolean) -> Unit,
    onTaskCycleStatus: (String) -> Unit,
    onTaskCyclePriority: (String) -> Unit,
    onOpenDatabase: (String, String?) -> Unit,
    onOpenPage: (String) -> Unit,
    exportStatus: String?,
    onClearExportStatus: () -> Unit,
    onExportPage: () -> Unit,
) {
    var showPageMenu by remember { mutableStateOf(false) }
    var focusedBlockId by remember { mutableStateOf<String?>(null) }
    var actionBlock by remember { mutableStateOf<Block?>(null) }
    var typeBlock by remember { mutableStateOf<Block?>(null) }
    var showInsertBlockSheet by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var slashBlockId by remember { mutableStateOf<String?>(null) }
    val density = LocalDensity.current
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var toolbarExpanded by remember { mutableStateOf(true) }
    val editorBottomSpacer = when {
        imeVisible && toolbarExpanded -> 300.dp
        imeVisible -> 240.dp
        else -> 118.dp
    }

    LaunchedEffect(imeVisible) {
        toolbarExpanded = !imeVisible
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceColors.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top)),
        ) {
            EditorTopBar(
                title = state.breadcrumb.joinToString(" / "),
                showSaveStatus = state.page != null,
                saving = state.isSaving,
                onBack = onBack,
                onMore = { showPageMenu = true },
            )
            val templateVisual = templateVisualForIcon(state.page?.icon)
            // Auto-Fokus für die Schnelle Notiz: der erste leere Absatz bekommt den Cursor,
            // damit die Vorlage direkt zum Schreiben einlädt (nur einmal pro Öffnen).
            val autoFocusRequester = remember(state.page?.id) { FocusRequester() }
            var autoFocusConsumed by remember(state.page?.id) { mutableStateOf(false) }
            val autoFocusBlockId = remember(state.page?.icon, state.blocks, autoFocusConsumed) {
                if (!autoFocusConsumed && state.page?.icon == "quicknote") {
                    state.blocks.firstOrNull { it.type == BlockType.Paragraph && it.content.isBlank() }?.id
                } else {
                    null
                }
            }
            val layout = templateLayoutFor(state.page?.icon)
            val weeklyZones = remember(state.blocks, layout) {
                if (layout == TemplateLayout.Weekly) parseWeeklyZones(state.blocks) else emptyList()
            }
            val specializedWorkspace = remember(state.blocks, layout) {
                when (layout) {
                    TemplateLayout.Project, TemplateLayout.Learning, TemplateLayout.Training -> parseSpecializedWorkspace(state.blocks)
                    else -> SpecializedWorkspace(emptyList(), emptyList())
                }
            }
            // Einheitliche Content-Änderung inkl. Slash-Menü-Auslösung – von allen Layouts genutzt.
            val onContentChangeWithSlash: (String, String) -> Unit = { blockId, content ->
                onBlockContentChange(blockId, content)
                slashBlockId = if (content.trim() == "/") blockId else null
            }
            val onSlashSelect: (String, BlockType) -> Unit = { blockId, type ->
                onReplaceBlockType(blockId, type)
                slashBlockId = null
            }
            // Nummerierte Listen zählen innerhalb ihres zusammenhängenden Laufs, nicht nach der
            // globalen Blockposition – sonst startet eine Liste je nach Vorlage bei "3.".
            val numberOrdinals = remember(state.blocks) {
                val ordinals = HashMap<String, Int>()
                var run = 0
                state.blocks.forEach { candidate ->
                    if (candidate.type == BlockType.NumberedList) {
                        run += 1
                        ordinals[candidate.id] = run
                    } else {
                        run = 0
                    }
                }
                ordinals
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentPadding = PaddingValues(
                    top = 2.dp,
                    bottom = 0.dp,
                ),
            ) {
                if (templateVisual != null) {
                    item(key = "template-header", contentType = "template-header") {
                        TemplateHeader(
                            visual = templateVisual,
                            captionOverride = templateHeaderCaption(state.page?.icon, templateVisual.caption),
                        )
                    }
                }
                item {
                    EditableTitle(
                        title = state.page?.title.orEmpty(),
                        onTitleChange = onTitleChange,
                    )
                }
                state.databaseItem?.let { detail ->
                    item {
                        DatabasePropertiesPanel(
                            detail = detail,
                            onValueChange = onPropertyValueChange,
                            onCheckedChange = onPropertyCheckedChange,
                        )
                    }
                }
                if (layout == TemplateLayout.TaskDatabase) {
                    state.databasePanel?.let { panel ->
                        item(key = "task-database-panel", contentType = "database-panel") {
                            DatabasePanel(
                                panel = panel,
                                onQuickAdd = onQuickAddTask,
                                onOpenItem = onOpenPage,
                                onCheckedChange = onTaskCheckedChange,
                                onCycleStatus = onTaskCycleStatus,
                                onCyclePriority = onTaskCyclePriority,
                                onOpenView = { view -> onOpenDatabase(panel.database.id, view) },
                            )
                        }
                    }
                }
                if (state.blocks.isEmpty()) {
                    if (state.databasePanel == null) {
                        item {
                            EmptyEditorState(onAddBlock = { onAddBlockAfter(null, it) })
                        }
                    }
                } else when (layout) {
                    TemplateLayout.Note -> {
                        val accent = templateVisual?.accent ?: WorkspaceColors.Accent
                        val hero = state.blocks.first()
                        val tail = state.blocks.drop(1)
                        val nextStep = tail.firstOrNull { it.type == BlockType.Todo }
                        val later = tail.firstOrNull { it.type == BlockType.Paragraph || it.type == BlockType.Toggle }
                        item(key = "note-hero", contentType = "note-hero") {
                            NoteHeroCapture(
                                block = hero,
                                focused = focusedBlockId == hero.id,
                                onFocused = { focusedBlockId = hero.id },
                                onContentChange = onContentChangeWithSlash,
                                onShowActions = { actionBlock = hero },
                                accent = accent,
                                autoFocusRequester = if (hero.id == autoFocusBlockId) autoFocusRequester else null,
                                onAutoFocused = { autoFocusConsumed = true },
                                canMoveToNextStep = nextStep != null && nextStep.content.isBlank(),
                                canMoveToLater = later != null && (later.content.isBlank() || later.content == "Später ansehen"),
                                onMoveToNextStep = { content ->
                                    nextStep?.let { onContentChangeWithSlash(it.id, content) }
                                },
                                onMoveToLater = { content ->
                                    later?.let { onContentChangeWithSlash(it.id, content) }
                                },
                            )
                        }
                        if (slashBlockId == hero.id) {
                            item(key = "note-hero-slash") {
                                SlashMenu(onSelect = { onSlashSelect(hero.id, it) })
                            }
                        }
                        if (tail.isNotEmpty()) {
                            item(key = "note-tail", contentType = "note-tail") {
                                NoteTailCard(
                                    blocks = tail,
                                    focusedBlockId = focusedBlockId,
                                    onFocused = { focusedBlockId = it },
                                    onContentChange = onContentChangeWithSlash,
                                    onCheckedChange = onBlockCheckedChange,
                                    onShowActions = { actionBlock = it },
                                    onShowTypeMenu = { typeBlock = it },
                                    accent = accent,
                                    slashBlockId = slashBlockId,
                                    onSlashSelect = onSlashSelect,
                                )
                            }
                        }
                    }
                    TemplateLayout.Weekly -> {
                        val accent = templateVisual?.accent ?: WorkspaceColors.Accent
                        item(key = "weekly-overview", contentType = "weekly-overview") {
                            WeeklyOverviewCard(blocks = state.blocks, accent = accent)
                        }
                        items(weeklyZones, key = { it.key }, contentType = { "weekly-zone" }) { zone ->
                            WeeklyZoneCard(
                                zone = zone,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onCheckedChange = onBlockCheckedChange,
                                onShowActions = { actionBlock = it },
                                onShowTypeMenu = { typeBlock = it },
                                accent = accent,
                                numberOrdinals = numberOrdinals,
                                slashBlockId = slashBlockId,
                                onSlashSelect = onSlashSelect,
                                onAddBlock = onAddBlockAfter,
                            )
                        }
                    }
                    TemplateLayout.TaskDatabase -> {
                        val visibleBlocks = state.blocks.filterNot { block ->
                            block.type == BlockType.Callout && block.content.startsWith("Erfasse Aufgaben mit Status")
                        }
                        itemsIndexed(
                            items = visibleBlocks,
                            key = { _, block -> block.id },
                            contentType = { _, block -> block.type },
                        ) { index, block ->
                            Column {
                                BlockRow(
                                    index = index,
                                    block = block,
                                    focused = focusedBlockId == block.id,
                                    onFocused = { focusedBlockId = block.id },
                                    onContentChange = onContentChangeWithSlash,
                                    onCheckedChange = onBlockCheckedChange,
                                    onShowTypeMenu = { typeBlock = block },
                                    onShowActions = { actionBlock = block },
                                    accent = templateVisual?.accent,
                                )
                                if (slashBlockId == block.id) {
                                    SlashMenu(onSelect = { onSlashSelect(block.id, it) })
                                }
                            }
                        }
                    }
                    TemplateLayout.Project -> {
                        val accent = templateVisual?.accent ?: WorkspaceAccent.Amber
                        item(key = "project-command-center", contentType = "project-command-center") {
                            ProjectCommandCenter(
                                lead = specializedWorkspace.lead,
                                allBlocks = state.blocks,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onShowActions = { actionBlock = it },
                                accent = accent,
                            )
                        }
                        items(specializedWorkspace.sections, key = { it.key }, contentType = { "project-section" }) { section ->
                            SpecializedSectionCard(
                                section = section,
                                kind = SpecializedSectionKind.Project,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onCheckedChange = onBlockCheckedChange,
                                onShowActions = { actionBlock = it },
                                onShowTypeMenu = { typeBlock = it },
                                onAddBlock = onAddBlockAfter,
                                accent = accent,
                            )
                        }
                    }
                    TemplateLayout.Learning -> {
                        val accent = templateVisual?.accent ?: WorkspaceAccent.Violet
                        item(key = "learning-overview", contentType = "learning-overview") {
                            LearningOverview(
                                lead = specializedWorkspace.lead,
                                allBlocks = state.blocks,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onShowActions = { actionBlock = it },
                                accent = accent,
                            )
                        }
                        items(specializedWorkspace.sections, key = { it.key }, contentType = { "learning-section" }) { section ->
                            SpecializedSectionCard(
                                section = section,
                                kind = SpecializedSectionKind.Learning,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onCheckedChange = onBlockCheckedChange,
                                onShowActions = { actionBlock = it },
                                onShowTypeMenu = { typeBlock = it },
                                onAddBlock = onAddBlockAfter,
                                accent = accent,
                            )
                        }
                    }
                    TemplateLayout.Training -> {
                        val accent = templateVisual?.accent ?: WorkspaceAccent.Terracotta
                        item(key = "training-capture", contentType = "training-capture") {
                            TrainingCaptureCard(
                                lead = specializedWorkspace.lead,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onShowActions = { actionBlock = it },
                                accent = accent,
                            )
                        }
                        items(specializedWorkspace.sections, key = { it.key }, contentType = { "training-section" }) { section ->
                            SpecializedSectionCard(
                                section = section,
                                kind = SpecializedSectionKind.Training,
                                focusedBlockId = focusedBlockId,
                                onFocused = { focusedBlockId = it },
                                onContentChange = onContentChangeWithSlash,
                                onCheckedChange = onBlockCheckedChange,
                                onShowActions = { actionBlock = it },
                                onShowTypeMenu = { typeBlock = it },
                                onAddBlock = onAddBlockAfter,
                                accent = accent,
                            )
                        }
                    }
                    TemplateLayout.Default -> {
                        itemsIndexed(
                            items = state.blocks,
                            key = { _, block -> block.id },
                            contentType = { _, block -> block.type },
                        ) { index, block ->
                            Column {
                                BlockRow(
                                    index = index,
                                    block = block,
                                    focused = focusedBlockId == block.id,
                                    onFocused = { focusedBlockId = block.id },
                                    onContentChange = onContentChangeWithSlash,
                                    onCheckedChange = onBlockCheckedChange,
                                    onShowTypeMenu = { typeBlock = block },
                                    onShowActions = { actionBlock = block },
                                    accent = templateVisual?.accent,
                                    numberOrdinal = numberOrdinals[block.id] ?: (index + 1),
                                    autoFocusRequester = if (block.id == autoFocusBlockId) autoFocusRequester else null,
                                    onAutoFocused = { autoFocusConsumed = true },
                                )
                                if (slashBlockId == block.id) {
                                    SlashMenu(
                                        onSelect = { type ->
                                            onReplaceBlockType(block.id, type)
                                            slashBlockId = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                if (layout != TemplateLayout.TaskDatabase) state.databasePanel?.let { panel ->
                    item(key = "database-panel", contentType = "database-panel") {
                        DatabasePanel(
                            panel = panel,
                            onQuickAdd = onQuickAddTask,
                            onOpenItem = onOpenPage,
                            onCheckedChange = onTaskCheckedChange,
                            onCycleStatus = onTaskCycleStatus,
                            onCyclePriority = onTaskCyclePriority,
                            onOpenView = { view -> onOpenDatabase(panel.database.id, view) },
                        )
                    }
                }
                item(key = "editor-scroll-bottom-spacer") {
                    Spacer(
                        modifier = Modifier.height(editorBottomSpacer),
                    )
                }
            }
        }
        if (state.isAiWorking || state.aiError != null) {
            WorkspaceStatusBanner(
                text = if (state.isAiWorking) "KI bereitet eine Vorschau vor …" else state.aiError.orEmpty(),
                isError = state.aiError != null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 96.dp)
                    .clickable(onClick = onClearAiError),
            )
        }
        if (exportStatus != null) {
            WorkspaceStatusBanner(
                text = exportStatus.orEmpty(),
                isError = exportStatus.orEmpty().contains("nicht", ignoreCase = true) ||
                    exportStatus.orEmpty().contains("fehl", ignoreCase = true),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 96.dp)
                    .clickable(onClick = onClearExportStatus),
            )
        }
        EditorToolbar(
            modifier = Modifier
                .align(if (toolbarExpanded) Alignment.BottomCenter else Alignment.BottomEnd)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 18.dp, vertical = if (imeVisible) 6.dp else 9.dp),
            expanded = toolbarExpanded,
            keyboardVisible = imeVisible,
            onToggleExpanded = { toolbarExpanded = !toolbarExpanded },
            onAddBlock = { type -> onAddBlockAfter(focusedBlockId, type) },
            onMoreBlocks = { showInsertBlockSheet = true },
        )
    }

    if (showInsertBlockSheet) {
        ModalBottomSheet(
            onDismissRequest = { showInsertBlockSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle() },
        ) {
            InsertBlockSheet(
                onSelect = { type ->
                    showInsertBlockSheet = false
                    onAddBlockAfter(focusedBlockId, type)
                },
            )
        }
    }

    if (showPageMenu) {
        ModalBottomSheet(
            onDismissRequest = { showPageMenu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Aktionen",
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                SheetGroup {
                    SheetActionRow(WorkspaceIcons.Ai, "Mit Workspace-KI weiterarbeiten") {
                        showPageMenu = false
                        onOpenWorkspaceAi()
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Ai, "KI: Seite zusammenfassen") {
                        showPageMenu = false
                        onAiPageAction(AiActionType.Summarize)
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Ai, "KI: Projektstruktur erstellen") {
                        showPageMenu = false
                        onAiPageAction(AiActionType.ProjectStructure)
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Back, "Rückgängig") {
                        showPageMenu = false
                        onUndo()
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Chevron, "Wiederholen") {
                        showPageMenu = false
                        onRedo()
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Text, "Als Markdown exportieren") {
                        showPageMenu = false
                        onExportPage()
                    }
                    ThinDivider()
                    SheetActionRow(
                        if (state.isFavorite) WorkspaceIcons.Star else WorkspaceIcons.StarBorder,
                        if (state.isFavorite) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen",
                    ) {
                        showPageMenu = false
                        onToggleFavorite()
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Copy, "Duplizieren") {
                        showPageMenu = false
                        onDuplicatePage()
                    }
                    ThinDivider()
                    SheetActionRow(WorkspaceIcons.Delete, "Löschen", destructive = true) {
                        showPageMenu = false
                        showDeleteConfirmation = true
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    actionBlock?.let { block ->
        ModalBottomSheet(
            onDismissRequest = { actionBlock = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle() },
        ) {
            BlockActionsSheet(
                block = block,
                onType = {
                    actionBlock = null
                    typeBlock = block
                },
                onAiAction = { action ->
                    actionBlock = null
                    onAiBlockAction(block.id, action)
                },
                onDuplicate = {
                    actionBlock = null
                    onBlockDuplicate(block.id)
                },
                onMoveUp = {
                    actionBlock = null
                    onBlockMove(block.id, -1)
                },
                onMoveDown = {
                    actionBlock = null
                    onBlockMove(block.id, 1)
                },
                onDelete = {
                    actionBlock = null
                    onBlockDelete(block.id)
                },
            )
        }
    }

    typeBlock?.let { block ->
        ModalBottomSheet(
            onDismissRequest = { typeBlock = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle() },
        ) {
            BlockTypeSheet(
                selected = block.type,
                onSelect = { type ->
                    typeBlock = null
                    onReplaceBlockType(block.id, type)
                },
            )
        }
    }

    state.aiProposal?.let { proposal ->
        ModalBottomSheet(
            onDismissRequest = onAiProposalDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle() },
        ) {
            AiProposalSheet(
                proposal = proposal,
                onEdit = onAiProposalEdit,
                onApply = onAiProposalApply,
                onDismiss = onAiProposalDismiss,
            )
        }
    }

    if (showDeleteConfirmation) {
        DeletePageDialog(
            pageTitle = state.page?.title.orEmpty().ifBlank { "Unbenannte Seite" },
            onDismiss = { showDeleteConfirmation = false },
            onConfirm = {
                showDeleteConfirmation = false
                onDeletePage()
            },
        )
    }
}

@Composable
private fun AiProposalSheet(
    proposal: AiChangeProposal,
    onEdit: (String) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    var localContent by remember(proposal.targetBlockId, proposal.actionType) {
        mutableStateOf(proposal.proposedContent)
    }
    var editing by remember(proposal.targetBlockId, proposal.actionType) { mutableStateOf(false) }
    LaunchedEffect(proposal.proposedContent) {
        if (proposal.proposedContent != localContent) localContent = proposal.proposedContent
    }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = proposal.actionType.label,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        SheetGroup {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Original", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = proposal.originalContent.ifBlank { "Leerer Inhalt" }.take(700),
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
                ThinDivider()
                Text("Vorschau", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                BasicTextField(
                    value = localContent,
                    onValueChange = {
                        localContent = it
                        onEdit(it)
                    },
                    enabled = editing,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary),
                    cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
                    modifier = Modifier.fillMaxWidth(),
                )
                ThinDivider()
                Text(
                    text = proposal.explanation,
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        SheetGroup {
            SheetActionRow(WorkspaceIcons.Check, "Übernehmen", onClick = onApply)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Edit, if (editing) "Bearbeitung aktiv" else "Bearbeiten") {
                editing = true
            }
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Close, "Verwerfen", destructive = true, onClick = onDismiss)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun EditorTopBar(
    title: String,
    showSaveStatus: Boolean,
    saving: Boolean,
    onBack: () -> Unit,
    onMore: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(WorkspaceDimens.topBarHeight)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(WorkspaceIcons.Back, contentDescription = "Zurück", tint = WorkspaceColors.TextPrimary)
        }
        Surface(
            modifier = Modifier.weight(1f),
            shape = CircleShape,
            color = WorkspaceColors.SurfaceMuted,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(WorkspaceIcons.Private, contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showSaveStatus) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (saving) WorkspaceIcons.More else WorkspaceIcons.Check,
                        contentDescription = if (saving) "Änderungen werden gespeichert" else "Lokal gespeichert",
                        tint = if (saving) WorkspaceColors.TextTertiary else WorkspaceAccent.Teal,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        IconButton(onClick = onMore, modifier = Modifier.size(48.dp)) {
            Icon(WorkspaceIcons.More, contentDescription = "Mehr", tint = WorkspaceColors.TextPrimary)
        }
    }
}

@Composable
private fun EditableTitle(
    title: String,
    onTitleChange: (String) -> Unit,
) {
    var localTitle by remember { mutableStateOf(title) }
    LaunchedEffect(title) {
        if (title != localTitle) localTitle = title
    }
    BasicTextField(
        value = localTitle,
        onValueChange = {
            localTitle = it
            onTitleChange(it)
        },
        textStyle = MaterialTheme.typography.displayLarge.copy(
            color = WorkspaceColors.TextPrimary,
            fontWeight = FontWeight.Bold,
        ),
        cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        decorationBox = { innerTextField ->
            if (localTitle.isBlank()) {
                Text(
                    text = "Titel",
                    color = WorkspaceColors.TextTertiary,
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            innerTextField()
        },
    )
}

@Composable
private fun DatabasePropertiesPanel(
    detail: DatabaseItemDetail,
    onValueChange: (String, String, String) -> Unit,
    onCheckedChange: (String, String, Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = detail.databaseName,
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.titleMedium,
        )
        detail.properties.forEach { property ->
            PropertyRow(
                itemId = detail.item.id,
                property = property,
                onValueChange = onValueChange,
                onCheckedChange = onCheckedChange,
            )
        }
        ThinDivider(modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun PropertyRow(
    itemId: String,
    property: PropertyValue,
    onValueChange: (String, String, String) -> Unit,
    onCheckedChange: (String, String, Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = property.propertyName,
            modifier = Modifier.width(78.dp),
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        when (property.propertyType) {
            DatabasePropertyType.Status -> OptionPills(
                modifier = Modifier.weight(1f),
                value = property.value.orEmpty(),
                options = WorkspaceRepository.statusOptions,
                onSelect = { onValueChange(itemId, property.propertyId, it) },
            )
            DatabasePropertyType.Priority -> OptionPills(
                modifier = Modifier.weight(1f),
                value = property.value.orEmpty(),
                options = WorkspaceRepository.priorityOptions,
                onSelect = { onValueChange(itemId, property.propertyId, it) },
            )
            DatabasePropertyType.Checkbox -> Icon(
                imageVector = if (property.checked) WorkspaceIcons.Checkbox else WorkspaceIcons.CheckboxEmpty,
                contentDescription = property.propertyName,
                tint = WorkspaceColors.TextSecondary,
                modifier = Modifier
                    .size(23.dp)
                    .clickable { onCheckedChange(itemId, property.propertyId, !property.checked) },
            )
            DatabasePropertyType.Tags -> EditablePropertyText(property, itemId, onValueChange, hint = "Tags", modifier = Modifier.weight(1f))
            DatabasePropertyType.Date -> EditablePropertyText(property, itemId, onValueChange, hint = "Datum", modifier = Modifier.weight(1f))
            DatabasePropertyType.Number -> EditablePropertyText(property, itemId, onValueChange, hint = "Zahl", modifier = Modifier.weight(1f))
            DatabasePropertyType.Text -> EditablePropertyText(property, itemId, onValueChange, hint = "Notiz", modifier = Modifier.weight(1f))
            DatabasePropertyType.Url -> EditablePropertyText(property, itemId, onValueChange, hint = "URL", modifier = Modifier.weight(1f))
            DatabasePropertyType.Title,
            DatabasePropertyType.CreatedAt,
            DatabasePropertyType.UpdatedAt -> Text(
                text = property.value.orEmpty(),
                color = WorkspaceColors.TextTertiary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun OptionPills(
    modifier: Modifier = Modifier,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            Surface(
                shape = CircleShape,
                color = if (option == value) WorkspaceColors.SurfacePressed else WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
                onClick = { onSelect(option) },
            ) {
                Text(
                    text = option,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun EditablePropertyText(
    property: PropertyValue,
    itemId: String,
    onValueChange: (String, String, String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
) {
    var localValue by remember(property.propertyId, property.value) { mutableStateOf(property.value.orEmpty()) }
    BasicTextField(
        value = localValue,
        onValueChange = {
            localValue = it
            onValueChange(itemId, property.propertyId, it)
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = WorkspaceColors.TextPrimary),
        cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            if (localValue.isBlank()) {
                Text(hint, color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.bodyMedium)
            }
            inner()
        },
    )
}

@Composable
private fun EmptyEditorState(onAddBlock: (BlockType) -> Unit) {
    WorkspaceEmptyState(
        icon = WorkspaceIcons.Text,
        title = "Diese Seite wartet auf deine Ideen",
        body = "Beginne mit einem Absatz. Weitere Blöcke findest du jederzeit in der Leiste unten.",
        accent = WorkspaceAccent.Blue,
        actionLabel = "Ersten Absatz anlegen",
        onAction = { onAddBlock(BlockType.Paragraph) },
    )
}

@Composable
private fun DeletePageDialog(
    pageTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Seite in den Papierkorb?",
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "„$pageTitle“ bleibt dort erhalten und kann später wiederhergestellt werden.",
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = WorkspaceColors.Surface,
                        border = BorderStroke(1.dp, WorkspaceColors.Divider),
                        onClick = onDismiss,
                    ) {
                        Text(
                            text = "Abbrechen",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            color = WorkspaceColors.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = WorkspaceColors.Destructive,
                        onClick = onConfirm,
                    ) {
                        Text(
                            text = "Löschen",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kompaktes Kopf-/Cover-Band für Vorlagenseiten. Eine ruhige Akzent-Wash-Fläche mit Icon-Kachel,
 * Kategorielabel und kurzer funktionaler Bildunterschrift gibt jeder Vorlage sofort eine eigene
 * Identität – der Akzent liegt nur mit niedriger Deckkraft über der Fläche, damit Light und Dark
 * gleichermaßen ruhig bleiben. Nur für erkannte Vorlagen; neutrale Seiten bleiben schlicht.
 */
@Composable
private fun TemplateHeader(visual: TemplateVisual, captionOverride: String? = null) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = WorkspaceDimens.pageHorizontalPadding,
                end = WorkspaceDimens.pageHorizontalPadding,
                top = 6.dp,
                bottom = 2.dp,
            ),
        shape = RoundedCornerShape(16.dp),
        color = visual.accent.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.16f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(visual.accent.copy(alpha = 0.18f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = WorkspaceIcons.page(visual.icon),
                    contentDescription = null,
                    tint = visual.accent,
                    modifier = Modifier.size(21.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = visual.label,
                    color = visual.accent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = captionOverride ?: visual.caption,
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/**
 * Echte Zeitkontexte für die Vorlagen-Header: die Wochenplanung zeigt die aktuelle Kalenderwoche
 * mit Datumsspanne, die schnelle Notiz das heutige Datum. Keine erfundenen Werte – nur die Uhr.
 */
private fun templateHeaderCaption(icon: String?, base: String): String = when (icon) {
    "weekplan" -> {
        val monday = java.time.LocalDate.now()
            .with(java.time.temporal.TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
        val sunday = monday.plusDays(6)
        val week = monday.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())
        val fmt = java.time.format.DateTimeFormatter.ofPattern("d. MMM", java.util.Locale.GERMAN)
        "KW $week · ${monday.format(fmt)} – ${sunday.format(fmt)}"
    }
    "quicknote" -> {
        val fmt = java.time.format.DateTimeFormatter.ofPattern("EEEE, d. MMMM", java.util.Locale.GERMAN)
        java.time.LocalDate.now().format(fmt)
    }
    else -> base
}

/**
 * Echtes, funktionsfähiges Aufgaben-Panel für Seiten, die eine Datenbank tragen.
 * Bietet Schnell-Erfassung, Zugriff auf die vorhandenen Ansichten und eine kompakte,
 * direkt bedienbare Aufgabenliste – kein Fake-Dashboard, sondern die reale Datenbanklogik.
 */
@Composable
private fun DatabasePanel(
    panel: DatabasePagePanel,
    onQuickAdd: (String) -> Unit,
    onOpenItem: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onCycleStatus: (String) -> Unit,
    onCyclePriority: (String) -> Unit,
    onOpenView: (String) -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(TaskPanelFilter.All) }
    var sort by remember { mutableStateOf(TaskPanelSort.Relevance) }
    val items = panel.items
    val openCount = items.count { !it.checked }
    val doneCount = items.size - openCount
    val filtered = remember(items, filter, sort) {
        val base = when (filter) {
            TaskPanelFilter.All -> items
            TaskPanelFilter.Open -> items.filter { !it.checked }
            TaskPanelFilter.Important -> items.filter { !it.checked && it.priority == "Hoch" }
            TaskPanelFilter.Done -> items.filter { it.checked }
        }
        when (sort) {
            TaskPanelSort.Relevance -> base.sortedWith(
                compareBy<DatabaseItemSummary> { it.checked }
                    .thenByDescending { taskPriorityWeight(it.priority) }
                    .thenByDescending { it.updatedAt },
            )
            TaskPanelSort.Updated -> base.sortedByDescending { it.updatedAt }
        }
    }
    val visibleItems = filtered.take(6)
    val submit = {
        val text = draft.trim()
        if (text.isNotBlank()) {
            onQuickAdd(text)
            draft = ""
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = panel.database.name,
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(WorkspaceIcons.Add, contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(20.dp))
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary),
                    cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 12.dp),
                    decorationBox = { inner ->
                        if (draft.isBlank()) {
                            Text("Aufgabe schnell erfassen", color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.bodyLarge)
                        }
                        inner()
                    },
                )
                if (draft.isNotBlank()) {
                    IconButton(onClick = { submit() }, modifier = Modifier.size(40.dp)) {
                        Icon(WorkspaceIcons.Check, contentDescription = "Aufgabe hinzufügen", tint = WorkspaceColors.TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskFilterChip("Alle", items.size, filter == TaskPanelFilter.All) { filter = TaskPanelFilter.All }
            TaskFilterChip("Offen", openCount, filter == TaskPanelFilter.Open) { filter = TaskPanelFilter.Open }
            TaskFilterChip("Wichtig", items.count { !it.checked && it.priority == "Hoch" }, filter == TaskPanelFilter.Important) { filter = TaskPanelFilter.Important }
            TaskFilterChip("Erledigt", doneCount, filter == TaskPanelFilter.Done) { filter = TaskPanelFilter.Done }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskSortChip(sort = sort) {
                sort = if (sort == TaskPanelSort.Relevance) TaskPanelSort.Updated else TaskPanelSort.Relevance
            }
            DatabaseViewChip(label = "Liste") { onOpenView("List") }
            DatabaseViewChip(label = "Tabelle") { onOpenView("Table") }
            DatabaseViewChip(label = "Board") { onOpenView("Kanban") }
        }

        if (items.isEmpty()) {
            TaskPanelEmpty("Noch keine Aufgabe. Erfasse oben deine erste – oder öffne Board bzw. Tabelle für mehr Überblick.")
        } else if (visibleItems.isEmpty()) {
            TaskPanelEmpty(
                when (filter) {
                    TaskPanelFilter.Done -> "Noch nichts erledigt. Hake Aufgaben ab, sobald sie fertig sind."
                    TaskPanelFilter.Open -> "Keine offenen Aufgaben – alles erledigt."
                    TaskPanelFilter.Important -> "Keine offenen Aufgaben mit hoher Priorität."
                    else -> "Keine Aufgaben in dieser Ansicht."
                },
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
            ) {
                Column {
                    visibleItems.forEachIndexed { index, item ->
                        if (index > 0) ThinDivider()
                        DatabasePanelItemRow(
                            item = item,
                            onOpenItem = onOpenItem,
                            onCheckedChange = onCheckedChange,
                            onCycleStatus = onCycleStatus,
                            onCyclePriority = onCyclePriority,
                        )
                    }
                }
            }
            if (filtered.size > visibleItems.size) {
                Text(
                    text = "Alle ${filtered.size} Aufgaben öffnen",
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenView("List") }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private enum class TaskPanelFilter { All, Open, Important, Done }

private enum class TaskPanelSort { Relevance, Updated }

private fun taskPriorityWeight(priority: String?): Int = when (priority) {
    "Hoch" -> 3
    "Mittel" -> 2
    "Niedrig" -> 1
    else -> 0
}

/** Status-Filter mit echtem Zähler; schaltet die kompakte Aufgabenliste um (echte Interaktion). */
@Composable
private fun TaskFilterChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (selected) WorkspaceColors.SurfacePressed else WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                color = if (selected) WorkspaceColors.TextPrimary else WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(text = "$count", color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun TaskSortChip(
    sort: TaskPanelSort,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(WorkspaceIcons.Expand, contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(15.dp))
            Text(
                text = if (sort == TaskPanelSort.Relevance) "Priorität" else "Zuletzt geändert",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun TaskPanelEmpty(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(14.dp),
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun DatabasePanelItemRow(
    item: DatabaseItemSummary,
    onOpenItem: (String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onCycleStatus: (String) -> Unit,
    onCyclePriority: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenItem(item.pageId) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(modifier = Modifier.clickable { onCheckedChange(item.id, !item.checked) }) {
            AnimatedCheckIcon(
                checked = item.checked,
                contentDescription = if (item.checked) "Als offen markieren" else "Als erledigt markieren",
                tint = WorkspaceColors.TextSecondary,
                size = 20.dp,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = item.title,
                color = if (item.checked) WorkspaceColors.TextSecondary else WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TaskMetaChip(
                    label = item.status ?: "Nicht begonnen",
                    tint = WorkspaceColors.TextSecondary,
                    onClick = { onCycleStatus(item.id) },
                )
                TaskMetaChip(
                    label = item.priority ?: "Mittel",
                    tint = when (item.priority) {
                        "Hoch" -> WorkspaceColors.Destructive
                        "Mittel" -> WorkspaceColors.Accent
                        else -> WorkspaceColors.TextSecondary
                    },
                    onClick = { onCyclePriority(item.id) },
                )
            }
        }
        Icon(WorkspaceIcons.Chevron, contentDescription = "Aufgabe öffnen", tint = WorkspaceColors.TextTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun TaskMetaChip(
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f)),
        onClick = onClick,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            color = tint,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DatabaseViewChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(WorkspaceIcons.Chevron, contentDescription = null, tint = WorkspaceColors.TextTertiary, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun BlockRow(
    index: Int,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onShowTypeMenu: () -> Unit,
    onShowActions: () -> Unit,
    accent: Color? = null,
    numberOrdinal: Int = index + 1,
    horizontalPadding: Dp = WorkspaceDimens.pageHorizontalPadding,
    todoPlaceholder: String = "To-do",
    textPlaceholder: String? = null,
    autoFocusRequester: FocusRequester? = null,
    onAutoFocused: () -> Unit = {},
) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onContentChange(block.id, uri.toString())
    }
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = horizontalPadding, vertical = 1.dp)
    when (block.type) {
        BlockType.Divider -> DividerBlock(block = block, focused = focused, onFocused = onFocused, onShowActions = onShowActions)
        BlockType.Todo -> TodoBlock(rowModifier, block, focused, onFocused, onContentChange, onCheckedChange, onShowActions, placeholder = todoPlaceholder)
        BlockType.Image -> ImageBlock(rowModifier, block, focused, onFocused, onShowActions, onPickImage = { launcher.launch("image/*") })
        BlockType.Callout -> CalloutBlock(rowModifier, block, focused, onFocused, onContentChange, onShowActions, accent = accent)
        BlockType.Quote -> QuoteBlock(rowModifier, block, focused, onFocused, onContentChange, onShowActions)
        BlockType.Code -> TextBlock(
            modifier = rowModifier,
            block = block,
            prefix = null,
            style = MaterialTheme.typography.bodyLarge.copy(
                color = WorkspaceColors.TextPrimary,
                fontFamily = FontFamily.Monospace,
            ),
            placeholder = "Code",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = onShowTypeMenu,
            onShowActions = onShowActions,
            framed = true,
        )
        BlockType.Toggle -> ToggleBlock(rowModifier, block, focused, onFocused, onContentChange, onShowActions)
        BlockType.ChildPage -> ChildPageBlock(rowModifier, block, focused, onFocused, onContentChange, onShowActions)
        BlockType.BulletList -> TextBlock(rowModifier, block, null, bodyStyle(), textPlaceholder ?: "Listenpunkt", focused, onFocused, onContentChange, onShowTypeMenu, onShowActions, leadingText = "•")
        BlockType.NumberedList -> TextBlock(rowModifier, block, null, bodyStyle(), textPlaceholder ?: "Listeneintrag", focused, onFocused, onContentChange, onShowTypeMenu, onShowActions, leadingText = "$numberOrdinal.")
        BlockType.Heading1 -> TextBlock(rowModifier, block, null, MaterialTheme.typography.headlineLarge.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.Bold), "Überschrift 1", focused, onFocused, onContentChange, onShowTypeMenu, onShowActions)
        BlockType.Heading2 -> TextBlock(rowModifier, block, null, MaterialTheme.typography.titleLarge.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.Bold), "Überschrift 2", focused, onFocused, onContentChange, onShowTypeMenu, onShowActions, sectionAccent = accent)
        BlockType.Heading3 -> TextBlock(rowModifier, block, null, MaterialTheme.typography.titleMedium.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.Bold), "Überschrift 3", focused, onFocused, onContentChange, onShowTypeMenu, onShowActions, sectionAccent = accent)
        BlockType.Paragraph -> TextBlock(rowModifier, block, null, bodyStyle(), textPlaceholder ?: if (focused) "Tippe / für Blöcke" else "Absatz", focused, onFocused, onContentChange, onShowTypeMenu, onShowActions, autoFocusRequester = autoFocusRequester, onAutoFocused = onAutoFocused)
    }
}

@Composable
private fun bodyStyle() = MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary)

// ---------------------------------------------------------------------------------------------
// Vorlagen-spezifische Layouts
//
// Die spezialisierten Vorlagen bekommen je ein eigenes Editor-Layout, das an ihrem
// eindeutigen Icon-Key erkannt wird. Alle Layouts umschließen ausschließlich die vorhandenen,
// editierbaren Block-Composables (TextBlock/TodoBlock/ToggleBlock/BlockRow) – es entsteht kein
// zweiter Datenpfad, jeder Block bleibt ein echter, speicherbarer Block.
// ---------------------------------------------------------------------------------------------

private enum class TemplateLayout { Note, Weekly, TaskDatabase, Project, Learning, Training, Default }

private fun templateLayoutFor(icon: String?): TemplateLayout = when (icon) {
    "quicknote" -> TemplateLayout.Note
    "weekplan" -> TemplateLayout.Weekly
    "taskdb" -> TemplateLayout.TaskDatabase
    "projectspace" -> TemplateLayout.Project
    "learningplan" -> TemplateLayout.Learning
    "traininglog" -> TemplateLayout.Training
    else -> TemplateLayout.Default
}

private data class SpecializedSection(
    val key: String,
    val heading: Block,
    val body: List<Block>,
)

private data class SpecializedWorkspace(
    val lead: List<Block>,
    val sections: List<SpecializedSection>,
)

private enum class SpecializedSectionKind { Project, Learning, Training }

private fun parseSpecializedWorkspace(blocks: List<Block>): SpecializedWorkspace {
    val lead = mutableListOf<Block>()
    val sections = mutableListOf<SpecializedSection>()
    var heading: Block? = null
    val body = mutableListOf<Block>()

    fun flush() {
        heading?.let { sections += SpecializedSection(it.id, it, body.toList()) }
        heading = null
        body.clear()
    }

    blocks.forEach { block ->
        if (block.type in weeklyHeadingTypes) {
            flush()
            heading = block
        } else if (heading == null) {
            lead += block
        } else {
            body += block
        }
    }
    flush()
    return SpecializedWorkspace(lead = lead, sections = sections)
}

@Composable
private fun TemplateEditableField(
    block: Block,
    label: String,
    placeholder: String,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
    accent: Color,
    prominent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) { if (block.content != localContent) localContent = block.content }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = accent,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.weight(1f))
            if (focused) BlockMoreButton(onShowActions)
        }
        BasicTextField(
            value = localContent,
            onValueChange = { localContent = it; onContentChange(block.id, it) },
            textStyle = if (prominent) {
                MaterialTheme.typography.titleLarge.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary)
            },
            cursorBrush = SolidColor(accent),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocused() },
            decorationBox = { inner ->
                if (localContent.isBlank()) {
                    Text(
                        text = placeholder,
                        color = WorkspaceColors.TextTertiary,
                        style = if (prominent) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                    )
                }
                inner()
            },
        )
    }
}

@Composable
private fun ChoiceStrip(
    values: List<String>,
    selected: String,
    accent: Color,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        values.forEach { value ->
            val active = selected.equals(value, ignoreCase = true)
            Surface(
                shape = CircleShape,
                color = if (active) accent.copy(alpha = 0.18f) else WorkspaceColors.Surface,
                border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.55f) else WorkspaceColors.Divider),
                onClick = { onSelect(value) },
            ) {
                Text(
                    text = value,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    color = if (active) accent else WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun RealProgress(
    completed: Int,
    total: Int,
    accent: Color,
    emptyText: String,
) {
    val progress = if (total == 0) 0f else completed.toFloat() / total
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (total == 0) emptyText else "$completed von $total erledigt",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.weight(1f))
            if (total > 0) {
                Text(
                    text = "${(progress * 100).toInt()} %",
                    color = accent,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(WorkspaceColors.SurfacePressed, CircleShape),
        ) {
            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(5.dp)
                        .background(accent, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun ProjectCommandCenter(
    lead: List<Block>,
    allBlocks: List<Block>,
    focusedBlockId: String?,
    onFocused: (String) -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: (Block) -> Unit,
    accent: Color,
) {
    val goal = lead.getOrNull(0)
    val status = lead.getOrNull(1)
    val nextStep = lead.getOrNull(2)
    val tasks = allBlocks.filter { it.type == BlockType.Todo && it.content.isNotBlank() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Projektlage", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Ziel, Fortschritt und nächster Schritt auf einen Blick", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(WorkspaceIcons.page("projectspace"), contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
            }
            RealProgress(tasks.count { it.checked }, tasks.size, accent, "Noch keine Aufgaben oder Meilensteine")
            status?.let { block ->
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Status", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    ChoiceStrip(
                        values = listOf("In Planung", "Aktiv", "Wartet", "Abgeschlossen"),
                        selected = block.content,
                        accent = accent,
                        onSelect = { onContentChange(block.id, it) },
                    )
                }
            }
            goal?.let { block ->
                Surface(shape = RoundedCornerShape(14.dp), color = accent.copy(alpha = 0.11f)) {
                    Box(Modifier.padding(13.dp)) {
                        TemplateEditableField(
                            block = block,
                            label = "Zielbild",
                            placeholder = "Was soll durch dieses Projekt anders oder besser sein?",
                            focused = focusedBlockId == block.id,
                            onFocused = { onFocused(block.id) },
                            onContentChange = onContentChange,
                            onShowActions = { onShowActions(block) },
                            accent = accent,
                            prominent = true,
                        )
                    }
                }
            }
            nextStep?.let { block ->
                TemplateEditableField(
                    block = block,
                    label = "Nächster konkreter Schritt",
                    placeholder = "Was bewegt das Projekt als Nächstes sichtbar voran?",
                    focused = focusedBlockId == block.id,
                    onFocused = { onFocused(block.id) },
                    onContentChange = onContentChange,
                    onShowActions = { onShowActions(block) },
                    accent = accent,
                    prominent = true,
                )
            }
        }
    }
}

@Composable
private fun LearningOverview(
    lead: List<Block>,
    allBlocks: List<Block>,
    focusedBlockId: String?,
    onFocused: (String) -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: (Block) -> Unit,
    accent: Color,
) {
    val goal = lead.getOrNull(0)
    val focus = lead.getOrNull(1)
    val deadline = lead.getOrNull(2)
    val units = allBlocks.filter { it.type == BlockType.Todo && it.content.isNotBlank() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(shape = RoundedCornerShape(18.dp), color = accent.copy(alpha = 0.12f), border = BorderStroke(1.dp, accent.copy(alpha = 0.26f))) {
            Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Dein Lernziel", color = accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("Lernstand", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                goal?.let { block ->
                    TemplateEditableField(
                        block = block,
                        label = "Was möchtest du können?",
                        placeholder = "Ein klares, überprüfbares Lernziel",
                        focused = focusedBlockId == block.id,
                        onFocused = { onFocused(block.id) },
                        onContentChange = onContentChange,
                        onShowActions = { onShowActions(block) },
                        accent = accent,
                        prominent = true,
                    )
                }
                RealProgress(units.count { it.checked }, units.size, accent, "Noch keine Lerneinheiten geplant")
            }
        }
        Surface(shape = RoundedCornerShape(16.dp), color = WorkspaceColors.Surface, border = BorderStroke(1.dp, WorkspaceColors.Divider)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                focus?.let { block ->
                    TemplateEditableField(
                        block = block,
                        label = "Fokus der nächsten Sitzung",
                        placeholder = "Welche kleine Einheit ist jetzt sinnvoll?",
                        focused = focusedBlockId == block.id,
                        onFocused = { onFocused(block.id) },
                        onContentChange = onContentChange,
                        onShowActions = { onShowActions(block) },
                        accent = accent,
                        prominent = true,
                    )
                }
                deadline?.let { block ->
                    TemplateEditableField(
                        block = block,
                        label = "Prüfung oder Zieltermin",
                        placeholder = "Datum oder Zeitraum ergänzen",
                        focused = focusedBlockId == block.id,
                        onFocused = { onFocused(block.id) },
                        onContentChange = onContentChange,
                        onShowActions = { onShowActions(block) },
                        accent = accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainingMetricField(
    block: Block,
    label: String,
    placeholder: String,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    accent: Color,
    numeric: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var value by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) { if (block.content != value) value = block.content }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        BasicTextField(
            value = value,
            onValueChange = { value = it; onContentChange(block.id, it) },
            textStyle = MaterialTheme.typography.titleMedium.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(accent),
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal) else KeyboardOptions.Default,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocused() },
            decorationBox = { inner ->
                if (value.isBlank()) Text(placeholder, color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.titleMedium)
                inner()
            },
        )
        if (focused) Box(Modifier.fillMaxWidth().height(2.dp).background(accent, CircleShape))
    }
}

@Composable
private fun TrainingCaptureCard(
    lead: List<Block>,
    focusedBlockId: String?,
    onFocused: (String) -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: (Block) -> Unit,
    accent: Color,
) {
    val type = lead.getOrNull(0)
    val date = lead.getOrNull(1)
    val duration = lead.getOrNull(2)
    val distance = lead.getOrNull(3)
    val effort = lead.getOrNull(4)
    val completedFields = listOfNotNull(type, date, duration, distance, effort).count { it.content.isNotBlank() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Einheit erfassen", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("$completedFields von 5 Angaben ausgefüllt", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(WorkspaceIcons.page("traininglog"), contentDescription = null, tint = accent, modifier = Modifier.size(25.dp))
            }
            type?.let { block ->
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Trainingstyp", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    ChoiceStrip(
                        values = listOf("Laufen", "Kraft", "Rad", "Mobilität", "Sonstiges"),
                        selected = block.content,
                        accent = accent,
                        onSelect = { onContentChange(block.id, it) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                date?.let { TrainingMetricField(it, "Datum", "TT.MM.", focusedBlockId == it.id, { onFocused(it.id) }, onContentChange, accent, modifier = Modifier.weight(1f)) }
                duration?.let { TrainingMetricField(it, "Dauer", "Minuten", focusedBlockId == it.id, { onFocused(it.id) }, onContentChange, accent, numeric = true, modifier = Modifier.weight(1f)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                distance?.let { TrainingMetricField(it, "Distanz", "km / Sätze", focusedBlockId == it.id, { onFocused(it.id) }, onContentChange, accent, numeric = true, modifier = Modifier.weight(1f)) }
                Box(Modifier.weight(1f))
            }
            effort?.let { block ->
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Belastung", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.weight(1f))
                        if (focusedBlockId == block.id) BlockMoreButton { onShowActions(block) }
                    }
                    ChoiceStrip(
                        values = listOf("Locker", "Moderat", "Hart", "Sehr hart"),
                        selected = block.content,
                        accent = accent,
                        onSelect = { onContentChange(block.id, it) },
                    )
                }
            }
        }
    }
}

private fun specializedAddType(section: SpecializedSection, kind: SpecializedSectionKind): BlockType {
    val title = section.heading.content.lowercase()
    return when (kind) {
        SpecializedSectionKind.Project -> when {
            "aufgabe" in title || "meilenstein" in title -> BlockType.Todo
            "notiz" in title -> BlockType.Paragraph
            else -> BlockType.BulletList
        }
        SpecializedSectionKind.Learning -> when {
            "einheit" in title || "wiederhol" in title -> BlockType.Todo
            "notiz" in title -> BlockType.Paragraph
            else -> BlockType.BulletList
        }
        SpecializedSectionKind.Training -> when {
            "nächste" in title -> BlockType.Todo
            "angefühlt" in title -> BlockType.Paragraph
            else -> BlockType.BulletList
        }
    }
}

private fun specializedPlaceholder(section: SpecializedSection, kind: SpecializedSectionKind): String {
    val title = section.heading.content.lowercase()
    return when (kind) {
        SpecializedSectionKind.Project -> when {
            "meilenstein" in title -> "Greifbares Zwischenergebnis"
            "blocker" in title -> "Was hält das Projekt gerade auf?"
            "entscheidung" in title -> "Entscheidung und kurzer Grund"
            "notiz" in title -> "Kontext, Änderung oder Gedanke"
            else -> "Konkrete Projektaufgabe"
        }
        SpecializedSectionKind.Learning -> when {
            "wiederhol" in title -> "Wiederholung einplanen"
            "frage" in title -> "Was ist noch unklar?"
            "material" in title -> "Quelle, Buch, Link oder Arbeitsblatt"
            "notiz" in title -> "Erkenntnis oder hilfreiches Beispiel"
            else -> "Kleine, abschließbare Lerneinheit"
        }
        SpecializedSectionKind.Training -> when {
            "angefühlt" in title -> "Körper, Energie und Fokus"
            "lief gut" in title -> "Was möchtest du beibehalten?"
            "beschwer" in title -> "Besonderheit oder Beschwerde festhalten"
            else -> "Nächste Einheit oder Anpassung"
        }
    }
}

@Composable
private fun SpecializedSectionCard(
    section: SpecializedSection,
    kind: SpecializedSectionKind,
    focusedBlockId: String?,
    onFocused: (String) -> Unit,
    onContentChange: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onShowActions: (Block) -> Unit,
    onShowTypeMenu: (Block) -> Unit,
    onAddBlock: (String?, BlockType) -> Unit,
    accent: Color,
) {
    var expanded by rememberSaveable(section.key) { mutableStateOf(true) }
    val addType = specializedAddType(section, kind)
    val addAfter = section.body.lastOrNull()?.id ?: section.heading.id
    val emptyText = when (kind) {
        SpecializedSectionKind.Project -> "Hier ist noch Platz für den nächsten Projektbaustein."
        SpecializedSectionKind.Learning -> "Noch nichts eingetragen. Plane eine kleine, klare Einheit."
        SpecializedSectionKind.Training -> "Nach der Einheit kannst du hier kurz ergänzen, was wichtig war."
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(if (kind == SpecializedSectionKind.Training) 14.dp else 16.dp),
        color = if (kind == SpecializedSectionKind.Training) WorkspaceColors.SurfaceMuted else WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(if (kind == SpecializedSectionKind.Learning) 8.dp else 4.dp)
                        .background(accent.copy(alpha = 0.85f), CircleShape),
                )
                Spacer(Modifier.width(9.dp))
                TemplateEditableField(
                    block = section.heading,
                    label = when (kind) {
                        SpecializedSectionKind.Project -> "PROJEKTBEREICH"
                        SpecializedSectionKind.Learning -> "LERNBEREICH"
                        SpecializedSectionKind.Training -> "NACH DER EINHEIT"
                    },
                    placeholder = "Bereich benennen",
                    focused = focusedBlockId == section.heading.id,
                    onFocused = { onFocused(section.heading.id) },
                    onContentChange = onContentChange,
                    onShowActions = { onShowActions(section.heading) },
                    accent = accent,
                    prominent = true,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onAddBlock(addAfter, addType) }, modifier = Modifier.size(40.dp)) {
                    Icon(WorkspaceIcons.Add, contentDescription = "Eintrag hinzufügen", tint = accent, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        if (expanded) WorkspaceIcons.Expand else WorkspaceIcons.Chevron,
                        contentDescription = if (expanded) "Bereich einklappen" else "Bereich ausklappen",
                        tint = WorkspaceColors.TextSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            val content: @Composable () -> Unit = {
                Column {
                    if (section.body.isEmpty()) {
                        Text(
                            text = emptyText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            color = WorkspaceColors.TextTertiary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    if (kind == SpecializedSectionKind.Training && section.heading.content.contains("angefühlt", ignoreCase = true)) {
                        section.body.firstOrNull()?.let { feeling ->
                            ChoiceStrip(
                                values = listOf("Leicht", "Stabil", "Müde", "Schwer"),
                                selected = feeling.content,
                                accent = accent,
                                onSelect = { onContentChange(feeling.id, it) },
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                    }
                    section.body.forEachIndexed { index, block ->
                        BlockRow(
                            index = index,
                            block = block,
                            focused = focusedBlockId == block.id,
                            onFocused = { onFocused(block.id) },
                            onContentChange = onContentChange,
                            onCheckedChange = onCheckedChange,
                            onShowTypeMenu = { onShowTypeMenu(block) },
                            onShowActions = { onShowActions(block) },
                            accent = accent,
                            horizontalPadding = 8.dp,
                            todoPlaceholder = specializedPlaceholder(section, kind),
                            textPlaceholder = specializedPlaceholder(section, kind),
                        )
                    }
                }
            }
            if (LocalReduceMotion.current) {
                if (expanded) content()
            } else {
                Crossfade(targetState = expanded, animationSpec = tween(140), label = "specialized-${section.key}") { visible ->
                    if (visible) content() else Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

/**
 * Schnelle Notiz – Hero-Schreibbereich. Ein großer, sofort fokussierter Eingabebereich dominiert
 * die Seite und lädt direkt zum Festhalten ein. Bleibt der erste, ganz normale Absatz-Block.
 */
@Composable
private fun NoteHeroCapture(
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
    accent: Color,
    autoFocusRequester: FocusRequester?,
    onAutoFocused: () -> Unit,
    canMoveToNextStep: Boolean,
    canMoveToLater: Boolean,
    onMoveToNextStep: (String) -> Unit,
    onMoveToLater: (String) -> Unit,
) {
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) { if (block.content != localContent) localContent = block.content }
    if (autoFocusRequester != null) {
        LaunchedEffect(autoFocusRequester) {
            runCatching { autoFocusRequester.requestFocus() }
            onAutoFocused()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BasicTextField(
                value = localContent,
                onValueChange = { localContent = it; onContentChange(block.id, it) },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = WorkspaceColors.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .weight(1f)
                    .then(if (autoFocusRequester != null) Modifier.focusRequester(autoFocusRequester) else Modifier)
                    .onFocusChanged { if (it.isFocused) onFocused() },
                decorationBox = { inner ->
                    if (localContent.isBlank()) {
                        Text(
                            text = "Was möchtest du festhalten?",
                            color = WorkspaceColors.TextTertiary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    inner()
                },
            )
            if (focused) BlockMoreButton(onShowActions)
        }
        if (localContent.isNotBlank() && (canMoveToNextStep || canMoveToLater)) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (canMoveToNextStep) {
                    NoteCaptureAction("Als Aufgabe", WorkspaceIcons.Checkbox, accent) {
                        onMoveToNextStep(localContent.trim())
                    }
                }
                if (canMoveToLater) {
                    NoteCaptureAction("Für später", WorkspaceIcons.Inbox, accent) {
                        onMoveToLater(localContent.trim())
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteCaptureAction(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.22f)),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(label, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Schnelle Notiz – ruhige, kompakte Struktur unter dem Hero (nächster Schritt + „Später ansehen").
 * Bewusst zurückhaltend, damit der aktuelle Gedanke im Hero der wichtigste Inhalt bleibt.
 */
@Composable
private fun NoteTailCard(
    blocks: List<Block>,
    focusedBlockId: String?,
    onFocused: (String) -> Unit,
    onContentChange: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onShowActions: (Block) -> Unit,
    onShowTypeMenu: (Block) -> Unit,
    accent: Color,
    slashBlockId: String?,
    onSlashSelect: (String, BlockType) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)) {
            blocks.forEachIndexed { index, b ->
                if (index > 0) ThinDivider(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                Text(
                    text = if (b.type == BlockType.Todo) "Nächster Schritt" else "Später",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (b.type == BlockType.Paragraph || b.type == BlockType.Toggle) {
                    TextBlock(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                        block = b,
                        prefix = null,
                        style = bodyStyle(),
                        placeholder = "Gedanke für später",
                        focused = focusedBlockId == b.id,
                        onFocused = { onFocused(b.id) },
                        onContentChange = onContentChange,
                        onShowTypeMenu = { onShowTypeMenu(b) },
                        onShowActions = { onShowActions(b) },
                    )
                } else {
                    BlockRow(
                        index = 0,
                        block = b,
                        focused = focusedBlockId == b.id,
                        onFocused = { onFocused(b.id) },
                        onContentChange = onContentChange,
                        onCheckedChange = onCheckedChange,
                        onShowTypeMenu = { onShowTypeMenu(b) },
                        onShowActions = { onShowActions(b) },
                        accent = accent,
                        horizontalPadding = 10.dp,
                        todoPlaceholder = "Nächsten Schritt festhalten",
                    )
                }
                if (slashBlockId == b.id) {
                    SlashMenu(onSelect = { onSlashSelect(b.id, it) })
                }
            }
        }
    }
}

private val weeklyHeadingTypes = setOf(BlockType.Heading1, BlockType.Heading2, BlockType.Heading3)

private enum class WeeklyZoneKind { Focus, Priorities, Appointments, Tasks, Reflection, Generic }

private data class WeeklyZone(
    val key: String,
    val kind: WeeklyZoneKind,
    val heading: Block?,
    val body: List<Block>,
)

private fun classifyWeeklyZone(body: List<Block>): WeeklyZoneKind = when {
    body.any { it.type == BlockType.Toggle } -> WeeklyZoneKind.Reflection
    body.any { it.type == BlockType.Todo } -> WeeklyZoneKind.Tasks
    body.any { it.type == BlockType.NumberedList } -> WeeklyZoneKind.Priorities
    body.any { it.type == BlockType.BulletList } -> WeeklyZoneKind.Appointments
    else -> WeeklyZoneKind.Generic
}

/**
 * Zerlegt die flache Blockliste einer Wochenplanung in eigenständige Zonen: ein führender Callout
 * wird zur Fokus-Zone, jede Überschrift startet eine neue Zone mit ihrem Körper. Robust gegenüber
 * Nutzer-Edits (Umbenennen, Ergänzen, Löschen) – Dividers werden übersprungen, da die Karten selbst
 * trennen. Jeder Block bleibt erhalten und editierbar.
 */
private fun parseWeeklyZones(blocks: List<Block>): List<WeeklyZone> {
    var focus: Block? = null
    val leadBody = mutableListOf<Block>()
    val zones = mutableListOf<WeeklyZone>()
    var currentHeading: Block? = null
    val currentBody = mutableListOf<Block>()
    var seenHeading = false

    fun flush() {
        if (currentHeading != null || currentBody.isNotEmpty()) {
            val body = currentBody.toList()
            zones += WeeklyZone(
                key = currentHeading?.id ?: "zone-${zones.size}",
                kind = if (currentHeading?.content?.contains("Rückblick", ignoreCase = true) == true) {
                    WeeklyZoneKind.Reflection
                } else {
                    classifyWeeklyZone(body)
                },
                heading = currentHeading,
                body = body,
            )
        }
        currentHeading = null
        currentBody.clear()
    }

    blocks.forEach { b ->
        when {
            b.type == BlockType.Divider -> Unit
            b.type in weeklyHeadingTypes -> { flush(); currentHeading = b; seenHeading = true }
            !seenHeading && b.type == BlockType.Callout && focus == null -> focus = b
            !seenHeading -> leadBody += b
            else -> currentBody += b
        }
    }
    flush()

    val result = mutableListOf<WeeklyZone>()
    focus?.let { result += WeeklyZone("focus", WeeklyZoneKind.Focus, null, listOf(it)) }
    if (leadBody.isNotEmpty()) result += WeeklyZone("lead", WeeklyZoneKind.Generic, null, leadBody.toList())
    result += zones
    return result
}

@Composable
private fun WeeklyOverviewCard(
    blocks: List<Block>,
    accent: Color,
) {
    val tasks = blocks.filter { it.type == BlockType.Todo }
    val completed = tasks.count { it.checked }
    val progress = if (tasks.isEmpty()) 0f else completed.toFloat() / tasks.size
    val appointments = blocks.count { it.type == BlockType.BulletList && it.content.isNotBlank() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Diese Woche", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (tasks.isEmpty()) "Noch keine Aufgaben" else "$completed von ${tasks.size} Aufgaben erledigt",
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (appointments > 0) {
                    Text(
                        text = "$appointments Termine",
                        color = accent,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(WorkspaceColors.SurfacePressed, CircleShape),
            ) {
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(4.dp)
                            .background(accent, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeklyNumberBadge(number: Int, accent: Color) {
    Box(
        modifier = Modifier
            .padding(top = 2.dp)
            .size(22.dp)
            .background(accent.copy(alpha = 0.16f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$number",
            color = accent,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun WeeklyAppointmentDot(accent: Color) {
    Box(
        modifier = Modifier
            .padding(top = 9.dp)
            .size(7.dp)
            .background(accent.copy(alpha = 0.85f), CircleShape),
    )
}

/**
 * Wochenfokus – die hervorgehobene „Nordstern"-Karte oben. Bewusst kräftiger als die übrigen
 * Zonen, damit der Wochenfokus sofort ins Auge fällt. Der Text bleibt ein editierbarer Callout-Block.
 */
@Composable
private fun WeeklyFocusCard(
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
    accent: Color,
) {
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) { if (block.content != localContent) localContent = block.content }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Icon(WorkspaceIcons.Star, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
                Text(
                    text = "Wochenfokus",
                    color = accent,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.weight(1f))
                if (focused) BlockMoreButton(onShowActions)
            }
            BasicTextField(
                value = localContent,
                onValueChange = { localContent = it; onContentChange(block.id, it) },
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    color = WorkspaceColors.TextPrimary,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { if (it.isFocused) onFocused() },
                decorationBox = { inner ->
                    if (localContent.isBlank()) {
                        Text(
                            text = "Was ist diese Woche wirklich wichtig?",
                            color = WorkspaceColors.TextTertiary,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    inner()
                },
            )
        }
    }
}

/**
 * Eine Wochen-Zone als eigene Karte. Der Zonentyp bestimmt die Darstellung des Körpers:
 * Prioritäten = Rang-Badges, Termine = Termin-Zeilen mit Punkt, Aufgaben = Checkboxen,
 * Rückblick = einklappbar. Alle Zeilen bleiben editierbare Blöcke.
 */
@Composable
private fun WeeklyZoneCard(
    zone: WeeklyZone,
    focusedBlockId: String?,
    onFocused: (String) -> Unit,
    onContentChange: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onShowActions: (Block) -> Unit,
    onShowTypeMenu: (Block) -> Unit,
    accent: Color,
    numberOrdinals: Map<String, Int>,
    slashBlockId: String?,
    onSlashSelect: (String, BlockType) -> Unit,
    onAddBlock: (String?, BlockType) -> Unit,
) {
    if (zone.kind == WeeklyZoneKind.Focus) {
        val focusBlock = zone.body.first()
        WeeklyFocusCard(
            block = focusBlock,
            focused = focusedBlockId == focusBlock.id,
            onFocused = { onFocused(focusBlock.id) },
            onContentChange = onContentChange,
            onShowActions = { onShowActions(focusBlock) },
            accent = accent,
        )
        return
    }
    var expanded by rememberSaveable(zone.key) { mutableStateOf(true) }
    val addType = when (zone.kind) {
        WeeklyZoneKind.Appointments -> BlockType.BulletList
        WeeklyZoneKind.Tasks -> BlockType.Todo
        else -> null
    }
    val addAfterId = zone.body.lastOrNull()?.id ?: zone.heading?.id
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)) {
            zone.heading?.let { heading ->
                WeeklyZoneHeader(
                    block = heading,
                    focused = focusedBlockId == heading.id,
                    onFocused = { onFocused(heading.id) },
                    onContentChange = onContentChange,
                    onShowActions = { onShowActions(heading) },
                    accent = accent,
                    expanded = expanded,
                    onToggleExpanded = { expanded = !expanded },
                    onAdd = addType?.let { type -> { onAddBlock(addAfterId, type) } },
                )
                if (slashBlockId == heading.id) {
                    SlashMenu(onSelect = { onSlashSelect(heading.id, it) })
                }
            }
            val body: @Composable () -> Unit = {
                Column {
                    zone.body.forEach { b ->
                        WeeklyZoneRow(
                            kind = zone.kind,
                            block = b,
                            focused = focusedBlockId == b.id,
                            onFocused = { onFocused(b.id) },
                            onContentChange = onContentChange,
                            onCheckedChange = onCheckedChange,
                            onShowActions = { onShowActions(b) },
                            onShowTypeMenu = { onShowTypeMenu(b) },
                            accent = accent,
                            ordinal = numberOrdinals[b.id] ?: 1,
                        )
                        if (slashBlockId == b.id) {
                            SlashMenu(onSelect = { onSlashSelect(b.id, it) })
                        }
                    }
                }
            }
            if (zone.heading == null || LocalReduceMotion.current) {
                if (zone.heading == null || expanded) body()
            } else {
                Crossfade(targetState = expanded, animationSpec = tween(150), label = "weekly-zone-${zone.key}") { visible ->
                    if (visible) body() else Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

@Composable
private fun WeeklyZoneHeader(
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
    accent: Color,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onAdd: (() -> Unit)?,
) {
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) { if (block.content != localContent) localContent = block.content }
    Row(
        modifier = Modifier.padding(start = 10.dp, end = 6.dp, bottom = if (expanded) 4.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BasicTextField(
            value = localContent,
            onValueChange = { localContent = it; onContentChange(block.id, it) },
            textStyle = MaterialTheme.typography.titleMedium.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(accent),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { if (it.isFocused) onFocused() },
        )
        if (focused) BlockMoreButton(onShowActions)
        onAdd?.let {
            IconButton(onClick = it, modifier = Modifier.size(40.dp)) {
                Icon(WorkspaceIcons.Add, contentDescription = "Eintrag hinzufügen", tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        IconButton(onClick = onToggleExpanded, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = if (expanded) WorkspaceIcons.Expand else WorkspaceIcons.Chevron,
                contentDescription = if (expanded) "Bereich einklappen" else "Bereich ausklappen",
                tint = WorkspaceColors.TextSecondary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun WeeklyZoneRow(
    kind: WeeklyZoneKind,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onShowActions: () -> Unit,
    onShowTypeMenu: () -> Unit,
    accent: Color,
    ordinal: Int,
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 1.dp)
    when (block.type) {
        BlockType.NumberedList -> TextBlock(
            modifier = rowModifier,
            block = block,
            prefix = null,
            style = bodyStyle(),
            placeholder = "Priorität eintragen",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = onShowTypeMenu,
            onShowActions = onShowActions,
            leading = { WeeklyNumberBadge(ordinal, accent) },
        )
        BlockType.BulletList -> TextBlock(
            modifier = rowModifier,
            block = block,
            prefix = null,
            style = bodyStyle(),
            placeholder = "Termin oder Deadline …",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = onShowTypeMenu,
            onShowActions = onShowActions,
            leading = { WeeklyAppointmentDot(accent) },
        )
        BlockType.Todo -> TodoBlock(rowModifier, block, focused, onFocused, onContentChange, onCheckedChange, onShowActions, placeholder = "Aufgabe")
        BlockType.Toggle -> TextBlock(
            modifier = rowModifier,
            block = block,
            prefix = null,
            style = bodyStyle(),
            placeholder = "Was möchtest du aus dieser Woche mitnehmen?",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = onShowTypeMenu,
            onShowActions = onShowActions,
        )
        BlockType.Callout -> CalloutBlock(rowModifier, block, focused, onFocused, onContentChange, onShowActions, accent = accent)
        else -> TextBlock(
            modifier = rowModifier,
            block = block,
            prefix = null,
            style = bodyStyle(),
            placeholder = if (kind == WeeklyZoneKind.Reflection) "Was möchtest du aus dieser Woche mitnehmen?" else "Notiz",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = onShowTypeMenu,
            onShowActions = onShowActions,
        )
    }
}

@Composable
private fun TextBlock(
    modifier: Modifier,
    block: Block,
    prefix: ImageVector?,
    style: TextStyle,
    placeholder: String,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowTypeMenu: () -> Unit,
    onShowActions: () -> Unit,
    leadingText: String? = null,
    framed: Boolean = false,
    framedColor: Color? = null,
    framedBorder: Color? = null,
    prefixTint: Color? = null,
    sectionAccent: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    autoFocusRequester: FocusRequester? = null,
    onAutoFocused: () -> Unit = {},
) {
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) {
        if (block.content != localContent) localContent = block.content
    }
    if (autoFocusRequester != null) {
        LaunchedEffect(autoFocusRequester) {
            runCatching { autoFocusRequester.requestFocus() }
            onAutoFocused()
        }
    }
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = if (framed) 10.dp else 0.dp, vertical = if (framed) 8.dp else 4.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leading != null) {
                leading()
            } else sectionAccent?.let {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(3.dp)
                        .height(20.dp)
                        .background(it, CircleShape),
                )
            }
            leadingText?.let {
                Text(it, color = WorkspaceColors.TextSecondary, style = style, modifier = Modifier.width(22.dp))
            } ?: prefix?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = prefixTint ?: WorkspaceColors.TextTertiary,
                    modifier = Modifier
                        .padding(top = 3.dp)
                        .size(18.dp)
                        .clickable(onClick = onShowTypeMenu),
                )
            }
            BasicTextField(
                value = localContent,
                onValueChange = {
                    localContent = it
                    onContentChange(block.id, it)
                },
                textStyle = style,
                cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
                modifier = Modifier
                    .weight(1f)
                    .then(if (autoFocusRequester != null) Modifier.focusRequester(autoFocusRequester) else Modifier)
                    .onFocusChanged { focusState -> if (focusState.isFocused) onFocused() },
                decorationBox = { innerTextField ->
                    if (localContent.isBlank()) {
                        Text(text = placeholder, color = WorkspaceColors.TextTertiary, style = style)
                    }
                    innerTextField()
                },
            )
            if (focused) {
                BlockMoreButton(onShowActions)
            }
        }
    }
    if (framed) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = framedColor ?: WorkspaceColors.Surface,
            border = BorderStroke(1.dp, framedBorder ?: WorkspaceColors.Divider),
            content = content,
        )
    } else {
        Box(modifier = modifier, content = { content() })
    }
}

@Composable
private fun TodoBlock(
    modifier: Modifier,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onCheckedChange: (String, Boolean) -> Unit,
    onShowActions: () -> Unit,
    placeholder: String = "To-do",
) {
    var localContent by remember(block.id) { mutableStateOf(block.content) }
    LaunchedEffect(block.content) {
        if (block.content != localContent) localContent = block.content
    }
    Row(
        modifier = modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .clickable { onCheckedChange(block.id, !block.checked) },
        ) {
            AnimatedCheckIcon(
                checked = block.checked,
                contentDescription = "Abhaken",
                tint = WorkspaceColors.TextSecondary,
                size = 20.dp,
            )
        }
        BasicTextField(
            value = localContent,
            onValueChange = {
                localContent = it
                onContentChange(block.id, it)
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (block.checked) WorkspaceColors.TextSecondary else WorkspaceColors.TextPrimary,
                textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None,
            ),
            cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { if (it.isFocused) onFocused() },
            decorationBox = { innerTextField ->
                if (localContent.isBlank()) {
                    Text(placeholder, color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.bodyLarge)
                }
                innerTextField()
            },
        )
        if (focused) {
            BlockMoreButton(onShowActions)
        }
    }
}

/**
 * Ruhig animierte Checkbox: der Zustandswechsel blendet sanft von leer zu erledigt (und zurück).
 * Respektiert [LocalReduceMotion]. Der Klickbereich liegt stabil auf dem umschließenden Element.
 */
@Composable
private fun AnimatedCheckIcon(
    checked: Boolean,
    contentDescription: String?,
    tint: Color,
    size: Dp,
) {
    if (LocalReduceMotion.current) {
        Icon(
            imageVector = if (checked) WorkspaceIcons.Checkbox else WorkspaceIcons.CheckboxEmpty,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
        return
    }
    Crossfade(targetState = checked, animationSpec = tween(durationMillis = 170), label = "checkbox") { isChecked ->
        Icon(
            imageVector = if (isChecked) WorkspaceIcons.Checkbox else WorkspaceIcons.CheckboxEmpty,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

@Composable
private fun BlockMoreButton(onShowActions: () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clickable(onClick = onShowActions),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            WorkspaceIcons.More,
            contentDescription = "Blockaktionen",
            tint = WorkspaceColors.TextTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun QuoteBlock(
    modifier: Modifier,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
) {
    Row(modifier = modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(32.dp)
                .background(WorkspaceColors.Border, CircleShape),
        )
        TextBlock(
            modifier = Modifier.weight(1f),
            block = block,
            prefix = null,
            style = bodyStyle(),
            placeholder = "Zitat",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = {},
            onShowActions = onShowActions,
        )
    }
}

/**
 * Callout mit Vorlagen-Identität: liegt ein Template-Akzent vor, bekommt der Block eine weiche
 * Akzentfläche + Akzent-Marker (statt des neutralen grauen Rahmens). So trägt der Lead-Callout jeder
 * Vorlage ihre Farbe – Notiz blau, Woche violett, Aufgaben grün. Der Akzent liegt nur mit niedriger
 * Deckkraft über der Fläche, damit Light und Dark ruhig bleiben. Bleibt ein normaler, editierbarer Block.
 */
@Composable
private fun CalloutBlock(
    modifier: Modifier,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
    accent: Color? = null,
) {
    TextBlock(
        modifier = modifier,
        block = block,
        prefix = WorkspaceIcons.Callout,
        style = bodyStyle(),
        placeholder = "Hinweis",
        focused = focused,
        onFocused = onFocused,
        onContentChange = onContentChange,
        onShowTypeMenu = {},
        onShowActions = onShowActions,
        framed = true,
        framedColor = accent?.copy(alpha = 0.10f),
        framedBorder = accent?.copy(alpha = 0.22f),
        prefixTint = accent,
    )
}

@Composable
private fun ToggleBlock(
    modifier: Modifier,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
) {
    Row(modifier = modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Icon(
            WorkspaceIcons.Chevron,
            contentDescription = null,
            tint = WorkspaceColors.TextSecondary,
            modifier = Modifier.size(20.dp),
        )
        TextBlock(
            modifier = Modifier.weight(1f),
            block = block,
            prefix = null,
            style = bodyStyle(),
            placeholder = "Toggle",
            focused = focused,
            onFocused = onFocused,
            onContentChange = onContentChange,
            onShowTypeMenu = {},
            onShowActions = onShowActions,
        )
    }
}

@Composable
private fun ChildPageBlock(
    modifier: Modifier,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onContentChange: (String, String) -> Unit,
    onShowActions: () -> Unit,
) {
    TextBlock(
        modifier = modifier,
        block = block,
        prefix = WorkspaceIcons.page("page"),
        style = MaterialTheme.typography.titleMedium.copy(color = WorkspaceColors.TextPrimary, fontWeight = FontWeight.SemiBold),
        placeholder = "Unterseite",
        focused = focused,
        onFocused = onFocused,
        onContentChange = onContentChange,
        onShowTypeMenu = {},
        onShowActions = onShowActions,
        framed = true,
    )
}

@Composable
private fun ImageBlock(
    modifier: Modifier,
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onShowActions: () -> Unit,
    onPickImage: () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onFocused,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PageIcon(icon = "page")
            Column(Modifier.weight(1f)) {
                Text(
                    text = if (block.content.isBlank()) "Bild-Platzhalter" else "Bild ausgewählt",
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = if (block.content.isBlank()) "Lokales Bild auswählen" else block.content,
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onPickImage),
                )
            }
            if (focused) {
                BlockMoreButton(onShowActions)
            }
        }
    }
}

@Composable
private fun DividerBlock(
    block: Block,
    focused: Boolean,
    onFocused: () -> Unit,
    onShowActions: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clickable(onClick = onFocused)
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ThinDivider(modifier = Modifier.weight(1f))
        if (focused) {
            Icon(
                WorkspaceIcons.More,
                contentDescription = "Blockaktionen",
                tint = WorkspaceColors.TextTertiary,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onShowActions),
            )
        }
    }
}

@Composable
private fun SlashMenu(onSelect: (BlockType) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = WorkspaceDimens.pageHorizontalPadding, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            blockTypes.forEach { type ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(type) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(iconForBlockType(type), contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(19.dp))
                    Column {
                        Text(type.displayName, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
                        Text(type.slashHint, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockActionsSheet(
    block: Block,
    onType: () -> Unit,
    onAiAction: (AiActionType) -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = block.type.displayName,
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        SheetGroup {
            SheetActionRow(WorkspaceIcons.Ai, "KI: Zusammenfassen") { onAiAction(AiActionType.Summarize) }
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Ai, "KI: Text verbessern") { onAiAction(AiActionType.Improve) }
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Checkbox, "KI: Aufgaben extrahieren") { onAiAction(AiActionType.ExtractTasks) }
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Title, "Typ ändern", onClick = onType)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Copy, "Duplizieren", onClick = onDuplicate)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Back, "Nach oben", onClick = onMoveUp)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Chevron, "Nach unten", onClick = onMoveDown)
            ThinDivider()
            SheetActionRow(WorkspaceIcons.Delete, "Löschen", destructive = true, onClick = onDelete)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun BlockTypeSheet(
    selected: BlockType,
    onSelect: (BlockType) -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Blocktyp",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        SheetGroup {
            blockTypes.forEachIndexed { index, type ->
                if (index > 0) ThinDivider()
                SheetActionRow(
                    icon = iconForBlockType(type),
                    label = if (type == selected) "${type.displayName} ✓" else type.displayName,
                    onClick = { onSelect(type) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun InsertBlockSheet(
    onSelect: (BlockType) -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Block einfügen",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        SheetGroup {
            quickBlockTypes.forEachIndexed { index, type ->
                if (index > 0) ThinDivider()
                SheetActionRow(
                    icon = iconForBlockType(type),
                    label = type.displayName,
                    onClick = { onSelect(type) },
                )
            }
        }
        SheetGroup {
            advancedBlockTypes.forEachIndexed { index, type ->
                if (index > 0) ThinDivider()
                SheetActionRow(
                    icon = iconForBlockType(type),
                    label = type.displayName,
                    onClick = { onSelect(type) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun EditorToolbar(
    modifier: Modifier,
    expanded: Boolean,
    keyboardVisible: Boolean,
    onToggleExpanded: () -> Unit,
    onAddBlock: (BlockType) -> Unit,
    onMoreBlocks: () -> Unit,
) {
    if (!expanded) {
        Surface(
            modifier = modifier,
            color = WorkspaceColors.Surface,
            shape = CircleShape,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
            onClick = onToggleExpanded,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(WorkspaceIcons.Expand, contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(18.dp))
                Text("Tools", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = WorkspaceColors.Surface,
        shape = CircleShape,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 9.dp, vertical = if (keyboardVisible) 4.dp else 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (keyboardVisible) {
                ToolbarItem(icon = WorkspaceIcons.Expand, label = "Zu") { onToggleExpanded() }
            }
            ToolbarItem(icon = WorkspaceIcons.Text, label = "Absatz") { onAddBlock(BlockType.Paragraph) }
            ToolbarItem(icon = WorkspaceIcons.Title, label = "H1") { onAddBlock(BlockType.Heading1) }
            ToolbarItem(icon = WorkspaceIcons.Checkbox, label = "Todo") { onAddBlock(BlockType.Todo) }
            ToolbarItem(icon = WorkspaceIcons.Divider, label = "Linie") { onAddBlock(BlockType.Divider) }
            ToolbarItem(icon = WorkspaceIcons.More, label = "Mehr") { onMoreBlocks() }
        }
    }
}

@Composable
private fun ToolbarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(19.dp))
        Text(label, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

private val blockTypes = listOf(
    BlockType.Paragraph,
    BlockType.Heading1,
    BlockType.Heading2,
    BlockType.Heading3,
    BlockType.BulletList,
    BlockType.NumberedList,
    BlockType.Todo,
    BlockType.Quote,
    BlockType.Callout,
    BlockType.Divider,
    BlockType.Toggle,
    BlockType.ChildPage,
    BlockType.Image,
    BlockType.Code,
)

private val quickBlockTypes = listOf(
    BlockType.Paragraph,
    BlockType.Heading1,
    BlockType.Heading2,
    BlockType.Todo,
    BlockType.BulletList,
    BlockType.NumberedList,
)

private val advancedBlockTypes = blockTypes.filterNot { it in quickBlockTypes }

private fun iconForBlockType(type: BlockType): ImageVector = when (type) {
    BlockType.Paragraph -> WorkspaceIcons.Text
    BlockType.Heading1, BlockType.Heading2, BlockType.Heading3 -> WorkspaceIcons.Title
    BlockType.BulletList, BlockType.NumberedList -> WorkspaceIcons.Text
    BlockType.Todo -> WorkspaceIcons.Checkbox
    BlockType.Quote -> WorkspaceIcons.Text
    BlockType.Callout -> WorkspaceIcons.Callout
    BlockType.Divider -> WorkspaceIcons.Divider
    BlockType.Toggle -> WorkspaceIcons.Chevron
    BlockType.ChildPage -> WorkspaceIcons.page("page")
    BlockType.Image -> WorkspaceIcons.page("page")
    BlockType.Code -> WorkspaceIcons.Text
}
