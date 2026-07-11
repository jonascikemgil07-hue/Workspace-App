package com.example.workspace.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.workspace.data.BackupRepository
import com.example.workspace.core.designsystem.ThinDivider
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceIcons
import com.example.workspace.core.designsystem.WorkspaceStatusBanner
import com.example.workspace.core.designsystem.pressScale
import com.example.workspace.core.model.TrashPage
import com.example.workspace.core.model.ThemePreference
import com.example.workspace.core.model.GeminiModel
import com.example.workspace.data.AiRepository
import com.example.workspace.data.SettingsRepository
import com.example.workspace.data.WorkspaceRepository
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun SettingsRoute(
    settingsRepository: SettingsRepository,
    aiRepository: AiRepository,
    backupRepository: BackupRepository,
    workspaceRepository: WorkspaceRepository,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val viewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(settingsRepository, aiRepository),
    )
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val trashPages by workspaceRepository.observeTrashPages().collectAsStateWithLifecycle(initialValue = emptyList<TrashPage>())

    var workspaceName by remember { mutableStateOf(settings.workspaceName) }
    var ownerName by remember { mutableStateOf(settings.ownerName) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var trashStatus by remember { mutableStateOf<String?>(null) }
    var permanentDeleteCandidate by remember { mutableStateOf<TrashPage?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupStatus = runCatching {
                val json = backupRepository.exportJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }                 ?: error("Die Sicherungsdatei konnte nicht geöffnet werden.")
                "Dein Backup wurde exportiert."
            }.getOrElse { error ->
                error.message ?: "Backup konnte nicht exportiert werden."
            }
        }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            backupStatus = runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Die Sicherung konnte nicht gelesen werden.")
                val result = backupRepository.importJson(json)
                "Backup importiert: ${result.pages} Seiten und ${result.databases} Datenbanken sind wieder verfügbar."
            }.getOrElse { error ->
                error.message ?: "Backup konnte nicht importiert werden."
            }
        }
    }

    LaunchedEffect(settings.workspaceName) {
        if (settings.workspaceName != workspaceName) workspaceName = settings.workspaceName
    }
    LaunchedEffect(settings.ownerName) {
        if (settings.ownerName != ownerName) ownerName = settings.ownerName
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WorkspaceColors.Background)
            .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
            .verticalScroll(rememberScrollState()),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(WorkspaceIcons.Back,                 contentDescription = "Zurück", tint = WorkspaceColors.TextPrimary)
            }
            Text(
                text = "Einstellungen",
                modifier = Modifier.weight(1f),
                color = WorkspaceColors.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        ThinDivider()
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsSectionTitle("Workspace")
            OutlinedTextField(
                value = workspaceName,
                onValueChange = {
                    workspaceName = it
                    viewModel.updateWorkspaceName(it)
                },
                label = { Text("App- und Workspace-Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            OutlinedTextField(
                value = ownerName,
                onValueChange = {
                    ownerName = it
                    viewModel.updateOwnerName(it)
                },
                label = { Text("Anzeigename") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            )
            SettingToggleRow(
                title = "Begrüßung anzeigen",
                body = "Auf dem Dashboard darf dein Workspace dich kurz persönlich begrüßen.",
                checked = settings.greetingsEnabled,
                onCheckedChange = viewModel::updateGreetingsEnabled,
            )
            Text(
                text = "Sprache: Deutsch",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
            )
            SettingsSectionTitle("Darstellung")
            ThemePreferenceRow(
                selected = settings.themePreference,
                onSelected = { preference ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.updateThemePreference(preference)
                },
            )
            SettingToggleRow(
                title = "Reduzierte Animationen",
                body = "Reduziert Screenwechsel, Ein-/Ausblenden und sanftes Skalieren. Die App reagiert dann direkter und ruhiger.",
                checked = settings.reduceMotion,
                onCheckedChange = { enabled ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.updateReduceMotion(enabled)
                },
            )
            LocalStorageNotice(
                title = "Lokal auf diesem Gerät",
                body = "Seiten, Blöcke, Datenbanken und Einstellungen verlassen dein Gerät nicht.",
            )

            ThinDivider()
            SettingsSectionTitle("KI")
            Text(
                text = "Deine Inhalte bleiben lokal. Für KI-Anfragen werden nur ausgewählte oder lokal gefundene Auszüge an Gemini gesendet.",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyLarge,
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Gemini API-Key", color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (aiState.hasApiKey) "Die Workspace-KI ist bereit." else "Noch nicht eingerichtet.",
                                color = WorkspaceColors.TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (aiState.hasApiKey) WorkspaceColors.SurfacePressed else WorkspaceColors.SurfaceMuted,
                            border = BorderStroke(1.dp, WorkspaceColors.Divider),
                        ) {
                            Text(
                                text = if (aiState.hasApiKey) "Bereit" else "Optional",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = WorkspaceColors.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = aiState.apiKeyInput,
                        onValueChange = viewModel::updateApiKeyInput,
                        label = { Text("API-Key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuietSettingsButton("Speichern", onClick = viewModel::saveApiKey)
                        QuietSettingsButton("Testen", enabled = !aiState.isTesting, onClick = viewModel::testConnection)
                        QuietSettingsButton("Löschen", destructive = true, onClick = viewModel::deleteApiKey)
                    }
                    if (aiState.statusMessage != null) {
                        WorkspaceStatusBanner(
                            text = aiState.statusMessage.orEmpty(),
                            isError = aiState.statusMessage.orEmpty().contains("nicht", ignoreCase = true) ||
                                aiState.statusMessage.orEmpty().contains("zuerst", ignoreCase = true),
                        )
                    }
                }
            }
            GeminiModelSetting(
                selectedModel = settings.aiModel,
                onModelSelected = viewModel::updateAiModel,
            )

            ThinDivider()
            SettingsSectionTitle("Sicherung")
            Text(
                text = "Backups sind lokale JSON-Dateien. Beim Import werden vorhandene Einträge nicht gelöscht, sondern passende Datensätze ergänzt oder aktualisiert.",
                color = WorkspaceColors.TextSecondary,
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuietSettingsButton("Backup exportieren") {
                    exportBackupLauncher.launch("workspace-backup.json")
                }
                QuietSettingsButton("Backup importieren") {
                    importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                }
            }
            backupStatus?.let {
                WorkspaceStatusBanner(
                    text = it,
                    isError = it.contains("nicht", ignoreCase = true) || it.contains("konnte", ignoreCase = true),
                )
            }

            ThinDivider()
            SettingsSectionTitle("Papierkorb")
            trashStatus?.let { WorkspaceStatusBanner(text = it) }
            TrashSection(
                pages = trashPages,
                onRestore = { page ->
                    scope.launch {
                        workspaceRepository.restorePage(page.pageId)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        trashStatus = "„${page.title}“ ist wieder da."
                    }
                },
                onDeletePermanent = { page -> permanentDeleteCandidate = page },
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    permanentDeleteCandidate?.let { page ->
        PermanentDeleteDialog(
            page = page,
            onDismiss = { permanentDeleteCandidate = null },
            onConfirm = {
                scope.launch {
                    workspaceRepository.deletePagePermanently(page.pageId)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    trashStatus = "„${page.title}“ wurde endgültig gelöscht."
                    permanentDeleteCandidate = null
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Spacer(
            modifier = Modifier
                .size(width = 3.dp, height = 18.dp)
                .background(WorkspaceAccent.Amber, CircleShape),
        )
        Text(
            text = text,
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun QuietSettingsButton(
    label: String,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier.pressScale(interaction),
        shape = CircleShape,
        color = if (enabled) WorkspaceColors.SurfaceMuted else WorkspaceColors.SurfacePressed,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
        onClick = { if (enabled) onClick() },
        interactionSource = interaction,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            color = if (destructive) WorkspaceColors.Destructive else WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ThemePreferenceRow(
    selected: ThemePreference,
    onSelected: (ThemePreference) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ThemePreference.entries.forEach { preference ->
            val label = when (preference) {
                ThemePreference.System -> "System"
                ThemePreference.Light -> "Hell"
                ThemePreference.Dark -> "Dunkel"
            }
            val interaction = remember(preference) { MutableInteractionSource() }
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = if (selected == preference) WorkspaceColors.SurfacePressed else WorkspaceColors.Surface,
                border = BorderStroke(1.dp, WorkspaceColors.Divider),
                onClick = { onSelected(preference) },
                interactionSource = interaction,
            ) {
                Row(
                    modifier = Modifier
                        .pressScale(interaction)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (selected == preference) {
                        Icon(
                            WorkspaceIcons.Check,
                            contentDescription = null,
                            tint = WorkspaceAccent.Teal,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(5.dp))
                    }
                    Text(
                        text = label,
                        color = WorkspaceColors.TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun GeminiModelSetting(
    selectedModel: GeminiModel,
    onModelSelected: (GeminiModel) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Modell für Workspace-KI",
            color = WorkspaceColors.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
        )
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
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.size(30.dp),
                        shape = CircleShape,
                        color = if (selected) WorkspaceColors.TextPrimary else WorkspaceColors.SurfaceMuted,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = WorkspaceIcons.Check,
                                contentDescription = "Ausgewählt",
                                tint = WorkspaceColors.Surface,
                                modifier = Modifier.padding(7.dp),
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
private fun TrashSection(
    pages: List<TrashPage>,
    onRestore: (TrashPage) -> Unit,
    onDeletePermanent: (TrashPage) -> Unit,
) {
    if (pages.isEmpty()) {
        Text(
            text = "Der Papierkorb ist leer. Gelöschte Seiten erscheinen später hier.",
            color = WorkspaceColors.TextSecondary,
            style = MaterialTheme.typography.bodyLarge,
        )
        return
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = WorkspaceColors.Surface,
        border = BorderStroke(1.dp, WorkspaceColors.Divider),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            pages.forEachIndexed { index, page ->
                if (index > 0) ThinDivider()
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            WorkspaceIcons.page(page.icon),
                            contentDescription = null,
                            tint = WorkspaceColors.TextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = page.title,
                                color = WorkspaceColors.TextPrimary,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = page.parentTitle ?: "in Privat",
                                color = WorkspaceColors.TextSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuietSettingsButton("Wiederherstellen") { onRestore(page) }
                        QuietSettingsButton("Endgültig löschen", destructive = true) {
                            onDeletePermanent(page)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    body: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(body, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WorkspaceColors.Surface,
                checkedTrackColor = WorkspaceColors.TextPrimary,
                checkedBorderColor = WorkspaceColors.TextPrimary,
                uncheckedThumbColor = WorkspaceColors.TextTertiary,
                uncheckedTrackColor = WorkspaceColors.SurfaceMuted,
                uncheckedBorderColor = WorkspaceColors.Border,
                disabledCheckedThumbColor = WorkspaceColors.Surface,
                disabledCheckedTrackColor = WorkspaceColors.TextSecondary,
            ),
        )
    }
}

@Composable
private fun LocalStorageNotice(
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(WorkspaceAccent.Teal.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            WorkspaceIcons.Private,
            contentDescription = null,
            tint = WorkspaceAccent.Teal,
            modifier = Modifier.size(20.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(title, color = WorkspaceColors.TextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(body, color = WorkspaceColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun PermanentDeleteDialog(
    page: TrashPage,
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
                    text = "Endgültig löschen?",
                    color = WorkspaceColors.TextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "„${page.title}“ kann danach nicht wiederhergestellt werden.",
                    color = WorkspaceColors.TextSecondary,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    QuietSettingsButton("Abbrechen", onClick = onDismiss)
                    QuietSettingsButton("Endgültig löschen", destructive = true, onClick = onConfirm)
                }
            }
        }
    }
}
