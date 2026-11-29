package com.navaf.hifz.data

data class SurahInfo(
    val number: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val meaningEnglish: String,
    val ayahCount: Int,
    val revelation: String,
)

data class Word(
    val arabic: String,
    val transliteration: String,
    val meaningEnglish: String,
    /** Malayalam word meaning — only filled if you add assets/wbw_ml.json */
    val meaningMalayalam: String?,
    /** Pronunciation clip for this single word */
    val audioUrl: String?,
)

data class Ayah(
    val surah: Int,
    val numberInSurah: Int,
    val globalNumber: Int,
    val arabic: String,
    val malayalam: String,
    val words: List<Word>,
) {
    val key: String get() = "$surah:$numberInSurah"
}

data class SurahContent(
    val info: SurahInfo,
    val ayahs: List<Ayah>,
    val showBismillah: Boolean,
)

enum class ReciterType { AYAH_BY_AYAH, FULL_SURAH }

data class Reciter(
    val id: String,
    val name: String,
    val type: ReciterType,
)

object Reciters {
    /** Full-surah recordings (from Quran Central). Covers 64 surahs. */
    val TAHA_AL_JUNAID = Reciter("taha_junaid", "Muhammad Taha Al Junaid", ReciterType.FULL_SURAH)

    /** Ayah-by-ayah recordings (from alquran.cloud) — best for repeating each ayah. */
    val AYAH_RECITERS = listOf(
        Reciter("ar.alafasy", "Mishary Alafasy (ayah repeat)", ReciterType.AYAH_BY_AYAH),
        Reciter("ar.husary", "Mahmoud Al-Husary (ayah repeat)", ReciterType.AYAH_BY_AYAH),
        Reciter("ar.mahermuaiqly", "Maher Al Muaiqly (ayah repeat)", ReciterType.AYAH_BY_AYAH),
        Reciter("ar.abdullahbasfar", "Abdullah Basfar (ayah repeat)", ReciterType.AYAH_BY_AYAH),
    )

    val ALL = listOf(TAHA_AL_JUNAID) + AYAH_RECITERS

    fun byId(id: String): Reciter = ALL.firstOrNull { it.id == id } ?: TAHA_AL_JUNAID
}
