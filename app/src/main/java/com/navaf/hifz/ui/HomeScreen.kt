package com.navaf.hifz.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel, openSurah: (Int) -> Unit, openRevision: () -> Unit) {
    val store = vm.store
    @Suppress("UNUSED_VARIABLE") val v = store.version // refresh on progress changes
    var query by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hifz Companion", fontWeight = FontWeight.Bold)
                        Text("حفظ القرآن الكريم", fontFamily = QuranFont, fontSize = 14.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Emerald,
                    titleContentColor = Color.White,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            // ---- progress card ----
            val due = store.dueKeys().size
            Card(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldLight),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${store.totalMemorized()} ayahs memorized", fontWeight = FontWeight.Bold, color = Emerald, fontSize = 18.sp)
                        Text(
                            if (due > 0) "$due ayahs due for revision today" else "No revision due — keep going! 🌿",
                            color = Muted, fontSize = 13.sp,
                        )
                    }
                    Button(
                        onClick = openRevision,
                        enabled = due > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    ) { Text("Revise") }
                }
            }

            // ---- continue ----
            val last = store.lastSurah
            val lastInfo = vm.surahs.firstOrNull { it.number == last }
            if (lastInfo != null) {
                Text(
                    "▶ Continue: ${lastInfo.number}. ${lastInfo.nameEnglish}",
                    color = Emerald,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clickable { openSurah(lastInfo.number) }
                        .padding(vertical = 4.dp),
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search surah name or number") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            )

            when {
                vm.surahsError != null -> Column(
                    Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(vm.surahsError!!, color = Muted)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.loadSurahList() }) {
                        Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(6.dp)); Text("Retry")
                    }
                }
                vm.surahs.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Emerald)
                }
                else -> {
                    val q = query.trim().lowercase()
                    val list = vm.surahs.filter {
                        q.isEmpty() || it.number.toString() == q ||
                            it.nameEnglish.lowercase().contains(q) ||
                            it.meaningEnglish.lowercase().contains(q) ||
                            it.nameArabic.contains(q)
                    }
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(list, key = { it.number }) { s ->
                            val done = store.memorizedCount(s.number)
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { openSurah(s.number) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).background(EmeraldLight),
                                    contentAlignment = Alignment.Center,
                                ) { Text("${s.number}", color = Emerald, fontWeight = FontWeight.Bold) }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(s.nameEnglish, fontWeight = FontWeight.SemiBold)
                                        if (vm.tahaUrls.containsKey(s.number)) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                Icons.Default.Headphones, "Taha Al Junaid available",
                                                tint = Gold, modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        "${s.meaningEnglish} · ${s.ayahCount} ayahs · ${s.revelation}",
                                        color = Muted, fontSize = 12.sp,
                                    )
                                    if (done > 0) {
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { done.toFloat() / s.ayahCount },
                                            color = Gold,
                                            trackColor = Color(0xFFEDE6D2),
                                            modifier = Modifier.fillMaxWidth().height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(s.nameArabic, fontFamily = QuranFont, fontSize = 20.sp, color = Emerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
