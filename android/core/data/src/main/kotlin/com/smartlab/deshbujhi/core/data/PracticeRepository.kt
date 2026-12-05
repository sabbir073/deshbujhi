package com.smartlab.deshbujhi.core.data

import com.smartlab.deshbujhi.core.model.AnswerSheet
import com.smartlab.deshbujhi.core.model.Mistake
import com.smartlab.deshbujhi.core.model.MistakeList
import com.smartlab.deshbujhi.core.model.MistakeTopic
import com.smartlab.deshbujhi.core.model.Practice
import com.smartlab.deshbujhi.core.model.PracticeResult
import com.smartlab.deshbujhi.core.model.ReportReason
import com.smartlab.deshbujhi.core.network.PlayApi
import com.smartlab.deshbujhi.core.network.apiCall
import com.smartlab.deshbujhi.core.network.dto.PracticeAnswersDto
import com.smartlab.deshbujhi.core.network.dto.PracticeRequest
import com.smartlab.deshbujhi.core.network.dto.QuestionReportRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The "my mistakes" list, its untimed practice, and reports about questions. */
@Singleton
class PracticeRepository @Inject internal constructor(
    private val api: PlayApi,
) {
    // Rises when a practice changed the list, so the list screen knows to load again.
    private val _listVersion = MutableStateFlow(0)
    val listVersion: StateFlow<Int> = _listVersion.asStateFlow()

    suspend fun mistakes(): MistakeList {
        val dto = apiCall { api.mistakes() }
        return MistakeList(
            total = dto.total,
            learnTarget = dto.learnTarget,
            topics = dto.topics.map { MistakeTopic(it.levelNumber, it.titleBn, it.count) },
            items = dto.items.map { Mistake(it.questionId, it.levelNumber, it.promptBn, it.timesWrong, it.learnedCount) },
        )
    }

    /** Draws up to ten mistakes, from [levelNumber] only or from every level. */
    suspend fun start(levelNumber: Int?): Practice {
        val dto = apiCall { api.startPractice(PracticeRequest(levelNumber)) }
        return Practice(dto.id, dto.questions.map { it.toModel() })
    }

    suspend fun check(answers: AnswerSheet): PracticeResult {
        val dto = apiCall { api.checkPractice(PracticeAnswersDto(answers)) }
        _listVersion.value += 1
        return PracticeResult(
            correctCount = dto.correctCount,
            total = dto.total,
            learned = dto.learned,
            remaining = dto.remaining,
            questions = dto.questions.map { it.toModel() },
        )
    }

    suspend fun report(questionId: String, reason: ReportReason, detail: String) {
        val body = QuestionReportRequest(reason.name.lowercase(), detail.trim().takeIf { it.isNotEmpty() })
        apiCall { api.reportQuestion(questionId, body) }
    }
}
