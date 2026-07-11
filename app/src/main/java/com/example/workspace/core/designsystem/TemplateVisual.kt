package com.example.workspace.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Zentrale, warme Akzentpalette. Mitteltonige Farben, die in Light und Dark ruhig wirken, wenn sie
 * mit niedriger Deckkraft über Flächen gelegt oder als Icon-Tint genutzt werden. Dieselben Töne
 * tauchen im Vorlagen-Browser auf, damit die ganze App eine gemeinsame Farbsprache hat.
 */
object WorkspaceAccent {
    val Blue = Color(0xFF4F7C9A)
    val Violet = Color(0xFF8B6F9E)
    val Green = Color(0xFF6D7F45)
    val Amber = Color(0xFF9C7A3A)
    val Slate = Color(0xFF54748D)
    val Terracotta = Color(0xFF9A6A52)
    val Teal = Color(0xFF5E7E70)
    val Rose = Color(0xFF9E6F7B)
}

/**
 * Warmer Akzent für ein beliebiges Seiten-Icon. Damit bekommt jede Seite in Listen, Karten und
 * dem Seitenbaum einen dezenten, konsistenten Farbtupfer statt eines reinen Graus.
 */
fun accentForIcon(icon: String?): Color = when (icon) {
    "note", "quicknote" -> WorkspaceAccent.Blue
    "calendar", "weekplan", "learningplan" -> WorkspaceAccent.Violet
    "tasks", "checklist", "taskdb" -> WorkspaceAccent.Green
    "project", "projects", "projectspace" -> WorkspaceAccent.Amber
    "database" -> WorkspaceAccent.Slate
    "run", "traininglog" -> WorkspaceAccent.Terracotta
    "school" -> WorkspaceAccent.Blue
    "home" -> WorkspaceAccent.Amber
    else -> WorkspaceAccent.Teal
}

/**
 * Kleines, zentrales Template-Designsystem.
 *
 * Vorlagen dürfen etwas ausdrucksstärker sein als normale Seiten, bleiben aber im ruhigen,
 * warmen Workspace-Stil. Die Identität wird aus dem Seiten-Icon abgeleitet, damit weder eine
 * Schema-Migration noch zusätzliche Felder nötig sind: bestehende und neue Seiten bekommen den
 * gleichen dezenten Akzent.
 */
data class TemplateVisual(
    val accent: Color,
    val icon: String,
    val label: String,
    /** Kurze, funktionale Bildunterschrift für das Header-Band – gibt jeder Kategorie Kontext. */
    val caption: String,
)

/**
 * Liefert die visuelle Identität für eine Vorlagenseite oder `null` für neutrale Seiten
 * (leere Seite, Dashboard, Unterseiten ohne Vorlagencharakter). Nur bekannte Vorlagen-Icons
 * bekommen einen Header, damit gewöhnliche Seiten schlicht bleiben.
 */
fun templateVisualForIcon(icon: String?): TemplateVisual? = when (icon) {
    // Überarbeitete Vorlagen mit eigener Identität (eigene Icon-Keys, eigenes Editor-Layout).
    "quicknote" -> TemplateVisual(accent = WorkspaceAccent.Blue, icon = "quicknote", label = "Schnelle Notiz", caption = "Gedanke sofort festhalten")
    "weekplan" -> TemplateVisual(accent = WorkspaceAccent.Violet, icon = "weekplan", label = "Wochenplan", caption = "Diese Woche im Blick")
    "taskdb" -> TemplateVisual(accent = WorkspaceAccent.Green, icon = "taskdb", label = "Aufgaben", caption = "Aufgaben-Arbeitsbereich")
    "projectspace" -> TemplateVisual(accent = WorkspaceAccent.Amber, icon = "projectspace", label = "Projektraum", caption = "Fortschritt & Entscheidungen")
    "learningplan" -> TemplateVisual(accent = WorkspaceAccent.Violet, icon = "learningplan", label = "Lernraum", caption = "Verstehen & wiederholen")
    "traininglog" -> TemplateVisual(accent = WorkspaceAccent.Terracotta, icon = "traininglog", label = "Training", caption = "Einheit bewusst festhalten")
    // Weitere Vorlagen behalten den ruhigen, gemeinsamen Header (kein eigenes Sonderlayout).
    "note" -> TemplateVisual(accent = WorkspaceAccent.Blue, icon = "note", label = "Notiz", caption = "Schnell festhalten")
    "calendar" -> TemplateVisual(accent = WorkspaceAccent.Violet, icon = "calendar", label = "Planung", caption = "Fokus für die Woche")
    "tasks", "checklist" -> TemplateVisual(accent = WorkspaceAccent.Green, icon = "tasks", label = "Aufgaben", caption = "Status & Prioritäten")
    "project", "projects" -> TemplateVisual(accent = WorkspaceAccent.Amber, icon = "project", label = "Projekt", caption = "Ziel & nächste Schritte")
    "database" -> TemplateVisual(accent = WorkspaceAccent.Slate, icon = "database", label = "Datenbank", caption = "Einträge & Ansichten")
    else -> null
}
