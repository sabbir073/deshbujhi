package com.smartlab.deshbujhi.core.network

import com.smartlab.deshbujhi.core.network.dto.AddFriendRequest
import com.smartlab.deshbujhi.core.network.dto.AnswerSheetDto
import com.smartlab.deshbujhi.core.network.dto.AttemptDto
import com.smartlab.deshbujhi.core.network.dto.AttemptOutcomeDto
import com.smartlab.deshbujhi.core.network.dto.AttemptReviewDto
import com.smartlab.deshbujhi.core.network.dto.BadgeListDto
import com.smartlab.deshbujhi.core.network.dto.ClassMembersDto
import com.smartlab.deshbujhi.core.network.dto.CreateDuelRequest
import com.smartlab.deshbujhi.core.network.dto.CreateShareRequest
import com.smartlab.deshbujhi.core.network.dto.DailyAttemptDto
import com.smartlab.deshbujhi.core.network.dto.DailyDto
import com.smartlab.deshbujhi.core.network.dto.DailyResultDto
import com.smartlab.deshbujhi.core.network.dto.DistrictDto
import com.smartlab.deshbujhi.core.network.dto.DuelAnswerRequest
import com.smartlab.deshbujhi.core.network.dto.DuelDto
import com.smartlab.deshbujhi.core.network.dto.DuelListDto
import com.smartlab.deshbujhi.core.network.dto.DuelPlayDto
import com.smartlab.deshbujhi.core.network.dto.DuelTopicsDto
import com.smartlab.deshbujhi.core.network.dto.EventAttemptDto
import com.smartlab.deshbujhi.core.network.dto.EventBatchRequest
import com.smartlab.deshbujhi.core.network.dto.EventDto
import com.smartlab.deshbujhi.core.network.dto.EventResultDto
import com.smartlab.deshbujhi.core.network.dto.FriendListDto
import com.smartlab.deshbujhi.core.network.dto.FriendStatusDto
import com.smartlab.deshbujhi.core.network.dto.GoogleSignInRequest
import com.smartlab.deshbujhi.core.network.dto.GoogleSignInSessionDto
import com.smartlab.deshbujhi.core.network.dto.LeaderboardDto
import com.smartlab.deshbujhi.core.network.dto.LeagueResultDto
import com.smartlab.deshbujhi.core.network.dto.LevelDto
import com.smartlab.deshbujhi.core.network.dto.LightMapDto
import com.smartlab.deshbujhi.core.network.dto.LightMoveDto
import com.smartlab.deshbujhi.core.network.dto.MeDto
import com.smartlab.deshbujhi.core.network.dto.MistakeListDto
import com.smartlab.deshbujhi.core.network.dto.NoticeListDto
import com.smartlab.deshbujhi.core.network.dto.OfficeListDto
import com.smartlab.deshbujhi.core.network.dto.PlayerCardDto
import com.smartlab.deshbujhi.core.network.dto.PlayerReportRequest
import com.smartlab.deshbujhi.core.network.dto.PlayerSearchDto
import com.smartlab.deshbujhi.core.network.dto.PracticeAnswersDto
import com.smartlab.deshbujhi.core.network.dto.PracticeDto
import com.smartlab.deshbujhi.core.network.dto.PracticeRequest
import com.smartlab.deshbujhi.core.network.dto.PracticeResultDto
import com.smartlab.deshbujhi.core.network.dto.PushTokenRequest
import com.smartlab.deshbujhi.core.network.dto.QuestionReportRequest
import com.smartlab.deshbujhi.core.network.dto.ShareDto
import com.smartlab.deshbujhi.core.network.dto.ShopDto
import com.smartlab.deshbujhi.core.network.dto.SkyDto
import com.smartlab.deshbujhi.core.network.dto.StreakCalendarDto
import com.smartlab.deshbujhi.core.network.dto.UpdateProfileRequest
import com.smartlab.deshbujhi.core.network.dto.UploadedPhotoDto
import com.smartlab.deshbujhi.core.network.dto.UsernameAvailabilityDto
import com.smartlab.deshbujhi.core.network.dto.WearFrameRequest
import com.smartlab.deshbujhi.core.network.dto.WonCommentDto
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Calls of the signed-in player. */
interface PlayApi {

