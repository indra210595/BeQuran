package com.bequran

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class HasilCariAyat(
    val suratNomor: Int,
    val namaLatin: String,
    val ayatNomor: Int,
    val teksArab: String,
    val teksIndonesia: String
)

@Composable
fun DaftarSuratScreen(
    modifier: Modifier = Modifier,
    lastSurat: Pair<Int, String>? = null,
    themeMode: String = "system",
    onThemeModeChange: (String) -> Unit = {},
    onSuratClick: (Int) -> Unit,
    selectedQariId: String = "05",
    onQariChange: (String) -> Unit = {},
    onBookmarkClick: (Int, Int) -> Unit = { surat, _ -> onSuratClick(surat) },
) {
    var daftarSurat by remember { mutableStateOf<List<Surat>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val dao = remember { QuranDatabase.getInstance(context).quranDao() }
    val scope = rememberCoroutineScope()

    // 0 = Home, 1 = Surat, 2 = Audio, 3 = Sholat, 4 = Bookmark, 5 = Cari Ayat
    var selectedTab by remember { mutableStateOf(0) }
    var bookmarks by remember { mutableStateOf(emptyList<BookmarkEntity>()) }
    var savedCount by remember { mutableStateOf(0) }
    var isDownloadingAll by remember { mutableStateOf(false) }
    var downloadError by remember { mutableStateOf<String?>(null) }
    var ayatQuery by remember { mutableStateOf("") }
    var hasilCariAyat by remember { mutableStateOf(emptyList<HasilCariAyat>()) }
    var isSearchingAyat by remember { mutableStateOf(false) }

    // Tombol Back bawaan HP dari tab lain balik ke Home dulu
    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    LaunchedEffect(ayatQuery, selectedTab) {
        if (selectedTab != 5) return@LaunchedEffect

        val query = ayatQuery.trim()
        if (query.length < 3) {
            hasilCariAyat = emptyList()
            isSearchingAyat = false
            return@LaunchedEffect
        }

        isSearchingAyat = true
        delay(300)

        hasilCariAyat = withContext(Dispatchers.Default) {
            val allSurat = dao.getAllDetailSurat()
            val found = mutableListOf<HasilCariAyat>()
            for (entity in allSurat) {
                val detail = entity.toModel()
                for (ayat in detail.ayat) {
                    if (
                        ayat.teksIndonesia.contains(query, ignoreCase = true) ||
                        ayat.teksLatin.contains(query, ignoreCase = true)
                    ) {
                        found.add(
                            HasilCariAyat(
                                suratNomor = detail.nomor,
                                namaLatin = detail.namaLatin,
                                ayatNomor = ayat.nomorAyat,
                                teksArab = ayat.teksArab,
                                teksIndonesia = ayat.teksIndonesia
                            )
                        )
                        if (found.size >= 50) return@withContext found
                    }
                }
            }
            found
        }
        isSearchingAyat = false
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == 4) {
            bookmarks = dao.getAllBookmarks()
        }
    }

    LaunchedEffect(Unit) {
        savedCount = dao.getSavedSuratNumbers().size
    }

    LaunchedEffect(Unit) {
        val localData = dao.getDaftarSurat()
        if (localData.isNotEmpty()) {
            daftarSurat = localData.map { it.toModel() }
            isLoading = false
            return@LaunchedEffect
        }

        try {
            val response = ApiClient.api.getDaftarSurat()
            daftarSurat = response.data
            dao.insertDaftarSurat(response.data.map { it.toEntity() })
        } catch (e: Exception) {
            errorMessage = "Gagal memuat data: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    val filteredSurat = remember(daftarSurat, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            daftarSurat
        } else {
            daftarSurat.filter {
                it.namaLatin.contains(query, ignoreCase = true) ||
                        it.nomor.toString() == query
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0 -> {
                    HomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        lastSurat = lastSurat,
                        themeMode = themeMode,
                        onThemeModeChange = onThemeModeChange,
                        onOpenSurat = onSuratClick,
                        onNavigateTab = { targetTab -> selectedTab = targetTab },
                        onOpenKiblat = { selectedTab = 6 },
                        onOpenTasbih = { selectedTab = 7 },
                        onOpenDoa = { selectedTab = 8 },
                    )
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            placeholder = { Text("Cari surat (misal: Yasin atau 36)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_close),
                                            contentDescription = "Hapus"
                                        )
                                    }
                                }
                            }
                        )

                        if (lastSurat != null && searchQuery.isBlank()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                onClick = { onSuratClick(lastSurat.first) }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Terakhir Dibaca",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    Text(
                                        text = "${lastSurat.first}. ${lastSurat.second}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        }

                        if (searchQuery.isBlank() && savedCount < 114) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isDownloadingAll) {
                                                "Mengunduh offline: $savedCount / 114"
                                            } else {
                                                "Offline: $savedCount / 114 surat"
                                            },
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        if (!isDownloadingAll) {
                                            TextButton(
                                                onClick = {
                                                    isDownloadingAll = true
                                                    downloadError = null
                                                    scope.launch {
                                                        try {
                                                            val savedSet = dao.getSavedSuratNumbers().toSet()
                                                            savedCount = savedSet.size
                                                            for (nomor in 1..114) {
                                                                if (nomor in savedSet) continue
                                                                val res = ApiClient.api.getDetailSurat(nomor)
                                                                dao.insertDetailSurat(res.data.toEntity())
                                                                savedCount += 1
                                                                delay(50)
                                                            }
                                                        } catch (e: Exception) {
                                                            downloadError = "Terhenti di $savedCount/114: ${e.message}"
                                                        } finally {
                                                            isDownloadingAll = false
                                                        }
                                                    }
                                                }
                                            ) {
                                                Text("Unduh Semua")
                                            }
                                        }
                                    }

                                    if (isDownloadingAll || savedCount > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { savedCount / 114f },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                        )
                                    }

                                    downloadError?.let {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }

                        when {
                            isLoading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                            errorMessage != null -> {
                                Text(text = errorMessage!!, modifier = Modifier.padding(16.dp))
                            }
                            filteredSurat.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Surat \"$searchQuery\" nggak ketemu")
                                }
                            }
                            else -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(filteredSurat) { surat ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            ),
                                            onClick = { onSuratClick(surat.nomor) }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = surat.nomor.toString(),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(14.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = surat.namaLatin,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = "${surat.tempatTurun} • ${surat.jumlahAyat} Ayat",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }

                                                Text(
                                                    text = surat.nama,
                                                    fontSize = 20.sp,
                                                    fontFamily = AmiriQuranFont,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(start = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    MurottalScreen(
                        modifier = Modifier.fillMaxSize(),
                        daftarSurat = daftarSurat,
                        selectedQariId = selectedQariId,
                        onQariChange = onQariChange
                    )
                }

                3 -> {
                    SholatScreen(modifier = Modifier.fillMaxSize())
                }

                4 -> {
                    if (bookmarks.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Belum ada ayat yang disimpan",
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(bookmarks, key = { it.id }) { bm ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    ),
                                    onClick = { onBookmarkClick(bm.suratNomor, bm.ayatNomor) }
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${bm.namaLatin} • Ayat ${bm.ayatNomor}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        dao.deleteBookmark(bm.id)
                                                        bookmarks = bookmarks.filterNot { it.id == bm.id }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_bookmark),
                                                    contentDescription = "Hapus Bookmark",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Text(
                                            text = bm.teksArab,
                                            fontFamily = AmiriQuranFont,
                                            fontSize = 20.sp,
                                            lineHeight = 36.sp,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = bm.teksIndonesia,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = ayatQuery,
                            onValueChange = { ayatQuery = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            placeholder = { Text("Cari kata di ayat/terjemahan (min. 3 huruf)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            trailingIcon = {
                                if (ayatQuery.isNotEmpty()) {
                                    IconButton(onClick = { ayatQuery = "" }) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_close),
                                            contentDescription = "Hapus"
                                        )
                                    }
                                }
                            }
                        )

                        when {
                            savedCount == 0 -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Unduh surat offline dulu di menu Al-Qur'an biar bisa cari ayat.",
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(24.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            ayatQuery.trim().length < 3 -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Ketik minimal 3 huruf (misal: sabar, rezeki, kursi)",
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            isSearchingAyat -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }
                            hasilCariAyat.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Kata \"$ayatQuery\" nggak ketemu di $savedCount surat tersimpan",
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(24.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        hasilCariAyat,
                                        key = { "${it.suratNomor}-${it.ayatNomor}" }
                                    ) { item ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            ),
                                            onClick = { onBookmarkClick(item.suratNomor, item.ayatNomor) }
                                        ) {
                                            Column(modifier = Modifier.padding(16.dp)) {
                                                Text(
                                                    text = "${item.namaLatin} • Ayat ${item.ayatNomor}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = item.teksArab,
                                                    fontFamily = AmiriQuranFont,
                                                    fontSize = 22.sp,
                                                    lineHeight = 40.sp,
                                                    textAlign = TextAlign.End,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = item.teksIndonesia,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                6 -> {
                    KiblatScreen(modifier = Modifier.fillMaxSize())
                }
                7 -> {
                    TasbihScreen(modifier = Modifier.fillMaxSize())
                }
                8 -> {
                    DoaScreen(modifier = Modifier.fillMaxSize())
                }
            }
        }

        // Miniplayer (sembunyi hanya saat di tab Audio)
        val activeMurottal = MurottalController.currentSurat
        if (activeMurottal != null && selectedTab != 2) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                onClick = { selectedTab = 2 }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeMurottal.nomor}. ${activeMurottal.namaLatin}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = if (MurottalController.isPlaying) "Sedang diputar" else "Dijeda",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }

                    IconButton(
                        onClick = {
                            MurottalController.togglePlayPause(context, daftarSurat, selectedQariId)
                        }
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (MurottalController.isPlaying) R.drawable.ic_stop else R.drawable.ic_play
                            ),
                            contentDescription = if (MurottalController.isPlaying) "Pause" else "Putar",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    IconButton(
                        onClick = {
                            MurottalController.release()
                        }
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Tutup Player",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Bottom Navigation Bar bersih: 4 tombol lega
        NavigationBar(windowInsets = WindowInsets(0)) {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_home),
                        contentDescription = "Home"
                    )
                },
                label = { Text("Home") }
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_quran),
                        contentDescription = "Surat"
                    )
                },
                label = { Text("Surat") }
            )
            NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_murrotal),
                        contentDescription = "Audio"
                    )
                },
                label = { Text("Audio") }
            )
            NavigationBarItem(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_sholat),
                        contentDescription = "Sholat"
                    )
                },
                label = { Text("Sholat") }
            )
        }
    }
}
