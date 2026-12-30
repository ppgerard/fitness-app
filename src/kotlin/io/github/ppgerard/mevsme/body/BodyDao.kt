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
    @Query("UPDATE pain SET resolvedOn = :day WHERE id = :id") suspend fun resolve(id: Long, day: LocalDate?)
    @Query("SELECT a.*, s.name, s.day FROM pain_answer a JOIN session s ON s.id = a.sessionId ORDER BY s.startedAt")
    fun observeAnswers(): Flow<List<PastAnswer>>

    /** The pains to ask about after a finished session: those already answered, and those noted before it that are not resolved. */
    @Query(
        """SELECT p.*, s.id AS session, s.name AS sessionName, s.day AS sessionDay, a.cameBack AS cameBack
        FROM session s JOIN pain p LEFT JOIN pain_answer a ON a.painId = p.id AND a.sessionId = s.id
        WHERE s.id = :sessionId AND s.endedAt IS NOT NULL AND (a.painId IS NOT NULL OR (p.resolvedOn IS NULL AND p.notedAt < s.startedAt))
        ORDER BY p.start, p.id""",
    )
    fun observeQuestions(sessionId: Long): Flow<List<PainQuestion>>

    /** Resolved with a session: it did not come back, unless said otherwise. */
    @Transaction
    suspend fun resolve(question: PainQuestion, day: LocalDate) {
        if (question.cameBack == null) save(PainAnswer(question.pain.id, question.session, false))
        resolve(question.pain.id, day)
    }
}
