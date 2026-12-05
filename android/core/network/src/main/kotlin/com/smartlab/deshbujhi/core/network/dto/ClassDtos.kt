package com.smartlab.deshbujhi.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ClassCardDto(
    val id: String,
    val name: String,
    val school: String = "",
    @SerialName("teacher_name") val teacherName: String = "",
    @SerialName("teacher_avatar") val teacherAvatar: String? = null,
    val students: Int = 0,
    val code: String? = null,
)

@Serializable
data class ClassLevelsDto(val levels: List<DuelLevelDto> = emptyList())

@Serializable
data class MyClassesDto(
    val teaching: List<ClassCardDto> = emptyList(),
    val joined: ClassCardDto? = null,
    @SerialName("max_teaching") val maxTeaching: Int = 0,
)

@Serializable
data class NewClassRequest(
    val name: String,
    val school: String,
    @SerialName("show_board") val showBoard: Boolean,
    val levels: List<Int>,
)

@Serializable
data class JoinClassRequest(val code: String)

/** Only the settings that are set travel, so the others stay as they are. */
@Serializable
data class ClassChangeRequest(
    @SerialName("show_board") val showBoard: Boolean? = null,
    @SerialName("joining_open") val joiningOpen: Boolean? = null,
    val note: String? = null,
    @SerialName("reset_code") val resetCode: Boolean? = null,
)

@Serializable
data class ClassWorkRequest(
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("due_on") val dueOn: String? = null,
)

@Serializable
data class ClassWorkDto(
    @SerialName("level_number") val levelNumber: Int,
    @SerialName("title_bn") val titleBn: String,
    @SerialName("title_en") val titleEn: String = "",
    @SerialName("due_on") val dueOn: String,
    val rounds: Int,
    @SerialName("rounds_passed") val roundsPassed: Int = 0,
    @SerialName("students_passed") val studentsPassed: Int = 0,
)

@Serializable
data class ClassStudentDto(
    val rank: Int,
    @SerialName("user_id") val userId: String,
    @SerialName("display_name") val displayName: String,
    val avatar: String? = null,
    @SerialName("week_xp") val weekXp: Int = 0,
    @SerialName("rounds_passed") val roundsPassed: Int = 0,
)

@Serializable
data class MissedQuestionDto(
    @SerialName("prompt_bn") val promptBn: String,
    @SerialName("prompt_en") val promptEn: String? = null,
    @SerialName("wrong_percent") val wrongPercent: Int,
)

@Serializable
data class ClassRoomDto(
    @SerialName("class") val card: ClassCardDto,
    val note: String = "",
    val work: ClassWorkDto? = null,
    @SerialName("board_shown") val boardShown: Boolean = true,
    val board: List<ClassStudentDto> = emptyList(),
)

@Serializable
data class ClassReportDto(
    @SerialName("class") val card: ClassCardDto,
    val note: String = "",
    @SerialName("show_board") val showBoard: Boolean = true,
    @SerialName("joining_open") val joiningOpen: Boolean = true,
    @SerialName("played_this_week") val playedThisWeek: Int = 0,
    @SerialName("average_score") val averageScore: Double = 0.0,
    val work: ClassWorkDto? = null,
    @SerialName("most_missed") val mostMissed: List<MissedQuestionDto> = emptyList(),
    val students: List<ClassStudentDto> = emptyList(),
)
