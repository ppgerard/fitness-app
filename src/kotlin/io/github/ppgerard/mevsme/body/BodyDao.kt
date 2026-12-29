package io.github.ppgerard.mevsme.body

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Query
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyDao {
    /** The last one first. */
    @Query("SELECT * FROM body_weight ORDER BY day DESC") fun observeWeights(): Flow<List<BodyWeight>>
    /** Replaces the one of that day. */
    @Upsert suspend fun save(weight: BodyWeight)
    @Delete suspend fun delete(weight: BodyWeight)
}
