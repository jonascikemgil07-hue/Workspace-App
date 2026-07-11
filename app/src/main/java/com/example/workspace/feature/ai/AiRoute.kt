package com.example.workspace.feature.ai

import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.workspace.core.designsystem.QuietIconButton
import com.example.workspace.core.designsystem.SheetHandle
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.WorkspaceIcons
import com.example.workspace.core.designsystem.WorkspaceStatusBanner
import com.example.workspace.core.model.AiChat
import com.example.workspace.core.model.AiMessage
import com.example.workspace.core.model.AiProgressStage
import com.example.workspace.core.model.AiProposalStatus
import com.example.workspace.core.model.AiProposedChange
import com.example.workspace.core.model.AiChangeKind
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.AiRole
import com.example.workspace.core.model.AiSource
import com.example.workspace.core.model.GeminiModel
import com.example.workspace.core.model.WorkspaceAiProposal
import com.example.workspace.core.model.displayName
import com.example.workspace.data.AiRepository
import com.example.workspace.feature.home.HomeTab
import com.example.workspace.feature.home.TopWorkspaceNav
import kotlinx.coroutines.launch

private enum class AiDeferredUiAction {
    Context,
    Model,
    Search,
    Settings,
    Home,
    Activity,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiRoute(
    aiRepository: AiRepository,
    onBack: () -> Unit,
    onOpenPage: (String) -> Unit,
    startNewChat: Boolean = false,
    initialContextPageId: String? = null,
    onOpenHome: () -> Unit = onBack,
    onOpenActivity: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val viewModel: AiViewModel = viewModel(factory = AiViewModel.Factory(aiRepository))
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val haptic = LocalHapticFeedback.current
    val sheetScope = rememberCoroutineScope()
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    var renameChat by remember { mutableStateOf<AiChat?>(null) }
    var deleteChat by remember { mutableStateOf<AiChat?>(null) }
    var chatOpen by rememberSaveable { mutableStateOf(startNewChat) }
    var initialChatOpened by rememberSaveable { mutableStateOf(false) }
    var showContextPicker by remember { mutableStateOf(false) }
    var showModelSelector by remember { mutableStateOf(false) }
    var allowContextSheetHide by remember { mutableStateOf(false) }
    var allowModelSheetHide by remember { mutableStateOf(false) }
    var pendingUiAction by remember { mutableStateOf<AiDeferredUiAction?>(null) }
    var inputFocusRequest by remember { mutableStateOf(0) }
    var editingProposal by remember { mutableStateOf<WorkspaceAiProposal?>(null) }
    val messageListState = rememberLazyListState()
    var lastAutoScrolledChatId by remember { mutableStateOf<String?>(null) }
    val selectedChat = state.chats.firstOrNull { it.id == state.selectedChatId }
    val selectedContextPages = remember(state.selectedContextPageIds, state.contextPages) {
        val pagesById = state.contextPages.associateBy { it.id }
        state.selectedContextPageIds.mapNotNull { pageId -> pagesById[pageId] }
    }
    val proposalsByMessage = remember(state.proposals) { state.proposals.associateBy { it.messageId } }

    fun performUiAction(action: AiDeferredUiAction) {
        when (action) {
            AiDeferredUiAction.Context -> {
                allowContextSheetHide = false
                showContextPicker = true
            }
            AiDeferredUiAction.Model -> {
                allowModelSheetHide = false
                showModelSelector = true
            }
            AiDeferredUiAction.Search -> onOpenSearch()
            AiDeferredUiAction.Settings -> onOpenSettings()
            AiDeferredUiAction.Home -> onOpenHome()
            AiDeferredUiAction.Activity -> onOpenActivity()
        }
    }

    fun requestUiAction(action: AiDeferredUiAction) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        pendingUiAction = action
    }

    DisposableEffect(viewModel) {
        onDispose(viewModel::cancelForNavigation)
    }

    LaunchedEffect(initialContextPageId) {
        viewModel.setEntryContext(initialContextPageId)
    }

    LaunchedEffect(startNewChat) {
        if (startNewChat && !initialChatOpened) {
            initialChatOpened = true
            viewModel.createChatIfIdle {
                chatOpen = true
                inputFocusRequest += 1
            }
        }
    }

    LaunchedEffect(imeVisible, pendingUiAction) {
        val action = pendingUiAction ?: return@LaunchedEffect
        if (!imeVisible) {
            withFrameNanos { }
            pendingUiAction = null
            performUiAction(action)
        }
    }

