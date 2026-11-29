package com.navaf.hifz.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads Quran data from free public APIs and caches every response on the phone,
 * so a surah opened once works offline afterwards (audio still streams).
 *
 *  - Arabic (Uthmani) + Malayalam meaning (Abdul Hameed & Kunhi Mohammed Parappoor): api.alquran.cloud
 *  - Word-by-word (English meaning + transliteration + word audio): api.quran.com
 *  - Ayah-by-ayah recitations: api.alquran.cloud audio editions
 *  - Muhammad Taha Al Junaid full-surah recitations: Quran Central podcast feed
 */
class QuranRepository(private val context: Context) {

    private val cacheDir = File(context.filesDir, "quran_cache_v1").apply { mkdirs() }

    // ---------- networking + cache ----------

    private fun httpGet(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.setRequestProperty("User-Agent", "HifzCompanion/1.0 (Android)")
        conn.setRequestProperty("Accept", "application/json, application/rss+xml, */*")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw RuntimeException("Server returned $code for $url")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun cached(key: String, url: String): String {
        val f = File(cacheDir, "$key.txt")
        if (f.exists() && f.length() > 0) return f.readText(Charsets.UTF_8)
        val body = httpGet(url)
        f.writeText(body, Charsets.UTF_8)
        return body
    }

    // ---------- surah list ----------

    suspend fun surahList(): List<SurahInfo> = withContext(Dispatchers.IO) {
        val json = JSONObject(cached("surah_list", "https://api.alquran.cloud/v1/surah"))
        val arr = json.getJSONArray("data")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            SurahInfo(
                number = o.getInt("number"),
                nameArabic = o.getString("name"),
                nameEnglish = o.getString("englishName"),
                meaningEnglish = o.optString("englishNameTranslation"),
                ayahCount = o.getInt("numberOfAyahs"),
                revelation = o.optString("revelationType"),
            )
        }
    }

    // ---------- surah content ----------

    suspend fun surah(info: SurahInfo): SurahContent = withContext(Dispatchers.IO) {
        val n = info.number

        // 1) Arabic + Malayalam
        val textJson = JSONObject(
            cached(
                "surah_${n}_text",
                "https://api.alquran.cloud/v1/surah/$n/editions/quran-uthmani,ml.abdulhameed"
            )
        )
        val editions = textJson.getJSONArray("data")
        val arabicAyahs = editions.getJSONObject(0).getJSONArray("ayahs")
        val malAyahs = editions.getJSONObject(1).getJSONArray("ayahs")

        // 2) Word by word (paged, 50 verses per page)
        val wordsByVerse = HashMap<Int, List<Word>>()
        val malWbw = malayalamWbw()
        var page = 1
        while (true) {
            val body = cached(
                "surah_${n}_wbw_p$page",
                "https://api.quran.com/api/v4/verses/by_chapter/$n?language=en&words=true" +
                    "&word_fields=text_uthmani&per_page=50&page=$page"
            )
            val o = JSONObject(body)
            val verses = o.getJSONArray("verses")
            for (i in 0 until verses.length()) {
                val v = verses.getJSONObject(i)
                val verseNo = v.getInt("verse_number")
                val mlList = malWbw?.optJSONArray("$n:$verseNo")
                val wordsArr = v.getJSONArray("words")
                val list = ArrayList<Word>()
                var wordIndex = 0
                for (w in 0 until wordsArr.length()) {
                    val wo = wordsArr.getJSONObject(w)
                    if (wo.optString("char_type_name") != "word") continue
                    val audio = wo.optString("audio_url", "")
                    list.add(
                        Word(
                            arabic = wo.optString("text_uthmani", wo.optString("text")),
                            transliteration = wo.optJSONObject("transliteration")?.optString("text").orEmpty()
                                .let { if (it == "null") "" else it },
                            meaningEnglish = wo.optJSONObject("translation")?.optString("text").orEmpty(),
                            meaningMalayalam = mlList?.optString(wordIndex)?.takeIf { it.isNotBlank() },
                            audioUrl = if (audio.isNotBlank() && audio != "null")
                                "https://audio.qurancdn.com/$audio" else null,
                        )
                    )
                    wordIndex++
                }
                wordsByVerse[verseNo] = list
            }
            val next = o.optJSONObject("pagination")?.opt("next_page")
            if (next == null || next == JSONObject.NULL) break
            page++
            if (page > 20) break // safety
        }

        val showBismillah = n != 1 && n != 9
        val ayahs = (0 until arabicAyahs.length()).map { i ->
            val a = arabicAyahs.getJSONObject(i)
            val num = a.getInt("numberInSurah")
            var arabic = a.getString("text")
            if (showBismillah && num == 1) arabic = stripBismillah(arabic)
            Ayah(
                surah = n,
                numberInSurah = num,
                globalNumber = a.getInt("number"),
                arabic = arabic,
                malayalam = malAyahs.getJSONObject(i).getString("text"),
                words = wordsByVerse[num].orEmpty(),
            )
        }
        SurahContent(info, ayahs, showBismillah)
    }

