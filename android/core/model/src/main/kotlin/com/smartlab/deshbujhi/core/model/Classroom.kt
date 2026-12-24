package com.smartlab.deshbujhi.core.model

import java.time.LocalDate

/** A class as a list or a preview shows it. */
data class ClassCard(
    val id: String,
    val name: String,
    val school: String,
    val teacherName: String,
    val teacherAvatar: String?,
    val students: Int,
    /** The code students join with. Only the teacher gets it. */
    val code: String?,
)

/** The classes a player has to do with. */
data class MyClasses(
    val teaching: List<ClassCard>,
    /** The class the player is a student of. */
    val joined: ClassCard?,
    val maxTeaching: Int,
) {
    val isEmpty: Boolean get() = teaching.isEmpty() && joined == null
}

/** The level a class works on until a day. */
data class ClassWork(
    val levelNumber: Int,
    val titleBn: String,
    val titleEn: String,
    val dueOn: LocalDate,
    val rounds: Int,
    /** Rounds of the level the player has passed. */
    val roundsPassed: Int,
    /** Students who have passed the level. Only the teacher gets it. */
    val studentsPassed: Int,
) {
    fun title(english: Boolean): String = if (english && titleEn.isNotBlank()) titleEn else titleBn
}

/** One row of the class board or of the teacher's list. */
data class ClassStudent(
    val rank: Int,
    val userId: String,
    val displayName: String,
    val avatar: String?,
    val weekXp: Int,
    val roundsPassed: Int,
)

/** A question many students of a class got wrong. */
data class MissedQuestion(
    val promptBn: String,
    val promptEn: String?,
    val wrongPercent: Int,
) {
    fun prompt(english: Boolean): String = promptEn?.takeIf { english && it.isNotBlank() } ?: promptBn
}

/** A class as one of its students sees it. */
data class ClassRoom(
    val card: ClassCard,
    val note: String,
    val work: ClassWork?,
    /** False when the teacher keeps the ranking hidden; the board then holds the player's own row only. */
    val boardShown: Boolean,
    val board: List<ClassStudent>,
)

/** A class as its teacher sees it. */
data class ClassReport(
    val card: ClassCard,
    val note: String,
    val showBoard: Boolean,
    val joiningOpen: Boolean,
    val playedThisWeek: Int,
    /** The average number of right answers in the rounds of this week. */
    val averageScore: Double,
    val work: ClassWork?,
    val mostMissed: List<MissedQuestion>,
    val students: List<ClassStudent>,
)

/** The class code and the link that carries it, as they are shown, shared and scanned. */
object ClassCode {
    const val LENGTH = 6
    private const val LINK = "https://${AppLink.HOST}/c/"
    private val Shape = Regex("^[A-Z0-9]{$LENGTH}$")

    fun link(code: String): String = LINK + code

    /** Keeps what of a typed text can be part of a code. */
    fun clean(text: String): String = text.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(LENGTH)

    /** The code inside a scanned link or a typed code, or null when the text holds none. */
    fun parse(text: String): String? {
        val last = text.trim().substringBefore('?').trimEnd('/').substringAfterLast('/')
        val plain = last.uppercase().replace("-", "").replace(" ", "")
        return plain.takeIf { Shape.matches(it) }
    }
}
