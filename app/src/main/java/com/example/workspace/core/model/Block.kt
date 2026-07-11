package com.example.workspace.core.model

enum class BlockType {
    Paragraph,
    Heading1,
    Heading2,
    Heading3,
    BulletList,
    NumberedList,
    Todo,
    Quote,
    Callout,
    Divider,
    Toggle,
    ChildPage,
    Image,
    Code,
}

val BlockType.displayName: String
    get() = when (this) {
        BlockType.Paragraph -> "Absatz"
        BlockType.Heading1 -> "Überschrift 1"
        BlockType.Heading2 -> "Überschrift 2"
        BlockType.Heading3 -> "Überschrift 3"
        BlockType.BulletList -> "Bulletpoint"
        BlockType.NumberedList -> "Nummerierte Liste"
        BlockType.Todo -> "To-do"
        BlockType.Quote -> "Zitat"
        BlockType.Callout -> "Callout"
        BlockType.Divider -> "Trennlinie"
        BlockType.Toggle -> "Toggle"
        BlockType.ChildPage -> "Unterseite"
        BlockType.Image -> "Bild"
        BlockType.Code -> "Code"
    }

val BlockType.slashHint: String
    get() = when (this) {
        BlockType.Paragraph -> "Normaler Textblock"
        BlockType.Heading1 -> "Großer Abschnittstitel"
        BlockType.Heading2 -> "Mittlere Überschrift"
        BlockType.Heading3 -> "Kleine Überschrift"
        BlockType.BulletList -> "Punktliste"
        BlockType.NumberedList -> "Geordnete Liste"
        BlockType.Todo -> "Checkbox mit Text"
        BlockType.Quote -> "Ruhiger Zitatblock"
        BlockType.Callout -> "Hinweis mit weicher Fläche"
        BlockType.Divider -> "Feine Trennlinie"
        BlockType.Toggle -> "Einklappbarer Bereich"
        BlockType.ChildPage -> "Link zu einer Unterseite"
        BlockType.Image -> "Lokaler Bild-Platzhalter"
        BlockType.Code -> "Monospace Code-Block"
    }

data class Block(
    val id: String,
    val pageId: String,
    val type: BlockType,
    val content: String,
    val checked: Boolean,
    val position: Int,
    val createdAt: Long,
    val updatedAt: Long,
)
