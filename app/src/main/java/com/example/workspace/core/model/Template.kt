package com.example.workspace.core.model

enum class PageTemplate(
    val title: String,
    val description: String,
) {
    Empty("Leere Seite", "Ein ruhiger Start ohne vorgefüllte Struktur"),
    Note("Schnelle Notiz", "Halte Gedanken fest und mache bei Bedarf eine Seite daraus"),
    Tasks("Aufgabenliste", "Heute, diese Woche und später in klaren To-dos"),
    Project("Projektübersicht", "Ziel, nächster Schritt, Aufgaben und offene Punkte"),
    Weekly("Wochenplanung", "Was wichtig ist, was ansteht und was du mitnehmen möchtest"),
    HabitTracker("Habit Tracker", "Gewohnheiten für eine Woche sichtbar verfolgen"),
    ProjectPlan("Projektplan", "Ein kompakter Rahmen für Ziel, Schritte und Entscheidungen"),
    TaskDatabase("Aufgaben-Datenbank", "Aufgaben mit Status, Priorität und ruhigem Board"),
    LearningPlan("Lernplan", "Thema, Lernziele, Material und nächster Lernschritt"),
    TrainingLog("Trainingslog", "Einheit, Belastung, Gefühl und nächste Idee"),
    Journal("Tagesreflexion", "Ein ruhiger Rahmen für Gedanken und Rückblick"),
    MeetingNote("Meeting-Notiz", "Agenda, Entscheidungen und nächste Schritte an einem Ort"),
    CustomDatabase("Freie Datenbank", "Eigene Einträge mit Eigenschaften und Ansichten"),
}
