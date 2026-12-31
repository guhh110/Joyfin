package com.guhh.joyfin.di

import com.guhh.joyfin.data.remote.JellyfinMediaRepository
import com.guhh.joyfin.data.repository.MediaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun bindMediaRepository(repository: JellyfinMediaRepository): MediaRepository
}
