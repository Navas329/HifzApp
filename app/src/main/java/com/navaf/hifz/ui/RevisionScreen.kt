package com.navaf.hifz.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navaf.hifz.data.Ayah
import com.navaf.hifz.data.ReciterType
import com.navaf.hifz.data.Reciters
import kotlinx.coroutines.launch

/**
 * Daily revision: shows each due ayah hidden. Recite it from memory, reveal,
 * then grade yourself — "Strong" pushes it further out, "Needs work" brings it back tomorrow.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RevisionScreen(vm: AppViewModel, onBack: () -> Unit) {
    val store = vm.store
    val scope = rememberCoroutineScope()

    // Snapshot of today's queue, taken once when the screen opens
    val queue = remember { store.dueKeys() }
    var index by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var ayah by remember { mutableStateOf<Ayah?>(null) }
    var surahName by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val key = queue.getOrNull(index)
    LaunchedEffect(key) {
        ayah = null; revealed = false; error = null
        if (key == null) return@LaunchedEffect
        val (s, a) = key.split(":").map { it.toInt() }
        try {
            val c = vm.content(s)
            surahName = c.info.nameEnglish
            ayah = c.ayahs.firstOrNull { it.numberInSurah == a }
        } catch (e: Exception) {
            error = "Couldn't load this ayah. Check your internet connection."
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                title = { Text("Daily revision", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Emerald,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (key == null) {
                Spacer(Modifier.height(60.dp))
                Text("🎉", fontSize = 48.sp)
                Text(
                    if (queue.isEmpty()) "Nothing due today." else "Revision complete — MashaAllah!",
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Emerald,
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = Emerald)) { Text("Back home") }
                return@Column
            }

            LinearProgressIndicator(
                progress = { index.toFloat() / queue.size },
                color = Gold,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("${index + 1} of ${queue.size}", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))

            val a = ayah
            when {
                error != null -> Text(error!!, color = Muted)
                a == null -> CircularProgressIndicator(color = Emerald)
                else -> Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$surahName · Ayah ${a.numberInSurah}", fontWeight = FontWeight.Bold, color = Emerald)
                        Spacer(Modifier.height(12.dp))
                        if (!revealed) {
                            Text("Recite this ayah from memory.", color = Muted)
                            a.words.firstOrNull()?.let {
                                Spacer(Modifier.height(8.dp))
                                Text("Starts with: ${it.arabic} …", fontFamily = QuranFont, fontSize = 24.sp, color = Emerald)
                            }
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { revealed = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                            ) { Text("Reveal") }
                        } else {
                            Text(
                                a.arabic,
                                fontFamily = QuranFont,
                                fontSize = store.arabicSize.sp,
                                lineHeight = (store.arabicSize * 1.9).sp,
                                textAlign = TextAlign.Right,
                                style = TextStyle(textDirection = TextDirection.Rtl),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(a.malayalam, fontSize = 14.sp, lineHeight = 22.sp)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = {
                                val reciter = Reciters.byId(store.reciterId).let {
                                    if (it.type == ReciterType.AYAH_BY_AYAH) it else Reciters.AYAH_RECITERS.first()
                                }
                                scope.launch {
                                    try {
                                        val urls = vm.repo.ayahAudioUrls(a.surah, reciter.id)
                                        vm.player.playAyahs(urls, a.numberInSurah - 1, a.numberInSurah - 1, 1, false)
                                    } catch (_: Exception) {}
                                }
                            }) {
                                Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Listen")
                            }
                        }
                    }
                }
            }

            if (revealed && ayah != null) {
                Spacer(Modifier.height(16.dp))
                Text("How did you do?", color = Muted)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { vm.player.stop(); store.review(key, strong = false); index++ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB85C38)),
                        modifier = Modifier.weight(1f),
                    ) { Text("Needs work") }
                    Button(
                        onClick = { vm.player.stop(); store.review(key, strong = true); index++ },
                        colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                        modifier = Modifier.weight(1f),
                    ) { Text("Strong ✓") }
                }
            }
            Box(Modifier.height(24.dp))
        }
    }
}
