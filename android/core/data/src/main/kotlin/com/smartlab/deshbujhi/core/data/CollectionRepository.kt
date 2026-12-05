package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.BadgeList
import com.smartlab.deshbujhi.core.model.Office
import com.smartlab.deshbujhi.core.model.OfficeList
import com.smartlab.deshbujhi.core.model.WonComment
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** What the player has collected: badges, office cards and the comment cards of passed levels. */
@Singleton
class CollectionRepository @Inject internal constructor(
    private val api: PlayApi,
) {
    /** The offices as they were last loaded, so a card opens without another request. */
    @Volatile
    private var lastOffices: OfficeList? = null

    suspend fun badges(): BadgeList {
        val dto = apiCall { api.badges() }
        return BadgeList(earned = dto.earned, items = dto.items.map { it.toModel() })
    }

    suspend fun commentCards(): List<WonComment> = apiCall { api.commentCards() }.map {
        WonComment(
            levelNumber = it.levelNumber,
            levelTitleBn = it.levelTitleBn,
            levelTitleEn = it.levelTitleEn,
            title = it.titleBn,
            text = it.textBn,
            passedAtEpochMillis = Instant.parse(it.passedAt).toEpochMilli(),
        )
    }

    /** Every office of the directory, with the cards the player has won. */
    suspend fun offices(): OfficeList {
        val dto = apiCall { api.offices() }
        return OfficeList(owned = dto.owned, items = dto.items.map { it.toModel() }).also { lastOffices = it }
    }

    /** One office by its key, from the last list when there is one; null when no office has the key. */
    suspend fun office(key: String): Office? =
        (lastOffices ?: offices()).items.firstOrNull { it.key == key }
}
