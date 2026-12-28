package com.bequran

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val daftarQari = listOf(
    "01" to "Abdullah Al-Juhany",
    "02" to "Abdul Muhsin Al-Qasim",
    "03" to "Abdurrahman As-Sudais",
    "04" to "Ibrahim Al-Dossari",
    "05" to "Misyari Rasyid Al-Afasy",
    "06" to "Yasser Al-Dosari"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSuratScreen(
    nomorSurat: Int,
    modifier: Modifier = Modifier,
    selectedQariId: String,
    initialAyatNomor: Int? = null,
    arabicFontSize: Float,
    showLatin: Boolean,
    showTranslation: Boolean,
    onFontSizeChange: (Float) -> Unit,
    onShowLatinChange: (Boolean) -> Unit,
    onShowTranslationChange: (Boolean) -> Unit,
    onQariChange: (String) -> Unit,
    onSuratLoaded: (Int, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var detailSurat by remember { mutableStateOf<DetailSurat?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var playingKey by remember { mutableStateOf<String?>(null) }
    var isPlayingFullQueue by remember { mutableStateOf(false) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var showQariMenu by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var shareTargetAyat by remember { mutableStateOf<Ayat?>(null) }

    val context = LocalContext.current
    val dao = remember { QuranDatabase.getInstance(context).quranDao() }
    val scope = rememberCoroutineScope()
    var bookmarkedIds by remember { mutableStateOf(emptySet<String>()) }
    val listState = rememberLazyListState()
    val selectedQariName = daftarQari.find { it.first == selectedQariId }?.second ?: "Qari"

    fun stopAudio() {
        mediaPlayer?.release()
        mediaPlayer = null
        playingKey = null
        isPlayingFullQueue = false
    }

    DisposableEffect(Unit) {
        onDispose { stopAudio() }
    }

    LaunchedEffect(detailSurat, initialAyatNomor) {
        val ayatTarget = initialAyatNomor ?: return@LaunchedEffect
        val ayatList = detailSurat?.ayat ?: return@LaunchedEffect
        val targetIndex = ayatList.indexOfFirst { it.nomorAyat == ayatTarget }
        if (targetIndex != -1) {
            listState.scrollToItem(targetIndex)
        }
    }

    LaunchedEffect(Unit) {
        bookmarkedIds = dao.getAllBookmarks().map { it.id }.toSet()
    }

    LaunchedEffect(nomorSurat) {
        val localData = dao.getDetailSurat(nomorSurat)
        if (localData != null) {
            val model = localData.toModel()
            detailSurat = model
            isLoading = false
            onSuratLoaded(model.nomor, model.namaLatin)
            return@LaunchedEffect
        }

        try {
            val response = ApiClient.api.getDetailSurat(nomorSurat)
            detailSurat = response.data
            dao.insertDetailSurat(response.data.toEntity())
            onSuratLoaded(response.data.nomor, response.data.namaLatin)
        } catch (e: Exception) {
            errorMessage = "Gagal memuat ayat: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    // Auto-scroll layar ke ayat yang lagi diputar
    LaunchedEffect(playingKey) {
        val ayatList = detailSurat?.ayat ?: return@LaunchedEffect
        val nomorAktif = playingKey?.removePrefix("ayat-")?.toIntOrNull() ?: return@LaunchedEffect
        val targetIndex = ayatList.indexOfFirst { it.nomorAyat == nomorAktif }
        if (targetIndex != -1) {
            listState.animateScrollToItem(targetIndex)
        }
    }

    fun playAyat(ayatList: List<Ayat>, index: Int, autoNext: Boolean) {
        if (index !in ayatList.indices) {
            stopAudio()
            return
        }

        val ayat = ayatList[index]
        val audioUrl = ayat.audio[selectedQariId]
        if (audioUrl == null) {
            stopAudio()
            return
        }

        mediaPlayer?.release()
        mediaPlayer = null

        isPlayingFullQueue = autoNext
        playingKey = "ayat-${ayat.nomorAyat}"

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(audioUrl)
            setOnPreparedListener { it.start() }
            setOnCompletionListener {
                it.release()
                mediaPlayer = null
                if (isPlayingFullQueue) {
                    playAyat(ayatList, index + 1, autoNext = true)
                } else {
                    playingKey = null
                }
            }
            prepareAsync()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali"
                )
            }
            detailSurat?.let {
                Text(
                    text = it.namaLatin,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp)
                )
            } ?: Spacer(modifier = Modifier.weight(1f))

            Box {
                TextButton(onClick = { showQariMenu = true }) {
                    Text(text = selectedQariName.substringAfterLast(" "))
                }
                DropdownMenu(
                    expanded = showQariMenu,
                    onDismissRequest = { showQariMenu = false }
                ) {
                    daftarQari.forEach { (id, nama) ->
                        DropdownMenuItem(
                            text = {
                                Text(text = if (id == selectedQariId) "✓ $nama" else nama)
                            },
                            onClick = {
                                onQariChange(id)
                                showQariMenu = false
                                stopAudio()
                            }
                        )
                    }
                }
            }

            IconButton(onClick = { showSettings = true }) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_settings),
                    contentDescription = "Settings"
                )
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
            detailSurat != null -> {
                val ayatList = detailSurat!!.ayat
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isPlayingFullQueue) stopAudio()
                                else playAyat(ayatList, index = 0, autoNext = true)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(
                                    id = if (isPlayingFullQueue) R.drawable.ic_stop else R.drawable.ic_play
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = if (isPlayingFullQueue) "Stop Full Surat" else "Putar Full Surat")
                        }

                        OutlinedButton(
                            onClick = { onFontSizeChange((arabicFontSize - 2f).coerceAtLeast(20f)) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("A-")
                        }
                        OutlinedButton(
                            onClick = { onFontSizeChange((arabicFontSize + 2f).coerceAtMost(42f)) },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text("A+")
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(ayatList) { ayat ->
                            val ayatKey = "ayat-${ayat.nomorAyat}"
                            val isPlaying = playingKey == ayatKey

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isPlaying) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    }
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isPlaying) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.primaryContainer
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ayat.nomorAyat.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPlaying) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }

                                        val bookmarkId = "${detailSurat!!.nomor}-${ayat.nomorAyat}"
                                        val isBookmarked = bookmarkId in bookmarkedIds

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        if (isBookmarked) {
                                                            dao.deleteBookmark(bookmarkId)
                                                            bookmarkedIds = bookmarkedIds - bookmarkId
                                                        } else {
                                                            dao.addBookmark(
                                                                BookmarkEntity(
                                                                    id = bookmarkId,
                                                                    suratNomor = detailSurat!!.nomor,
                                                                    namaLatin = detailSurat!!.namaLatin,
                                                                    ayatNomor = ayat.nomorAyat,
                                                                    teksArab = ayat.teksArab,
                                                                    teksIndonesia = ayat.teksIndonesia
                                                                )
                                                            )
                                                            bookmarkedIds = bookmarkedIds + bookmarkId
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        id = if (isBookmarked) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                                                    ),
                                                    contentDescription = if (isBookmarked) "Hapus Bookmark" else "Simpan Bookmark",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }

                                            IconButton(
                                                onClick = {
                                                    if (isPlaying && !isPlayingFullQueue) {
                                                        stopAudio()
                                                    } else {
                                                        val idx = ayatList.indexOfFirst { it.nomorAyat == ayat.nomorAyat }
                                                        playAyat(ayatList, index = idx, autoNext = false)
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(
                                                        id = if (isPlaying) R.drawable.ic_stop else R.drawable.ic_play
                                                    ),
                                                    contentDescription = if (isPlaying) "Stop" else "Putar",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            // copy
                                            IconButton(
                                                onClick = {
                                                    val textToCopy = buildString {
                                                        appendLine(ayat.teksArab)
                                                        if (ayat.teksLatin.isNotBlank()) appendLine("\n${ayat.teksLatin}")
                                                        if (ayat.teksIndonesia.isNotBlank()) appendLine("\n\"${ayat.teksIndonesia}\"")
                                                        append("\n— QS. ${detailSurat!!.namaLatin} : ${ayat.nomorAyat}")
                                                    }
                                                    copyTextToClipboard(context, "QS. ${detailSurat!!.namaLatin}:${ayat.nomorAyat}", textToCopy)
                                                }
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_copy),
                                                    contentDescription = "Salin Ayat",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            // share
                                            IconButton(onClick = { shareTargetAyat = ayat }) {
                                                Icon(painter = painterResource(R.drawable.ic_share), contentDescription = "Bagikan")
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = ayat.teksArab,
                                        fontFamily = AmiriQuranFont,
                                        fontSize = arabicFontSize.sp,
                                        lineHeight = (arabicFontSize * 2f).sp,
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    if (showLatin) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = ayat.teksLatin,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = FontStyle.Italic,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (showTranslation) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = ayat.teksIndonesia,
                                            style = MaterialTheme.typography.bodyMedium,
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
    }

    if (showSettings) {
        ModalBottomSheet(onDismissRequest = { showSettings = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Pengaturan Tampilan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan Bacaan Latin")
                    Switch(
                        checked = showLatin,
                        onCheckedChange = onShowLatinChange
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tampilkan Terjemahan")
                    Switch(
                        checked = showTranslation,
                        onCheckedChange = onShowTranslationChange
                    )
                }
            }
        }
    }

    shareTargetAyat?.let { ayat ->
        ShareAyatDialog(
            namaLatin = detailSurat?.namaLatin ?: "",
            ayat = ayat,
            onDismiss = { shareTargetAyat = null }
        )
    }
}

// copas ayat
fun copyTextToClipboard(
    context: android.content.Context,
    label: String,
    text: String
) {
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clip = android.content.ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
    android.widget.Toast.makeText(context, "$label disalin", android.widget.Toast.LENGTH_SHORT).show()
}