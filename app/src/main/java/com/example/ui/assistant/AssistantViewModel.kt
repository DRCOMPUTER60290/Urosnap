package com.example.ui.assistant

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AssistantTurn
import com.example.ai.GeminiAiService
import com.example.data.VoidingEntry
import com.example.domain.StatsCalculator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "AssistantViewModel"

data class ChatUiMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AssistantStatus {
    data object Idle : AssistantStatus
    data object Loading : AssistantStatus
    data class Error(val message: String, val lastQuestion: String) : AssistantStatus
}

class AssistantViewModel(
    private val aiService: GeminiAiService
) : ViewModel() {

    private var nextId = 1L

    private val _messages = MutableStateFlow<List<ChatUiMessage>>(emptyList())
    val messages: StateFlow<List<ChatUiMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow<AssistantStatus>(AssistantStatus.Idle)
    val status: StateFlow<AssistantStatus> = _status.asStateFlow()

    fun clearConversation() {
        _messages.value = emptyList()
        _status.value = AssistantStatus.Idle
    }

    fun sendQuestion(
        question: String,
        entries: List<VoidingEntry>,
        nightStartHour: Int,
        nightEndHour: Int
    ) {
        val trimmed = question.trim()
        if (trimmed.isEmpty() || _status.value is AssistantStatus.Loading) return

        val priorHistory = _messages.value.filter { !it.isStreaming }.map {
            AssistantTurn(isUser = it.isUser, text = it.text)
        }
        val userMsg = ChatUiMessage(id = nextId++, isUser = true, text = trimmed)
        val pendingBotId = nextId++
        _messages.value = _messages.value + userMsg + ChatUiMessage(
            id = pendingBotId,
            isUser = false,
            text = "",
            isStreaming = true
        )
        _status.value = AssistantStatus.Loading

        viewModelScope.launch {
            try {
                val context = StatsCalculator.buildAssistantContext(
                    entries = entries,
                    nightStartHour = nightStartHour,
                    nightEndHour = nightEndHour
                )
                val fullReply = aiService.askAssistantStream(
                    question = trimmed,
                    statsContext = context,
                    history = priorHistory,
                    onChunk = { accumulated ->
                        _messages.value = _messages.value.map { msg ->
                            if (msg.id == pendingBotId) msg.copy(text = accumulated, isStreaming = true) else msg
                        }
                    }
                )
                if (fullReply.isBlank()) {
                    throw IllegalStateException("Gemini n’a renvoyé aucune réponse.")
                }
                _messages.value = _messages.value.map { msg ->
                    if (msg.id == pendingBotId) msg.copy(text = fullReply, isStreaming = false) else msg
                }
                _status.value = AssistantStatus.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Assistant stream timed out", e)
                removeMessage(pendingBotId)
                _status.value = AssistantStatus.Error(
                    "La réponse a expiré. Vérifiez votre connexion Internet et réessayez.",
                    trimmed
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Assistant query failed", e)
                removeMessage(pendingBotId)
                _status.value = AssistantStatus.Error(
                    e.localizedMessage ?: "Erreur lors de l’interrogation de Gemini.",
                    trimmed
                )
            }
        }
    }

    private fun removeMessage(id: Long) {
        _messages.value = _messages.value.filterNot { it.id == id }
    }
}
