package com.example.workspace.core.model

data class TrashPage(
    val pageId: String,
    val title: String,
    val icon: String?,
    val parentTitle: String?,
    val snippet: String?,
    val deletedAt: Long,
)
