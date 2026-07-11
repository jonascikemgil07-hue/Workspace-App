package com.example.workspace.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.workspace.core.designsystem.QuietIconButton
import com.example.workspace.core.designsystem.WorkspaceAccent
import com.example.workspace.core.designsystem.WorkspaceColors
import com.example.workspace.core.designsystem.WorkspaceEmptyState
import com.example.workspace.core.designsystem.WorkspaceIcons

@Composable
fun ActivityRoute(
    onOpenHome: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewPage: () -> Unit,
) {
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
            TopWorkspaceNav(
                selected = HomeTab.Activity,
                onOpenSettings = onOpenSettings,
                onOpenHome = onOpenHome,
                onOpenAi = onOpenAi,
                onOpenActivity = {},
            )
            Spacer(Modifier.weight(1f))
            WorkspaceEmptyState(
                icon = WorkspaceIcons.Inbox,
                title = "Hier ist es ruhig",
                body = "Neue Hinweise zu deinen Seiten erscheinen hier, sobald es etwas zu sehen gibt.",
                accent = WorkspaceAccent.Teal,
                modifier = Modifier.padding(horizontal = 22.dp),
            )
            Spacer(Modifier.weight(1f))
        }
        HomeBottomBarForActivity(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            onOpenSearch = onOpenSearch,
            onOpenAi = onOpenAiChat,
            onNewPage = onNewPage,
        )
    }
}

@Composable
private fun HomeBottomBarForActivity(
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
