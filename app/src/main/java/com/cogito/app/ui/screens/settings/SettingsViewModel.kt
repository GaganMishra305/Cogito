package com.cogito.app.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cogito.app.api.ApiKeyManager
import com.cogito.app.api.gemini.GeminiClient
import com.cogito.app.api.gemini.GeminiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import android.content.Context
import com.cogito.app.notification.AntiDoomscrollNotificationManager

data class SettingsUiState(
    val apiKeyInput: String = "",
    val selectedModel: String = ApiKeyManager.DEFAULT_MODEL,
    val isTestingKey: Boolean = false,
    val validationMessage: String? = null,
    val isValidationSuccess: Boolean = false,
    val isApiKeyConfigured: Boolean = false,
    val isNudgesEnabled: Boolean = true,
    val nudgeTestFeedback: String? = null
)

class SettingsViewModel(
    private val apiKeyManager: ApiKeyManager,
    private val geminiClient: GeminiClient,
    private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            apiKeyInput = apiKeyManager.getApiKey(),
            selectedModel = apiKeyManager.getSelectedModel(),
            isApiKeyConfigured = apiKeyManager.hasApiKey(),
            isNudgesEnabled = AntiDoomscrollNotificationManager.isNudgesEnabled(context)
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun updateApiKeyInput(key: String) {
        _uiState.update { it.copy(apiKeyInput = key, validationMessage = null) }
    }

    fun selectModel(model: String) {
        apiKeyManager.setSelectedModel(model)
        _uiState.update { it.copy(selectedModel = model) }
    }

    fun saveApiKey() {
        val key = _uiState.value.apiKeyInput.trim()
        apiKeyManager.setApiKey(key)
        _uiState.update {
            it.copy(
                isApiKeyConfigured = key.isNotEmpty(),
                validationMessage = "API Key saved successfully!",
                isValidationSuccess = true
            )
        }
    }

    fun testApiKey() {
        val key = _uiState.value.apiKeyInput.trim()
        if (key.isBlank()) {
            _uiState.update {
                it.copy(validationMessage = "Please enter an API key first.", isValidationSuccess = false)
            }
            return
        }

        apiKeyManager.setApiKey(key)

        viewModelScope.launch {
            _uiState.update { it.copy(isTestingKey = true, validationMessage = null) }
            val result = geminiClient.generateFlashcardsForTopic("Test", 1)
            when (result) {
                is GeminiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isTestingKey = false,
                            validationMessage = "Success! Gemini API key is valid and connected.",
                            isValidationSuccess = true,
                            isApiKeyConfigured = true
                        )
                    }
                }
                is GeminiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isTestingKey = false,
                            validationMessage = "Error: ${result.message}",
                            isValidationSuccess = false
                        )
                    }
                }
            }
        }
    }

    fun toggleNudges(enabled: Boolean) {
        AntiDoomscrollNotificationManager.setNudgesEnabled(context, enabled)
        _uiState.update { it.copy(isNudgesEnabled = enabled) }
    }

    fun sendTestNudge() {
        val posted = AntiDoomscrollNotificationManager.showMockNudge(context, isTest = true)
        _uiState.update {
            it.copy(
                nudgeTestFeedback = if (posted) {
                    "Mocking nudge dispatched! Check your notification drawer."
                } else {
                    "Unable to post notification. Check that notification permission is allowed."
                }
            )
        }
    }

    class Factory(
        private val apiKeyManager: ApiKeyManager,
        private val geminiClient: GeminiClient,
        private val context: Context
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(apiKeyManager, geminiClient, context) as T
        }
    }
}
