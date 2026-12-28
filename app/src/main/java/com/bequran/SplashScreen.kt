package com.bequran

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.gson.Gson
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { QuranPrefs(context) }
    val dao = remember { QuranDatabase.getInstance(context).quranDao() }
    var statusText by remember { mutableStateOf("Menyiapkan BeQuran...") }

    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()

        // 1. Preload daftar 114 surat ke Room kalau belum ada
        try {
            if (dao.getDaftarSurat().isEmpty()) {
                statusText = "Memuat daftar surat..."
                val res = ApiClient.api.getDaftarSurat()
                dao.insertDaftarSurat(res.data.map { it.toEntity() })
            }
        } catch (_: Exception) {
            // Aman kalau lagi offline; DaftarSuratScreen tetap handle error-nya
        }

        // 2. Preload cache doa harian kalau belum ada
        try {
            if (prefs.getDoaCache().isNullOrBlank()) {
                statusText = "Memuat doa harian..."
                val res = DoaApiClient.api.getAllDoa()
                prefs.saveDoaCache(Gson().toJson(res.data))
            }
        } catch (_: Exception) {
            // Aman kalau lagi offline
        }

        // 3. Pastiin splash tampil minimal 1 detik biar transisinya halus (nggak kedip)
        statusText = "Siap digunakan"
        val elapsed = System.currentTimeMillis() - startTime
        val remaining = 1000L - elapsed
        if (remaining > 0) delay(remaining)

        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F2650)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_bequran),
                contentDescription = "Logo BeQuran",
                modifier = Modifier.size(160.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "BeQuran",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Al-Qur'an, Murottal & Jadwal Sholat",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFA7F3D6)
            )

            Spacer(modifier = Modifier.height(28.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = Color(0xFF34D399),
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}
