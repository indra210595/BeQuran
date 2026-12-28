package com.bequran

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    lastSurat: Pair<Int, String>?,
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
    onOpenSurat: (Int) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenKiblat: () -> Unit,
    onOpenTasbih: () -> Unit = {},
    onOpenDoa: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember { QuranPrefs(context) }
    val savedSholat = remember { prefs.getSholatData() }

    var showThemeSettings by remember { mutableStateOf(false) }

    var nextSholat by remember {
        mutableStateOf(savedSholat?.let { calculateNextSholat(it.timings) })
    }

    var sholatNotifEnabled by remember { mutableStateOf(prefs.isSholatNotifEnabled()) }

    // Countdown update tiap 1 detik
    LaunchedEffect(savedSholat) {
        if (savedSholat == null) return@LaunchedEffect
        while (true) {
            nextSholat = calculateNextSholat(savedSholat.timings)
            delay(1000)
        }
    }

    val todayText = remember {
        val masehi = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("id", "ID")).format(Date())
        "$masehi • ${getTodayHijriDate()}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Sapaan + Tombol Pengaturan
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Assalamu'alaikum",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = todayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            IconButton(onClick = { showThemeSettings = true }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_settings),
                    contentDescription = "Pengaturan"
                )
            }
        }

        // Hero Card: Sholat Berikutnya + Countdown Live
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            onClick = { onNavigateTab(3) } // buka tab Sholat
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                if (nextSholat != null && savedSholat != null) {
                    Text(
                        text = "${savedSholat.lokasi} • Sholat Berikutnya",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = nextSholat!!.nama,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = "Pukul ${nextSholat!!.jam}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }
                        Text(
                            text = "-${nextSholat!!.countdownText}",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                } else {
                    Text(
                        text = "Jadwal Sholat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap di sini untuk memuat jadwal sholat berdasarkan lokasimu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Kartu Terakhir Dibaca
        if (lastSurat != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                onClick = { onOpenSurat(lastSurat.first) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Terakhir Dibaca",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "${lastSurat.first}. ${lastSurat.second}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Lanjut →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Grid Menu Cepat (2 kolom)
        Text(
            text = "Menu Utama",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeMenuCard(
                title = "Al-Qur'an",
                subtitle = "114 Surat",
                iconRes = R.drawable.ic_quran,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTab(1) }
            )
            HomeMenuCard(
                title = "Murottal",
                subtitle = "Audio Full",
                iconRes = R.drawable.ic_play,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTab(2) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeMenuCard(
                title = "Jadwal Sholat",
                subtitle = "GPS & Notif",
                iconRes = R.drawable.ic_sholat,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTab(3) }
            )
            HomeMenuCard(
                title = "Bookmark",
                subtitle = "Ayat Favorit",
                iconRes = R.drawable.ic_bookmark,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTab(4) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeMenuCard(
                title = "Cari Ayat",
                subtitle = "Offline Search",
                iconRes = R.drawable.ic_search,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateTab(5) }
            )
            HomeMenuCard(
                title = "Arah Kiblat",
                subtitle = "Kompas Ka'bah",
                iconRes = R.drawable.ic_sholat,
                modifier = Modifier.weight(1f),
                onClick = onOpenKiblat
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HomeMenuCard(
                title = "Tasbih Digital",
                subtitle = "Dzikir & Getar",
                iconRes = R.drawable.ic_sholat,
                modifier = Modifier.weight(1f),
                onClick = onOpenTasbih
            )
            HomeMenuCard(
                title = "Doa Harian",
                subtitle = "Doa & Dzikir",
                iconRes = R.drawable.ic_quran,
                modifier = Modifier.weight(1f),
                onClick = onOpenDoa
            )
        }
    }

    if (showThemeSettings) {
        ModalBottomSheet(onDismissRequest = { showThemeSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pengaturan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = "Tema",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf("system" to "Sistem", "light" to "Terang", "dark" to "Gelap")
                    options.forEach { (key, label) ->
                        FilterChip(
                            selected = themeMode == key,
                            onClick = { onThemeModeChange(key) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notifikasi Jadwal Sholat")
                        Text(
                            text = "Notif standby & pengingat 5 waktu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Switch(
                        checked = sholatNotifEnabled,
                        onCheckedChange = { enabled ->
                            sholatNotifEnabled = enabled
                            prefs.saveSholatNotifEnabled(enabled)

                            if (!enabled) {
                                cancelSholatNotifications(context)
                            } else if (savedSholat != null) {
                                showPersistentScheduleNotification(context, savedSholat.timings, savedSholat.lokasi)
                                scheduleSholatAlarms(context, savedSholat.timings, savedSholat.lokasi)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMenuCard(
    title: String,
    subtitle: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
