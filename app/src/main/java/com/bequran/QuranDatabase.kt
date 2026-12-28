package com.bequran

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Entity(tableName = "surat")
data class SuratEntity(
    @PrimaryKey val nomor: Int,
    val nama: String,
    val namaLatin: String,
    val jumlahAyat: Int,
    val tempatTurun: String,
    val arti: String
)

@Entity(tableName = "detail_surat")
data class DetailSuratEntity(
    @PrimaryKey val nomor: Int,
    val namaLatin: String,
    val jumlahAyat: Int,
    val audioFullJson: String,
    val ayatJson: String
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val id: String, // contoh: "2-255" (Al-Baqarah ayat 255)
    val suratNomor: Int,
    val namaLatin: String,
    val ayatNomor: Int,
    val teksArab: String,
    val teksIndonesia: String
)

@Dao
interface QuranDao {
    @Query("SELECT * FROM surat ORDER BY nomor ASC")
    suspend fun getDaftarSurat(): List<SuratEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDaftarSurat(list: List<SuratEntity>)

    @Query("SELECT * FROM detail_surat WHERE nomor = :nomor LIMIT 1")
    suspend fun getDetailSurat(nomor: Int): DetailSuratEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDetailSurat(detail: DetailSuratEntity)

    @Query("SELECT * FROM bookmarks ORDER BY suratNomor ASC, ayatNomor ASC")
    suspend fun getAllBookmarks(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT nomor FROM detail_surat")
    suspend fun getSavedSuratNumbers(): List<Int>

    @Query("SELECT * FROM detail_surat")
    suspend fun getAllDetailSurat(): List<DetailSuratEntity>

}

@Database(
    entities = [
        SuratEntity::class,
        DetailSuratEntity::class,
        BookmarkEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuranDatabase::class.java,
                    "bequran.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

private val gson = Gson()

fun SuratEntity.toModel() = Surat(
    nomor = nomor,
    nama = nama,
    namaLatin = namaLatin,
    jumlahAyat = jumlahAyat,
    tempatTurun = tempatTurun,
    arti = arti
)

fun Surat.toEntity() = SuratEntity(
    nomor = nomor,
    nama = nama,
    namaLatin = namaLatin,
    jumlahAyat = jumlahAyat,
    tempatTurun = tempatTurun,
    arti = arti
)

fun DetailSuratEntity.toModel(): DetailSurat {
    val mapType = TypeToken.getParameterized(
        Map::class.java,
        String::class.java,
        String::class.java
    ).type
    val ayatType = TypeToken.getParameterized(
        List::class.java,
        Ayat::class.java
    ).type
    return DetailSurat(
        nomor = nomor,
        namaLatin = namaLatin,
        jumlahAyat = jumlahAyat,
        audioFull = gson.fromJson(audioFullJson, mapType),
        ayat = gson.fromJson(ayatJson, ayatType)
    )
}

fun DetailSurat.toEntity() = DetailSuratEntity(
    nomor = nomor,
    namaLatin = namaLatin,
    jumlahAyat = jumlahAyat,
    audioFullJson = gson.toJson(audioFull),
    ayatJson = gson.toJson(ayat)
)