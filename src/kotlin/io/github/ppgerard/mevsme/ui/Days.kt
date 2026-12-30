package io.github.ppgerard.mevsme.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ppgerard.mevsme.dates
import io.github.ppgerard.mevsme.tr
import java.time.Duration
import java.time.LocalDate

private val DAY get() = dates("EEE d MMM yyyy")

/** "Tue 29 Dec 2026". */
fun LocalDate.long(): String = format(DAY)

/** The calendar of the library counts in milliseconds, from midnight in London. */
private val DAY_MS = Duration.ofDays(1).toMillis()

/** Shows a day, and lets another one be chosen, up to today. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayButton(day: LocalDate, today: LocalDate, choose: (LocalDate) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    OutlinedButton({ choosing = true }, Modifier.padding(top = 8.dp)) { Text(if (day == today) tr("Today, ${day.long()}", "Aujourd'hui, ${day.long()}") else day.long()) }
    if (!choosing) return
    val state = rememberDatePickerState(
        day.toEpochDay() * DAY_MS, yearRange = 1950..today.year,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis / DAY_MS <= today.toEpochDay()
            override fun isSelectableYear(year: Int) = year <= today.year
        },
    )
    DatePickerDialog(
        { choosing = false },
        confirmButton = { TextButton({ state.selectedDateMillis?.let { choose(LocalDate.ofEpochDay(it / DAY_MS)) }; choosing = false }) { Text("OK") } },
        dismissButton = { TextButton({ choosing = false }) { Text(tr("Cancel", "Annuler")) } },
    ) { DatePicker(state) }
}
