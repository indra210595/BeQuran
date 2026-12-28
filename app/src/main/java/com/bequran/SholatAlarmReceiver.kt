package com.bequran

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val CHANNEL_ID = "sholat_channel_v2"

class SholatAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val namaSholat = intent.getStringExtra("nama_sholat") ?: "Sholat"
        val jam = intent.getStringExtra("jam") ?: ""
        val lokasi = intent.getStringExtra("lokasi") ?: "Lokasi Anda"
        val notifId = intent.getIntExtra("notif_id", 100)

        showSholatNotification(context, namaSholat, jam, lokasi, notifId)
    }
}

fun showSholatNotification(
    context: Context,
    namaSholat: String,
    jam: String,
    lokasi: String,
    notifId: Int = 999
) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Jadwal Sholat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat waktu sholat berdasarkan lokasi"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    val openAppIntent = Intent(context, MainActivity::class.java)
    val contentPendingIntent = PendingIntent.getActivity(
        context,
        notifId,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_sholat)
        .setContentTitle("Waktu $namaSholat")
        .setContentText("Saatnya sholat $namaSholat ($jam) • $lokasi")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setAutoCancel(true)
        .setContentIntent(contentPendingIntent)
        .build()

    manager.notify(notifId, notification)
}

fun scheduleSholatAlarms(
    context: Context,
    timings: PrayerTimings,
    lokasi: String
) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    val daftarWaktu = listOf(
        Triple(101, "Subuh", timings.Fajr),
        Triple(102, "Dzuhur", timings.Dhuhr),
        Triple(103, "Ashar", timings.Asr),
        Triple(104, "Maghrib", timings.Maghrib),
        Triple(105, "Isya", timings.Isha)
    )

    val now = Calendar.getInstance()

    for ((id, nama, rawJam) in daftarWaktu) {
        val cleanJam = rawJam.substringBefore(" ")
        val parts = cleanJam.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: continue
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: continue

        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(now)) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val intent = Intent(context, SholatAlarmReceiver::class.java).apply {
            putExtra("nama_sholat", nama)
            putExtra("jam", cleanJam)
            putExtra("lokasi", lokasi)
            putExtra("notif_id", id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                trigger.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                trigger.timeInMillis,
                pendingIntent
            )
        }
    }
}

private const val ONGOING_CHANNEL_ID = "sholat_ongoing_channel_v3"
private const val ONGOING_NOTIF_ID = 777

fun showPersistentScheduleNotification(
    context: Context,
    timings: PrayerTimings,
    lokasi: String
) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            ONGOING_CHANNEL_ID,
            "Jadwal Sholat (Standby)",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Menampilkan daftar jadwal sholat hari ini secara terus-menerus"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    val openAppIntent = Intent(context, MainActivity::class.java)
    val contentPendingIntent = PendingIntent.getActivity(
        context,
        ONGOING_NOTIF_ID,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val subuh = timings.Fajr.substringBefore(" ")
    val dzuhur = timings.Dhuhr.substringBefore(" ")
    val ashar = timings.Asr.substringBefore(" ")
    val maghrib = timings.Maghrib.substringBefore(" ")
    val isya = timings.Isha.substringBefore(" ")
    val tanggal = SimpleDateFormat("EEE, d MMM", Locale("id", "ID")).format(Date())

    val remoteViews = RemoteViews(context.packageName, R.layout.notif_jadwal_sholat).apply {
        setTextViewText(R.id.tv_subuh, subuh)
        setTextViewText(R.id.tv_dzuhur, dzuhur)
        setTextViewText(R.id.tv_ashar, ashar)
        setTextViewText(R.id.tv_maghrib, maghrib)
        setTextViewText(R.id.tv_isya, isya)
        setTextViewText(R.id.tv_lokasi, lokasi)
        setTextViewText(R.id.tv_tanggal, tanggal)
    }

    val notification = NotificationCompat.Builder(context, ONGOING_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_sholat)
        .setStyle(NotificationCompat.DecoratedCustomViewStyle())
        .setCustomContentView(remoteViews)
        .setCustomBigContentView(remoteViews)
        .setOngoing(true)
        .setAutoCancel(false)
        .setSilent(true)
        .setGroup("group_sholat")
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setContentIntent(contentPendingIntent)
        .build()

    manager.notify(ONGOING_NOTIF_ID, notification)
}

fun cancelSholatNotifications(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    nm.cancel(ONGOING_NOTIF_ID)

    val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    for (id in 101..105) {
        val intent = Intent(context, SholatAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }
}
