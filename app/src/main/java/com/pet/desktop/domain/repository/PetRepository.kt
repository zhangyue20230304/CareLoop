package com.pet.desktop.domain.repository

import com.pet.desktop.domain.model.PetState
import kotlinx.coroutines.flow.Flow

interface PetRepository {
    fun observeState(): Flow<PetState>
    suspend fun getState(): PetState
    suspend fun updateState(state: PetState)
}
