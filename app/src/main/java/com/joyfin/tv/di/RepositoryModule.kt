package com.joyfin.tv.di

import com.joyfin.tv.data.remote.JellyfinMediaRepository
import com.joyfin.tv.data.repository.MediaRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun bindMediaRepository(repository: JellyfinMediaRepository): MediaRepository
}
