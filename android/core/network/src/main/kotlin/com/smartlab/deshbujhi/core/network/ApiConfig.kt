package com.smartlab.deshbujhi.core.network

/** Where the API lives for this build. Provided by the app module. */
data class ApiConfig(
    val baseUrl: String,
    val appVersionCode: Int,
    /** The OAuth Web client ID Google sign-in asks tokens for. Blank hides Google sign-in. */
    val googleWebClientId: String,
)
