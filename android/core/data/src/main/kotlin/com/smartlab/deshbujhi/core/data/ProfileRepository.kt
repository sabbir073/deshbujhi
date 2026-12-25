package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AreaType
import com.smartlab.deshbujhi.core.model.District
import com.smartlab.deshbujhi.core.model.Player
import com.smartlab.deshbujhi.core.model.ProfileEdit
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.UpdateProfileRequest
import com.smartlab.deshbujhi.core.network.uploadPhoto
import javax.inject.Inject
import javax.inject.Singleton

/** The player's own name, picture and place. The server checks every value. */
@Singleton
class ProfileRepository @Inject internal constructor(
    private val api: PlayApi,
    private val session: SessionRepository,
) {
    // The list changes only with a release of the server, so one load lasts the run.
    @Volatile
    private var districts: List<District>? = null

    /** Saves the change and returns the player as the server now has it. */
    suspend fun update(edit: ProfileEdit): Player {
        val request = UpdateProfileRequest(
            displayName = edit.displayName,
            username = edit.username,
            avatar = edit.avatar,
            districtId = edit.districtId,
            areaType = edit.areaType?.wireName(),
            completeSetup = true.takeIf { edit.completeSetup },
        )
        return apiCall { api.updateMe(request) }.toModel().also(session::playerChanged)
    }

    /** Uploads a photo and returns the avatar to save the profile with. The profile itself does not change yet. */
    suspend fun uploadPhoto(jpeg: ByteArray): String = apiCall { api.uploadPhoto(jpeg) }

    /** True when no other player has [username]. The player's own name counts as free. */
    suspend fun isUsernameFree(username: String): Boolean =
        apiCall { api.checkUsername(username) }.available

    suspend fun districts(): List<District> =
        districts ?: apiCall { api.districts() }
            .map { District(it.id, it.nameBn, it.nameEn, it.divisionBn, it.divisionEn, it.latitude, it.longitude) }
            .also { districts = it }
}

internal fun AreaType.wireName(): String = name.lowercase()

internal fun areaTypeOf(wireName: String?): AreaType? =
    AreaType.entries.firstOrNull { it.wireName() == wireName }
