package io.github.ppgerard.mevsme.body

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import io.github.ppgerard.mevsme.data.WeightUnit
import java.time.LocalDate

/** The weight of the body, one a day at most, in the [unit] it was entered in. */
@Entity(tableName = "body_weight")
data class BodyWeight(@PrimaryKey val day: LocalDate, val weight: Double, val unit: WeightUnit)
