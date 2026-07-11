package com.example.workspace.feature.database

import com.example.workspace.core.model.PageTemplate

object TemplateCatalog {
    val defaultTemplates: List<PageTemplate> = listOf(
        PageTemplate.Empty,
        PageTemplate.Note,
        PageTemplate.Tasks,
        PageTemplate.Project,
        PageTemplate.Weekly,
        PageTemplate.HabitTracker,
        PageTemplate.LearningPlan,
        PageTemplate.TrainingLog,
        PageTemplate.Journal,
        PageTemplate.MeetingNote,
    )
}
