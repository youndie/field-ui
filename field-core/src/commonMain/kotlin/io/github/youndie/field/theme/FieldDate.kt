package io.github.youndie.field.theme

/**
 * A day of the proleptic Gregorian calendar (B-42): [month] 1–12, [day] 1 to the month's length. The kit's own, so
 * the date picker needs no date library; an app converts from its own type.
 */
public data class FieldDate(
    val year: Int,
    val month: Int,
    val day: Int,
) : Comparable<FieldDate> {
    init {
        require(month in 1..12) { "month $month is not 1–12" }
        require(day in 1..daysIn(year, month)) { "day $day is not in $year-$month" }
    }

    /** 1 for Monday to 7 for Sunday (ISO 8601). */
    public val dayOfWeek: Int get() = ((epochDay() + 3).mod(7L) + 1).toInt()

    /** The date [days] later (earlier when negative). */
    public fun plusDays(days: Int): FieldDate = fromEpochDay(epochDay() + days)

    override fun compareTo(other: FieldDate): Int = compareValuesBy(this, other, { it.year }, { it.month }, { it.day })

    /** Days since 1970-01-01. */
    internal fun epochDay(): Long {
        // Howard Hinnant's days_from_civil.
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = y.floorDiv(400L)
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    public companion object {
        /** The number of days in [month] of [year]. */
        public fun daysIn(
            year: Int,
            month: Int,
        ): Int =
            when (month) {
                2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
                4, 6, 9, 11 -> 30
                else -> 31
            }

        internal fun fromEpochDay(epochDay: Long): FieldDate {
            // Howard Hinnant's civil_from_days.
            val z = epochDay + 719468
            val era = z.floorDiv(146097L)
            val doe = z - era * 146097
            val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
            val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
            val mp = (5 * doy + 2) / 153
            val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
            val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
            val y = (yoe + era * 400 + if (m <= 2) 1 else 0).toInt()
            return FieldDate(y, m, d)
        }
    }
}
