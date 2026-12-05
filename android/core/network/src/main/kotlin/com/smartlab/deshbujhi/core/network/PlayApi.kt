package com.smartlab.deshbujhi.core.network

import com.smartlab.deshbujhi.core.network.dto.AnswerSheetDto
import com.smartlab.deshbujhi.core.network.dto.AttemptDto
import com.smartlab.deshbujhi.core.network.dto.AttemptOutcomeDto
import com.smartlab.deshbujhi.core.network.dto.AttemptReviewDto
import com.smartlab.deshbujhi.core.network.dto.GoogleSignInRequest
import com.smartlab.deshbujhi.core.network.dto.GoogleSignInSessionDto
import com.smartlab.deshbujhi.core.network.dto.LevelDto
import com.smartlab.deshbujhi.core.network.dto.MeDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Calls of the signed-in player. */
interface PlayApi {

    @GET("v1/me")
    suspend fun me(): MeDto

    /** Sent as the current player, so a guest's account is the one that gets linked. */
    @POST("v1/auth/google")
    suspend fun googleSignIn(@Body body: GoogleSignInRequest): GoogleSignInSessionDto

    @GET("v1/levels/{number}")
    suspend fun level(@Path("number") number: Int): LevelDto

    @POST("v1/levels/{number}/reset")
    suspend fun resetLevel(@Path("number") number: Int): LevelDto

    @POST("v1/levels/{number}/rounds/{round}/attempts")
    suspend fun startAttempt(@Path("number") level: Int, @Path("round") round: Int): AttemptDto

    @GET("v1/attempts/active")
    suspend fun activeAttempt(): AttemptDto

    @PUT("v1/attempts/{id}/answers")
    suspend fun saveAnswers(@Path("id") attemptId: String, @Body sheet: AnswerSheetDto)

    @POST("v1/attempts/{id}/submit")
    suspend fun submit(@Path("id") attemptId: String, @Body sheet: AnswerSheetDto): AttemptOutcomeDto

    @GET("v1/attempts/{id}/review")
    suspend fun review(@Path("id") attemptId: String): AttemptReviewDto
}
