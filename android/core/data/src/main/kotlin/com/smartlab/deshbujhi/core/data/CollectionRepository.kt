package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.BadgeList
import com.smartlab.deshbujhi.core.model.WonComment
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** What the player has collected: badges and the comment cards of passed levels. */
@Singleton
class CollectionRepository @Inject internal constructor(
    private val api: PlayApi,
) {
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
}
