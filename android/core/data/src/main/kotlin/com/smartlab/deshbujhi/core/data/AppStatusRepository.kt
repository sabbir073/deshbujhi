package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppStatus
import com.smartlab.deshbujhi.core.network.ApiConfig
import com.smartlab.deshbujhi.core.network.AuthApi
import com.smartlab.deshbujhi.core.network.apiCall
import javax.inject.Inject
import javax.inject.Singleton

/** Whether this build is still welcome: not too old, and the service is not closed for maintenance. */
@Singleton
class AppStatusRepository @Inject internal constructor(
    private val api: AuthApi,
    private val config: ApiConfig,
) {
    val appVersionCode: Int get() = config.appVersionCode

    suspend fun status(): AppStatus {
        val dto = apiCall { api.appStatus() }
        return AppStatus(dto.minVersion, dto.maintenance, dto.maintenanceMessageBn, dto.maintenanceMessageEn)
    }
}