    @GET("v1/me")
    suspend fun me(): MeDto

    @PATCH("v1/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): MeDto

    @POST("v1/me/photo")
    suspend fun uploadPhoto(@Body jpeg: RequestBody): UploadedPhotoDto

    @POST("v1/shares")
    suspend fun createShare(@Body body: CreateShareRequest): ShareDto

    @GET("v1/usernames/{username}")
    suspend fun checkUsername(@Path("username") username: String): UsernameAvailabilityDto

    @GET("v1/districts")
    suspend fun districts(): List<DistrictDto>

    @GET("v1/map")
    suspend fun lightMap(): LightMapDto

    @GET("v1/map/move")
    suspend fun lightMove(@Query("district_id") districtId: Int): LightMoveDto

    /** Either the district, or outside Bangladesh the area rounded to half a degree. */
    @GET("v1/sky")
    suspend fun sky(@Query("district_id") districtId: Int?, @Query("lat") latitude: Double?, @Query("lon") longitude: Double?): SkyDto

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

    @PUT("v1/devices/{installId}/push-token")
    suspend fun setPushToken(@Path("installId") installId: String, @Body body: PushTokenRequest)

    @POST("v1/events")
    suspend fun recordEvents(@Body body: EventBatchRequest)

    @POST("v1/questions/{id}/reports")
    suspend fun reportQuestion(@Path("id") questionId: String, @Body body: QuestionReportRequest)

    @GET("v1/mistakes")
    suspend fun mistakes(): MistakeListDto

    @POST("v1/practice/mistakes")
    suspend fun startPractice(@Body body: PracticeRequest): PracticeDto

    @POST("v1/practice/mistakes/check")
    suspend fun checkPractice(@Body body: PracticeAnswersDto): PracticeResultDto

    @GET("v1/leaderboards/{scope}")
    suspend fun leaderboard(@Path("scope") scope: String, @Query("district_id") districtId: Int?): LeaderboardDto

    /** Answers 204 without a body when there is nothing new to show. */
    @GET("v1/league/result")
    suspend fun leagueResult(): Response<LeagueResultDto>

    @POST("v1/league/result/seen")
    suspend fun markLeagueResultSeen()

    @GET("v1/players/{id}")
    suspend fun player(@Path("id") userId: String): PlayerCardDto

    @GET("v1/players")
    suspend fun searchPlayers(@Query("q") text: String): PlayerSearchDto

    @POST("v1/players/{id}/block")
    suspend fun blockPlayer(@Path("id") userId: String)

    @DELETE("v1/players/{id}/block")
    suspend fun unblockPlayer(@Path("id") userId: String)

    @POST("v1/players/{id}/reports")
    suspend fun reportPlayer(@Path("id") userId: String, @Body body: PlayerReportRequest)

    @GET("v1/duels")
    suspend fun duels(): DuelListDto

    @POST("v1/duels")
    suspend fun createDuel(@Body body: CreateDuelRequest): DuelDto

    @GET("v1/duels/topics")
    suspend fun duelTopics(@Query("opponent_id") opponentId: String): DuelTopicsDto

    @GET("v1/duels/{code}")
    suspend fun duel(@Path("code") code: String): DuelDto

    /** Says yes to an invitation. From then on both have a day to play. */
    @POST("v1/duels/{code}/accept")
    suspend fun acceptDuel(@Path("code") code: String): DuelDto

    /** Says no to an invitation, or takes back the player's own. */
    @POST("v1/duels/{code}/decline")
    suspend fun declineDuel(@Path("code") code: String)

    @POST("v1/duels/{code}/start")
    suspend fun startDuel(@Path("code") code: String): DuelPlayDto

    /** Locks the answer to the next question; an answer cannot be changed. */
    @POST("v1/duels/{code}/answers")
    suspend fun answerDuel(@Path("code") code: String, @Body body: DuelAnswerRequest): DuelDto

    @GET("v1/friends")
    suspend fun friends(): FriendListDto

    @POST("v1/friends")
    suspend fun addFriend(@Body body: AddFriendRequest): FriendStatusDto

    @POST("v1/friends/{id}/accept")
    suspend fun acceptFriend(@Path("id") userId: String)

    @DELETE("v1/friends/{id}")
    suspend fun removeFriend(@Path("id") userId: String)

    /** What other players and teachers did, the newest first. */
    @GET("v1/notifications")
    suspend fun notices(): NoticeListDto

    @POST("v1/notifications/read")
    suspend fun markNoticesRead()

    @GET("v1/badges")
    suspend fun badges(): BadgeListDto

    @GET("v1/offices")
    suspend fun offices(): OfficeListDto

    @GET("v1/comment-cards")
    suspend fun commentCards(): List<WonCommentDto>

    @GET("v1/daily")
    suspend fun daily(): DailyDto

    @POST("v1/daily/attempt")
    suspend fun startDaily(): DailyAttemptDto

    @POST("v1/daily/submit")
    suspend fun submitDaily(@Body body: PracticeAnswersDto): DailyResultDto

    @GET("v1/daily/result")
    suspend fun dailyResult(): DailyResultDto

    @GET("v1/event")
    suspend fun event(): EventDto

    @POST("v1/event/attempt")
    suspend fun startEvent(): EventAttemptDto

    @POST("v1/event/submit")
    suspend fun submitEvent(@Body body: PracticeAnswersDto): EventResultDto

    @GET("v1/streak")
    suspend fun streak(): StreakCalendarDto

    @GET("v1/shop")
    suspend fun shop(): ShopDto

    @POST("v1/shop/items/{key}/buy")
    suspend fun buyShopItem(@Path("key") itemKey: String): ShopDto

    @PUT("v1/shop/frame")
    suspend fun wearFrame(@Body request: WearFrameRequest): ShopDto

    @GET("v1/announcements")
    suspend fun announcements(): com.smartlab.deshbujhi.core.network.dto.AnnouncementListDto

    @POST("v1/announcements/{id}/read")
    suspend fun readAnnouncement(@Path("id") id: String)

    @retrofit2.http.DELETE("v1/me")
    suspend fun deleteMe()

    @GET("v1/classes")
    suspend fun classes(): com.smartlab.deshbujhi.core.network.dto.MyClassesDto

    @POST("v1/classes")
    suspend fun createClass(@Body body: com.smartlab.deshbujhi.core.network.dto.NewClassRequest): com.smartlab.deshbujhi.core.network.dto.ClassCardDto

    @GET("v1/classes/levels")
    suspend fun classLevels(): com.smartlab.deshbujhi.core.network.dto.ClassLevelsDto

    @GET("v1/classes/preview")
    suspend fun previewClass(@retrofit2.http.Query("code") code: String): com.smartlab.deshbujhi.core.network.dto.ClassCardDto

    @POST("v1/classes/join")
    suspend fun joinClass(@Body body: com.smartlab.deshbujhi.core.network.dto.JoinClassRequest): com.smartlab.deshbujhi.core.network.dto.ClassCardDto

    @GET("v1/classes/{id}")
    suspend fun classRoom(@Path("id") classId: String): com.smartlab.deshbujhi.core.network.dto.ClassRoomDto

    @GET("v1/classes/{id}/members")
    suspend fun classMembers(@Path("id") classId: String): ClassMembersDto

    @GET("v1/classes/{id}/progress")
    suspend fun classReport(@Path("id") classId: String): com.smartlab.deshbujhi.core.network.dto.ClassReportDto

    @retrofit2.http.PATCH("v1/classes/{id}")
    suspend fun updateClass(@Path("id") classId: String, @Body body: com.smartlab.deshbujhi.core.network.dto.ClassChangeRequest)

    @POST("v1/classes/{id}/assignments")
    suspend fun setClassWork(@Path("id") classId: String, @Body body: com.smartlab.deshbujhi.core.network.dto.ClassWorkRequest)

    @retrofit2.http.DELETE("v1/classes/{id}/members/me")
    suspend fun leaveClass(@Path("id") classId: String)

    @retrofit2.http.DELETE("v1/classes/{id}/members/{userId}")
    suspend fun removeClassStudent(@Path("id") classId: String, @Path("userId") userId: String)

    @retrofit2.http.DELETE("v1/classes/{id}")
    suspend fun deleteClass(@Path("id") classId: String)
}
