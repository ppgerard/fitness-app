package io.github.ppgerard.mevsme.body

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.PrimaryKey
import io.github.ppgerard.mevsme.data.WeightUnit
import io.github.ppgerard.mevsme.gym.Session
import io.github.ppgerard.mevsme.tr
import java.time.Instant
import java.time.LocalDate

/** The weight of the body, one a day at most, in the [unit] it was entered in. */
@Entity(tableName = "body_weight")
data class BodyWeight(@PrimaryKey val day: LocalDate, val weight: Double, val unit: WeightUnit)

enum class BodyPart {
    HEAD, NECK, SHOULDER, UPPER_ARM, ELBOW, FOREARM, WRIST, HAND, CHEST, ABDOMEN, UPPER_BACK, LOWER_BACK,
    HIP, GROIN, GLUTE, THIGH, HAMSTRING, KNEE, SHIN, CALF, ANKLE, FOOT, OTHER,
}

enum class Side { LEFT, RIGHT, BOTH }

/**
 * A pain or an injury. It may come from a workout: [origin] says which one, and which set, as it was then: it stays true
 * when the workout is corrected or deleted. It is asked about after each session started after [notedAt], until [resolvedOn].
 */
@Entity(
    tableName = "pain",
    foreignKeys = [ForeignKey(Session::class, ["id"], ["sessionId"], onDelete = ForeignKey.SET_NULL)],
)
data class Pain(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val part: BodyPart,
    val side: Side? = null,
    val start: LocalDate,
    val comment: String = "",
    val origin: String? = null,
    @ColumnInfo(index = true) val sessionId: Long? = null,
    val notedAt: Instant,
    val resolvedOn: LocalDate? = null,
)

/** Whether a pain came back with a session. */
@Entity(
    tableName = "pain_answer",
    primaryKeys = ["painId", "sessionId"],
    foreignKeys = [
        ForeignKey(Pain::class, ["id"], ["painId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(Session::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE),
    ],
)
data class PainAnswer(val painId: Long, @ColumnInfo(index = true) val sessionId: Long, val cameBack: Boolean)

/** An answer, with the [name] and the [day] of the session. */
data class PastAnswer(val painId: Long, val sessionId: Long, val cameBack: Boolean, val name: String, val day: LocalDate)

/** How a pain was after a session. HEALED is NO_PAIN, and the pain is over: it is not asked about any more. */
enum class Answer { HURT, NO_PAIN, HEALED }

/**
 * A pain to ask about after a session, with the [session] and the answer, null when it is still waited for.
 * Only the last session answered, or a later one, [canEnd] the pain: a correction of an older one leaves the end where it is.
 */
data class PainQuestion(@Embedded val pain: Pain, val session: Long, val sessionName: String, val sessionDay: LocalDate, val cameBack: Boolean?, val canEnd: Boolean) {
    val answer get() = when (cameBack) { null -> null; true -> Answer.HURT; false -> if (canEnd && pain.resolvedOn != null) Answer.HEALED else Answer.NO_PAIN }
}

/** "Left knee", "Knee, both sides". */
val Pain.name: String get() = part.label.let { when (side) {
    null -> it
    Side.BOTH -> tr("$it, both sides", "$it, des deux côtés")
    Side.LEFT -> tr("Left ${it.lowercase()}", "$it gauche")
    Side.RIGHT -> tr("Right ${it.lowercase()}", "$it " + if (part in FEMININE) "droite" else "droit")
} }

val BodyPart.label get() = when (this) {
    BodyPart.HEAD -> tr("Head", "Tête"); BodyPart.NECK -> tr("Neck", "Cou"); BodyPart.SHOULDER -> tr("Shoulder", "Épaule"); BodyPart.UPPER_ARM -> tr("Upper arm", "Bras")
    BodyPart.ELBOW -> tr("Elbow", "Coude"); BodyPart.FOREARM -> tr("Forearm", "Avant-bras"); BodyPart.WRIST -> tr("Wrist", "Poignet"); BodyPart.HAND -> tr("Hand", "Main")
    BodyPart.CHEST -> tr("Chest", "Poitrine"); BodyPart.ABDOMEN -> tr("Abdomen", "Ventre"); BodyPart.UPPER_BACK -> tr("Upper back", "Haut du dos"); BodyPart.LOWER_BACK -> tr("Lower back", "Bas du dos")
    BodyPart.HIP -> tr("Hip", "Hanche"); BodyPart.GROIN -> tr("Groin", "Aine"); BodyPart.GLUTE -> tr("Glute", "Fessier"); BodyPart.THIGH -> tr("Thigh", "Cuisse")
    BodyPart.HAMSTRING -> tr("Hamstring", "Ischio-jambier"); BodyPart.KNEE -> tr("Knee", "Genou"); BodyPart.SHIN -> tr("Shin", "Tibia"); BodyPart.CALF -> tr("Calf", "Mollet")
    BodyPart.ANKLE -> tr("Ankle", "Cheville"); BodyPart.FOOT -> tr("Foot", "Pied"); BodyPart.OTHER -> tr("Other", "Autre")
}
/** In French, the right side of these is "droite", the one of the others "droit". */
private val FEMININE = setOf(BodyPart.HEAD, BodyPart.SHOULDER, BodyPart.HAND, BodyPart.CHEST, BodyPart.HIP, BodyPart.GROIN, BodyPart.THIGH, BodyPart.ANKLE)
val Side.label get() = when (this) { Side.LEFT -> tr("Left", "Gauche"); Side.RIGHT -> tr("Right", "Droite"); Side.BOTH -> tr("Both", "Les deux") }

/** A relapse of the "no fap" tracker: at most one a day. */
@Entity(tableName = "relapse")
data class Relapse(@PrimaryKey val day: LocalDate)
