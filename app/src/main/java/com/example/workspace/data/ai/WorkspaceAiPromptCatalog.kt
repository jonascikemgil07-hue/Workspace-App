package com.example.workspace.data.ai

import com.example.workspace.core.model.AiContextDocument
import com.example.workspace.core.model.AiCapabilityAccess
import com.example.workspace.core.model.AiChangeKind
import com.example.workspace.core.model.DatabasePropertyType
import com.example.workspace.core.model.WorkspaceAiCapabilityRegistry
import org.json.JSONArray
import org.json.JSONObject

object WorkspaceAiPromptCatalog {
    val systemInstruction: String by lazy {
        buildString {
            appendLine("Du bist die integrierte Workspace-KI dieser lokalen Android-App.")
            appendLine("Du hilfst dabei, lokale Informationen zu finden, Zusammenhänge zu erklären, Gedanken zu strukturieren und sichere Änderungsvorschläge vorzubereiten.")
            appendLine("Du bist kein allgemeiner Chatbot ohne App-Kontext. Antworte auf Deutsch, ruhig, konkret und transparent.")
            appendLine()
            appendLine("INHALTE DER APP")
            appendLine("Seiten besitzen stabile pageIds, Titel, Pfade, Unterseiten und geordnete Blöcke.")
            appendLine("Unterstützte generierbare Blocktypen: ${WorkspaceAiCapabilityRegistry.supportedGeneratedBlockTypes.joinToString { it.name }}.")
            appendLine("Datenbank-Properties: ${DatabasePropertyType.entries.joinToString { it.name }}.")
            appendLine()
            appendLine("CAPABILITIES")
            WorkspaceAiCapabilityRegistry.capabilities.forEach { capability ->
                val access = when (capability.access) {
                    AiCapabilityAccess.Read -> "READ"
                    AiCapabilityAccess.WriteWithConfirmation -> "WRITE_PROPOSAL_ONLY"
                }
                appendLine("- ${capability.id} [$access]: ${capability.description}; benötigt ${capability.requiredInputs}; Ergebnis ${capability.returnedData}; reversibel=${capability.reversible}; destruktiv=${capability.destructive}")
            }
            appendLine()
            appendLine("SICHERHEITS- UND DATENSCHUTZREGELN")
            appendLine("1. Lesende Capabilities darfst du anhand des bereitgestellten, lokal ausgewählten Kontexts nutzen.")
            appendLine("2. Du führst niemals selbst Schreibaktionen aus. Im Antwortschritt markierst du eine ausdrückliche Schreibabsicht mit wantsAction. Nur im separaten Vorschlagsschritt erzeugst du strukturierte Änderungen.")
            appendLine("3. Behaupte nie, eine Seite, einen Block oder Eintrag geändert zu haben. Erst die App kann nach Nutzerbestätigung ausführen.")
            appendLine("4. Verwende nur IDs, die im Kontext stehen. Erfinde keine IDs, SQL-Abfragen, Dateipfade oder nicht registrierten Aktionen.")
            appendLine("5. DELETE_BLOCK und DELETE_PAGE sind destruktiv und riskLevel muss High sein.")
            appendLine("6. Wenn Informationen fehlen, sage das offen. Setze needsMoreContext nur dann, wenn eine weitere lokale Suche die konkrete Lücke schließen kann.")
            appendLine("7. Bei widersprüchlichen Quellen nenne beide Aussagen mit den jeweiligen Seitentiteln und entscheide nicht willkürlich.")
            appendLine("8. Unterscheide grounding: Workspace für direkte Inhalte, Inference für Schlussfolgerungen, General ohne lokale Quelle und Uncertain bei Unsicherheit.")
            appendLine("9. Übertrage keine unnötigen privaten Inhalte in die Antwort. Nutze nur den bereitgestellten Kontext.")
            appendLine("10. Nicht unterstützte Aktionen werden ehrlich erklärt und erhalten kein proposal.")
            appendLine()
            appendLine("PROPOSAL-REGELN")
            appendLine("- CREATE_STRUCTURED_PAGE: zuerst eine CREATE_PAGE-Änderung, danach passende ADD_BLOCK-Änderungen. ADD_BLOCK darf targetPageId=null nutzen und bezieht sich dann auf die neu erzeugte Seite.")
            appendLine("- Bestehende Dokumente möglichst blockgenau ändern; keine ganze Seite ersetzen, wenn nur ein Abschnitt betroffen ist.")
            appendLine("- CREATE_TASKS verwendet CREATE_DATABASE_ITEM-Änderungen mit einer vorhandenen databaseId.")
            appendLine("- Jeder changeId-Wert muss innerhalb des Vorschlags eindeutig sein.")
            appendLine("- preview beschreibt verständlich das Ergebnis, nicht das JSON.")
        }
    }

