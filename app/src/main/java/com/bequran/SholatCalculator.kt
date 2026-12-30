package com.bequran

import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun calculatePrayerTimings(
    latitude: Double,
    longitude: Double,
    date: Date = Date()
): PrayerTimings {
    val coords = Coordinates(latitude, longitude)
    val dateComp = DateComponents.from(date)

    val params = CalculationParameters(20.0, 18.0).apply {
        madhab = Madhab.SHAFI
        // Ihtiyat +2 menit (standar Kemenag RI / mayoritas aplikasi Indonesia)
        adjustments.fajr = 2
        adjustments.dhuhr = 2
        adjustments.asr = 2
        adjustments.maghrib = 2
        adjustments.isha = 2
    }

    val pt = PrayerTimes(coords, dateComp, params)
    val fmt = SimpleDateFormat("HH:mm", Locale.US).apply {
        timeZone = TimeZone.getDefault()
    }

    // Imsak = 10 menit sebelum Subuh
    val imsakTime = Calendar.getInstance().apply {
        time = pt.fajr
        add(Calendar.MINUTE, -10)
    }.time

    return PrayerTimings(
        Imsak = fmt.format(imsakTime),
        Fajr = fmt.format(pt.fajr),
        Sunrise = fmt.format(pt.sunrise),
        Dhuhr = fmt.format(pt.dhuhr),
        Asr = fmt.format(pt.asr),
        Maghrib = fmt.format(pt.maghrib),
        Isha = fmt.format(pt.isha)
    )
}