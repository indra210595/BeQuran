package com.bequran

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

private const val KAABAH_LAT = 21.4225
private const val KAABAH_LON = 39.8262

@Composable
fun KiblatScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { QuranPrefs(context) }
    val saved = remember { prefs.getSholatData() }

    val userLat = saved?.latitude ?: -6.2416
    val userLon = saved?.longitude ?: 107.0011
    val qiblaBearing = remember(userLat, userLon) {
        calculateQiblaBearing(userLat, userLon)
    }

    var azimuth by remember { mutableStateOf(0f) }
    var sensorAvailable by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accel == null || magnet == null)) {
            sensorAvailable = false
            return@DisposableEffect onDispose {}
        }

        val lastAccel = FloatArray(3)
        val lastMagnet = FloatArray(3)
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        azimuth = (deg + 360f) % 360f
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, lastAccel, 0, 3)
                        hasAccel = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, lastMagnet, 0, 3)
                        hasMagnet = true
                    }
                }

                if (rotationSensor == null && hasAccel && hasMagnet) {
                    val ok = SensorManager.getRotationMatrix(rotMatrix, null, lastAccel, lastMagnet)
                    if (ok) {
                        SensorManager.getOrientation(rotMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        azimuth = (deg + 360f) % 360f
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sensorManager.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    // Selisih sudut antara arah HP dan arah Ka'bah
    val rawDiff = ((qiblaBearing - azimuth + 540f) % 360f) - 180f
    val isFacingQibla = abs(rawDiff) <= 5f
    val primaryColor = MaterialTheme.colorScheme.primary
    val ringColor = if (isFacingQibla) Color(0xFF10B981) else MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Arah Kiblat",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isFacingQibla) {
                    Color(0xFF10B981).copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = saved?.lokasi ?: "Default (Update GPS di tab Sholat)",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = "Sudut Kiblat: ${qiblaBearing.roundToInt()}° • Kompas: ${azimuth.roundToInt()}°",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (!sensorAvailable) {
            Text(
                text = "HP / Emulator ini tidak memiliki sensor kompas.",
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        } else {
            // Lingkaran Kompas + Jarum Kiblat
            Box(
                modifier = Modifier.size(260.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Ring luar kompas
                    drawCircle(
                        color = ringColor,
                        radius = radius - 6.dp.toPx(),
                        center = center,
                        style = Stroke(width = if (isFacingQibla) 6.dp.toPx() else 3.dp.toPx())
                    )

                    // Titik penanda Utara (U) yang ikut berputar berlawanan arah HP
                    rotate(degrees = -azimuth, pivot = center) {
                        drawCircle(
                            color = Color.Red.copy(alpha = 0.7f),
                            radius = 5.dp.toPx(),
                            center = Offset(center.x, 20.dp.toPx())
                        )
                    }

                    // Jarum penunjuk ke arah Ka'bah
                    rotate(degrees = qiblaBearing - azimuth, pivot = center) {
                        val arrowPath = Path().apply {
                            moveTo(center.x, 34.dp.toPx())
                            lineTo(center.x - 16.dp.toPx(), center.y)
                            lineTo(center.x + 16.dp.toPx(), center.y)
                            close()
                        }
                        drawPath(
                            path = arrowPath,
                            color = if (isFacingQibla) Color(0xFF10B981) else primaryColor
                        )
                    }

                    // Titik tengah kompas
                    drawCircle(
                        color = primaryColor,
                        radius = 8.dp.toPx(),
                        center = center
                    )
                }
            }

            Text(
                text = if (isFacingQibla) {
                    "✓ Sudah Menghadap Kiblat!"
                } else {
                    "Putar HP sampai jarum menunjuk lurus ke atas"
                },
                fontSize = 16.sp,
                fontWeight = if (isFacingQibla) FontWeight.Bold else FontWeight.Normal,
                color = if (isFacingQibla) Color(0xFF10B981) else MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
        }

        Text(
            text = "Tips: jauhkan HP dari benda logam/magnet & gerakkan membentuk angka 8 bila kompas kurang akurat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )
    }
}

private fun calculateQiblaBearing(userLat: Double, userLon: Double): Float {
    val lat1 = Math.toRadians(userLat)
    val lon1 = Math.toRadians(userLon)
    val lat2 = Math.toRadians(KAABAH_LAT)
    val lon2 = Math.toRadians(KAABAH_LON)

    val dLon = lon2 - lon1
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    val bearing = Math.toDegrees(atan2(y, x))
    return ((bearing + 360.0) % 360.0).toFloat()
}
