package com.smartlab.deshbujhi.feature.classroom

import com.smartlab.deshbujhi.core.model.AppError
import com.smartlab.deshbujhi.core.model.ClassCard
import com.smartlab.deshbujhi.core.model.ClassMember
import com.smartlab.deshbujhi.core.model.ClassMembers
import com.smartlab.deshbujhi.core.model.ErrorCodes
import com.smartlab.deshbujhi.core.model.MyClasses
import com.smartlab.deshbujhi.core.model.Relation
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClassMembersViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val people = object : ClassPeople {
        var teacher = member("teacher", Relation.SELF)
        var error: AppError? = null
        val removed = mutableListOf<String>()
        override suspend fun members(classId: String): ClassMembers {
            error?.let { throw it }
            return ClassMembers(teacher, listOf(member("noor", Relation.NONE), member("rima", Relation.INCOMING)))
        }
        override suspend fun addFriend(userId: String): Relation {
            error?.let { throw it }
            return if (userId == "rima") Relation.FRIENDS else Relation.REQUESTED
        }
        override suspend fun removeStudent(classId: String, userId: String) {
            error?.let { throw it }
            removed += userId
        }
    }

    private val ClassMembersViewModel.ready get() = state.value as ClassMembersUiState.Ready

    private fun membersTest(check: (ClassMembersViewModel, settle: () -> Unit) -> Unit) = runTest(dispatcher) {
        val viewModel = ClassMembersViewModel("class", people as ClassPeople)
        viewModel.load()
        advanceUntilIdle()
        check(viewModel) { advanceUntilIdle() }
    }

    @Test
    fun `adding a classmate changes only their button`() = membersTest { viewModel, settle ->
        viewModel.addFriend("noor")
        viewModel.addFriend("rima")
        settle()
        assertEquals(listOf(Relation.REQUESTED, Relation.FRIENDS), viewModel.ready.members.students.map { it.relation })
        assertTrue(viewModel.ready.busy.isEmpty())
    }

    @Test
    fun `the teacher takes a student out`() = membersTest { viewModel, settle ->
        assertTrue(viewModel.ready.teaching)
        viewModel.removeStudent("noor")
        settle()
        assertEquals(listOf("noor"), people.removed)
        assertEquals(listOf("rima"), viewModel.ready.members.students.map { it.userId })
    }

    @Test
    fun `a student has no such button`() {
        people.teacher = member("teacher", Relation.FRIENDS)
        membersTest { viewModel, _ -> assertFalse(viewModel.ready.teaching) }
    }

    @Test
    fun `a failure keeps the list and says so`() = membersTest { viewModel, settle ->
        people.error = AppError.Offline(IOException())
        viewModel.addFriend("noor")
        settle()
        assertEquals(ClassProblem.OFFLINE, viewModel.ready.problem)
        assertEquals(2, viewModel.ready.members.students.size)
    }

    @Test
    fun `a closed class says so`() = membersTest { viewModel, settle ->
        people.error = AppError.Server(404, ErrorCodes.CLASS_NOT_FOUND)
        viewModel.load()
        settle()
        assertEquals(ClassMembersUiState.Failed(offline = false, gone = true), viewModel.state.value)
    }

    @Test
    fun `a notification leads teachers and students to their own side`() {
        val mine = MyClasses(teaching = listOf(card("a")), joined = card("b"), maxTeaching = 5)
        assertEquals(ClassSide.TEACHER, mine.sideOf("a"))
        assertEquals(ClassSide.STUDENT, mine.sideOf("b"))
        assertEquals(ClassSide.GONE, mine.sideOf("c"))
    }

    private fun card(id: String) = ClassCard(id, "ক্লাস", "স্কুল", "টিচার", null, 2, null)
}

private fun member(id: String, relation: Relation) = ClassMember(id, id, id, null, null, 1, relation)
