package com.bequran

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

data class DoaResponse(
    val status: String,
    val data: List<DoaItem>
)

data class DoaItem(
    val id: Int,
    val grup: String = "",
    val nama: String,
    val ar: String,
    val tr: String = "",
    val idn: String = ""
)

interface DoaAPI {
    @GET("doa")
    suspend fun getAllDoa(): DoaResponse
}

object DoaApiClient {
    val api: DoaAPI = Retrofit.Builder()
        .baseUrl("https://equran.id/api/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(DoaAPI::class.java)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoaScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { QuranPrefs(context) }
    val gson = remember { com.google.gson.Gson() }

    var daftarDoa by remember { mutableStateOf(emptyList<DoaItem>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedGrup by remember { mutableStateOf("Semua") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showGrupSheet by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(prefs.getDoaFavorites()) }
    var onlyFavorites by remember { mutableStateOf(false) }
    var shareTargetDoa by remember { mutableStateOf<DoaItem?>(null) }

    LaunchedEffect(Unit) {
        val cachedJson = prefs.getDoaCache()
        if (!cachedJson.isNullOrBlank()) {
            try {
                // Sesuaikan nama data class doa lu kalau beda (misal: DoaItem)
                daftarDoa = gson.fromJson(cachedJson, Array<DoaItem>::class.java).toList()
                isLoading = false
                return@LaunchedEffect
            } catch (_: Exception) {
                // Kalau JSON rusak/lama, lanjut ambil dari API
            }
        }

        try {
            val response = DoaApiClient.api.getAllDoa()
            daftarDoa = response.data
            prefs.saveDoaCache(gson.toJson(response.data))
        } catch (e: Exception) {
            errorMessage = "Gagal memuat doa: ${e.message}"
        } finally {
            isLoading = false
        }
    }

    val grupList = remember(daftarDoa) {
        listOf("Semua") + daftarDoa.map { it.grup }.filter { it.isNotBlank() }.distinct()
    }

    val filteredDoa = remember(daftarDoa, searchQuery, selectedGrup, onlyFavorites, favoriteIds) {
        val q = searchQuery.trim()
        daftarDoa.filter { doa ->
            val matchFav = !onlyFavorites || doa.id in favoriteIds
            val matchGrup = selectedGrup == "Semua" || doa.grup == selectedGrup
            val matchQuery = q.isEmpty() ||
                    doa.nama.contains(q, ignoreCase = true) ||
                    doa.idn.contains(q, ignoreCase = true) ||
                    doa.tr.contains(q, ignoreCase = true)
            matchFav && matchGrup && matchQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text("Cari doa (misal: tidur, makan)") },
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


        if (grupList.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = selectedGrup != "Semua",
                    onClick = { showGrupSheet = true },
                    label = { Text("Kategori: $selectedGrup ▾") }
                )
                FilterChip(
                    selected = onlyFavorites,
                    onClick = { onlyFavorites = !onlyFavorites },
                    label = {
                        Text(
                            if (favoriteIds.isNotEmpty()) "Favorit (${favoriteIds.size})"
                            else "Favorit"
                        )
                    }
                )
                if (selectedGrup != "Semua") {
                    TextButton(onClick = { selectedGrup = "Semua" }) {
                        Text("Reset")
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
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
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
            }
            filteredDoa.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (onlyFavorites && searchQuery.isBlank()) "Belum ada doa favorit" else "Doa \"$searchQuery\" nggak ketemu",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredDoa, key = { it.id }) { doa ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                val isFav = doa.id in favoriteIds
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        if (doa.grup.isNotBlank()) {
                                            Text(
                                                text = doa.grup,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Text(
                                            text = doa.nama,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = {
                                                favoriteIds = if (isFav) favoriteIds - doa.id else favoriteIds + doa.id
                                                prefs.saveDoaFavorites(favoriteIds)
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(
                                                    id = if (isFav) R.drawable.ic_bookmark else R.drawable.ic_bookmark_border
                                                ),
                                                contentDescription = if (isFav) "Hapus Favorit" else "Simpan Favorit",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        // copy
                                        IconButton(
                                            onClick = {
                                                val textToCopy = buildString {
                                                    appendLine(doa.nama)
                                                    appendLine("\n${doa.ar}")
                                                    if (doa.tr.isNotBlank()) appendLine("\n${doa.tr}")
                                                    if (doa.idn.isNotBlank()) appendLine("\n\"${doa.idn}\"")
                                                }
                                                copyTextToClipboard(context, doa.nama, textToCopy)
                                            }
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_copy),
                                                contentDescription = "Salin Doa",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        // share
                                        IconButton(onClick = { shareTargetDoa = doa }) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_share),
                                                contentDescription = "Bagikan Doa",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = doa.ar,
                                    fontFamily = AmiriQuranFont,
                                    fontSize = 24.sp,
                                    lineHeight = 46.sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (doa.tr.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = doa.tr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (doa.idn.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = doa.idn,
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

    if (showGrupSheet) {
        ModalBottomSheet(onDismissRequest = { showGrupSheet = false }) {
            Text(
                text = "Pilih Kategori Doa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .padding(bottom = 24.dp)
            ) {
                items(grupList) { grup ->
                    val isSelected = selectedGrup == grup
                    ListItem(
                        headlineContent = {
                            Text(
                                text = grup,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                        trailingContent = {
                            if (isSelected) {
                                Text("✓", color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        modifier = Modifier.clickable {
                            selectedGrup = grup
                            showGrupSheet = false
                        }
                    )
                }
            }
        }
    }

    shareTargetDoa?.let { doa ->
        ShareAyatDialog(
            namaLatin = doa.nama,
            ayat = Ayat(
                nomorAyat = 0,
                teksArab = doa.ar,
                teksLatin = doa.tr,
                teksIndonesia = doa.idn,
                audio = emptyMap()
            ),
            onDismiss = { shareTargetDoa = null }
        )
    }
}

