package com.bequran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val murottalQariList = listOf(
    "01" to "Abdullah Al-Juhany",
    "02" to "Abdul Muhsin Al-Qasim",
    "03" to "Abdurrahman As-Sudais",
    "04" to "Ibrahim Al-Dossari",
    "05" to "Misyari Rasyid Al-Afasy",
    "06" to "Yasser Al-Dosari"
)

@Composable
fun MurottalScreen(
    modifier: Modifier = Modifier,
    daftarSurat: List<Surat>,
    selectedQariId: String,
    onQariChange: (String) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { QuranPrefs(context) }

    val currentSurat = MurottalController.currentSurat
    val isPlaying = MurottalController.isPlaying
    val isBuffering = MurottalController.isBuffering
    val positionMs = MurottalController.positionMs
    val durationMs = MurottalController.durationMs
    val errorMessage = MurottalController.errorMessage

    var showQariMenu by remember { mutableStateOf(false) }
    val selectedQariName = murottalQariList.find { it.first == selectedQariId }?.second ?: "Qari"

    var showTimerMenu by remember { mutableStateOf(false) }
    val sleepRemainingSec = MurottalController.sleepTimerRemainingSec

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            MurottalController.updatePosition(prefs)
            delay(500)
        }
    }

    LaunchedEffect(daftarSurat) {
        MurottalController.restoreIfNeeded(prefs, daftarSurat)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Now Playing Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (currentSurat != null) "Sedang Diputar" else "Murottal Full Surat",
                        style = MaterialTheme.typography.labelMedium
                    )

                    Box {
                        TextButton(onClick = { showQariMenu = true }) {
                            Text(text = selectedQariName.substringAfterLast(" "))
                        }
                        DropdownMenu(
                            expanded = showQariMenu,
                            onDismissRequest = { showQariMenu = false }
                        ) {
                            murottalQariList.forEach { (id, nama) ->
                                DropdownMenuItem(
                                    text = { Text(if (id == selectedQariId) "✓ $nama" else nama) },
                                    onClick = {
                                        onQariChange(id)
                                        showQariMenu = false
                                        currentSurat?.let {
                                            MurottalController.playSurat(context, daftarSurat, it, id)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        TextButton(onClick = { showTimerMenu = true }) {
                            val label = if (sleepRemainingSec > 0) {
                                val m = sleepRemainingSec / 60
                                val s = sleepRemainingSec % 60
                                String.format("Timer %02d:%02d", m, s)
                            } else {
                                "Timer"
                            }
                            Text(text = label)
                        }
                        DropdownMenu(
                            expanded = showTimerMenu,
                            onDismissRequest = { showTimerMenu = false }
                        ) {
                            listOf(0 to "Mati", 15 to "15 menit", 30 to "30 menit", 45 to "45 menit", 60 to "60 menit")
                                .forEach { (menit, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            if (menit == 0) MurottalController.cancelSleepTimer()
                                            else MurottalController.startSleepTimer(menit)
                                            showTimerMenu = false
                                        }
                                    )
                                }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = currentSurat?.nama ?: "بِسْمِ اللَّهِ",
                    fontFamily = AmiriQuranFont,
                    fontSize = 30.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = currentSurat?.let { "${it.nomor}. ${it.namaLatin}" } ?: "Pilih surat di bawah",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = selectedQariName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )

                errorMessage?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // SeekBar
                Slider(
                    value = if (durationMs > 0) positionMs.toFloat() else 0f,
                    onValueChange = { newPos ->
                        MurottalController.seekTo(prefs, newPos.toInt())
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                    enabled = durationMs > 0
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = formatTime(positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(text = formatTime(durationMs), style = MaterialTheme.typography.labelSmall)
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Kontrol Prev / Play-Pause / Next
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    IconButton(
                        onClick = {
                            val idx = daftarSurat.indexOfFirst { it.nomor == currentSurat?.nomor }
                            if (idx > 0) {
                                MurottalController.playSurat(context, daftarSurat, daftarSurat[idx - 1], selectedQariId)
                            }
                        },
                        enabled = currentSurat != null &&
                                daftarSurat.indexOfFirst { it.nomor == currentSurat.nomor } > 0
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_previous),
                            contentDescription = "Previous"
                        )
                    }

                    FilledIconButton(
                        onClick = {
                            MurottalController.togglePlayPause(context, daftarSurat, selectedQariId)
                        },
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                painter = painterResource(
                                    id = if (isPlaying) R.drawable.ic_stop else R.drawable.ic_play
                                ),
                                contentDescription = if (isPlaying) "Pause" else "Putar"
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val idx = daftarSurat.indexOfFirst { it.nomor == currentSurat?.nomor }
                            if (idx != -1 && idx + 1 < daftarSurat.size) {
                                MurottalController.playSurat(context, daftarSurat, daftarSurat[idx + 1], selectedQariId)
                            }
                        },
                        enabled = currentSurat != null &&
                                daftarSurat.indexOfFirst { it.nomor == currentSurat.nomor } in 0 until daftarSurat.lastIndex
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_next),
                            contentDescription = "Next"
                        )
                    }
                }
            }
        }

        // Playlist 114 Surat
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(daftarSurat, key = { it.nomor }) { surat ->
                val isCurrent = currentSurat?.nomor == surat.nomor
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                    ),
                    onClick = {
                        MurottalController.playSurat(context, daftarSurat, surat, selectedQariId)
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = surat.nomor.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = surat.namaLatin,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${surat.jumlahAyat} Ayat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = surat.nama,
                            fontFamily = AmiriQuranFont,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}