    LaunchedEffect(chatOpen, state.selectedChatId, state.messages.size, state.isLoading, state.reduceMotion) {
        if (!chatOpen || state.messages.isEmpty()) return@LaunchedEffect
        val targetIndex = if (state.isLoading) state.messages.size else state.messages.lastIndex
        val changedChat = lastAutoScrolledChatId != state.selectedChatId
        if (changedChat || state.reduceMotion) {
            messageListState.scrollToItem(targetIndex)
        } else {
            messageListState.animateScrollToItem(targetIndex)
        }
        lastAutoScrolledChatId = state.selectedChatId
    }

    LaunchedEffect(chatOpen, state.selectedChatId, state.proposals.size, state.reduceMotion) {
        if (!chatOpen || state.proposals.isEmpty() || state.messages.isEmpty()) return@LaunchedEffect
        val viewportOffset = messageListState.layoutInfo.viewportSize.height.coerceAtLeast(1)
        if (state.reduceMotion) {
            messageListState.scrollToItem(state.messages.lastIndex, viewportOffset)
        } else {
            messageListState.animateScrollToItem(state.messages.lastIndex, viewportOffset)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top)),
    ) {
        TopWorkspaceNav(
            selected = HomeTab.Ai,
            onOpenSettings = { requestUiAction(AiDeferredUiAction.Settings) },
            onOpenHome = { requestUiAction(AiDeferredUiAction.Home) },
            onOpenAi = {},
            onOpenActivity = { requestUiAction(AiDeferredUiAction.Activity) },
        )
        if (!chatOpen) {
            ChatListScreen(
                chats = state.chats,
                aiModel = state.aiModel,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                onCreateChat = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.createChatIfIdle {
                        chatOpen = true
                        inputFocusRequest += 1
                    }
                },
                onOpenChat = { chat ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectChat(chat.id)
                    chatOpen = true
                },
                onRenameChat = { renameChat = it },
                onDeleteChat = { chat -> deleteChat = chat },
                onOpenModelSelector = {
                    requestUiAction(AiDeferredUiAction.Model)
                },
            )
        } else {
            OpenChatHeader(
                chat = selectedChat,
                fallbackTitle = if (startNewChat) "Neuer Chat" else "Chat",
                aiModel = state.aiModel,
                onBack = { chatOpen = false },
                onRename = { selectedChat?.let { renameChat = it } },
                onOpenModelSelector = {
                    requestUiAction(AiDeferredUiAction.Model)
                },
            )
            if (selectedContextPages.isNotEmpty()) {
                SelectedContextStrip(
                    pages = selectedContextPages,
                    onOpenPage = onOpenPage,
                    onRemove = viewModel::toggleContextPage,
                    onClear = viewModel::clearSelectedContext,
                )
            }
            if (state.messages.isEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    contentPadding = PaddingValues(top = if (imeVisible) 22.dp else 54.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.Top,
                ) {
                    item {
                        EmptyAiState(
                            hasApiKey = state.hasApiKey,
                            compact = imeVisible,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = messageListState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 18.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.messages, key = { it.id }, contentType = { it.role }) { message ->
                        MessageCard(
                            message = message,
                            proposal = proposalsByMessage[message.id],
                            proposalBusy = proposalsByMessage[message.id]?.actionId?.let { it in state.proposalActionIds } == true,
                            onOpenPage = onOpenPage,
                            onApplyProposal = viewModel::applyProposal,
                            onEditProposal = { editingProposal = it },
                            onRejectProposal = viewModel::rejectProposal,
                            onUndoProposal = viewModel::undoProposal,
                        )
                    }
                    if (state.isLoading) {
                        item {
                            LoadingRow(
                                isThinking = state.aiModel.usesThinking,
                                stage = state.progressStage,
                                reduceMotion = state.reduceMotion,
                                onCancel = viewModel::cancel,
                            )
                        }
                    }
                }
            }
            state.errorMessage?.let { message ->
                WorkspaceStatusBanner(
                    text = message,
                    isError = true,
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .fillMaxWidth(),
                )
            }
            AiInputBar(
                input = state.input,
                selectedContextPages = selectedContextPages,
                isLoading = state.isLoading,
                focusRequest = inputFocusRequest,
                onInputChange = viewModel::updateInput,
                onSend = {
                    if (state.input.isNotBlank() && !state.isLoading) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        focusManager.clearFocus()
                        keyboardController?.hide()
                        viewModel.send()
                    }
                },
                onOpenContextPicker = {
                    requestUiAction(AiDeferredUiAction.Context)
                },
                onOpenSearch = { requestUiAction(AiDeferredUiAction.Search) },
                onOpenSettings = { requestUiAction(AiDeferredUiAction.Settings) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
    }
    renameChat?.let { chat ->
        RenameChatDialog(
            chat = chat,
            onDismiss = { renameChat = null },
            onConfirm = { title ->
                viewModel.renameChat(chat.id, title)
                renameChat = null
            },
        )
    }
    deleteChat?.let { chat ->
        DeleteChatDialog(
            chat = chat,
            onDismiss = { deleteChat = null },
            onConfirm = {
                viewModel.deleteChat(chat.id)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                deleteChat = null
            },
        )
    }
    if (showContextPicker) {
        val contextSheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { value -> value != SheetValue.Hidden || allowContextSheetHide },
        )
        val dismissContextFromHandle: () -> Unit = {
            sheetScope.launch {
                allowContextSheetHide = true
                contextSheetState.hide()
                showContextPicker = false
            }
            Unit
        }
        ModalBottomSheet(
            onDismissRequest = { showContextPicker = false },
            sheetState = contextSheetState,
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle(onDismiss = dismissContextFromHandle) },
        ) {
            ContextDocumentSheet(
                pages = state.contextPages,
                selectedPageIds = state.selectedContextPageIds,
                onTogglePage = viewModel::toggleContextPage,
                onClear = viewModel::clearSelectedContext,
                onDone = {
                    if (state.reduceMotion) {
                        showContextPicker = false
                    } else {
                        sheetScope.launch {
                            allowContextSheetHide = true
                            contextSheetState.hide()
                            showContextPicker = false
                        }
                    }
                },
            )
        }
    }
    if (showModelSelector) {
        val modelSheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
            confirmValueChange = { value -> value != SheetValue.Hidden || allowModelSheetHide },
        )
        val dismissModelFromHandle: () -> Unit = {
            sheetScope.launch {
                allowModelSheetHide = true
                modelSheetState.hide()
                showModelSelector = false
            }
            Unit
        }
        ModalBottomSheet(
            onDismissRequest = { showModelSelector = false },
            sheetState = modelSheetState,
            containerColor = WorkspaceColors.Background,
            dragHandle = { SheetHandle(onDismiss = dismissModelFromHandle) },
        ) {
            GeminiModelSelectorSheet(
                selectedModel = state.aiModel,
                onModelSelected = { model ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.selectAiModel(model)
                    if (state.reduceMotion) {
                        showModelSelector = false
                    } else {
                        sheetScope.launch {
                            allowModelSheetHide = true
                            modelSheetState.hide()
                            showModelSelector = false
                        }
                    }
                },
            )
        }
    }
    editingProposal?.let { proposal ->
        ProposalEditDialog(
            proposal = proposal,
            onDismiss = { editingProposal = null },
            onSave = { title, preview, changes ->
                viewModel.updateProposal(proposal.actionId, title, preview, changes)
                editingProposal = null
            },
        )
    }
}

