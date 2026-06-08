package com.pet.desktop.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.domain.model.PetState
import com.pet.desktop.domain.repository.PetRepository
import com.pet.desktop.domain.usecase.DecayStatsUseCase
import com.pet.desktop.domain.usecase.ProactiveSpeechUseCase
import com.pet.desktop.domain.usecase.SelectAnimationUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PetStateViewModel @Inject constructor(
    private val petRepository: PetRepository,
    private val decayStatsUseCase: DecayStatsUseCase,
    private val selectAnimationUseCase: SelectAnimationUseCase,
    private val proactiveSpeechUseCase: ProactiveSpeechUseCase
) : ViewModel() {

    private val _petState = MutableStateFlow(PetState())
    val petState: StateFlow<PetState> = _petState.asStateFlow()

    private val _currentAnimation = MutableStateFlow(PetAnimation.IDLE)
    val currentAnimation: StateFlow<PetAnimation> = _currentAnimation.asStateFlow()

    private val _proactiveSpeech = MutableSharedFlow<String>()
    val proactiveSpeech: SharedFlow<String> = _proactiveSpeech.asSharedFlow()

    init {
        viewModelScope.launch {
            petRepository.observeState().collect { state ->
                _petState.value = state
                _currentAnimation.value = selectAnimationUseCase(state)
            }
        }
        startStatDecayLoop()
        startProactiveSpeechLoop()
    }

    fun feed() {
        viewModelScope.launch {
            val state = petRepository.getState()
            petRepository.updateState(
                state.copy(
                    hunger = (state.hunger + 20).coerceAtMost(100)
                ).addXp(5)
            )
        }
    }

    fun play() {
        viewModelScope.launch {
            val state = petRepository.getState()
            petRepository.updateState(
                state.copy(
                    happiness = (state.happiness + 15).coerceAtMost(100),
                    energy = (state.energy - 10).coerceAtLeast(0)
                ).addXp(5)
            )
        }
    }

    fun resetEmotion() {
        viewModelScope.launch {
            val state = petRepository.getState()
            if (state.currentEmotion != Emotion.NEUTRAL) {
                petRepository.updateState(state.copy(currentEmotion = Emotion.NEUTRAL))
            }
        }
    }

    private fun startStatDecayLoop() {
        viewModelScope.launch {
            while (true) {
                delay(15 * 60 * 1000L) // 15 minutes
                decayStatsUseCase()
            }
        }
    }

    private fun startProactiveSpeechLoop() {
        viewModelScope.launch {
            while (true) {
                delay((10..30).random() * 60 * 1000L)
                val speech = proactiveSpeechUseCase(_petState.value)
                if (speech != null) {
                    _proactiveSpeech.emit(speech)
                }
            }
        }
    }
}
