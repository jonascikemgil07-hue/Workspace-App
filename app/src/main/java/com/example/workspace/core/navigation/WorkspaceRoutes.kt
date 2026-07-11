package com.example.workspace.core.navigation

object WorkspaceRoutes {
    const val Home = "home"
    const val Search = "search"
    const val Ai = "ai"
    const val AiNewChat = "ai/new"
    const val AiContextPattern = "ai/context/{pageId}"
    const val Activity = "activity"
    const val Settings = "settings"
    const val EditorPattern = "editor/{pageId}"
    const val DatabasePattern = "database/{databaseId}?view={view}"

    fun editor(pageId: String): String = "editor/$pageId"
    fun aiContext(pageId: String): String = "ai/context/$pageId"
    fun database(databaseId: String, view: String? = null): String =
        if (view == null) "database/$databaseId?view=" else "database/$databaseId?view=$view"
}
