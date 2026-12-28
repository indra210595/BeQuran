package com.bequran

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

private data class ShareCardTheme(
    val name: String,
    val gradient: List<Color>,
    val textColor: Color,
    val accentColor: Color
)

private val shareCardThemes = listOf(
    ShareCardTheme(
        name = "Emerald",
        gradient = listOf(Color(0xFF0F4C3A), Color(0xFF1B6B53), Color(0xFF0B3529)),
        textColor = Color.White,
        accentColor = Color(0xFFA7F3D6)
    ),
    ShareCardTheme(
        name = "Midnight",
        gradient = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF090D16)),
        textColor = Color.White,
        accentColor = Color(0xFFFCD34D)
    ),
    ShareCardTheme(
        name = "Cream",
        gradient = listOf(Color(0xFFFBF6EC), Color(0xFFF3E9D7), Color(0xFFEAE0CA)),
        textColor = Color(0xFF2C2218),
        accentColor = Color(0xFF1B6B53)
    )
)

@Composable
fun ShareAyatDialog(
    namaLatin: String,
    ayat: Ayat,
    onDismiss: () -> Unit
) {
    var selectedThemeIndex by remember { mutableStateOf(0) }

    val cardTheme = shareCardThemes[selectedThemeIndex]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Kartu ini yang bakal dijepret jadi gambar PNG
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .drawWithContent {
                        graphicsLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(graphicsLayer)
                    }
                    .background(
                        Brush.verticalGradient(
                            colors = cardTheme.gradient
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = ayat.teksArab,
                        fontFamily = AmiriQuranFont,
                        fontSize = 24.sp,
                        lineHeight = 48.sp,
                        color = cardTheme.textColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "\"${ayat.teksIndonesia}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cardTheme.textColor.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = if (ayat.nomorAyat > 0) "QS. $namaLatin : ${ayat.nomorAyat}" else namaLatin,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = cardTheme.accentColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "BeQuran",
                        style = MaterialTheme.typography.labelSmall,
                        color = cardTheme.textColor.copy(alpha = 0.45f)
                    )
                }
            }

            // 3 bulat milih warna
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                shareCardThemes.forEachIndexed { index, theme ->
                    val isSelected = index == selectedThemeIndex
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(theme.gradient))
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f),
                                shape = CircleShape
                            )
                            .clickable { selectedThemeIndex = index }
                    )
                }
            }

            // Tombol Simpan ke Galeri & Bagikan
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            saveToGallery(context, bitmap, namaLatin, ayat.nomorAyat)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Simpan")
                }

                Button(
                    onClick = {
                        scope.launch {
                            val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                            shareBitmap(context, bitmap, namaLatin, ayat.nomorAyat)
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Bagikan")
                }
            }

            // Tombol Tutup solid biar nggak nyaru sama background gelap
            FilledTonalButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text("Tutup")
            }
        }
    }
}

private fun safeFilePart(raw: String): String {
    return raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40)
}

private fun saveToGallery(
    context: Context,
    bitmap: Bitmap,
    namaLatin: String,
    nomorAyat: Int
) {
    val safeName = safeFilePart(namaLatin)
    val suffix = if (nomorAyat > 0) "_$nomorAyat" else "_doa"
    val fileName = "BeQuran_${safeName}${suffix}_${System.currentTimeMillis()}.png"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/BeQuran"
            )
        }
    }

    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    if (uri != null) {
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        Toast.makeText(context, "Tersimpan di Galeri (Pictures/BeQuran)", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Gagal menyimpan gambar", Toast.LENGTH_SHORT).show()
    }
}

private fun shareBitmap(
    context: Context,
    bitmap: Bitmap,
    namaLatin: String,
    nomorAyat: Int
) {
    val safeName = safeFilePart(namaLatin)
    val suffix = if (nomorAyat > 0) "_$nomorAyat" else "_doa"
    val imagesDir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(imagesDir, "bequran_${safeName}${suffix}.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooserTitle = if (nomorAyat > 0) "Bagikan Ayat" else "Bagikan Doa"
    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
}
