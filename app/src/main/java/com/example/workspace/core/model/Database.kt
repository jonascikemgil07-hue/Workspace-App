package com.example.workspace.core.model

enum class WorkspaceDatabaseType(val label: String) {
    Tasks("Aufgaben"),
    Projects("Projekte"),
    Habits("Gewohnheiten"),
    Custom("Freie Datenbank"),
}

enum class DatabasePropertyType(val label: String) {
    Title("Titel"),
    Status("Status"),
    Priority("Priorität"),
    Tags("Tags"),
    Date("Datum"),
    Checkbox("Checkbox"),
    Number("Zahl"),
    Text("Text"),
    Url("URL"),
    CreatedAt("Erstellt"),
    UpdatedAt("Geändert"),
}

enum class DatabaseViewType(val label: String) {
    Table("Tabelle"),
    List("Liste"),
    Kanban("Board"),
}

data class WorkspaceDatabase(
    val id: String,
    val workspaceId: String,
    val name: String,
    val type: WorkspaceDatabaseType,
    val pageId: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class DatabaseProperty(
    val id: String,
    val databaseId: String,
    val name: String,
    val type: DatabasePropertyType,
    val sortOrder: Int,
    val options: String?,
)

data class DatabaseView(
    val id: String,
    val databaseId: String,
    val name: String,
    val type: DatabaseViewType,
    val groupByPropertyId: String?,
    val sortOrder: Int,
)

data class DatabaseItemSummary(
    val id: String,
    val databaseId: String,
    val pageId: String,
    val title: String,
    val icon: String?,
    val status: String?,
    val priority: String?,
    val tags: String?,
    val date: String?,
    val checked: Boolean,
    val numberValue: Double?,
    val textValue: String?,
    val url: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PropertyValue(
    val propertyId: String,
    val propertyName: String,
    val propertyType: DatabasePropertyType,
    val value: String?,
    val checked: Boolean,
    val numberValue: Double?,
    val dateValue: Long?,
)

data class DatabaseItemDetail(
    val item: DatabaseItemSummary,
    val databaseName: String,
    val databaseType: WorkspaceDatabaseType,
    val properties: List<PropertyValue>,
)

/**
 * Kompakte Datenbank-Zusammenfassung für eine Seite, die selbst eine Datenbank trägt
 * (z. B. die Vorlage "Aufgaben-Datenbank"). Der Editor nutzt sie, um direkt ein echtes,
 * funktionsfähiges Aufgaben-Panel unter dem Seiteninhalt anzuzeigen.
 */
data class DatabasePagePanel(
    val database: WorkspaceDatabase,
    val items: List<DatabaseItemSummary>,
)
