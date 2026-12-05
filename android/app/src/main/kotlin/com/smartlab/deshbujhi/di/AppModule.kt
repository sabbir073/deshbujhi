package com.smartlab.deshbujhi.di

import com.smartlab.deshbujhi.BuildConfig
import com.smartlab.deshbujhi.core.network.ApiConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun apiConfig(): ApiConfig = ApiConfig(
        baseUrl = BuildConfig.API_BASE_URL,
        appVersionCode = BuildConfig.VERSION_CODE,
        googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
    )
}
