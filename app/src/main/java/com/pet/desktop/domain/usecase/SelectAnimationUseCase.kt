package com.pet.desktop.domain.usecase

import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetAnimation
import com.pet.desktop.domain.model.PetState
import javax.inject.Inject

class SelectAnimationUseCase @Inject constructor() {

    operator fun invoke(state: PetState, isInteracting: Boolean = false): PetAnimation {
        if (isInteracting) {
            return emotionToAnimation(state.currentEmotion)
        }

        if (state.energy < 20) return PetAnimation.IDLE

        return when {
            state.currentEmotion != Emotion.NEUTRAL -> emotionToAnimation(state.currentEmotion)
            state.energy < 30 -> PetAnimation.SLEEP
            Math.random() < 0.3 -> PetAnimation.WALK
            else -> PetAnimation.IDLE
        }
    }

    private fun emotionToAnimation(emotion: Emotion): PetAnimation = when (emotion) {
        Emotion.HAPPY, Emotion.EXCITED -> PetAnimation.HAPPY
        Emotion.SAD, Emotion.SHY -> PetAnimation.SAD
        Emotion.ANGRY -> PetAnimation.ANGRY
        Emotion.SURPRISED -> PetAnimation.SURPRISED
        Emotion.SLEEPY -> PetAnimation.SLEEP
        Emotion.NEUTRAL -> PetAnimation.IDLE
    }
}
