package com.pet.desktop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pet.desktop.careloop.voice.TimeAgentVoiceProfileStore
import com.pet.desktop.careloop.voice.VoiceReplyManager
import com.pet.desktop.domain.model.ChatMessage
import com.pet.desktop.domain.model.LlmResponse
import com.pet.desktop.domain.repository.ChatRepository
import com.pet.desktop.domain.usecase.ProcessChatUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val processChatUseCase: ProcessChatUseCase,
    private val voiceReplyManager: VoiceReplyManager,
    private val voiceProfileStore: TimeAgentVoiceProfileStore
) : ViewModel() {

    val messages: StateFlow<List<ChatMessage>> = chatRepository.observeRecent(50)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _llmResponse = MutableSharedFlow<LlmResponse>()
    val llmResponse: SharedFlow<LlmResponse> = _llmResponse.asSharedFlow()

    fun sendMessage(text: String) {
        if (_isLoading.value) return

        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = processChatUseCase(text)
                _llmResponse.emit(response)
                launchVoiceReply(response.text)
            } catch (e: Exception) {
                chatRepository.addMessage(
                    ChatMessage(
                        role = ChatMessage.Role.PET,
                        content = "呜...我脑子有点转不过来了 (${e.message?.take(50)})"
                    )
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun launchVoiceReply(text: String) {
        viewModelScope.launch {
            runCatching {
                voiceReplyManager.speakReply(
                    replyText = text,
                    profile = voiceProfileStore.currentProfile()
                )
            }
        }
    }
}
