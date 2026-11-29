package com.navaf.hifz.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.navaf.hifz.audio.HifzPlayer
import com.navaf.hifz.data.ProgressStore
import com.navaf.hifz.data.QuranRepository
import com.navaf.hifz.data.SurahContent
import com.navaf.hifz.data.SurahInfo
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {

    val repo = QuranRepository(app)
    val store = ProgressStore(app)
    val player = HifzPlayer()

    var surahs by mutableStateOf<List<SurahInfo>>(emptyList())
        private set
    var surahsError by mutableStateOf<String?>(null)
        private set

    /** Surah number -> Taha Al Junaid full-surah mp3 */
    var tahaUrls by mutableStateOf<Map<Int, String>>(emptyMap())
        private set

    private val contentCache = HashMap<Int, SurahContent>()

    init {
        loadSurahList()
        viewModelScope.launch { tahaUrls = repo.tahaJunaidUrls() }
    }

    fun loadSurahList() {
        surahsError = null
        viewModelScope.launch {
            try {
                surahs = repo.surahList()
            } catch (e: Exception) {
                surahsError = "Couldn't load the surah list. Connect to the internet once and tap Retry."
            }
        }
    }

    suspend fun content(number: Int): SurahContent {
        contentCache[number]?.let { return it }
        val info = surahs.firstOrNull { it.number == number } ?: repo.surahList().first { it.number == number }
        val c = repo.surah(info)
        contentCache[number] = c
        return c
    }

    fun clearCache() {
        contentCache.clear()
        repo.clearCache()
        loadSurahList()
    }

    override fun onCleared() {
        player.release()
        super.onCleared()
    }
}
