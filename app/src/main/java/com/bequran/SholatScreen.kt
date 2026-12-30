package com.bequran

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SholatScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { QuranPrefs(context) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    var lokasiText by remember { mutableStateOf("Belum ada lokasi") }
    var timings by remember { mutableStateOf<PrayerTimings?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val saved = prefs.getSholatData()
        if (saved != null) {
            val today = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
            val todayTimings = calculatePrayerTimings(saved.latitude, saved.longitude)

            lokasiText = saved.lokasi
            timings = todayTimings

            if (saved.date != today) {
                prefs.saveSholatData(
                    SavedSholat(
                        lokasi = saved.lokasi,
                        date = today,
                        timings = todayTimings,
                        latitude = saved.latitude,
                        longitude = saved.longitude
                    )
                )
                if (prefs.isSholatNotifEnabled()) {
                    scheduleSholatAlarms(context, todayTimings, saved.lokasi)
                    showPersistentScheduleNotification(context, todayTimings, saved.lokasi)
                }
            }
        }
    }

    fun fetchJadwalFromGps() {
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val loc = getFreshLocation(context)
                if (loc == null) {
                    errorMessage = "Lokasi belum terbaca. Pastikan GPS menyala lalu coba lagi."
                    return@launch
                }

                lokasiText = getCityName(context, loc.latitude, loc.longitude)
                val today = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())
                val calculatedTimings = calculatePrayerTimings(loc.latitude, loc.longitude)

                timings = calculatedTimings
                prefs.saveSholatData(
                    SavedSholat(
                        lokasi = lokasiText,
                        date = today,
                        timings = calculatedTimings,
                        latitude = loc.latitude,
                        longitude = loc.longitude
                    )
                )

                if (prefs.isSholatNotifEnabled()) {
                    scheduleSholatAlarms(context, calculatedTimings, lokasiText)
                    showPersistentScheduleNotification(context, calculatedTimings, lokasiText)
                }
                Toast.makeText(context, "Jadwal offline diperbarui untuk $lokasiText", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                errorMessage = "Gagal memuat jadwal: ${e.message}"
            } finally {
                isLoading = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchJadwalFromGps()
        } else {
            errorMessage = "Izin lokasi ditolak."
        }
    }

    fun requestLocationAndUpdate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val notifGranted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!notifGranted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            fetchJadwalFromGps()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Kartu Lokasi + Tombol Update
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lokasi Saat Ini",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = lokasiText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Button(
                    onClick = { requestLocationAndUpdate() },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isLoading) "Memuat..." else "Update")
                }
            }
        }

        errorMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        timings?.let { t ->
            val jadwalList = listOf(
                "Imsak" to t.Imsak,
                "Subuh" to t.Fajr,
                "Terbit" to t.Sunrise,
                "Dzuhur" to t.Dhuhr,
                "Ashar" to t.Asr,
                "Maghrib" to t.Maghrib,
                "Isya" to t.Isha
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(jadwalList) { (nama, jam) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = nama,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = jam.substringBefore(" "),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        } ?: Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Text(
                    text = "Nyalakan GPS lalu tekan tombol Update untuk memuat jadwal sholat.",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun getFreshLocation(context: Context): Location? {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val cached = manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        ?: manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    if (cached != null) return cached

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        suspendCancellableCoroutine { cont ->
            val provider = when {
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                else -> {
                    cont.resume(null)
                    return@suspendCancellableCoroutine
                }
            }
            manager.getCurrentLocation(
                provider,
                null,
                context.mainExecutor
            ) { location ->
                if (cont.isActive) cont.resume(location)
            }
        }
    } else {
        null
    }
}

@Suppress("DEPRECATION")
private suspend fun getCityName(context: Context, lat: Double, lon: Double): String {
    return withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale("id", "ID"))
            val addr = geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            addr?.subLocality ?: addr?.locality ?: addr?.subAdminArea ?: "Lokasi Terdeteksi"
        } catch (_: Exception) {
            String.format(Locale.US, "%.4f, %.4f", lat, lon)
        }
    }
}