package com.smartlab.deshbujhi.core.network.di

import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.network.AuthApi
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.ServerClock
import com.smartlab.deshbujhi.core.network.ServerClockInterceptor
import com.smartlab.deshbujhi.core.network.apiJson
import com.smartlab.deshbujhi.core.network.auth.AuthInterceptor
import com.smartlab.deshbujhi.core.network.auth.TokenAuthenticator
import com.smartlab.deshbujhi.core.network.auth.TokenStorage
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Provider
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class BaseClient

@Module
@InstallIn(SingletonComponent::class)
internal object NetworkModule {

    private const val TIMEOUT_SECONDS = 15L

    @Provides
    @Singleton
    @BaseClient
    fun baseClient(clock: ServerClock): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor(ServerClockInterceptor(clock))
            .build()

    @Provides
    @Singleton
    fun authApi(@BaseClient client: OkHttpClient, config: ApiConfig): AuthApi =
        retrofit(client, config).create(AuthApi::class.java)

    @Provides
    @Singleton
    fun playApi(
        @BaseClient client: OkHttpClient,
        config: ApiConfig,
        storage: TokenStorage,
        authApi: Provider<AuthApi>,
    ): PlayApi {
        // Shares the connection pool with the base client.
        val signedIn = client.newBuilder()
            .addInterceptor(AuthInterceptor(storage))
            .authenticator(TokenAuthenticator(storage, authApi))
            .build()
        return retrofit(signedIn, config).create(PlayApi::class.java)
    }

    private fun retrofit(client: OkHttpClient, config: ApiConfig): Retrofit =
        Retrofit.Builder()
            .baseUrl(config.baseUrl)
            .client(client)
            .addConverterFactory(apiJson.asConverterFactory("application/json".toMediaType()))
            .build()
}
