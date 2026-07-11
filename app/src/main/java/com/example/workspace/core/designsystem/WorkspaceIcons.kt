package com.example.workspace.core.designsystem

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Title
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object WorkspaceIcons {
    val Account = Icons.Outlined.AccountCircle
    val Add = Icons.Outlined.Add
    val Back = Icons.AutoMirrored.Outlined.ArrowBack
    val Callout = Icons.Outlined.ChatBubbleOutline
    val Chat = Icons.Outlined.ChatBubbleOutline
    val Check = Icons.Outlined.Check
    val Checkbox = Icons.Outlined.CheckBox
    val CheckboxEmpty = Icons.Outlined.CheckBoxOutlineBlank
    val Close = Icons.Outlined.Close
    val Copy = Icons.Outlined.ContentCopy
    val Delete = Icons.Outlined.Delete
    val Divider = Icons.Outlined.HorizontalRule
    val Edit = Icons.Outlined.Edit
    val Expand = Icons.Outlined.ExpandMore
    val Home = Icons.Outlined.Home
    val Inbox = Icons.Outlined.Inbox
    val More = Icons.Outlined.MoreHoriz
    val Move = Icons.AutoMirrored.Outlined.DriveFileMove
    val Private = Icons.Outlined.Lock
    val Search = Icons.Outlined.Search
    val Settings = Icons.Outlined.Settings
    val Star = Icons.Outlined.Star
    val StarBorder = Icons.Outlined.StarBorder
    val Text = Icons.AutoMirrored.Outlined.Notes
    val Title = Icons.Outlined.Title
    val Chevron = Icons.AutoMirrored.Outlined.KeyboardArrowRight

    val Ai: ImageVector by lazy {
        ImageVector.Builder(
            name = "AiSparkle",
            defaultWidth = 24.0.dp,
            defaultHeight = 24.0.dp,
            viewportWidth = 24.0f,
            viewportHeight = 24.0f,
        ).path(
            fill = SolidColor(Color.Black),
            pathFillType = PathFillType.EvenOdd,
        ) {
            moveTo(12.0f, 2.0f)
            curveTo(12.8f, 6.5f, 17.5f, 9.5f, 22.0f, 12.0f)
            curveTo(17.5f, 13.5f, 12.8f, 17.5f, 12.0f, 22.0f)
            curveTo(11.2f, 17.5f, 6.5f, 13.5f, 2.0f, 12.0f)
            curveTo(6.5f, 9.5f, 11.2f, 6.5f, 12.0f, 2.0f)
            close()
        }.build()
    }

    fun page(icon: String?): ImageVector = when (icon) {
        "home" -> Icons.Outlined.Home
        "tasks", "checklist", "taskdb" -> Icons.Outlined.CheckBox
        "project", "database", "projects", "projectspace" -> Icons.Outlined.Folder
        "calendar", "weekplan", "traininglog" -> Icons.Outlined.DateRange
        "note", "quicknote", "learningplan" -> Icons.AutoMirrored.Outlined.Notes
        "move" -> Icons.AutoMirrored.Outlined.ArrowForward
        else -> Icons.Outlined.Description
    }
}
