package com.smartlab.deshbujhi.core.notifications

/**
 * The Firebase project that delivers pushes to this build, read from google-services.json
 * when the app is built. None of it is secret. A build without the file takes no pushes.
 */
data class PushConfig(
    val projectId: String,
    val appId: String,
    val apiKey: String,
    val senderId: String,
) {
    val isSet: Boolean get() = projectId.isNotBlank() && appId.isNotBlank() && apiKey.isNotBlank() && senderId.isNotBlank()
}