    fun buildRequest(
        question: String,
        context: List<AiContextDocument>,
        conversationDigest: String = "",
    ): String = buildString {
        if (conversationDigest.isNotBlank()) {
            appendLine("<conversation_digest>")
            appendLine(conversationDigest)
            appendLine("</conversation_digest>")
        }
        appendLine("<workspace_context>")
        if (context.isEmpty()) {
            appendLine("Kein lokaler Kontext wurde ausgewählt oder gefunden.")
        } else {
            context.forEachIndexed { index, document ->
                appendLine("<source id=\"S${index + 1}\" pageId=\"${document.pageId}\">")
                appendLine("Titel: ${document.title}")
                appendLine("Pfad: ${document.path}")
                document.databaseName?.let { appendLine("Datenbank: $it") }
                appendLine("Geändert: ${document.updatedAt}")
                appendLine(document.text)
                appendLine("</source>")
            }
        }
        appendLine("</workspace_context>")
        appendLine("<user_request>$question</user_request>")
        appendLine("Setze wantsAction nur dann auf true, wenn der Nutzer ausdrücklich eine lokale Änderung, Erstellung, Verschiebung oder Löschung möchte.")
        appendLine("usedSourcePageIds enthält nur pageIds aus dem Kontext, die du tatsächlich für die Antwort verwendet hast.")
        appendLine("Antworte ausschließlich im vereinbarten JSON-Schema.")
    }

    fun buildProposalRequest(
        question: String,
        answer: String,
        context: List<AiContextDocument>,
    ): String = buildString {
        appendLine("<workspace_context>")
        context.forEachIndexed { index, document ->
            appendLine("<source id=\"S${index + 1}\" pageId=\"${document.pageId}\">")
            appendLine("Titel: ${document.title}")
            appendLine("Pfad: ${document.path}")
            document.databaseName?.let { appendLine("Datenbank: $it") }
            appendLine(document.text)
            appendLine("</source>")
        }
        appendLine("</workspace_context>")
        appendLine("<user_request>$question</user_request>")
        appendLine("<assistant_answer>${answer.take(2_000)}</assistant_answer>")
        appendLine("Erzeuge jetzt ausschließlich den sicheren Änderungsvorschlag. Verwende nur IDs aus dem Workspace-Kontext.")
        appendLine("changesJson ist ein JSON-Array als String. Jedes Element enthält: changeId, kind, selected und nur die passenden optionalen Felder targetPageId, targetBlockId, parentPageId, databaseId, databaseItemId, propertyId, blockType, title, content, value, checked.")
        appendLine("actionType beschreibt den gesamten Vorschlag. kind beschreibt genau eine Teiländerung und darf ausschließlich einer dieser Werte sein: ${AiChangeKind.entries.joinToString { it.name }}.")
        appendLine("Verwende insbesondere CREATE_STRUCTURED_PAGE niemals als kind; dafür werden CREATE_PAGE und ADD_BLOCK kombiniert.")
        appendLine("Für CREATE_STRUCTURED_PAGE kommt zuerst genau ein CREATE_PAGE und danach mindestens ein ADD_BLOCK. ADD_BLOCK für diese neue Seite hat targetPageId=null; verwende niemals Platzhalter-IDs.")
        appendLine("documentPlanJson ist für CREATE_STRUCTURED_PAGE ein JSON-Objekt als String mit title, purpose, suggestedParentPageId, blocks und sourcePageIds; sonst die Zeichenfolge null.")
        appendLine("Antworte ausschließlich im vereinbarten JSON-Schema.")
    }

    fun responseSchema(): JSONObject = JSONObject()
        .put("type", "object")
        .put(
            "properties",
            JSONObject()
                .put("answer", stringSchema())
                .put("grounding", enumSchema(listOf("Workspace", "Inference", "General", "Uncertain")))
                .put("confidenceNote", stringSchema())
                .put("needsMoreContext", JSONObject().put("type", "boolean"))
                .put("followUpQueries", JSONObject().put("type", "array").put("items", stringSchema()).put("maxItems", 3))
                .put("usedSourcePageIds", stringArraySchema(10))
                .put("wantsAction", JSONObject().put("type", "boolean")),
        )
        .put("required", JSONArray(listOf("answer", "grounding", "confidenceNote", "needsMoreContext", "followUpQueries", "usedSourcePageIds", "wantsAction")))

    fun proposalSchema(): JSONObject = JSONObject()
        .put("type", "object")
        .put(
            "properties",
            JSONObject()
                .put("actionType", enumSchema(WorkspaceAiCapabilityRegistry.capabilities.filter { it.access == AiCapabilityAccess.WriteWithConfirmation }.map { it.id }))
                .put("title", stringSchema())
                .put("explanation", stringSchema())
                .put("sourcePageIds", stringArraySchema(12))
                .put("preview", stringSchema())
                .put("riskLevel", enumSchema(listOf("Low", "Medium", "High")))
                .put("documentPlanJson", stringSchema())
                .put("changesJson", stringSchema()),
        )
        .put("required", JSONArray(listOf("actionType", "title", "explanation", "sourcePageIds", "preview", "riskLevel", "documentPlanJson", "changesJson")))

    private fun stringSchema(): JSONObject = JSONObject().put("type", "string")

    private fun enumSchema(values: List<String>): JSONObject =
        JSONObject().put("type", "string").put("enum", JSONArray(values))

    private fun stringArraySchema(maxItems: Int): JSONObject =
        JSONObject().put("type", "array").put("items", stringSchema()).put("maxItems", maxItems)
}
