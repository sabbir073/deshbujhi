package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.Notice
import com.smartlab.deshbujhi.core.model.NoticeActor
import com.smartlab.deshbujhi.core.model.NoticeGroup
import com.smartlab.deshbujhi.core.model.NoticeKind
import com.smartlab.deshbujhi.core.model.NoticeList
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.NoticeDto
import com.smartlab.deshbujhi.core.network.dto.NoticeListDto
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The notifications of the app in the shade of the phone. */
interface NoticeShade {
    /** Takes away what is told there about this player, duel or class. */
    fun clear(ref: String)

    fun clear(group: NoticeGroup)

    fun clearAll()
}

/** What other players and teachers did: friend requests, duels and classes, behind the bell and in the shade. */
@Singleton
class NoticeRepository internal constructor(
    private val load: suspend () -> NoticeListDto,
    private val sendRead: suspend () -> Unit,
    private val shade: NoticeShade,
) {
    @Inject
    internal constructor(api: PlayApi, shade: NoticeShade) : this(api::notices, api::markNoticesRead, shade)

    /** As last loaded; null until the first load. The bell and the list both read it. */
    private val _notices = MutableStateFlow<NoticeList?>(null)
    val notices: StateFlow<NoticeList?> = _notices.asStateFlow()

    private val _awaiting = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Speaks up when the player did something another player answers, so the answer is worth a notification. */
    val awaiting: SharedFlow<Unit> = _awaiting.asSharedFlow()

    suspend fun refresh(): NoticeList {
        val dto = try {
            apiCall { load() }
        } catch (e: AppError.Server) {
            // A server from before the notifications has none.
            if (e.status != NOT_FOUND) throw e
            NoticeListDto()
        }
        return NoticeList(dto.items.map { it.toModel() }, dto.unread).also { _notices.value = it }
    }

    /** The player has the list in front of them, so nothing in it is new any more. */
    suspend fun markRead() {
        shade.clearAll()
        if ((_notices.value?.unread ?: 0) == 0) return
        apiCall { sendRead() }
        _notices.update { list -> list?.let { NoticeList(it.items.map { item -> item.copy(read = true) }, unread = 0) } }
    }

    /** The player answered, here or in the shade: nothing about [ref] waits any more. */
    fun answered(ref: String) {
        _notices.update { list ->
            list?.copy(items = list.items.map { if (it.ref == ref) it.copy(actionable = false) else it })
        }
        shade.clear(ref)
    }

    /** The player looks at the friends and the requests, so the shade need not tell of them. */
    fun friendsShown() = shade.clear(NoticeGroup.FRIENDS)

    internal fun awaitsAnswer() {
        _awaiting.tryEmit(Unit)
    }

    /** The account on this phone changed, so the old notices no longer apply. */
    fun forget() {
        _notices.value = null
        shade.clearAll()
    }

    private companion object {
        const val NOT_FOUND = 404
    }
}

internal fun NoticeDto.toModel() = Notice(
    id = id,
    kind = NoticeKind.of(kind),
    titleBn = titleBn,
    titleEn = titleEn,
    bodyBn = bodyBn,
    bodyEn = bodyEn,
    actor = actor?.let { NoticeActor(it.userId, it.displayName, it.avatar, it.frame?.takeIf(String::isNotBlank)) },
    ref = ref?.takeIf { it.isNotBlank() },
    actionable = actionable,
    createdAt = runCatching { Instant.parse(createdAt) }.getOrDefault(Instant.now()),
    read = read,
)
