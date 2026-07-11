package com.example.workspace.core.database

import com.example.workspace.core.model.Block
import com.example.workspace.core.model.BlockType
import com.example.workspace.core.model.DatabaseItemDetail
import com.example.workspace.core.model.DatabaseItemSummary
import com.example.workspace.core.model.DatabaseProperty
import com.example.workspace.core.model.DatabasePropertyType
import com.example.workspace.core.model.DatabaseView
import com.example.workspace.core.model.DatabaseViewType
import com.example.workspace.core.model.Page
import com.example.workspace.core.model.PageSummary
import com.example.workspace.core.model.PropertyValue
import com.example.workspace.core.model.SearchResult
import com.example.workspace.core.model.TrashPage
import com.example.workspace.core.model.Workspace
import com.example.workspace.core.model.WorkspaceDatabase
import com.example.workspace.core.model.WorkspaceDatabaseType

fun WorkspaceEntity.asModel() = Workspace(
    id = id,
    name = name,
    createdAt = createdAt,
)

fun PageEntity.asModel() = Page(
    id = id,
    workspaceId = workspaceId,
    parentPageId = parentPageId,
    title = title,
    icon = icon,
    sortOrder = sortOrder,
    isArchived = isArchived,
    isDeleted = isDeleted,
    createdAt = createdAt,
    updatedAt = updatedAt,
    lastOpenedAt = lastOpenedAt,
)

fun BlockEntity.asModel() = Block(
    id = id,
    pageId = pageId,
    type = when (type) {
        "Text", "Paragraph" -> BlockType.Paragraph
        "Heading", "Heading1" -> BlockType.Heading1
        "Heading2" -> BlockType.Heading2
        "Heading3" -> BlockType.Heading3
        "BulletList" -> BlockType.BulletList
        "NumberedList" -> BlockType.NumberedList
        "Todo" -> BlockType.Todo
        "Quote" -> BlockType.Quote
        "Callout" -> BlockType.Callout
        "Divider" -> BlockType.Divider
        "Toggle" -> BlockType.Toggle
        "ChildPage" -> BlockType.ChildPage
        "Image" -> BlockType.Image
        "Code" -> BlockType.Code
        else -> BlockType.Paragraph
    },
    content = content,
    checked = checked,
    position = position,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun BlockType.asDatabaseValue(): String = when (this) {
    BlockType.Paragraph -> "Paragraph"
    BlockType.Heading1 -> "Heading1"
    BlockType.Heading2 -> "Heading2"
    BlockType.Heading3 -> "Heading3"
    BlockType.BulletList -> "BulletList"
    BlockType.NumberedList -> "NumberedList"
    BlockType.Todo -> "Todo"
    BlockType.Quote -> "Quote"
    BlockType.Callout -> "Callout"
    BlockType.Divider -> "Divider"
    BlockType.Toggle -> "Toggle"
    BlockType.ChildPage -> "ChildPage"
    BlockType.Image -> "Image"
    BlockType.Code -> "Code"
}

fun PageSummaryEntity.asModel() = PageSummary(
    id = id,
    title = title,
    icon = icon,
    parentTitle = parentTitle,
    snippet = snippet,
    updatedAt = updatedAt,
    lastOpenedAt = lastOpenedAt,
    isFavorite = isFavorite,
    hasChildren = hasChildren,
)

fun SearchResultEntity.asModel() = SearchResult(
    pageId = pageId,
    title = title,
    icon = icon,
    parentTitle = parentTitle,
    snippet = snippet,
    updatedAt = updatedAt,
)

fun TrashPageEntity.asModel() = TrashPage(
    pageId = pageId,
    title = title,
    icon = icon,
    parentTitle = parentTitle,
    snippet = snippet,
    deletedAt = deletedAt,
)

fun DatabaseEntity.asModel() = WorkspaceDatabase(
    id = id,
    workspaceId = workspaceId,
    name = name,
    type = databaseTypeFrom(type),
    pageId = pageId,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun DatabasePropertyEntity.asModel() = DatabaseProperty(
    id = id,
    databaseId = databaseId,
    name = name,
    type = propertyTypeFrom(type),
    sortOrder = sortOrder,
    options = options,
)

fun DatabaseViewEntity.asModel() = DatabaseView(
    id = id,
    databaseId = databaseId,
    name = name,
    type = viewTypeFrom(type),
    groupByPropertyId = groupByPropertyId,
    sortOrder = sortOrder,
)

fun DatabaseItemSummaryEntity.asModel() = DatabaseItemSummary(
    id = id,
    databaseId = databaseId,
    pageId = pageId,
    title = title,
    icon = icon,
    status = status,
    priority = priority,
    tags = tags,
    date = date,
    checked = checked,
    numberValue = numberValue,
    textValue = textValue,
    url = url,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun PropertyValueWithPropertyEntity.asModel() = PropertyValue(
    propertyId = propertyId,
    propertyName = propertyName,
    propertyType = propertyTypeFrom(propertyType),
    value = value,
    checked = checked,
    numberValue = numberValue,
    dateValue = dateValue,
)

fun WorkspaceDatabaseType.asDatabaseValue(): String = when (this) {
    WorkspaceDatabaseType.Tasks -> "Tasks"
    WorkspaceDatabaseType.Projects -> "Projects"
    WorkspaceDatabaseType.Habits -> "Habits"
    WorkspaceDatabaseType.Custom -> "Custom"
}

fun DatabasePropertyType.asDatabaseValue(): String = when (this) {
    DatabasePropertyType.Title -> "Title"
    DatabasePropertyType.Status -> "Status"
    DatabasePropertyType.Priority -> "Priority"
    DatabasePropertyType.Tags -> "Tags"
    DatabasePropertyType.Date -> "Date"
    DatabasePropertyType.Checkbox -> "Checkbox"
    DatabasePropertyType.Number -> "Number"
    DatabasePropertyType.Text -> "Text"
    DatabasePropertyType.Url -> "Url"
    DatabasePropertyType.CreatedAt -> "CreatedAt"
    DatabasePropertyType.UpdatedAt -> "UpdatedAt"
}

fun DatabaseViewType.asDatabaseValue(): String = when (this) {
    DatabaseViewType.Table -> "Table"
    DatabaseViewType.List -> "List"
    DatabaseViewType.Kanban -> "Kanban"
}

private fun databaseTypeFrom(value: String): WorkspaceDatabaseType = when (value) {
    "Projects" -> WorkspaceDatabaseType.Projects
    "Habits" -> WorkspaceDatabaseType.Habits
    "Custom" -> WorkspaceDatabaseType.Custom
    else -> WorkspaceDatabaseType.Tasks
}

private fun propertyTypeFrom(value: String): DatabasePropertyType = when (value) {
    "Status" -> DatabasePropertyType.Status
    "Priority" -> DatabasePropertyType.Priority
    "Tags" -> DatabasePropertyType.Tags
    "Date" -> DatabasePropertyType.Date
    "Checkbox" -> DatabasePropertyType.Checkbox
    "Number" -> DatabasePropertyType.Number
    "Text" -> DatabasePropertyType.Text
    "Url" -> DatabasePropertyType.Url
    "CreatedAt" -> DatabasePropertyType.CreatedAt
    "UpdatedAt" -> DatabasePropertyType.UpdatedAt
    else -> DatabasePropertyType.Title
}

private fun viewTypeFrom(value: String): DatabaseViewType = when (value) {
    "List" -> DatabaseViewType.List
    "Kanban" -> DatabaseViewType.Kanban
    else -> DatabaseViewType.Table
}
