package com.example.workspace.core.model

enum class ThemePreference {
    System,
    Light,
    Dark,
}

enum class GeminiModel(
    val modelName: String,
    val title: String,
    val description: String,
    val usesThinking: Boolean = false,
) {
    FlashLite(
        modelName = "gemini-3.1-flash-lite",
        title = "Schnell",
        description = "Für kurze Fragen und schnelle Antworten.",
    ),
    Flash(
        modelName = "gemini-3-flash-preview",
        title = "Ausgewogen",
        description = "Für die meisten Fragen in deinem Workspace.",
    ),
    Pro(
        modelName = "gemini-2.5-pro",
        title = "Expert",
        description = "Für komplexe Zusammenhänge und Planung.",
        usesThinking = true,
    );

    companion object {
        fun fromModelName(value: String?): GeminiModel {
            val normalized = value?.trim()
            return entries.firstOrNull { it.modelName == normalized }
                ?: FlashLite.takeIf { normalized == "gemini-3.1-flash-lite-preview" }
                ?: Flash
        }
    }
}

data class Settings(
    val workspaceName: String = "Workspace",
    val ownerName: String = "Jonas",
    val aiModelName: String = "gemini-3-flash-preview",
    val greetingsEnabled: Boolean = true,
    val themePreference: ThemePreference = ThemePreference.System,
    val reduceMotion: Boolean = false,
    val languageTag: String = "de",
) {
    val aiModel: GeminiModel
        get() = GeminiModel.fromModelName(aiModelName)
}
