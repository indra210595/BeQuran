package com.bequran

import android.content.Context
import com.google.gson.Gson

data class SavedSholat(
    val lokasi: String,
    val date: String,
    val timings: PrayerTimings,
    val latitude: Double = -6.2416,
    val longitude: Double = 107.0011
)

class QuranPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("bequran_prefs", Context.MODE_PRIVATE)

    fun saveQariId(id: String) {
        prefs.edit().putString("qari_id", id).apply()
    }

    fun getQariId(): String {
        return prefs.getString("qari_id", "05") ?: "05"
    }

    fun saveLastSurat(nomor: Int, namaLatin: String) {
        prefs.edit()
            .putInt("last_surat_nomor", nomor)
            .putString("last_surat_nama", namaLatin)
            .apply()
    }

    fun getLastSurat(): Pair<Int, String>? {
        val nomor = prefs.getInt("last_surat_nomor", -1)
        val nama = prefs.getString("last_surat_nama", null)
        return if (nomor != -1 && nama != null) nomor to nama else null
    }

    fun saveArabicFontSize(size: Float) {
        prefs.edit().putFloat("arabic_font_size", size).apply()
    }

    fun getArabicFontSize(): Float {
        return prefs.getFloat("arabic_font_size", 28f)
    }

    fun saveThemeMode(mode: String) {
        prefs.edit().putString("theme_mode", mode).apply() // "system", "light", "dark"
    }

    fun getThemeMode(): String {
        return prefs.getString("theme_mode", "system") ?: "system"
    }

    fun saveShowLatin(show: Boolean) {
        prefs.edit().putBoolean("show_latin", show).apply()
    }

    fun getShowLatin(): Boolean {
        return prefs.getBoolean("show_latin", true)
    }

    fun saveShowTranslation(show: Boolean) {
        prefs.edit().putBoolean("show_translation", show).apply()
    }

    fun getShowTranslation(): Boolean {
        return prefs.getBoolean("show_translation", true)
    }

    private val gson = Gson()

    fun saveSholatData(data: SavedSholat) {
        prefs.edit().putString("saved_sholat", gson.toJson(data)).apply()
    }

    fun getSholatData(): SavedSholat? {
        val json = prefs.getString("saved_sholat", null) ?: return null
        return try {
            gson.fromJson(json, SavedSholat::class.java)
        } catch (_: Exception) {
            null
        }
    }

    fun saveSholatNotifEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sholat_notif_enabled", enabled).apply()
    }

    fun isSholatNotifEnabled(): Boolean {
        return prefs.getBoolean("sholat_notif_enabled", true)
    }

    fun saveMurottalState(nomorSurat: Int, positionMs: Int, durationMs: Int) {
        prefs.edit()
            .putInt("murottal_nomor", nomorSurat)
            .putInt("murottal_pos", positionMs)
            .putInt("murottal_dur", durationMs)
            .apply()
    }

    fun getMurottalState(): Triple<Int, Int, Int>? {
        val nomor = prefs.getInt("murottal_nomor", -1)
        val pos = prefs.getInt("murottal_pos", 0)
        val dur = prefs.getInt("murottal_dur", 0)
        return if (nomor != -1) Triple(nomor, pos, dur) else null
    }

    fun saveTasbihCount(count: Int) {
        prefs.edit().putInt("tasbih_count", count).apply()
    }

    fun getTasbihCount(): Int {
        return prefs.getInt("tasbih_count", 0)
    }

    fun saveDoaCache(json: String) {
        prefs.edit().putString("doa_cache_json", json).apply()
    }

    fun getDoaCache(): String? {
        return prefs.getString("doa_cache_json", null)
    }

    fun saveDoaFavorites(ids: Set<Int>) {
        prefs.edit().putStringSet("doa_fav_ids", ids.map { it.toString() }.toSet()).apply()
    }

    fun getDoaFavorites(): Set<Int> {
        return prefs.getStringSet("doa_fav_ids", emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.toSet() ?: emptySet()
    }
}
