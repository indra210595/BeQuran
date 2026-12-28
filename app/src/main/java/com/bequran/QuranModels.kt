package com.bequran

data class SuratResponse(
    val code: Int,
    val message: String,
    val data: List<Surat>
)

data class Surat(
    val nomor: Int,
    val nama: String,
    val namaLatin: String,
    val jumlahAyat: Int,
    val tempatTurun: String,
    val arti: String
)

data class DetailSuratResponse(
    val code: Int,
    val message: String,
    val data: DetailSurat
)

data class DetailSurat(
    val nomor: Int,
    val namaLatin: String,
    val jumlahAyat: Int,
    val audioFull: Map<String, String>,
    val ayat: List<Ayat>
)

data class Ayat(
    val nomorAyat: Int,
    val teksArab: String,
    val teksLatin: String,
    val teksIndonesia: String,
    val audio: Map<String, String>
)