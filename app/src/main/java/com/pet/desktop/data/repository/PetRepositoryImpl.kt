package com.pet.desktop.data.repository

import com.pet.desktop.data.local.dao.PetStateDao
import com.pet.desktop.data.local.mapper.toDomain
import com.pet.desktop.data.local.mapper.toEntity
import com.pet.desktop.domain.model.PetState
import com.pet.desktop.domain.repository.PetRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PetRepositoryImpl @Inject constructor(
    private val dao: PetStateDao
) : PetRepository {

    override fun observeState(): Flow<PetState> =
        dao.observe().map { it?.toDomain() ?: PetState() }

    override suspend fun getState(): PetState =
        dao.get()?.toDomain() ?: PetState().also { dao.upsert(it.toEntity()) }

    override suspend fun updateState(state: PetState) {
        dao.upsert(state.toEntity())
    }
}