    /** alquran.cloud puts the Bismillah inside ayah 1 of most surahs; we show it as a header instead. */
    private fun stripBismillah(text: String): String {
        val parts = text.trim().split(Regex("\\s+"))
        return if (parts.size > 4 && parts[0].startsWith("بِسْمِ")) parts.drop(4).joinToString(" ") else text
    }

    // ---------- optional Malayalam word-by-word ----------

    private var malWbwLoaded = false
    private var malWbwCache: JSONObject? = null

    /**
     * If you obtain a Malayalam word-by-word dataset (with the publisher's permission),
     * save it as app/src/main/assets/wbw_ml.json in this format:
     *   { "1:1": ["meaning of word 1", "meaning of word 2", ...], "1:2": [...], ... }
     * The app will then show Malayalam under every Arabic word automatically.
     */
    private fun malayalamWbw(): JSONObject? {
        if (malWbwLoaded) return malWbwCache
        malWbwLoaded = true
        malWbwCache = try {
            context.assets.open("wbw_ml.json").bufferedReader(Charsets.UTF_8).use { JSONObject(it.readText()) }
        } catch (e: Exception) {
            null
        }
        return malWbwCache
    }

    fun hasMalayalamWbw(): Boolean = malayalamWbw() != null

    // ---------- audio ----------

    /** One mp3 URL per ayah, for ayah-by-ayah reciters. */
    suspend fun ayahAudioUrls(surah: Int, edition: String): List<String> = withContext(Dispatchers.IO) {
        val json = JSONObject(cached("audio_${edition}_$surah", "https://api.alquran.cloud/v1/surah/$surah/$edition"))
        val ayahs = json.getJSONObject("data").getJSONArray("ayahs")
        (0 until ayahs.length()).map { ayahs.getJSONObject(it).getString("audio") }
    }

    /** Surah number -> full-surah mp3 for Muhammad Taha Al Junaid. */
    suspend fun tahaJunaidUrls(): Map<Int, String> = withContext(Dispatchers.IO) {
        val result = HashMap<Int, String>()
        try {
            val rss = cached("taha_junaid_rss", "https://rss.qurancentral.com/muhammad-taha-al-junaid.rss")
            val itemRegex = Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL)
            val titleRegex = Regex("<title>(?:<!\\[CDATA\\[)?\\s*(\\d{3})")
            val encRegex = Regex("<enclosure[^>]*url=\"([^\"]+)\"")
            for (m in itemRegex.findAll(rss)) {
                val block = m.groupValues[1]
                val num = titleRegex.find(block)?.groupValues?.get(1)?.toIntOrNull() ?: continue
                val url = encRegex.find(block)?.groupValues?.get(1) ?: continue
                result[num] = url.replace("&amp;", "&")
            }
        } catch (_: Exception) {
            // fall back to the known list below
        }
        if (result.isEmpty()) {
            for (num in TAHA_KNOWN_SURAHS) {
                val s = num.toString().padStart(3, '0')
                result[num] = "https://podcasts.qurancentral.com/muhammad-taha-al-junaid/muhammad-taha-al-junaid-$s-muslimcentral.com.mp3"
            }
        }
        result
    }

    fun clearCache() {
        cacheDir.listFiles()?.forEach { it.delete() }
    }

    companion object {
        /** Surahs available in Taha Al Junaid's Quran Central collection (as of Nov 2026). */
        val TAHA_KNOWN_SURAHS: List<Int> =
            listOf(1, 2, 18, 39, 40) + (46..57).toList() + (67..69).toList() + (71..114).toList()
    }
}
