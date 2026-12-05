package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.datastore.SessionStore
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.PushTokenRequest
import javax.inject.Inject
import javax.inject.Singleton

/** Tells the server where pushes for this phone go. */
@Singleton
class PushTokenRepository @Inject internal constructor(
    private val api: PlayApi,
    private val store: SessionStore,
) {
    /** [token] is the address the push service gave this install of the app. */
    suspend fun send(token: String) {
        apiCall { api.setPushToken(store.installId(), PushTokenRequest(token)) }
    }
}
