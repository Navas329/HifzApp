package com.navaf.hifz.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forward5
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOn
import androidx.compose.material.icons.filled.Replay5
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navaf.hifz.audio.HifzPlayer
import com.navaf.hifz.data.Ayah
import com.navaf.hifz.data.Reciter
import com.navaf.hifz.data.ReciterType
import com.navaf.hifz.data.Reciters
import com.navaf.hifz.data.SurahContent
import com.navaf.hifz.data.Word
import kotlinx.coroutines.launch

const val BISMILLAH = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahScreen(vm: AppViewModel, number: Int, onBack: () -> Unit) {
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    val player = vm.player
    val scope = rememberCoroutineScope()

    var content by remember { mutableStateOf<SurahContent?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(number, reloadKey) {
        loadError = null
        try {
            content = vm.content(number)
            store.lastSurah = number
        } catch (e: Exception) {
            loadError = "Couldn't load this surah. Please check your internet connection."
        }
    }

    var hideMode by remember { mutableStateOf(false) }
    val revealed = remember { mutableStateMapOf<Int, Boolean>() }
    var showSettings by remember { mutableStateOf(false) }
    var fromAyah by remember { mutableIntStateOf(1) }
    var toAyah by remember { mutableIntStateOf(1) }
    var loopRange by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()

    val selected = Reciters.byId(store.reciterId)
    val tahaUrl = vm.tahaUrls[number]
    val fullAvailable = selected.type == ReciterType.FULL_SURAH && tahaUrl != null
    val ayahReciter: Reciter =
        if (selected.type == ReciterType.AYAH_BY_AYAH) selected else Reciters.AYAH_RECITERS.first()

    fun playAyahRange(from: Int, to: Int) {
        scope.launch {
            try {
                val urls = vm.repo.ayahAudioUrls(number, ayahReciter.id)
                player.playAyahs(urls, from - 1, to - 1, store.repeatCount, loopRange)
            } catch (e: Exception) {
                player.error = "Couldn't load audio. Check your internet connection."
            }
        }
    }

    // Follow the ayah being recited
    LaunchedEffect(player.currentAyahIndex) {
        val idx = player.currentAyahIndex
        if (idx >= 0 && player.mode == HifzPlayer.Mode.AYAH) listState.animateScrollToItem(idx + 1)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                title = {
                    val c = content
                    Column {
                        Text(c?.info?.let { "${it.number}. ${it.nameEnglish}" } ?: "Loading…", fontWeight = FontWeight.Bold)
                        if (c != null) Text(
                            "${store.memorizedCount(number)}/${c.info.ayahCount} memorized",
                            fontSize = 12.sp,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { hideMode = !hideMode; revealed.clear() }) {
                        Icon(
                            if (hideMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            if (hideMode) "Show text" else "Hide text (test mode)",
                        )
                    }
                    IconButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, "Settings") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Emerald,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        bottomBar = {
            val c = content
            if (c != null) {
                PlayerBar(
                    vm = vm,
                    ayahCount = c.info.ayahCount,
                    selected = selected,
                    fullAvailable = fullAvailable,
                    tahaUrl = tahaUrl,
                    ayahReciter = ayahReciter,
                    fromAyah = fromAyah,
                    toAyah = toAyah,
                    onFrom = { fromAyah = it; if (toAyah < it) toAyah = it },
                    onTo = { toAyah = it; if (fromAyah > it) fromAyah = it },
                    loopRange = loopRange,
                    onLoopRange = { loopRange = it },
                    onPlayRange = { playAyahRange(fromAyah, toAyah) },
                    onMarkRange = { store.setRangeMemorized(number, fromAyah, toAyah, true) },
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        val c = content
        when {
            loadError != null -> Column(
                Modifier.padding(pad).fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(loadError!!, color = Muted, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { reloadKey++ }) { Text("Retry") }
            }
            c == null -> Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Emerald)
                    Spacer(Modifier.height(8.dp))
                    Text("Loading surah, word meanings and Malayalam…", color = Muted, fontSize = 13.sp)
                }
            }
            else -> LazyColumn(
                state = listState,
                modifier = Modifier.padding(pad).fillMaxSize(),
            ) {
                item {
                    SurahHeader(c)
                }
                itemsIndexed(c.ayahs, key = { _, a -> a.key }) { index, ayah ->
                    AyahCard(
                        ayah = ayah,
                        playing = player.mode == HifzPlayer.Mode.AYAH && player.currentAyahIndex == index,
                        repeatLabel = if (player.mode == HifzPlayer.Mode.AYAH && player.currentAyahIndex == index)
                            "Repeat ${player.currentRepeat}/${store.repeatCount}" else null,
                        memorized = store.isMemorized(ayah.key),
                        hidden = hideMode && revealed[index] != true,
                        onReveal = { revealed[index] = true },
                        arabicSize = store.arabicSize,
                        showWbw = store.showWordByWord,
                        showMalayalam = store.showMalayalam,
                        showTranslit = store.showTransliteration,
                        onPlay = {
                            fromAyah = ayah.numberInSurah; toAyah = ayah.numberInSurah
                            playAyahRange(ayah.numberInSurah, ayah.numberInSurah)
                        },
                        onSelectFrom = {
                            fromAyah = ayah.numberInSurah
                            if (toAyah < fromAyah) toAyah = fromAyah
                        },
                        onToggleMemorized = { store.setMemorized(ayah.key, !store.isMemorized(ayah.key)) },
                        onWord = { w -> w.audioUrl?.let { player.playWord(it) } },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showSettings) SettingsDialog(vm = vm, onDismiss = { showSettings = false })
}

@Composable
private fun SurahHeader(c: SurahContent) {
    Column(
        Modifier.fillMaxWidth().padding(12.dp).clip(RoundedCornerShape(16.dp))
            .background(Emerald).padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(c.info.nameArabic, fontFamily = QuranFont, fontSize = 30.sp, color = Color.White)
        Text(
            "${c.info.nameEnglish} · ${c.info.meaningEnglish} · ${c.info.ayahCount} ayahs",
            color = Color(0xFFD8E8E0), fontSize = 13.sp,
        )
        if (c.showBismillah) {
            Spacer(Modifier.height(10.dp))
            Text(BISMILLAH, fontFamily = QuranFont, fontSize = 26.sp, color = Gold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahCard(
    ayah: Ayah,
    playing: Boolean,
    repeatLabel: String?,
    memorized: Boolean,
    hidden: Boolean,
    onReveal: () -> Unit,
    arabicSize: Int,
    showWbw: Boolean,
    showMalayalam: Boolean,
    showTranslit: Boolean,
    onPlay: () -> Unit,
    onSelectFrom: () -> Unit,
    onToggleMemorized: () -> Unit,
    onWord: (Word) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
        colors = CardDefaults.cardColors(containerColor = if (playing) PlayingTint else Color.White),
        border = if (playing) BorderStroke(1.5.dp, Gold) else null,
    ) {
        Column(Modifier.padding(12.dp)) {
            // ---- header row ----
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(EmeraldLight),
                    contentAlignment = Alignment.Center,
                ) { Text("${ayah.numberInSurah}", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                if (repeatLabel != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(repeatLabel, color = Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onSelectFrom) { Text("Start here", fontSize = 12.sp) }
                IconButton(onClick = onPlay) { Icon(Icons.Default.PlayArrow, "Play & repeat this ayah", tint = Emerald) }
                IconButton(onClick = onToggleMemorized) {
                    if (memorized) Icon(Icons.Default.CheckCircle, "Memorized", tint = Gold)
                    else Icon(Icons.Outlined.CheckCircle, "Mark memorized", tint = Muted)
                }
            }

            if (hidden) {
                // ---- test mode ----
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF1EEE5)).clickable { onReveal() }.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Recite from memory, then tap to check", color = Muted, fontSize = 13.sp)
                    ayah.words.firstOrNull()?.let {
                        Spacer(Modifier.height(6.dp))
                        Text("Hint: ${it.arabic} …", fontFamily = QuranFont, fontSize = 22.sp, color = Emerald)
                    }
                }
                return@Column
            }

            // ---- full ayah ----
            Text(
                ayah.arabic,
                fontFamily = QuranFont,
                fontSize = arabicSize.sp,
                lineHeight = (arabicSize * 1.9).sp,
                color = Ink,
                textAlign = TextAlign.Right,
                style = TextStyle(textDirection = TextDirection.Rtl),
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            )

            // ---- word by word ----
            if (showWbw && ayah.words.isNotEmpty()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ayah.words.forEach { w -> WordChip(w, showTranslit) { onWord(w) } }
                    }
                }
            }

            // ---- Malayalam meaning ----
            if (showMalayalam) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = Color(0xFFEDE6D2))
                Text(ayah.malayalam, fontSize = 15.sp, lineHeight = 24.sp, color = Ink)
            }
        }
    }
}

@Composable
private fun WordChip(w: Word, showTranslit: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .widthIn(min = 56.dp, max = 140.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF7F4EC))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(w.arabic, fontFamily = QuranFont, fontSize = 22.sp, color = Emerald, textAlign = TextAlign.Center)
        if (showTranslit && w.transliteration.isNotBlank()) {
            Text(w.transliteration, fontSize = 10.sp, color = Muted, textAlign = TextAlign.Center)
        }
        if (w.meaningMalayalam != null) {
            Text(w.meaningMalayalam, fontSize = 12.sp, color = Ink, textAlign = TextAlign.Center)
        }
        Text(w.meaningEnglish, fontSize = 11.sp, color = if (w.meaningMalayalam != null) Muted else Ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun PlayerBar(
    vm: AppViewModel,
    ayahCount: Int,
    selected: Reciter,
    fullAvailable: Boolean,
    tahaUrl: String?,
    ayahReciter: Reciter,
    fromAyah: Int,
    toAyah: Int,
    onFrom: (Int) -> Unit,
    onTo: (Int) -> Unit,
    loopRange: Boolean,
    onLoopRange: (Boolean) -> Unit,
    onPlayRange: () -> Unit,
    onMarkRange: () -> Unit,
) {
    val player = vm.player
    val store = vm.store
    var menu by remember { mutableStateOf(false) }

    Surface(shadowElevation = 10.dp, color = Color.White) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 6.dp)) {
            // ---- reciter picker ----
            Box {
                TextButton(onClick = { menu = true }) {
                    Text("🎙 ${selected.name} ▾", color = Emerald, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    Reciters.ALL.forEach { r ->
                        DropdownMenuItem(
                            text = { Text(r.name) },
                            onClick = { player.stop(); store.reciterId = r.id; menu = false },
                        )
                    }
                }
            }

            player.error?.let { Text(it, color = Color(0xFFB3261E), fontSize = 12.sp) }

            if (fullAvailable && tahaUrl != null) {
                // ---- full-surah mode (Taha Al Junaid) with A–B loop ----
                val isFull = player.mode == HifzPlayer.Mode.FULL
                if (isFull && player.durationMs > 0) {
                    Slider(
                        value = player.positionMs.toFloat(),
                        onValueChange = { player.seekTo(it.toInt()) },
                        valueRange = 0f..player.durationMs.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = Emerald, activeTrackColor = Emerald),
                        modifier = Modifier.height(28.dp),
                    )
                    Row {
                        Text(fmt(player.positionMs), fontSize = 11.sp, color = Muted)
                        Spacer(Modifier.weight(1f))
                        val a = player.loopA; val b = player.loopB
                        if (a != null) Text(
                            "Loop ${fmt(a)} → ${b?.let { fmt(it) } ?: "…"}",
                            fontSize = 11.sp, color = Gold, fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(fmt(player.durationMs), fontSize = 11.sp, color = Muted)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = { player.skip(-5000) }, enabled = isFull) { Icon(Icons.Default.Replay5, "Back 5s") }
                    FilledIconButton(
                        onClick = { if (isFull) player.togglePause() else player.playFull(tahaUrl) },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = Emerald),
                    ) {
                        if (player.isLoading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        else Icon(if (isFull && player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause")
                    }
                    IconButton(onClick = { player.skip(5000) }, enabled = isFull) { Icon(Icons.Default.Forward5, "Forward 5s") }
                    OutlinedButton(onClick = { player.setA() }, enabled = isFull) { Text("A") }
                    OutlinedButton(onClick = { player.setB() }, enabled = isFull && player.loopA != null) { Text("B") }
                    IconButton(onClick = { player.stop() }, enabled = isFull) { Icon(Icons.Default.Stop, "Stop") }
                }
                if (!isFull) Text(
                    "Tip: press A and B while listening to loop any part for memorization.",
                    fontSize = 11.sp, color = Muted,
                )
            } else {
                // ---- ayah-by-ayah repeat mode ----
                if (selected.type == ReciterType.FULL_SURAH) {
                    Text(
                        "Taha Al Junaid's recording isn't available for this surah — using ${ayahReciter.name}.",
                        fontSize = 11.sp, color = Muted,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Stepper("From", fromAyah, 1, ayahCount, onFrom)
                    Spacer(Modifier.width(6.dp))
                    Stepper("To", toAyah, 1, ayahCount, onTo)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        val opts = listOf(1, 3, 5, 7, 10, 20)
                        val i = opts.indexOf(store.repeatCount)
                        store.repeatCount = opts[(i + 1) % opts.size]
                    }) { Text("×${store.repeatCount}", fontWeight = FontWeight.Bold, color = Emerald) }
                    IconButton(onClick = { onLoopRange(!loopRange) }) {
                        Icon(if (loopRange) Icons.Default.RepeatOn else Icons.Default.Repeat, "Loop range",
                            tint = if (loopRange) Gold else Muted)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isAyah = player.mode == HifzPlayer.Mode.AYAH
                    Button(
                        onClick = { if (isAyah) player.stop() else onPlayRange() },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                    ) {
                        Icon(if (isAyah) Icons.Default.Stop else Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAyah) "Stop" else "Play $fromAyah–$toAyah")
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onMarkRange) { Text("✓ Mark memorized") }
                }
            }
        }
    }
}

@Composable
private fun Stepper(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 11.sp, color = Muted)
        TextButton(onClick = { if (value > min) onChange(value - 1) }, modifier = Modifier.size(34.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("−") }
        Text("$value", fontWeight = FontWeight.Bold)
        TextButton(onClick = { if (value < max) onChange(value + 1) }, modifier = Modifier.size(34.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("+") }
    }
}

private fun fmt(ms: Int): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun SettingsDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
        title = { Text("Reading settings") },
        text = {
            Column {
                SettingSwitch("Word-by-word meanings", store.showWordByWord) { store.showWordByWord = it }
                SettingSwitch("Malayalam meaning", store.showMalayalam) { store.showMalayalam = it }
                SettingSwitch("Transliteration", store.showTransliteration) { store.showTransliteration = it }
                Spacer(Modifier.height(8.dp))
                Text("Arabic size: ${store.arabicSize}", fontSize = 13.sp)
                Slider(
                    value = store.arabicSize.toFloat(),
                    onValueChange = { store.arabicSize = it.toInt() },
                    valueRange = 20f..44f,
                )
                if (!vm.repo.hasMalayalamWbw()) {
                    Text(
                        "Word meanings are in English. Malayalam word-by-word appears automatically " +
                            "if a licensed wbw_ml.json file is added to the app (see README).",
                        fontSize = 11.sp, color = Muted,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Sources: Arabic & Malayalam (Abdul Hameed & Kunhi Mohammed) — alquran.cloud; " +
                        "word-by-word — Quran.com; Taha Al Junaid — Quran Central.",
                    fontSize = 11.sp, color = Muted,
                )
                TextButton(onClick = { vm.clearCache() }) { Text("Clear downloaded data") }
            }
        },
    )
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
