package com.bequran

import android.icu.util.Calendar
import android.icu.util.IslamicCalendar

private val namaBulanHijriah = listOf(
    "Muharram",
    "Safar",
    "Rabi'ul Awal",
    "Rabi'ul Akhir",
    "Jumadil Awal",
    "Jumadil Akhir",
    "Rajab",
    "Sya'ban",
    "Ramadhan",
    "Syawal",
    "Dzulqa'dah",
    "Dzulhijjah"
)

fun getTodayHijriDate(offsetDays: Int = 0): String {
    val islamic = IslamicCalendar()
    if (offsetDays != 0) {
        islamic.add(Calendar.DAY_OF_MONTH, offsetDays)
    }
    val day = islamic.get(Calendar.DAY_OF_MONTH)
    val monthIndex = islamic.get(Calendar.MONTH)
    val year = islamic.get(Calendar.YEAR)
    val monthName = namaBulanHijriah.getOrElse(monthIndex) { "" }
    return "$day $monthName $year H"
}
