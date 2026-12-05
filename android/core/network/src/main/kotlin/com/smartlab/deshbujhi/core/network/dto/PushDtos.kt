package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.Serializable

/** Where pushes for this phone go. Null says the phone takes none any more. */
@Serializable
data class PushTokenRequest(val token: String?)
