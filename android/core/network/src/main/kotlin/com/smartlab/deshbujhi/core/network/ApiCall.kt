package com.smartlab.deshbujhi.core.network

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.network.dto.ProblemDto
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

internal val apiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/** Runs an API call and turns every failure into an [AppError]. */
suspend fun <T> apiCall(block: suspend () -> T): T =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        throw AppError.Server(e.code(), e.problemCode())
    } catch (e: IOException) {
        throw AppError.Offline(e)
    } catch (e: Exception) {
        throw AppError.Unexpected(e)
    }

private fun HttpException.problemCode(): String {
    val body = response()?.errorBody()?.string().orEmpty()
    return runCatching { apiJson.decodeFromString<ProblemDto>(body).code }.getOrDefault("")
}
