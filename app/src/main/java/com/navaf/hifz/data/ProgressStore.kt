package com.navaf.hifz.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.time.LocalDate

/**
 * Memorization tracking with simple spaced repetition.
 * Each memorized ayah has a level; reviews push the next due date further out:
 * 1, 3, 7, 14, 30, 60, 120 days. "Needs work" resets it to tomorrow.
 */
class ProgressStore(context: Context) {

    data class ReviewState(val level: Int, val dueEpochDay: Long)

    private val prefs = context.getSharedPreferences("hifz_progress", Context.MODE_PRIVATE)
    private val memorized = HashMap<String, ReviewState>()

    /** Bumped on every change so Compose screens refresh. */
    var version by mutableIntStateOf(0)
        private set

    init {
        val raw = prefs.getString("memorized", null)
        if (raw != null) {
            val o = JSONObject(raw)
            for (k in o.keys()) {
                val v = o.getJSONObject(k)
                memorized[k] = ReviewState(v.getInt("l"), v.getLong("d"))
            }
        }
    }

    private fun save() {
        val o = JSONObject()
        for ((k, v) in memorized) o.put(k, JSONObject().put("l", v.level).put("d", v.dueEpochDay))
        prefs.edit().putString("memorized", o.toString()).apply()
        version++
    }

    private fun today() = LocalDate.now().toEpochDay()

    fun isMemorized(key: String) = memorized.containsKey(key)

    fun setMemorized(key: String, value: Boolean) {
        if (value) {
            if (!memorized.containsKey(key)) memorized[key] = ReviewState(0, today() + 1)
        } else {
            memorized.remove(key)
        }
        save()
    }

    fun setRangeMemorized(surah: Int, from: Int, to: Int, value: Boolean) {
        for (a in from..to) {
            val key = "$surah:$a"
            if (value) {
                if (!memorized.containsKey(key)) memorized[key] = ReviewState(0, today() + 1)
            } else memorized.remove(key)
        }
        save()
    }

    fun review(key: String, strong: Boolean) {
        val cur = memorized[key] ?: return
        memorized[key] = if (strong) {
            val next = (cur.level + 1).coerceAtMost(INTERVALS.lastIndex)
            ReviewState(next, today() + INTERVALS[next])
        } else {
            ReviewState(0, today() + 1)
        }
        save()
    }

    fun memorizedCount(surah: Int): Int = memorized.keys.count { it.startsWith("$surah:") }

    fun totalMemorized(): Int = memorized.size

    /** Ayah keys due for revision today (or overdue), oldest first. */
    fun dueKeys(): List<String> {
        val t = today()
        return memorized.filter { it.value.dueEpochDay <= t }
            .entries.sortedWith(compareBy({ it.value.dueEpochDay }, { sortKey(it.key) }))
            .map { it.key }
    }

    private fun sortKey(key: String): Int {
        val (s, a) = key.split(":").map { it.toInt() }
        return s * 1000 + a
    }

    // ---------- settings ----------

    var reciterId: String
        get() = prefs.getString("reciter", Reciters.TAHA_AL_JUNAID.id)!!
        set(v) { prefs.edit().putString("reciter", v).apply(); version++ }

    var showWordByWord: Boolean
        get() = prefs.getBoolean("wbw", true)
        set(v) { prefs.edit().putBoolean("wbw", v).apply(); version++ }

    var showMalayalam: Boolean
        get() = prefs.getBoolean("ml", true)
        set(v) { prefs.edit().putBoolean("ml", v).apply(); version++ }

    var showTransliteration: Boolean
        get() = prefs.getBoolean("translit", false)
        set(v) { prefs.edit().putBoolean("translit", v).apply(); version++ }

    var arabicSize: Int
        get() = prefs.getInt("arabicSize", 28)
        set(v) { prefs.edit().putInt("arabicSize", v).apply(); version++ }

    var repeatCount: Int
        get() = prefs.getInt("repeat", 3)
        set(v) { prefs.edit().putInt("repeat", v).apply(); version++ }

    var lastSurah: Int
        get() = prefs.getInt("lastSurah", 0)
        set(v) { prefs.edit().putInt("lastSurah", v).apply() }

    companion object {
        val INTERVALS = listOf(1L, 3L, 7L, 14L, 30L, 60L, 120L)
    }
}
