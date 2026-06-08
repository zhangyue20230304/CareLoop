package com.pet.desktop.domain.usecase

import com.pet.desktop.domain.repository.PetRepository
import javax.inject.Inject

class DecayStatsUseCase @Inject constructor(
    private val petRepository: PetRepository
) {
    suspend operator fun invoke() {
        val state = petRepository.getState()
        val updated = state.copy(
            hunger = (state.hunger - 5).coerceAtLeast(0),
            happiness = (state.happiness - 3).coerceAtLeast(0),
            energy = (state.energy - 4).coerceAtLeast(0)
        )
        petRepository.updateState(updated)
    }
}
