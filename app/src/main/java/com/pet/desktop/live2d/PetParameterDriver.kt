package com.pet.desktop.live2d

import com.pet.desktop.domain.model.Emotion
import com.pet.desktop.domain.model.PetState

data class FaceParams(
    val smile: Float = 0f,
    val headAngleY: Float = 0f,
    val headAngleZ: Float = 0f,
    val eyeOpenL: Float = 1f,
    val eyeOpenR: Float = 1f
)

object PetParameterDriver {

    fun driveFromFace(model: PetModel, face: FaceParams) {
        model.setParam("smile", face.smile)
        model.setParam("head_y", face.headAngleY / 30f)
        model.setParam("head_z", face.headAngleZ / 20f)
        model.setParam("eye_l", face.eyeOpenL)
        model.setParam("eye_r", face.eyeOpenR)
    }

    fun driveFromState(model: PetModel, state: PetState) {
        val emotionVal = when (state.currentEmotion) {
            Emotion.HAPPY, Emotion.EXCITED -> 0.8f
            Emotion.SAD -> 0.2f
            Emotion.ANGRY -> 0.1f
            Emotion.SLEEPY -> 0.3f
            else -> 0.5f
        }
        model.setParam("emotion", emotionVal)

        val energyNorm = state.energy / 100f
        model.setParam("energy", energyNorm)
    }
}
