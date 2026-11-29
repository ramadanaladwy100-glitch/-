package com.example.data.repository

import com.example.data.local.CommunityAnswerEntity
import com.example.data.local.CommunityQuestionEntity
import com.example.data.local.TarteeliDao
import com.example.data.model.CommunityAnswer
import com.example.data.model.CommunityQuestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CommunityRepository(private val dao: TarteeliDao) {

    fun getQuestionsNewest(): Flow<List<CommunityQuestion>> {
        return dao.getQuestionsNewest().map { list ->
            list.map { it.toModel() }
        }
    }

    fun getQuestionsMostActive(): Flow<List<CommunityQuestion>> {
        return dao.getQuestionsMostActive().map { list ->
            list.map { it.toModel() }
        }
    }

    fun getAnswersForQuestion(questionId: Long): Flow<List<CommunityAnswer>> {
        return dao.getAnswersForQuestion(questionId).map { list ->
            list.map { it.toModel() }
        }
    }

    suspend fun askQuestion(title: String, content: String, category: String, authorName: String = "أنا"): Long {
        val entity = CommunityQuestionEntity(
            authorName = authorName,
            authorAvatarSeed = "me",
            title = title,
            content = content,
            category = category,
            timestamp = System.currentTimeMillis(),
            likesCount = 0,
            isLikedByMe = false,
            isSolved = false
        )
        return dao.insertQuestion(entity)
    }

    suspend fun postAnswer(questionId: Long, content: String, authorName: String = "أنا", authorTitle: String = "عضو مجتمع ترتيلي"): Long {
        val answer = CommunityAnswerEntity(
            questionId = questionId,
            authorName = authorName,
            authorTitle = authorTitle,
            content = content,
            timestamp = System.currentTimeMillis(),
            likesCount = 0,
            isLikedByMe = false,
            isBestAnswer = false
        )
        return dao.insertAnswer(answer)
    }

    suspend fun toggleQuestionLike(questionId: Long) {
        val q = dao.getQuestionById(questionId) ?: return
        val newLiked = !q.isLikedByMe
        val newCount = if (newLiked) q.likesCount + 1 else (q.likesCount - 1).coerceAtLeast(0)
        dao.updateQuestion(q.copy(likesCount = newCount, isLikedByMe = newLiked))
    }

    suspend fun toggleAnswerLike(answer: CommunityAnswer) {
        val newLiked = !answer.isLikedByMe
        val newCount = if (newLiked) answer.likesCount + 1 else (answer.likesCount - 1).coerceAtLeast(0)
        dao.updateAnswer(
            CommunityAnswerEntity(
                id = answer.id,
                questionId = answer.questionId,
                authorName = answer.authorName,
                authorTitle = answer.authorTitle,
                content = answer.content,
                timestamp = answer.timestamp,
                likesCount = newCount,
                isLikedByMe = newLiked,
                isBestAnswer = answer.isBestAnswer
            )
        )
    }

    suspend fun markBestAnswer(questionId: Long, answerId: Long, currentStatus: Boolean) {
        val newStatus = !currentStatus
        if (newStatus) {
            dao.clearBestAnswersForQuestion(questionId)
        }
        dao.setBestAnswer(answerId, newStatus)
        val q = dao.getQuestionById(questionId)
        if (q != null) {
            dao.updateQuestion(q.copy(isSolved = newStatus))
        }
    }

    private fun CommunityQuestionEntity.toModel(): CommunityQuestion {
        return CommunityQuestion(
            id = this.id,
            authorName = this.authorName,
            authorAvatarSeed = this.authorAvatarSeed,
            title = this.title,
            content = this.content,
            category = this.category,
            timestamp = this.timestamp,
            likesCount = this.likesCount,
            answersCount = 0, // Reactively populated
            isLikedByMe = this.isLikedByMe,
            isSolved = this.isSolved
        )
    }

    private fun CommunityAnswerEntity.toModel(): CommunityAnswer {
        return CommunityAnswer(
            id = this.id,
            questionId = this.questionId,
            authorName = this.authorName,
            authorTitle = this.authorTitle,
            content = this.content,
            timestamp = this.timestamp,
            likesCount = this.likesCount,
            isLikedByMe = this.isLikedByMe,
            isBestAnswer = this.isBestAnswer
        )
    }
}
