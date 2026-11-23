package io.github.youndie.field.theme

import androidx.compose.runtime.Immutable

/**
 * Accessible names of the kit's own controls, set once through [FieldTheme] so an app can localise them
 * (research D13: English by default). A string no control reads is removed rather than kept.
 *
 * @property close the close button of a dialog, a sheet or a snackbar
 * @property clear the clear button of a text field or a search bar
 * @property delete the delete action of a list's row, for the keyboard and a screen reader
 * @property refresh the refresh action of a pull-to-refresh, for a screen reader
 * @property moreActions the arrow of a split button, which opens its other actions
 * @property selectDate the date picker's title
 * @property cancel the date picker's dismiss button
 * @property ok the date picker's confirm button
 * @property previousMonth the date picker's button to the month before
 * @property nextMonth the date picker's button to the month after
 * @property dates the names and formats the date picker shows
 * @property selectTime the time picker's title
 * @property hours the time picker's hours drum, for a screen reader
 * @property minutes the time picker's minutes drum, for a screen reader
 * @property moreOptions the overflow button of a bar or a toolbar, which opens the actions that do not fit (B-107)
 * @property am the 12-hour time picker's word for the hours before noon (B-109)
 * @property pm the 12-hour time picker's word for the hours from noon (B-109)
 * @property dayPeriod the 12-hour time picker's drum of [am] and [pm], for a screen reader (B-109)
 */
@Immutable
public class FieldStrings(
    public val close: String = "Close",
    public val clear: String = "Clear",
    public val delete: String = "Delete",
    public val refresh: String = "Refresh",
    public val moreActions: String = "More actions",
    public val selectDate: String = "Select date",
    public val cancel: String = "Cancel",
    public val ok: String = "OK",
    public val previousMonth: String = "Previous month",
    public val nextMonth: String = "Next month",
    public val dates: FieldDateNames = FieldDateNames(),
    public val selectTime: String = "Select time",
    public val hours: String = "Hours",
    public val minutes: String = "Minutes",
    public val moreOptions: String = "More options",
    public val am: String = "AM",
    public val pm: String = "PM",
    public val dayPeriod: String = "AM or PM",
)

/**
 * The date picker's names and formats (B-42), English by default (research D13): [months] January first, [weekdays]
 * the short names Monday first, whatever day the week starts on, the headline of one date, of a range, and the
 * month's title. An app passes its own, and its [firstDayOfWeek] (B-74): the language and the week's start are the
 * app's (components.json `date-picker` since 2026-11-21).
 *
 * @param firstDayOfWeek the day the weekday row and the grid start on, 1 for Monday to 7 for Sunday (ISO 8601);
 *   Monday by default, a value out of 1–7 taken modulo 7
 */
@Immutable
public class FieldDateNames(
    public val months: List<String> =
        listOf(
            "January",
            "February",
            "March",
            "April",
            "May",
            "June",
            "July",
            "August",
            "September",
            "October",
            "November",
            "December",
        ),
    public val weekdays: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
    public val headline: (
        FieldDate,
    ) -> String = { d -> "${weekdays[d.dayOfWeek - 1]}, ${months[d.month - 1].take(3)} ${d.day}" },
    public val rangeHeadline: (FieldDate, FieldDate) -> String = { a, b ->
        if (a.year == b.year && a.month == b.month) {
            "${months[a.month - 1].take(3)} ${a.day} – ${b.day}"
        } else {
            "${months[a.month - 1].take(3)} ${a.day} – ${months[b.month - 1].take(3)} ${b.day}"
        }
    },
    public val monthTitle: (year: Int, month: Int) -> String = { y, m -> "${months[m - 1]} $y" },
    public val firstDayOfWeek: Int = 1,
)
