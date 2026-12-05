package com.smartlab.deshbujhi.di

import com.smartlab.deshbujhi.BuildConfig
import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.notifications.PushConfig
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

    @Provides
    @Singleton
    fun pushConfig(): PushConfig = PushConfig(
        projectId = BuildConfig.FIREBASE_PROJECT_ID,
        appId = BuildConfig.FIREBASE_APP_ID,
        apiKey = BuildConfig.FIREBASE_API_KEY,
        senderId = BuildConfig.FIREBASE_SENDER_ID,
    )
}
