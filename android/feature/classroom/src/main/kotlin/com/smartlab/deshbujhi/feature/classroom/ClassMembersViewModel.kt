package com.smartlab.deshbujhi.feature.classroom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartlab.deshbujhi.core.data.ClassRepository
import com.smartlab.deshbujhi.core.data.FriendsRepository
import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassMembers
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.Relation
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ClassMembersUiState {
    data object Loading : ClassMembersUiState

    /** [gone]: the class was closed, or the player is no longer in it. */
    data class Failed(val offline: Boolean, val gone: Boolean = false) : ClassMembersUiState

    data class Ready(
        val members: ClassMembers,
        /** The people something is on its way for. */
        val busy: Set<String> = emptySet(),
        val problem: ClassProblem? = null,
    ) : ClassMembersUiState {
        /** Only the teacher can take students out. */
        val teaching: Boolean get() = members.teacher.relation == Relation.SELF
    }
}

/** What the list of a class asks for. */
internal interface ClassPeople {
    suspend fun members(classId: String): ClassMembers
    suspend fun addFriend(userId: String): Relation
    suspend fun removeStudent(classId: String, userId: String)
}

internal class ServerClassPeople @Inject constructor(
    private val classes: ClassRepository,
    private val friends: FriendsRepository,
) : ClassPeople {
    override suspend fun members(classId: String) = classes.members(classId)
    override suspend fun addFriend(userId: String) = friends.add(userId)
    override suspend fun removeStudent(classId: String, userId: String) = classes.removeStudent(classId, userId)
}

/** Everybody in a class: the teacher and the students, and how the player stands to each. */
@HiltViewModel(assistedFactory = ClassMembersViewModel.Factory::class)
class ClassMembersViewModel internal constructor(
    private val classId: String,
    private val people: ClassPeople,
) : ViewModel() {

    @AssistedInject
    internal constructor(@Assisted classId: String, people: ServerClassPeople) : this(classId, people as ClassPeople)

    @AssistedFactory
    interface Factory {
        fun create(classId: String): ClassMembersViewModel
    }

    private val _state = MutableStateFlow<ClassMembersUiState>(ClassMembersUiState.Loading)
    val state: StateFlow<ClassMembersUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    /** Relations change on the profiles opened from here, so the list is read again on every return. */
    fun load() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            if (_state.value is ClassMembersUiState.Failed) _state.value = ClassMembersUiState.Loading
            try {
                val members = people.members(classId)
                _state.update { (it as? ClassMembersUiState.Ready)?.copy(members = members) ?: ClassMembersUiState.Ready(members) }
            } catch (e: AppError) {
                val gone = e is AppError.Server && e.code in GoneCodes
                if (gone || _state.value !is ClassMembersUiState.Ready) _state.value = ClassMembersUiState.Failed(e is AppError.Offline, gone)
            }
        }
    }

    /** Sends a friend request, or says yes to the one that waits. */
    fun addFriend(userId: String) = change(userId) {
        val relation = people.addFriend(userId)
        ready { it.copy(members = it.members.withRelation(userId, relation)) }
    }

    fun removeStudent(userId: String) = change(userId) {
        people.removeStudent(classId, userId)
        ready { it.copy(members = it.members.copy(students = it.members.students.filterNot { student -> student.userId == userId })) }
    }

    private fun change(userId: String, send: suspend () -> Unit) {
        val now = _state.value as? ClassMembersUiState.Ready ?: return
        if (userId in now.busy) return
        ready { it.copy(busy = it.busy + userId, problem = null) }
        viewModelScope.launch {
            val problem = try {
                send()
                null
            } catch (e: AppError) {
                e.asClassProblem()
            }
            ready { it.copy(busy = it.busy - userId, problem = problem) }
        }
    }

    private inline fun ready(change: (ClassMembersUiState.Ready) -> ClassMembersUiState.Ready) {
        _state.update { if (it is ClassMembersUiState.Ready) change(it) else it }
    }

    private companion object {
        val GoneCodes = setOf(ErrorCodes.CLASS_NOT_FOUND, ErrorCodes.NOT_IN_CLASS, ErrorCodes.NOT_CLASS_TEACHER)
    }
}

private fun ClassMembers.withRelation(userId: String, relation: Relation) = ClassMembers(
    teacher = if (teacher.userId == userId) teacher.copy(relation = relation) else teacher,
    students = students.map { if (it.userId == userId) it.copy(relation = relation) else it },
)
