package com.example.workspace.core.model

data class Page(
    val id: String,
    val workspaceId: String,
    val parentPageId: String?,
    val title: String,
    val icon: String?,
    val sortOrder: Int,
    val isArchived: Boolean,
    val isDeleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val lastOpenedAt: Long?,
)

data class PageSummary(
    val id: String,
    val title: String,
    val icon: String?,
    val parentTitle: String?,
    val snippet: String?,
    val updatedAt: Long,
    val lastOpenedAt: Long?,
    val isFavorite: Boolean,
    val hasChildren: Boolean,
)

data class SearchResult(
    val pageId: String,
    val title: String,
    val icon: String?,
    val parentTitle: String?,
    val snippet: String?,
    val updatedAt: Long,
)
