package com.bequran

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.os.VibrationAttributes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class DzikirPreset(
    val label: String,
    val arab: String
)

private val dzikirPresets = listOf(
    DzikirPreset("Subhanallah", "سُبْحَانَ اللَّهِ"),
    DzikirPreset("Alhamdulillah", "الْحَمْدُ لِلَّهِ"),
    DzikirPreset("Allahu Akbar", "اللَّهُ أَكْبَرُ"),
    DzikirPreset("Istighfar", "أَسْتَغْفِرُ اللَّهَ")
)

@Composable
fun TasbihScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { QuranPrefs(context) }
    val haptic = LocalHapticFeedback.current

    var count by remember { mutableStateOf(prefs.getTasbihCount()) }
    var target by remember { mutableStateOf(33) } // 33, 99, atau 0 (bebas)
    var selectedPreset by remember { mutableStateOf(0) }

    val progressTarget = if (target > 0) (count.toFloat() / target).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(targetValue = progressTarget, label = "tasbih_progress")
    val preset = dzikirPresets[selectedPreset]
    val isReached = target > 0 && count >= target

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Tasbih Digital",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        // Pilihan Bacaan Dzikir
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
        ) {
            dzikirPresets.forEachIndexed { index, item ->
                FilterChip(
                    selected = selectedPreset == index,
                    onClick = { selectedPreset = index },
                    label = { Text(item.label, fontSize = 11.sp) }
                )
            }
        }

        // Pilihan Target: 33 / 99 / Bebas
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(33 to "33", 99 to "99", 0 to "Bebas").forEach { (value, label) ->
                FilterChip(
                    selected = target == value,
                    onClick = { target = value },
                    label = { Text("Target $label") }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = preset.arab,
            fontFamily = AmiriQuranFont,
            fontSize = 34.sp,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary
        )

        // Tombol Lingkaran Besar Tasbih
        Box(
            modifier = Modifier
                .size(220.dp)
                .clip(CircleShape)
                .clickable {
                    val next = count + 1
                    count = next
                    prefs.saveTasbihCount(next)
                    val isTargetReached = target > 0 && next == target
                    vibrate(context, if (isTargetReached) 180L else 30L)
                },
            contentAlignment = Alignment.Center
        ) {
            if (target > 0) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .size(188.dp)
                    .clip(CircleShape)
                    .background(
                        if (isReached) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = count.toString(),
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isReached) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (target > 0) "dari $target" else "ketuk untuk hitung",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isReached) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        }
                    )
                }
            }
        }

        if (isReached) {
            Text(
                text = "✓ Target $target tercapai!",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        FilledTonalButton(
            onClick = {
                count = 0
                prefs.saveTasbihCount(0)
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset Hitungan")
        }
    }
}

@Suppress("DEPRECATION")
private fun vibrate(context: Context, durationMs: Long) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    if (!vibrator.hasVibrator()) return

    val effect = VibrationEffect.createOneShot(durationMs, 150)
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(effect, attrs)
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
            vibrator.vibrate(effect)
        }
        else -> {
            vibrator.vibrate(durationMs)
        }
    }
}