@Composable
private fun ChatListScreen(
    chats: List<AiChat>,
    aiModel: GeminiModel,
    modifier: Modifier = Modifier,
    onCreateChat: () -> Unit,
    onOpenChat: (AiChat) -> Unit,
    onRenameChat: (AiChat) -> Unit,
    onDeleteChat: (AiChat) -> Unit,
    onOpenModelSelector: () -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "chat-list-heading") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Workspace-KI",
                        color = WorkspaceColors.TextPrimary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Deine Gespräche bleiben übersichtlich und lokal.",
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = WorkspaceColors.Surface,
                    border = BorderStroke(1.dp, WorkspaceColors.Divider),
                    onClick = onCreateChat,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(WorkspaceIcons.Add, contentDescription = "Neuen Chat erstellen", tint = WorkspaceColors.TextPrimary, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }
        item(key = "model-selector") {
            AiModelChip(model = aiModel, onClick = onOpenModelSelector)
        }
        if (chats.isEmpty()) {
            item(key = "empty-chats") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = WorkspaceColors.Surface,
                    border = BorderStroke(1.dp, WorkspaceColors.Divider),
                    onClick = onCreateChat,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(WorkspaceIcons.Chat, contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(22.dp))
                        Column {
                            Text("Erste Unterhaltung beginnen", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Starte mit einer Frage. Der Verlauf bleibt auf diesem Gerät.", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        items(chats, key = { it.id }, contentType = { "chat" }) { chat ->
            SwipeableChatCard(
                chat = chat,
                onOpen = { onOpenChat(chat) },
                onRename = { onRenameChat(chat) },
                onDelete = { onDeleteChat(chat) },
            )
        }
    }
}

@Composable
private fun SwipeableChatCard(
    chat: AiChat,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                false
            } else {
                false
            }
        },
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WorkspaceColors.Destructive.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Text(
                        text = "Löschen",
                        color = WorkspaceColors.Destructive,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(WorkspaceIcons.Delete, contentDescription = null, tint = WorkspaceColors.Destructive, modifier = Modifier.size(19.dp))
                }
            }
        },
    ) {
        ChatCard(chat = chat, onOpen = onOpen, onRename = onRename)
    }
}

