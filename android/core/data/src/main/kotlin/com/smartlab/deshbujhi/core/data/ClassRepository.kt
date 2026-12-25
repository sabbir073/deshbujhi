package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.ClassCard
import com.smartlab.deshbujhi.core.model.ClassMember
import com.smartlab.deshbujhi.core.model.ClassMembers
import com.smartlab.deshbujhi.core.model.ClassReport
import com.smartlab.deshbujhi.core.model.ClassRoom
import com.smartlab.deshbujhi.core.model.ClassStudent
import com.smartlab.deshbujhi.core.model.ClassWork
import com.smartlab.deshbujhi.core.model.DuelLevel
import com.smartlab.deshbujhi.core.model.MissedQuestion
import com.smartlab.deshbujhi.core.model.MyClasses
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.ClassCardDto
import com.smartlab.deshbujhi.core.network.dto.ClassChangeRequest
import com.smartlab.deshbujhi.core.network.dto.ClassMemberDto
import com.smartlab.deshbujhi.core.network.dto.ClassStudentDto
import com.smartlab.deshbujhi.core.network.dto.ClassWorkDto
import com.smartlab.deshbujhi.core.network.dto.ClassWorkRequest
import com.smartlab.deshbujhi.core.network.dto.JoinClassRequest
import com.smartlab.deshbujhi.core.network.dto.NewClassRequest
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/** Classes: a teacher opens one, students join with its code and work on the level it sets. */
@Singleton
class ClassRepository @Inject internal constructor(
    private val api: PlayApi,
) {
    suspend fun mine(): MyClasses {
        val dto = apiCall { api.classes() }
        return MyClasses(
            teaching = dto.teaching.map { it.toModel() },
            joined = dto.joined?.toModel(),
            maxTeaching = dto.maxTeaching,
        )
    }

    /** The levels a teacher can give a class to work on. */
    suspend fun levels(): List<DuelLevel> =
        apiCall { api.classLevels() }.levels.map { DuelLevel(it.number, it.titleBn, it.titleEn) }

    /** Opens a class. [levels] are the levels it starts with, one a week. */
    suspend fun create(name: String, school: String, showBoard: Boolean, levels: List<Int>): ClassCard =
        apiCall { api.createClass(NewClassRequest(name, school, showBoard, levels)) }.toModel()

    /** The class behind a code, to show before the player joins. */
    suspend fun preview(code: String): ClassCard = apiCall { api.previewClass(code) }.toModel()

    suspend fun join(code: String): ClassCard = apiCall { api.joinClass(JoinClassRequest(code)) }.toModel()

    suspend fun room(classId: String): ClassRoom {
        val dto = apiCall { api.classRoom(classId) }
        return ClassRoom(
            card = dto.card.toModel(),
            note = dto.note,
            work = dto.work?.toModel(),
            boardShown = dto.boardShown,
            board = dto.board.map { it.toModel() },
        )
    }

    /** Everybody in the class, for its teacher and its students. */
    suspend fun members(classId: String): ClassMembers {
        val dto = apiCall { api.classMembers(classId) }
        return ClassMembers(dto.teacher.toModel(), dto.members.map { it.toModel() })
    }

    suspend fun report(classId: String): ClassReport {
        val dto = apiCall { api.classReport(classId) }
        return ClassReport(
            card = dto.card.toModel(),
            note = dto.note,
            showBoard = dto.showBoard,
            joiningOpen = dto.joiningOpen,
            playedThisWeek = dto.playedThisWeek,
            averageScore = dto.averageScore,
            work = dto.work?.toModel(),
            mostMissed = dto.mostMissed.map { MissedQuestion(it.promptBn, it.promptEn, it.wrongPercent) },
            students = dto.students.map { it.toModel() },
        )
    }

    suspend fun setShowBoard(classId: String, show: Boolean) {
        apiCall { api.updateClass(classId, ClassChangeRequest(showBoard = show)) }
    }

    suspend fun setJoiningOpen(classId: String, open: Boolean) {
        apiCall { api.updateClass(classId, ClassChangeRequest(joiningOpen = open)) }
    }

    suspend fun setNote(classId: String, note: String) {
        apiCall { api.updateClass(classId, ClassChangeRequest(note = note)) }
    }

    /** Gives the class a new code, so the old one stops working. */
    suspend fun resetCode(classId: String) {
        apiCall { api.updateClass(classId, ClassChangeRequest(resetCode = true)) }
    }

    suspend fun setWork(classId: String, levelNumber: Int, dueOn: LocalDate) {
        apiCall { api.setClassWork(classId, ClassWorkRequest(levelNumber, dueOn.toString())) }
    }

    suspend fun leave(classId: String) {
        apiCall { api.leaveClass(classId) }
    }

    suspend fun removeStudent(classId: String, userId: String) {
        apiCall { api.removeClassStudent(classId, userId) }
    }

    suspend fun delete(classId: String) {
        apiCall { api.deleteClass(classId) }
    }
}

private fun ClassMemberDto.toModel() = ClassMember(
    userId = userId,
    username = username,
    displayName = displayName,
    avatar = avatar,
    frame = frame?.takeIf { it.isNotBlank() },
    level = level,
    relation = relationOf(relation),
)

private fun ClassCardDto.toModel() = ClassCard(
    id = id,
    name = name,
    school = school,
    teacherName = teacherName,
    teacherAvatar = teacherAvatar,
    students = students,
    code = code,
)

private fun ClassWorkDto.toModel() = ClassWork(
    levelNumber = levelNumber,
    titleBn = titleBn,
    titleEn = titleEn,
    // A day this version cannot read counts as today, so the work still shows.
    dueOn = runCatching { LocalDate.parse(dueOn) }.getOrDefault(LocalDate.now()),
    rounds = rounds,
    roundsPassed = roundsPassed,
    studentsPassed = studentsPassed,
)

private fun ClassStudentDto.toModel() = ClassStudent(
    rank = rank,
    userId = userId,
    displayName = displayName,
    avatar = avatar,
    weekXp = weekXp,
    roundsPassed = roundsPassed,
)
