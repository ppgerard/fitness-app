package io.github.ppgerard.mevsme.body

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyDao {
    /** The last one first. */
    @Query("SELECT * FROM body_weight ORDER BY day DESC") fun observeWeights(): Flow<List<BodyWeight>>
    /** Replaces the one of that day. */
    @Upsert suspend fun save(weight: BodyWeight)
    @Delete suspend fun delete(weight: BodyWeight)

    // No fap
    @Query("SELECT * FROM relapse ORDER BY day DESC") fun observeRelapses(): Flow<List<Relapse>>
    @Upsert suspend fun save(relapse: Relapse)
    @Delete suspend fun delete(relapse: Relapse)

    // Pains
    @Upsert suspend fun save(pain: Pain)
    @Delete suspend fun delete(pain: Pain)
    @Upsert suspend fun save(answer: PainAnswer)
    @Query("SELECT * FROM pain WHERE id = :id") suspend fun pain(id: Long): Pain?
    @Query("SELECT * FROM pain ORDER BY start DESC, id DESC") fun observePains(): Flow<List<Pain>>
    @Query("UPDATE pain SET resolvedOn = :day WHERE id = :id") suspend fun heal(id: Long, day: LocalDate?)
    @Query("SELECT a.*, s.name, s.day FROM pain_answer a JOIN session s ON s.id = a.sessionId ORDER BY s.startedAt")
    fun observeAnswers(): Flow<List<PastAnswer>>

    /** The pains to ask about after a finished session: those already answered, and those noted before it that are not resolved. */
    @Query(
        """SELECT p.*, s.id AS session, s.name AS sessionName, s.day AS sessionDay, a.cameBack AS cameBack,
        NOT EXISTS (SELECT 1 FROM pain_answer later JOIN session t ON t.id = later.sessionId WHERE later.painId = p.id AND t.startedAt > s.startedAt) AS canEnd
        FROM session s JOIN pain p LEFT JOIN pain_answer a ON a.painId = p.id AND a.sessionId = s.id
        WHERE s.id = :sessionId AND s.endedAt IS NOT NULL AND (a.painId IS NOT NULL OR (p.resolvedOn IS NULL AND p.notedAt < s.startedAt))
        ORDER BY p.start, p.id""",
    )
    fun observeQuestions(sessionId: Long): Flow<List<PainQuestion>>

    /** The answer after a session. It ends the pain on that [day], or opens it again. */
    @Transaction
    suspend fun answer(question: PainQuestion, answer: Answer, day: LocalDate) {
        save(PainAnswer(question.pain.id, question.session, answer == Answer.HURT))
        if (question.canEnd) heal(question.pain.id, day.takeIf { answer == Answer.HEALED })
    }
}
