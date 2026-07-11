package com.example.workspace.core.model

enum class AiCapabilityAccess { Read, WriteWithConfirmation }

data class WorkspaceAiCapability(
    val id: String,
    val access: AiCapabilityAccess,
    val description: String,
    val requiredInputs: List<String>,
    val returnedData: String,
    val reversible: Boolean,
    val destructive: Boolean,
)

object WorkspaceAiCapabilityRegistry {
    val capabilities: List<WorkspaceAiCapability> = listOf(
        read("SEARCH_PAGES", "Lokale Seiten und Blockinhalte durchsuchen", listOf("query"), "begrenzte Seitentreffer mit Pfad und Ausschnitt"),
        read("READ_PAGE", "Eine vorhandene, nicht gelöschte Seite lesen", listOf("pageId"), "Titel, Pfad, Metadaten und Blöcke"),
        read("READ_CHILD_PAGES", "Direkte und verschachtelte Unterseiten lesen", listOf("pageId"), "begrenzte Unterseiten"),
        read("READ_BLOCKS", "Blöcke einer Seite in Reihenfolge lesen", listOf("pageId"), "Block-IDs, Typen und Inhalte"),
        read("READ_DATABASE", "Eine lokale Datenbank und ihre Einträge lesen", listOf("databaseId"), "Datenbankname, Schema und begrenzte Einträge"),
        read("READ_DATABASE_SCHEMA", "Eigenschaften einer Datenbank lesen", listOf("databaseId"), "Property-IDs, Namen, Typen und Optionen"),
        read("SEARCH_DATABASE_ITEMS", "Datenbankeinträge über Titel und Property-Werte suchen", listOf("query"), "begrenzte Einträge mit Quellseite"),
        write("CREATE_PAGE", "Eine neue leere Seite anlegen", listOf("title", "parentPageId?"), "neue pageId", true, false),
        write("CREATE_STRUCTURED_PAGE", "Eine Seite mit validierten Blocktypen erzeugen", listOf("title", "parentPageId?", "blocks"), "neue pageId und Block-IDs", true, false),
        write("APPEND_BLOCKS", "Validierte Blöcke an eine Seite anhängen", listOf("pageId", "blocks"), "erzeugte Block-IDs", true, false),
        write("REPLACE_BLOCK", "Inhalt eines vorhandenen Blocks ersetzen", listOf("pageId", "blockId", "content"), "geänderter Block", true, false),
        write("UPDATE_PAGE_TITLE", "Seitentitel ändern", listOf("pageId", "title"), "geänderte Seite", true, false),
        write("CREATE_TASKS", "Einträge in einer vorhandenen Aufgaben-Datenbank erzeugen", listOf("databaseId", "titles"), "neue Item- und Seiten-IDs", true, false),
        write("UPDATE_DATABASE_ITEM", "Eine vorhandene Property eines Eintrags ändern", listOf("databaseId", "itemId", "propertyId", "value"), "geänderter Eintrag", true, false),
        write("CREATE_DATABASE_ITEM", "Eintrag in einer vorhandenen Datenbank erzeugen", listOf("databaseId", "title"), "neue itemId und pageId", true, false),
        write("MOVE_PAGE", "Seite unter eine andere vorhandene Seite verschieben", listOf("pageId", "parentPageId?"), "geänderte Seitenposition", true, false),
        write("DELETE_BLOCK", "Einen vorhandenen Block entfernen", listOf("pageId", "blockId"), "entfernter Block", true, true),
        write("DELETE_PAGE", "Eine Seite in den Papierkorb verschieben", listOf("pageId"), "Papierkorbeintrag", true, true),
    )

    val supportedGeneratedBlockTypes: Set<BlockType> = setOf(
        BlockType.Paragraph, BlockType.Heading1, BlockType.Heading2, BlockType.Heading3,
        BlockType.BulletList, BlockType.NumberedList, BlockType.Todo, BlockType.Quote,
        BlockType.Callout, BlockType.Divider, BlockType.Toggle, BlockType.Code,
    )

    val supportedDatabasePropertyTypes: Set<DatabasePropertyType> = DatabasePropertyType.entries.toSet()

    private fun read(id: String, description: String, inputs: List<String>, result: String) =
        WorkspaceAiCapability(id, AiCapabilityAccess.Read, description, inputs, result, false, false)

    private fun write(
        id: String,
        description: String,
        inputs: List<String>,
        result: String,
        reversible: Boolean,
        destructive: Boolean,
    ) = WorkspaceAiCapability(id, AiCapabilityAccess.WriteWithConfirmation, description, inputs, result, reversible, destructive)
}
