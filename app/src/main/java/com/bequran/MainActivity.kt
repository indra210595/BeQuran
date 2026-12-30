package com.bequran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val prefs = remember { QuranPrefs(context) }

            var themeMode by remember { mutableStateOf(prefs.getThemeMode()) }
            var showLatin by remember { mutableStateOf(prefs.getShowLatin()) }
            var showTranslation by remember { mutableStateOf(prefs.getShowTranslation()) }

            val useDarkTheme = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            BeQuranTheme(darkTheme = useDarkTheme) {
                var selectedSuratNomor by remember { mutableStateOf<Int?>(null) }
                var initialAyatNomor by remember { mutableStateOf<Int?>(null) }
                var lastSurat by remember { mutableStateOf(prefs.getLastSurat()) }
                var selectedQariId by remember { mutableStateOf(prefs.getQariId()) }
                var arabicFontSize by remember { mutableStateOf(prefs.getArabicFontSize()) }
                var showSplash by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    val saved = prefs.getSholatData()
                    if (saved != null) {
                        val today = java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale.US).format(java.util.Date())
                        val timingsHariIni = calculatePrayerTimings(saved.latitude, saved.longitude)

                        if (saved.date != today) {
                            prefs.saveSholatData(
                                SavedSholat(
                                    lokasi = saved.lokasi,
                                    date = today,
                                    timings = timingsHariIni,
                                    latitude = saved.latitude,
                                    longitude = saved.longitude
                                )
                            )
                        }

                        if (prefs.isSholatNotifEnabled()) {
                            showPersistentScheduleNotification(context, timingsHariIni, saved.lokasi)
                            scheduleSholatAlarms(context, timingsHariIni, saved.lokasi)
                        }
                    }
                }

                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(400),
                    label = "splash_transition"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onFinished = { showSplash = false })
                    } else {
                        Scaffold { innerPadding ->
                            val contentModifier = Modifier.padding(innerPadding)

                            AnimatedContent(
                                targetState = selectedSuratNomor,
                                label = "screen_transition",
                                transitionSpec = {
                                    if (targetState != null) {
                                        // Masuk ke Detail: slide dari kanan
                                        (slideInHorizontally(tween(300)) { it } + fadeIn(tween(300))) togetherWith
                                                (slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(
                                                    tween(200)
                                                ))
                                    } else {
                                        // Balik ke Daftar: slide keluar ke kanan
                                        (slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(
                                            tween(
                                                300
                                            )
                                        )) togetherWith
                                                (slideOutHorizontally(tween(300)) { it } + fadeOut(
                                                    tween(200)
                                                ))
                                    }
                                }
                            ) { nomorSurat ->
                                if (nomorSurat == null) {
                                    DaftarSuratScreen(
                                        themeMode = themeMode,
                                        onThemeModeChange = {
                                            themeMode = it
                                            prefs.saveThemeMode(it)
                                        },
                                        modifier = contentModifier,
                                        lastSurat = lastSurat,
                                        onSuratClick = { nomor ->
                                            initialAyatNomor = null
                                            selectedSuratNomor = nomor
                                        },
                                        selectedQariId = selectedQariId,
                                        onQariChange = { qariId ->
                                            selectedQariId = qariId
                                            prefs.saveQariId(qariId)
                                        },
                                        onBookmarkClick = { nomor, ayat ->
                                            initialAyatNomor = ayat
                                            selectedSuratNomor = nomor
                                        }
                                    )
                                } else {
                                    DetailSuratScreen(
                                        nomorSurat = nomorSurat,
                                        modifier = contentModifier,
                                        selectedQariId = selectedQariId,
                                        initialAyatNomor = initialAyatNomor,
                                        arabicFontSize = arabicFontSize,
                                        onFontSizeChange = { newSize ->
                                            arabicFontSize = newSize
                                            prefs.saveArabicFontSize(newSize)
                                        },
                                        onQariChange = { qariId ->
                                            selectedQariId = qariId
                                            prefs.saveQariId(qariId)
                                        },
                                        onSuratLoaded = { nomor, nama ->
                                            prefs.saveLastSurat(nomor, nama)
                                            lastSurat = nomor to nama
                                        },
                                        onBack = {
                                            selectedSuratNomor = null
                                            initialAyatNomor = null
                                        },
                                        showLatin = showLatin,
                                        onShowLatinChange = { show ->
                                            showLatin = show
                                            prefs.saveShowLatin(show)
                                        },
                                        showTranslation = showTranslation,
                                        onShowTranslationChange = { show ->
                                            showTranslation = show
                                            prefs.saveShowTranslation(show)
                                        },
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
