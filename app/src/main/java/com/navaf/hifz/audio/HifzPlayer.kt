package com.navaf.hifz.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Two modes:
 *  - Ayah mode: plays ayah mp3s from [start] to [end], repeating each ayah N times,
 *    optionally looping the whole range (classic hifz drilling).
 *  - Full-surah mode: plays one long recording (e.g. Taha Al Junaid) with an A–B loop
 *    so you can repeat any part of it.
 */
class HifzPlayer {

    enum class Mode { IDLE, AYAH, FULL }

    var mode by mutableStateOf(Mode.IDLE)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    /** Index (0-based) of the ayah currently playing in ayah mode, -1 otherwise. */
    var currentAyahIndex by mutableIntStateOf(-1)
        private set
    var currentRepeat by mutableIntStateOf(0)
        private set

    var positionMs by mutableIntStateOf(0)
        private set
    var durationMs by mutableIntStateOf(0)
        private set
    var loopA by mutableStateOf<Int?>(null)
        private set
    var loopB by mutableStateOf<Int?>(null)
        private set

    private var player: MediaPlayer? = null
    private var wordPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var tickJob: Job? = null

    // ayah-mode queue
    private var urls: List<String> = emptyList()
    private var rangeStart = 0
    private var rangeEnd = 0
    private var repeatEach = 1
    private var loopRange = false

    private fun newPlayer(url: String, onPrepared: (MediaPlayer) -> Unit, onDone: () -> Unit): MediaPlayer {
        isLoading = true
        return MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setOnPreparedListener { mp ->
                isLoading = false
                onPrepared(mp)
            }
            setOnCompletionListener { onDone() }
            setOnErrorListener { _, what, extra ->
                isLoading = false
                error = "Could not play audio ($what/$extra). Check your internet connection."
                stop()
                true
            }
            setDataSource(url)
            prepareAsync()
        }
    }

    private fun releaseMain() {
        tickJob?.cancel()
        player?.setOnCompletionListener(null)
        try { player?.stop() } catch (_: Exception) {}
        player?.release()
        player = null
    }

    // ---------------- ayah mode ----------------

    fun playAyahs(urls: List<String>, start: Int, end: Int, repeatEach: Int, loopRange: Boolean) {
        if (urls.isEmpty()) return
        stop()
        this.urls = urls
        rangeStart = start.coerceIn(0, urls.lastIndex)
        rangeEnd = end.coerceIn(rangeStart, urls.lastIndex)
        this.repeatEach = repeatEach.coerceAtLeast(1)
        this.loopRange = loopRange
        mode = Mode.AYAH
        error = null
        playAyahAt(rangeStart, 1)
    }

    private fun playAyahAt(index: Int, rep: Int) {
        releaseMain()
        currentAyahIndex = index
        currentRepeat = rep
        isPlaying = true
        try {
            player = newPlayer(urls[index], onPrepared = { it.start() }, onDone = { onAyahFinished() })
        } catch (e: Exception) {
            error = e.message
            stop()
        }
    }

    private fun onAyahFinished() {
        val idx = currentAyahIndex
        when {
            currentRepeat < repeatEach -> playAyahAt(idx, currentRepeat + 1)
            idx < rangeEnd -> playAyahAt(idx + 1, 1)
            loopRange -> playAyahAt(rangeStart, 1)
            else -> stop()
        }
    }

    // ---------------- full-surah mode ----------------

    fun playFull(url: String) {
        stop()
        mode = Mode.FULL
        error = null
        isPlaying = true
        try {
            player = newPlayer(
                url,
                onPrepared = { mp ->
                    durationMs = mp.duration
                    mp.start()
                    startTicker()
                },
                onDone = {
                    val a = loopA
                    if (a != null && loopB != null) {
                        player?.seekTo(a); player?.start()
                    } else stop()
                },
            )
        } catch (e: Exception) {
            error = e.message
            stop()
        }
    }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                val p = player
                if (p != null) {
                    try {
                        positionMs = p.currentPosition
                        val a = loopA
                        val b = loopB
                        if (a != null && b != null && b > a && positionMs >= b) p.seekTo(a)
                    } catch (_: IllegalStateException) {}
                }
                delay(150)
            }
        }
    }

    fun togglePause() {
        val p = player ?: return
        try {
            if (p.isPlaying) { p.pause(); isPlaying = false } else { p.start(); isPlaying = true }
        } catch (_: IllegalStateException) {}
    }

    fun seekTo(ms: Int) {
        try { player?.seekTo(ms); positionMs = ms } catch (_: IllegalStateException) {}
    }

    fun skip(deltaMs: Int) = seekTo((positionMs + deltaMs).coerceIn(0, durationMs))

    fun setA() { loopA = positionMs; if ((loopB ?: Int.MAX_VALUE) <= positionMs) loopB = null }
    fun setB() { if ((loopA ?: 0) < positionMs) loopB = positionMs }
    fun clearLoop() { loopA = null; loopB = null }

    // ---------------- common ----------------

    fun stop() {
        releaseMain()
        isPlaying = false
        isLoading = false
        mode = Mode.IDLE
        currentAyahIndex = -1
        currentRepeat = 0
        positionMs = 0
        durationMs = 0
        clearLoop()
    }

    /** Pronounce one word (doesn't interrupt the main recitation state). */
    fun playWord(url: String) {
        wordPlayer?.release()
        wordPlayer = try {
            MediaPlayer().apply {
                setDataSource(url)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { it.release(); if (wordPlayer === it) wordPlayer = null }
                setOnErrorListener { mp, _, _ -> mp.release(); if (wordPlayer === mp) wordPlayer = null; true }
                prepareAsync()
            }
        } catch (_: Exception) { null }
    }

    fun release() {
        stop()
        wordPlayer?.release()
        wordPlayer = null
    }
}
