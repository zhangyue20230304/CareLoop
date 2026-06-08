package com.pet.desktop.di

import android.content.Context
import androidx.room.Room
import com.pet.desktop.agent.SensoryBuffer
import com.pet.desktop.careloop.voice.AndroidVoiceAudioPlayer
import com.pet.desktop.careloop.voice.VoiceAudioPlayer
import com.pet.desktop.careloop.voice.VoiceReplyManager
import com.pet.desktop.data.llm.LlmEngine
import com.pet.desktop.data.llm.LlmRouter
import com.pet.desktop.data.local.MIGRATION_1_2
import com.pet.desktop.data.local.PetDatabase
import com.pet.desktop.data.local.dao.ChatMessageDao
import com.pet.desktop.data.local.dao.EpisodeDao
import com.pet.desktop.data.local.dao.PetStateDao
import com.pet.desktop.data.local.dao.SemanticFactDao
import com.pet.desktop.data.repository.ChatRepositoryImpl
import com.pet.desktop.data.repository.PetRepositoryImpl
import com.pet.desktop.domain.repository.ChatRepository
import com.pet.desktop.domain.repository.PetRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): PetDatabase =
        Room.databaseBuilder(context, PetDatabase::class.java, "pet_db")
            .addMigrations(MIGRATION_1_2)
            .build()

    @Provides
    fun providePetStateDao(db: PetDatabase): PetStateDao = db.petStateDao()

    @Provides
    fun provideChatMessageDao(db: PetDatabase): ChatMessageDao = db.chatMessageDao()

    @Provides
    fun provideEpisodeDao(db: PetDatabase): EpisodeDao = db.episodeDao()

    @Provides
    fun provideSemanticFactDao(db: PetDatabase): SemanticFactDao = db.semanticFactDao()

    @Provides
    @Singleton
    fun provideSensoryBuffer(): SensoryBuffer = SensoryBuffer()

    @Provides
    @Singleton
    fun provideVoiceAudioPlayer(impl: AndroidVoiceAudioPlayer): VoiceAudioPlayer = impl

    @Provides
    @Singleton
    fun provideVoiceReplyManager(
        audioPlayer: VoiceAudioPlayer
    ): VoiceReplyManager = VoiceReplyManager(
        audioPlayer = audioPlayer
    )
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {

    @Binds
    @Singleton
    abstract fun bindPetRepository(impl: PetRepositoryImpl): PetRepository

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindLlmEngine(impl: LlmRouter): LlmEngine
}
