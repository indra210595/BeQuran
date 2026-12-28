package com.bequran

import java.util.Calendar

data class NextSholatInfo(
    val nama: String,
    val jam: String,
    val countdownText: String
)

fun calculateNextSholat(timings: PrayerTimings): NextSholatInfo {
    val now = Calendar.getInstance()
    val daftar = listOf(
        "Subuh" to timings.Fajr,
        "Dzuhur" to timings.Dhuhr,
        "Ashar" to timings.Asr,
        "Maghrib" to timings.Maghrib,
        "Isya" to timings.Isha
    )

    for ((nama, rawJam) in daftar) {
        val cleanJam = rawJam.substringBefore(" ")
        val parts = cleanJam.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: continue
        val m = parts.getOrNull(1)?.toIntOrNull() ?: continue

        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.after(now)) {
            val diffSec = (target.timeInMillis - now.timeInMillis) / 1000
            return NextSholatInfo(nama, cleanJam, formatCountdown(diffSec))
        }
    }

    // Semua waktu hari ini udah lewat -> hitung ke Subuh besok
    val subuhClean = timings.Fajr.substringBefore(" ")
    val parts = subuhClean.split(":")
    val subuhBesok = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, parts.getOrNull(0)?.toIntOrNull() ?: 4)
        set(Calendar.MINUTE, parts.getOrNull(1)?.toIntOrNull() ?: 30)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val diffSec = (subuhBesok.timeInMillis - now.timeInMillis) / 1000
    return NextSholatInfo("Subuh", subuhClean, formatCountdown(diffSec))
}

private fun formatCountdown(totalSec: Long): String {
    val safe = totalSec.coerceAtLeast(0)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return String.format("%02d:%02d:%02d", h, m, s)
}
