package com.example.workspace.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.workspace.core.model.Settings
import com.example.workspace.core.model.ThemePreference
import com.example.workspace.core.model.GeminiModel
import com.example.workspace.data.AiRepository
import com.example.workspace.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiSettingsUiState(
    val apiKeyInput: String = "",
    val hasApiKey: Boolean = false,
    val isTesting: Boolean = false,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val aiRepository: AiRepository,
) : ViewModel() {
    val settings: StateFlow<Settings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = Settings(),
    )
    private val _aiState = MutableStateFlow(AiSettingsUiState(hasApiKey = aiRepository.hasApiKey()))
    val aiState: StateFlow<AiSettingsUiState> = _aiState

    fun updateWorkspaceName(value: String) {
        viewModelScope.launch {
            repository.updateWorkspaceName(value)
        }
    }

    fun updateOwnerName(value: String) {
        viewModelScope.launch {
            repository.updateOwnerName(value)
        }
    }

    fun updateAiModel(model: GeminiModel) {
        viewModelScope.launch {
            repository.updateAiModel(model)
        }
    }

    fun updateGreetingsEnabled(value: Boolean) {
        viewModelScope.launch {
            repository.updateGreetingsEnabled(value)
        }
    }

    fun updateThemePreference(value: ThemePreference) {
        viewModelScope.launch {
            repository.updateThemePreference(value)
        }
    }

    fun updateReduceMotion(value: Boolean) {
        viewModelScope.launch {
            repository.updateReduceMotion(value)
        }
    }

    fun updateApiKeyInput(value: String) {
        _aiState.update { it.copy(apiKeyInput = value, statusMessage = null) }
    }

    fun saveApiKey() {
        val value = _aiState.value.apiKeyInput.trim()
        if (value.isBlank()) {
            _aiState.update { it.copy(statusMessage = "Gib zuerst einen API-Key ein.") }
            return
        }
        aiRepository.saveApiKey(value)
        _aiState.update {
            it.copy(
                apiKeyInput = "",
                hasApiKey = aiRepository.hasApiKey(),
                statusMessage = "Der API-Key ist sicher auf diesem Gerät gespeichert.",
            )
        }
    }

    fun deleteApiKey() {
        aiRepository.clearApiKey()
        _aiState.update {
            it.copy(
                apiKeyInput = "",
                hasApiKey = false,
                statusMessage = "Der API-Key wurde entfernt.",
            )
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            val typedKey = _aiState.value.apiKeyInput.trim()
            if (typedKey.isNotBlank()) {
                aiRepository.saveApiKey(typedKey)
            }
            _aiState.update { it.copy(isTesting = true, statusMessage = null) }
            val error = aiRepository.testConnection()
            _aiState.update {
                it.copy(
                    apiKeyInput = "",
                    hasApiKey = aiRepository.hasApiKey(),
                    isTesting = false,
                    statusMessage = error ?: "Die Verbindung zur KI steht.",
                )
            }
        }
    }

    class Factory(
        private val repository: SettingsRepository,
        private val aiRepository: AiRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, aiRepository) as T
        }
    }
}
