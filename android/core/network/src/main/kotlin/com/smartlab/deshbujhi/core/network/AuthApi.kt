package com.smartlab.deshbujhi.core.network

import com.smartlab.deshbujhi.core.network.dto.AuthSessionDto
import com.smartlab.deshbujhi.core.network.dto.AuthTokensDto
import com.smartlab.deshbujhi.core.network.dto.GuestSignInRequest
import com.smartlab.deshbujhi.core.network.dto.RefreshRequest
import retrofit2.http.Body
import retrofit2.http.POST

/** Sign-in calls. They never carry an access token. */
interface AuthApi {

    @POST("v1/auth/guest")
    suspend fun guestSignIn(@Body body: GuestSignInRequest): AuthSessionDto

    @POST("v1/auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AuthTokensDto

    @POST("v1/auth/logout")
    suspend fun logout(@Body body: RefreshRequest)
}
