package com.smartlab.deshbujhi.core.network

import retrofit2.HttpException
import retrofit2.Response

/**
 * The body of an answer that may come without one (204). A failed answer is
 * thrown the way Retrofit throws it for calls that return the body directly.
 */
fun <T> Response<T>.bodyOrNull(): T? {
    if (!isSuccessful) throw HttpException(this)
    return body()
}

/** The player's new league result, or null when there is nothing to show. */
suspend fun PlayApi.newLeagueResult() = leagueResult().bodyOrNull()
