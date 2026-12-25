package com.smartlab.deshbujhi.core.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

private val Jpeg = "image/jpeg".toMediaType()

/** Sends a photo and returns the avatar value that shows it once the profile is saved with it. */
suspend fun PlayApi.uploadPhoto(jpeg: ByteArray): String = uploadPhoto(jpeg.toRequestBody(Jpeg)).avatar
