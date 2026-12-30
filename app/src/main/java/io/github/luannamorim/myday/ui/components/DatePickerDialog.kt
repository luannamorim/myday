package io.github.luannamorim.myday.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.luannamorim.myday.R
import io.github.luannamorim.myday.core.format.Dates
import io.github.luannamorim.myday.ui.theme.MyDayTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/** Material date picker in the app's style. Dates before [minDate] can't be picked. The picker works in UTC millis; conversion stays here. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDayDatePickerDialog(date: LocalDate, onDate: (LocalDate) -> Unit, onDismiss: () -> Unit, minDate: LocalDate? = null) {
    val c = MyDayTheme.colors
    val selectable = remember(minDate) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = minDate == null || !utcTimeMillis.toLocalDate().isBefore(minDate)
            override fun isSelectableYear(year: Int) = minDate == null || year >= minDate.year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextAction(stringResource(R.string.action_save), onClick = {
                state.selectedDateMillis?.let { onDate(it.toLocalDate()) } ?: onDismiss()
            })
        },
        dismissButton = { TextAction(stringResource(R.string.action_cancel), onClick = onDismiss, color = c.textSecondary) },
    ) { DatePicker(state = state) }
}

private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
