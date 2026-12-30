package io.github.ppgerard.mevsme.data

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import io.github.ppgerard.mevsme.gym.Routine
import java.time.Instant
import kotlinx.coroutines.flow.Flow

enum class WeightUnit { KG, LB }

/** PHONE: light or dark, as the phone is. */
enum class Theme { PHONE, LIGHT, DARK }

/** The settings of the app: a single row, [id] is always 1. */
@Entity(
    tableName = "settings",
    foreignKeys = [
        ForeignKey(Routine::class, ["id"], ["activeRoutineId"], onDelete = ForeignKey.SET_NULL),
    ],
)
data class Settings(
    @PrimaryKey val id: Int = 1,
    val unit: WeightUnit = WeightUnit.KG,
    @ColumnInfo(index = true) val activeRoutineId: Long? = null,
    /** The rest countdown: the last time used, and the end of the current one (past or null when none runs). */
    @ColumnInfo(defaultValue = "120") val restSeconds: Int = 120,
    val restEndsAt: Instant? = null,
    val lastExportAt: Instant? = null,
    @ColumnInfo(defaultValue = "PHONE") val theme: Theme = Theme.PHONE,
    /** The highest heart rate, in beats per minute. Null: the highest one of the runs. */
    val maxHeart: Int? = null,
    /** A map behind the route of a run. It is downloaded. */
    @ColumnInfo(defaultValue = "1") val showMap: Boolean = true,
    /** The names of the tabs that are not shown, with commas between them. */
    @ColumnInfo(defaultValue = "") val hiddenTabs: String = "",
    /** The "no fap" tracker in the section Body. Off until it is asked for. */
    @ColumnInfo(defaultValue = "0") val showNoFap: Boolean = false,
    /** Why you do it, in your own words, and how many urges you let pass. */
    @ColumnInfo(defaultValue = "") val noFapReason: String = "",
    @ColumnInfo(defaultValue = "0") val urgesHeld: Int = 0,
)

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun stored(): Settings?

    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<Settings?>

    @Upsert
    suspend fun save(settings: Settings)

    suspend fun get(): Settings = stored() ?: Settings()

    @Transaction
    suspend fun edit(change: (Settings) -> Settings) = save(change(get()))
}
