package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.Announcement
import com.smartlab.deshbujhi.core.model.AnnouncementAction
import com.smartlab.deshbujhi.core.model.AnnouncementKind
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Inbox
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.AnnouncementDto
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Messages from the team: the inbox behind the bell, and the pop-up on the home screen. */
@Singleton
class AnnouncementRepository @Inject internal constructor(
    private val api: PlayApi,
) {
    /** The inbox as it was last loaded; null until the first load. The bell and the list both read it. */
    private val _inbox = MutableStateFlow<Inbox?>(null)
    val inbox: StateFlow<Inbox?> = _inbox.asStateFlow()

    // At most one pop-up is shown for each time the app is opened.
    private var popupOffered = false

    suspend fun refresh(): Inbox {
        val dto = apiCall { api.announcements() }
        return Inbox(dto.items.map { it.toModel() }, dto.unread).also { _inbox.value = it }
    }

    /**
     * The unread message that should open by itself now, if any.
     * Asking uses up the one pop-up of this run of the app.
     */
    suspend fun takePopup(): Announcement? {
        if (popupOffered) return null
        val candidate = refresh().items.firstOrNull { it.popup && !it.read }
        popupOffered = true
        return candidate
    }

    /** Remembers that the player opened a message. A message that has since gone is fine too. */
    suspend fun markRead(id: String) {
        try {
            apiCall { api.readAnnouncement(id) }
        } catch (e: AppError.Server) {
            if (e.code != ErrorCodes.ANNOUNCEMENT_NOT_FOUND) throw e
        }
        _inbox.update { inbox ->
            inbox ?: return@update null
            val items = inbox.items.map { if (it.id == id) it.copy(read = true) else it }
            Inbox(items, items.count { !it.read })
        }
    }

    /** The account on this phone changed, so the old inbox no longer applies. */
    fun forget() {
        _inbox.value = null
    }

    private fun AnnouncementDto.toModel() = Announcement(
        id = id,
        // A kind or an action this build does not know is shown as plain news to read.
        kind = AnnouncementKind.entries.firstOrNull { it.name.equals(kind, ignoreCase = true) } ?: AnnouncementKind.NEWS,
        titleBn = titleBn,
        titleEn = titleEn?.takeIf { it.isNotBlank() },
        summaryBn = summaryBn,
        summaryEn = summaryEn?.takeIf { it.isNotBlank() },
        bodyBn = bodyBn,
        bodyEn = bodyEn?.takeIf { it.isNotBlank() },
        action = AnnouncementAction.entries.firstOrNull { it.name.equals(action, ignoreCase = true) },
        popup = popup,
        publishedAt = Instant.parse(publishedAt),
        read = read,
    )
}