@Composable
private fun ChatCard(
    chat: AiChat,
    onOpen: () -> Unit,
    onRename: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(38.dp),
                shape = CircleShape,
                color = WorkspaceColors.Background,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(WorkspaceIcons.Chat, contentDescription = null, tint = WorkspaceColors.TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = chat.title,
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Zuletzt bearbeitet ${formatChatTime(chat.updatedAt)}",
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            QuietIconButton(
                icon = WorkspaceIcons.More,
                onClick = onRename,
                contentDescription = "Chat umbenennen",
            )
        }
    }
}

@Composable
private fun OpenChatHeader(
    chat: AiChat?,
    fallbackTitle: String,
    aiModel: GeminiModel,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onOpenModelSelector: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuietIconButton(icon = WorkspaceIcons.Back, contentDescription = "Zur Chatliste", onClick = onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat?.title ?: fallbackTitle,
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            AiModelChip(model = aiModel, onClick = onOpenModelSelector)
        }
        QuietIconButton(icon = WorkspaceIcons.More, contentDescription = "Chat umbenennen", onClick = onRename)
    }
}

@Composable
private fun AiModelChip(
    model: GeminiModel,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = WorkspaceColors.SurfaceMuted,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(start = 9.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = WorkspaceIcons.Ai,
                contentDescription = null,
                tint = WorkspaceColors.TextSecondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = model.title,
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
            )
            Icon(
                imageVector = WorkspaceIcons.Expand,
                contentDescription = "Modell auswählen",
                tint = WorkspaceColors.TextSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun SelectedContextStrip(
    pages: List<Page>,
    onOpenPage: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pages.forEach { page ->
            Surface(
                shape = CircleShape,
                color = WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
                onClick = { onOpenPage(page.id) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Icon(WorkspaceIcons.page(page.icon), contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = page.title.ifBlank { "Unbenannte Seite" },
                        modifier = Modifier.widthIn(max = 210.dp),
                        color = WorkspaceColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    QuietIconButton(
                        icon = WorkspaceIcons.Close,
                        onClick = { onRemove(page.id) },
                        contentDescription = "${page.title} aus dem Kontext entfernen",
                        size = 28.dp,
                        tint = WorkspaceColors.TextSecondary,
                    )
                }
            }
        }
        Surface(
            shape = CircleShape,
            color = WorkspaceColors.SurfaceMuted,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
            onClick = onClear,
        ) {
            Text(
                text = "Kontext entfernen",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
            )
        }
    }
}

private fun formatChatTime(timestamp: Long): String =
    DateFormat.format("dd.MM. HH:mm", timestamp).toString()

@Composable
private fun RenameChatDialog(
    chat: AiChat,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember(chat.id) { mutableStateOf(chat.title) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Chat umbenennen",
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = WorkspaceColors.Background,
                    border = BorderStroke(1.dp, WorkspaceColors.Divider),
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary),
                        cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp, vertical = 12.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = WorkspaceColors.Surface,
                        border = BorderStroke(1.dp, WorkspaceColors.Divider),
                        onClick = onDismiss,
                    ) {
                        Text("Abbrechen", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = WorkspaceColors.TextPrimary,
                        onClick = { onConfirm(title) },
                    ) {
                        Text("Speichern", modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), color = WorkspaceColors.Surface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeleteChatDialog(
    chat: AiChat,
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
                    text = "Unterhaltung löschen?",
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "„${chat.title}“ und der lokale Verlauf werden dauerhaft entfernt.",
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
                            color = androidx.compose.ui.graphics.Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProposalEditDialog(
    proposal: WorkspaceAiProposal,
    onDismiss: () -> Unit,
    onSave: (String, String, List<AiProposedChange>) -> Unit,
) {
    var title by remember(proposal.updatedAt) { mutableStateOf(proposal.title) }
    var preview by remember(proposal.updatedAt) { mutableStateOf(proposal.preview) }
    var changes by remember(proposal.updatedAt) { mutableStateOf(proposal.changes) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(20.dp),
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Border),
        ) {
            Column(
                modifier = Modifier.padding(17.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Vorschlag bearbeiten", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Wähle Teiländerungen aus und passe die Inhalte vor dem Übernehmen an.", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                ProposalTextField(value = title, onValueChange = { title = it.take(160) }, singleLine = true, hint = "Titel")
                ProposalTextField(value = preview, onValueChange = { preview = it.take(4_000) }, singleLine = false, hint = "Vorschau")
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                ) {
                    items(changes, key = { it.changeId }, contentType = { "proposal-change" }) { change ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = WorkspaceColors.Background,
                            border = BorderStroke(1.dp, WorkspaceColors.Divider),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Surface(
                                    modifier = Modifier.size(30.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (change.selected) WorkspaceColors.TextPrimary else WorkspaceColors.Surface,
                                    border = if (change.selected) null else BorderStroke(1.dp, WorkspaceColors.Divider),
                                    onClick = {
                                        changes = changes.map { item -> if (item.changeId == change.changeId) item.copy(selected = !item.selected) else item }
                                    },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (change.selected) WorkspaceIcons.Check else WorkspaceIcons.Close,
                                            contentDescription = if (change.selected) "Teiländerung abwählen" else "Teiländerung auswählen",
                                            tint = if (change.selected) WorkspaceColors.Surface else WorkspaceColors.TextTertiary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(changeSummary(change), color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    val editable = editableChangeText(change)
                                    if (editable != null) {
                                        ProposalTextField(
                                            value = editable,
                                            onValueChange = { value ->
                                                changes = changes.map { item -> if (item.changeId == change.changeId) item.withEditableText(value) else item }
                                            },
                                            singleLine = false,
                                            hint = "Inhalt",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    ProposalActionButton("Abbrechen", modifier = Modifier.weight(1f), onClick = onDismiss)
                    ProposalActionButton(
                        "Änderungen speichern",
                        modifier = Modifier.weight(1f),
                        primary = true,
                        enabled = title.isNotBlank() && preview.isNotBlank() && changes.any { it.selected },
                        onClick = { onSave(title, preview, changes) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProposalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean,
    hint: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = WorkspaceColors.TextPrimary),
            cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            decorationBox = { inner ->
                if (value.isBlank()) Text(hint, color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.bodyMedium)
                inner()
            },
        )
    }
}

private fun editableChangeText(change: AiProposedChange): String? = when (change.kind) {
    AiChangeKind.CREATE_PAGE, AiChangeKind.UPDATE_PAGE_TITLE, AiChangeKind.CREATE_DATABASE_ITEM -> change.title.orEmpty()
    AiChangeKind.ADD_BLOCK, AiChangeKind.REPLACE_BLOCK -> change.content.orEmpty()
    AiChangeKind.UPDATE_DATABASE_ITEM -> change.value ?: change.checked?.toString().orEmpty()
    AiChangeKind.MOVE_PAGE, AiChangeKind.DELETE_BLOCK, AiChangeKind.DELETE_PAGE -> null
}

private fun AiProposedChange.withEditableText(value: String): AiProposedChange = when (kind) {
    AiChangeKind.CREATE_PAGE, AiChangeKind.UPDATE_PAGE_TITLE, AiChangeKind.CREATE_DATABASE_ITEM -> copy(title = value.take(160))
    AiChangeKind.ADD_BLOCK, AiChangeKind.REPLACE_BLOCK -> copy(content = value.take(10_000))
    AiChangeKind.UPDATE_DATABASE_ITEM -> if (checked != null) copy(checked = value.toBooleanStrictOrNull() ?: checked) else copy(value = value.take(2_000))
    AiChangeKind.MOVE_PAGE, AiChangeKind.DELETE_BLOCK, AiChangeKind.DELETE_PAGE -> this
}

@Composable
private fun EmptyAiState(
    hasApiKey: Boolean,
    compact: Boolean,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp)
            .padding(top = if (compact) 0.dp else 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!compact) {
            Surface(
                modifier = Modifier.size(62.dp),
                shape = CircleShape,
                color = WorkspaceAccent.Violet.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, WorkspaceAccent.Violet.copy(alpha = 0.18f)),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(WorkspaceIcons.Ai, contentDescription = null, tint = WorkspaceAccent.Violet, modifier = Modifier.size(30.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
        }
        Text(
            text = "Wobei kann ich dir helfen?",
            color = WorkspaceColors.TextPrimary,
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
        Text(
            text = if (hasApiKey) {
                "Frag nach Seiten, Aufgaben oder Ideen. Ich zeige dir nach jeder Antwort, welche Inhalte verwendet wurden."
            } else {
                "Dein Workspace funktioniert vollständig offline. Für KI-Antworten kannst du später einen API-Key hinterlegen."
            },
            color = WorkspaceColors.TextSecondary,
            style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 2 else Int.MAX_VALUE,
        )
        if (!hasApiKey && !compact) {
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Border),
                onClick = onOpenSettings,
            ) {
                Text(
                    text = "KI einrichten",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MessageCard(
    message: AiMessage,
    proposal: WorkspaceAiProposal?,
    proposalBusy: Boolean,
    onOpenPage: (String) -> Unit,
    onApplyProposal: (String) -> Unit,
    onEditProposal: (WorkspaceAiProposal) -> Unit,
    onRejectProposal: (String) -> Unit,
    onUndoProposal: (String) -> Unit,
) {
    val isUser = message.role == AiRole.User
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        ) {
            Surface(
                modifier = if (isUser) Modifier.widthIn(max = 340.dp) else Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (isUser) WorkspaceColors.TextPrimary else WorkspaceColors.Surface,
                border = if (isUser) null else BorderStroke(1.dp, WorkspaceColors.Divider),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
                    Text(
                        text = message.text,
                        color = when {
                            isUser -> WorkspaceColors.Surface
                            message.isError -> WorkspaceColors.Destructive
                            else -> WorkspaceColors.TextPrimary
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (message.sources.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        SourceChips(sources = message.sources, onOpenPage = onOpenPage)
                    }
                }
            }
        }
        proposal?.let {
            WorkspaceProposalCard(
                proposal = it,
                busy = proposalBusy,
                onApply = { onApplyProposal(it.actionId) },
                onEdit = { onEditProposal(it) },
                onReject = { onRejectProposal(it.actionId) },
                onOpenPage = onOpenPage,
                onUndo = { onUndoProposal(it.actionId) },
            )
        }
    }
}

@Composable
private fun SourceChips(
    sources: List<AiSource>,
    onOpenPage: (String) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sources.forEach { source ->
            Surface(
                modifier = Modifier.widthIn(max = 260.dp),
                shape = RoundedCornerShape(12.dp),
                color = WorkspaceColors.SurfaceMuted,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
                onClick = { onOpenPage(source.pageId) },
            ) {
                Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                    Text(
                        text = source.title,
                        color = WorkspaceColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = source.databaseName?.let { "$it · ${source.path}" } ?: source.path,
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceProposalCard(
    proposal: WorkspaceAiProposal,
    busy: Boolean,
    onApply: () -> Unit,
    onEdit: () -> Unit,
    onReject: () -> Unit,
    onOpenPage: (String) -> Unit,
    onUndo: () -> Unit,
) {
    var expanded by remember(proposal.actionId) { mutableStateOf(false) }
    val statusText = when (proposal.status) {
        AiProposalStatus.Proposed -> "Vorschlag zur Bestätigung"
        AiProposalStatus.Applying -> "Wird übernommen"
        AiProposalStatus.Applied -> "Übernommen"
        AiProposalStatus.Rejected -> "Abgelehnt"
        AiProposalStatus.Undone -> "Rückgängig gemacht"
        AiProposalStatus.Failed -> "Nicht übernommen"
    }
    val statusColor = when (proposal.status) {
        AiProposalStatus.Applied -> WorkspaceAccent.Green
        AiProposalStatus.Failed -> WorkspaceColors.Destructive
        else -> WorkspaceColors.TextSecondary
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(16.dp),
        color = WorkspaceColors.Background,
        border = BorderStroke(1.dp, if (proposal.isDestructive) WorkspaceColors.Destructive.copy(alpha = 0.45f) else WorkspaceColors.Border),
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(WorkspaceIcons.Ai, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                Text(statusText, modifier = Modifier.weight(1f), color = statusColor, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = when {
                        proposal.isDestructive -> "Destruktiv"
                        proposal.status == AiProposalStatus.Undone -> "Wiederhergestellt"
                        proposal.status == AiProposalStatus.Rejected -> "Keine Änderung"
                        proposal.status == AiProposalStatus.Applying -> "Lokale Transaktion"
                        else -> "Rückgängig möglich"
                    },
                    color = if (proposal.isDestructive) WorkspaceColors.Destructive else WorkspaceColors.TextTertiary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(proposal.title, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(proposal.explanation, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProposalMetaChip("${proposal.changes.count { it.selected }} Änderungen")
                if (proposal.affectedPageIds.isNotEmpty()) ProposalMetaChip("${proposal.affectedPageIds.size} Seiten")
                proposal.documentPlan?.let { ProposalMetaChip("${it.blocks.size} Blöcke") }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = WorkspaceColors.SurfaceMuted,
                onClick = { expanded = !expanded },
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vorschau", modifier = Modifier.weight(1f), color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Icon(WorkspaceIcons.Expand, contentDescription = if (expanded) "Vorschau schließen" else "Vorschau öffnen", tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(18.dp))
                    }
                    if (expanded) {
                        Spacer(Modifier.height(8.dp))
                        Text(proposal.preview, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        proposal.changes.filter { it.selected }.take(12).forEach { change ->
                            Spacer(Modifier.height(8.dp))
                            Text(changeSummary(change), color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            change.previousContent?.takeIf { it.isNotBlank() }?.let {
                                Text("Vorher: ${it.take(240)}", color = WorkspaceColors.TextTertiary, style = MaterialTheme.typography.bodySmall)
                            }
                            change.content?.takeIf { it.isNotBlank() }?.let {
                                Text("Danach: ${it.take(240)}", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            proposal.errorMessage?.let {
                Text(it, color = WorkspaceColors.Destructive, style = MaterialTheme.typography.bodySmall)
            }
            when (proposal.status) {
                AiProposalStatus.Proposed, AiProposalStatus.Failed -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProposalActionButton(
                        text = if (busy) "Bitte warten" else if (proposal.status == AiProposalStatus.Failed) "Erneut versuchen" else "Übernehmen",
                        modifier = Modifier.fillMaxWidth(),
                        primary = true,
                        enabled = !busy,
                        onClick = onApply,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ProposalActionButton("Ablehnen", modifier = Modifier.weight(1f), enabled = !busy, onClick = onReject)
                        ProposalActionButton("Bearbeiten", modifier = Modifier.weight(1f), enabled = !busy, onClick = onEdit)
                    }
                }
                AiProposalStatus.Applied -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    proposal.resultPageId?.let { pageId ->
                        ProposalActionButton("Öffnen", modifier = Modifier.weight(1f), enabled = !busy, onClick = { onOpenPage(pageId) })
                    }
                    if (proposal.canUndo) {
                        ProposalActionButton(if (busy) "Bitte warten" else "Rückgängig", modifier = Modifier.weight(1f), enabled = !busy, onClick = onUndo)
                    }
                }
                AiProposalStatus.Applying -> Text("Die bestätigten Änderungen werden als eine lokale Transaktion gespeichert.", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                AiProposalStatus.Rejected -> Text("Es wurde nichts verändert.", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                AiProposalStatus.Undone -> Text("Dein vorheriger Stand ist wiederhergestellt.", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ProposalMetaChip(text: String) {
    Surface(shape = CircleShape, color = WorkspaceColors.Surface, border = BorderStroke(1.dp, WorkspaceColors.Divider)) {
        Text(text, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ProposalActionButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.heightIn(min = 44.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (primary && enabled) WorkspaceColors.TextPrimary else WorkspaceColors.Surface,
        border = if (primary && enabled) null else BorderStroke(1.dp, WorkspaceColors.Divider),
        enabled = enabled,
        onClick = onClick,
    ) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            color = if (primary && enabled) WorkspaceColors.Surface else if (enabled) WorkspaceColors.TextPrimary else WorkspaceColors.TextTertiary,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

private fun changeSummary(change: AiProposedChange): String = when (change.kind) {
    AiChangeKind.CREATE_PAGE -> "Neue Seite: ${change.title.orEmpty()}"
    AiChangeKind.ADD_BLOCK -> "${change.blockType?.displayName ?: "Block"} hinzufügen"
    AiChangeKind.REPLACE_BLOCK -> "Block überarbeiten"
    AiChangeKind.UPDATE_PAGE_TITLE -> "Titel ändern zu „${change.title.orEmpty()}“"
    AiChangeKind.CREATE_DATABASE_ITEM -> "Datenbankeintrag: ${change.title.orEmpty()}"
    AiChangeKind.UPDATE_DATABASE_ITEM -> "Datenbankeigenschaft ändern"
    AiChangeKind.MOVE_PAGE -> "Seite verschieben"
    AiChangeKind.DELETE_BLOCK -> "Block entfernen"
    AiChangeKind.DELETE_PAGE -> "Seite in den Papierkorb verschieben"
}

@Composable
private fun LoadingRow(
    isThinking: Boolean,
    stage: AiProgressStage?,
    reduceMotion: Boolean,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = WorkspaceColors.Surface,
            border = BorderStroke(1.dp, WorkspaceColors.Divider),
            onClick = onCancel,
        ) {
            Text(
                text = "Abbrechen",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (isThinking && stage == AiProgressStage.Answering) {
            ThinkingIndicator(animated = !reduceMotion)
        } else {
            Text(stage?.label ?: "Bereite die Antwort vor", color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ThinkingIndicator(animated: Boolean) {
    val transition = if (animated) rememberInfiniteTransition(label = "expert-thinking") else null
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(
            text = "Expert denkt einen Schritt weiter",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { index ->
                val pulse = if (transition != null) {
                    val animatedPulse by transition.animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 520),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = StartOffset(index * 130, StartOffsetType.Delay),
                        ),
                        label = "thinking-dot-$index",
                    )
                    animatedPulse
                } else {
                    0.7f
                }
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .graphicsLayer {
                            alpha = pulse
                            scaleX = 0.75f + pulse * 0.25f
                            scaleY = 0.75f + pulse * 0.25f
                        }
                        .background(WorkspaceColors.TextSecondary, CircleShape),
                )
            }
        }
    }
}

@Composable
private fun AiInputBar(
    input: String,
    selectedContextPages: List<Page>,
    isLoading: Boolean,
    focusRequest: Int,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onOpenContextPicker: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            withFrameNanos { }
            focusRequester.requestFocus()
            withFrameNanos { }
            keyboardController?.show()
        }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 82.dp, max = 166.dp),
        shape = RoundedCornerShape(22.dp),
        color = WorkspaceColors.Surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            BasicTextField(
                value = input,
                onValueChange = onInputChange,
                minLines = 1,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = WorkspaceColors.TextPrimary),
                cursorBrush = SolidColor(WorkspaceColors.TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 28.dp, max = 112.dp)
                    .focusRequester(focusRequester),
                decorationBox = { inner ->
                    if (input.isBlank()) {
                        Text(
                            text = "Frage die KI",
                            color = WorkspaceColors.TextTertiary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    inner()
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenContextPicker),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(WorkspaceIcons.Add, contentDescription = "Kontext", tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = contextLabel(selectedContextPages),
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                QuietIconButton(
                    icon = WorkspaceIcons.Search,
                    contentDescription = "Workspace durchsuchen",
                    size = 38.dp,
                    tint = WorkspaceColors.TextSecondary,
                    onClick = onOpenSearch,
                )
                Spacer(Modifier.size(5.dp))
                QuietIconButton(
                    icon = WorkspaceIcons.Settings,
                    contentDescription = "KI-Einstellungen",
                    size = 38.dp,
                    tint = WorkspaceColors.TextSecondary,
                    onClick = onOpenSettings,
                )
                Spacer(Modifier.size(5.dp))
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = if (input.isBlank() || isLoading) WorkspaceColors.SurfacePressed else WorkspaceColors.TextPrimary,
                    onClick = onSend,
                    enabled = input.isNotBlank() && !isLoading,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            WorkspaceIcons.Check,
                            contentDescription = "Senden",
                            tint = if (input.isBlank() || isLoading) WorkspaceColors.TextTertiary else WorkspaceColors.Surface,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiModelSelectorSheet(
    selectedModel: GeminiModel,
    onModelSelected: (GeminiModel) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Antwortmodus",
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "Die Auswahl gilt für neue Antworten und KI-Aktionen im Editor.",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(4.dp))
        GeminiModel.entries.forEach { model ->
            val selected = model == selectedModel
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (selected) WorkspaceColors.SurfacePressed else WorkspaceColors.Surface,
                border = BorderStroke(1.dp, if (selected) WorkspaceColors.TextSecondary else WorkspaceColors.Divider),
                onClick = { onModelSelected(model) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = if (selected) WorkspaceColors.TextPrimary else WorkspaceColors.SurfaceMuted,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (selected) WorkspaceIcons.Check else WorkspaceIcons.Ai,
                                contentDescription = if (selected) "Ausgewählt" else null,
                                tint = if (selected) WorkspaceColors.Surface else WorkspaceColors.TextSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = model.title,
                            color = WorkspaceColors.TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = model.description,
                            color = WorkspaceColors.TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextDocumentSheet(
    pages: List<Page>,
    selectedPageIds: List<String>,
    onTogglePage: (String) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 520.dp)
            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Seiten hervorheben",
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Die KI durchsucht deinen Workspace selbstständig. Markiere Seiten nur, wenn sie für diese Unterhaltung besonders wichtig sind.",
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (selectedPageIds.isNotEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = WorkspaceColors.Surface,
                    border = BorderStroke(1.dp, WorkspaceColors.Divider),
                    onClick = onClear,
                ) {
                    Text(
                        text = "Leeren",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        color = WorkspaceColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Surface(
                shape = CircleShape,
                color = WorkspaceColors.TextPrimary,
                onClick = onDone,
            ) {
                Text(
                    text = "Fertig",
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    color = WorkspaceColors.Surface,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (pages.isEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                shape = RoundedCornerShape(16.dp),
                color = WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
            ) {
                Text(
                    text = "Noch keine Seiten vorhanden. Erstelle zuerst eine Seite in deinem Workspace.",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 18.dp),
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(pages, key = { it.id }, contentType = { "context-page" }) { page ->
                    ContextDocumentRow(
                        page = page,
                        selected = page.id in selectedPageIds,
                        onClick = { onTogglePage(page.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextDocumentRow(
    page: Page,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) WorkspaceColors.SurfacePressed else WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp),
        ) {
            Icon(WorkspaceIcons.page(page.icon), contentDescription = null, tint = WorkspaceColors.TextSecondary, modifier = Modifier.size(21.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = page.title.ifBlank { "Unbenannte Seite" },
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Zuletzt bearbeitet ${formatChatTime(page.updatedAt)}",
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Surface(
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = WorkspaceColors.TextPrimary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(WorkspaceIcons.Check, contentDescription = null, tint = WorkspaceColors.Surface, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

private fun contextLabel(selectedContextPages: List<Page>): String =
    when {
        selectedContextPages.size == 1 -> selectedContextPages.first().title.ifBlank { "Unbenannte Seite" }
        selectedContextPages.size > 1 -> "${selectedContextPages.size} Seiten im Kontext"
        else -> "Seiten hervorheben"
    }
