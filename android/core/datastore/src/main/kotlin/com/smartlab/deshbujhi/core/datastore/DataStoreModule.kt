package com.smartlab.deshbujhi.core.datastore

import com.smartlab.deshbujhi.core.network.auth.TokenStorage
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal interface DataStoreModule {

    @Binds
    fun tokenStorage(store: SessionStore): TokenStorage
}
