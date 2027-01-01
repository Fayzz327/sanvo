package com.sanvo.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanvo.app.data.AppLanguage
import com.sanvo.app.data.LevelGroup
import com.sanvo.app.data.VocabEngine
import com.sanvo.app.data.VocabEntry
import com.sanvo.app.data.VocabState
import com.sanvo.app.data.VocabTopic
import com.sanvo.app.data.WidgetTheme
import com.sanvo.app.data.WordSnapshot
import com.sanvo.app.data.WordVisual
import com.sanvo.app.reader.ReaderEntry

enum class AppTab(val label: String) {
    TODAY("Belajar"),
    QUIZ("Kuis"),
    FLASHCARD("Flashcard"),
    SETTINGS("Menu")
}

private val AccentGreen = Color(0xFF4ADE80)
private val MutedText = Color(0xFF94A3B8)

private fun parseHex(hex: String, alpha: Float = 1f, fallback: Color = Color(0xFF0C291E)): Color {
    val clean = hex.trim().removePrefix("#")
    return runCatching {
        val rgb = android.graphics.Color.parseColor("#$clean")
        Color(rgb).copy(alpha = alpha)
    }.getOrDefault(fallback)
}

@Composable
private fun WordVisualBadge(visual: WordVisual, size: Dp) {
    val radius = size * 0.26f
    val bgStart = parseHex(visual.bg, 1f, Color(0xFF0C291E))
    val bgEnd = parseHex(visual.c, 0.34f, Color(0x554ADE80))
    val border = parseHex(visual.c, 0.58f, Color(0x994ADE80))

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(Brush.linearGradient(listOf(bgStart, bgEnd)))
            .border(1.2.dp, border, RoundedCornerShape(radius))
    ) {
        Text(
            text = visual.e.ifBlank { "\u2728" },
            fontSize = (size.value * 0.52f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SanvoAppRoot(
    state: VocabState,
    snapshot: WordSnapshot,
    deck: List<VocabEntry>,
    allVocab: List<VocabEntry>,
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onSpeak: (String, AppLanguage) -> Unit,
    onToggleKnown: (String) -> Unit,
    onMarkKnown: (String) -> Unit,
    onMarkUnknown: (String) -> Unit,
    onNextWord: () -> Unit,
    onSetLearnLang: (AppLanguage) -> Unit,
    onSetNativeLang: (AppLanguage) -> Unit,
    onSwapLanguages: () -> Unit,
    onToggleTopic: (VocabTopic) -> Unit,
    onSetLevelGroup: (LevelGroup) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onSetInterval: (Int) -> Unit,
    onSetTheme: (WidgetTheme) -> Unit,
    onToggleUnlockNotify: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onAddCustomWord: (String, String, String, String, String, String) -> Unit,
    onRecordQuiz: (String, Boolean) -> Unit,
    onReshuffle: () -> Unit,
    onResetProgress: () -> Unit
) {
    var showLangDialog by remember { mutableStateOf(false) }
    var showAddWordDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (selectedTab) {
                            AppTab.TODAY -> "Sanvo"
                            AppTab.QUIZ -> "Kuis (${snapshot.pairBadge})"
                            AppTab.FLASHCARD -> "Flashcard"
                            AppTab.SETTINGS -> "Pengaturan"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF090D10),
                    titleContentColor = Color.White
                ),
                actions = {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(AccentGreen.copy(alpha = 0.16f))
                            .clickable { showLangDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${state.learnLang.flag} ${snapshot.pairBadge}",
                            color = AccentGreen,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (selectedTab == AppTab.TODAY) {
                        IconButton(onClick = { showAddWordDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah Kata", tint = AccentGreen)
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF0E1418)) {
                NavigationBarItem(
                    selected = selectedTab == AppTab.TODAY,
                    onClick = { onSelectTab(AppTab.TODAY) },
                    icon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                    label = { Text("Belajar") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.QUIZ,
                    onClick = { onSelectTab(AppTab.QUIZ) },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    label = { Text("Kuis") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.FLASHCARD,
                    onClick = { onSelectTab(AppTab.FLASHCARD) },
                    icon = { Icon(Icons.Default.Style, contentDescription = null) },
                    label = { Text("Flashcard") }
                )
                NavigationBarItem(
                    selected = selectedTab == AppTab.SETTINGS,
                    onClick = { onSelectTab(AppTab.SETTINGS) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Menu") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090D10))
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                AppTab.TODAY -> TodayScreen(
                    state = state,
                    snapshot = snapshot,
                    deck = deck,
                    allVocab = allVocab,
                    onSpeak = onSpeak,
                    onToggleKnown = onToggleKnown,
                    onMarkKnown = onMarkKnown,
                    onNextWord = onNextWord
                )
                AppTab.QUIZ -> QuizScreen(
                    state = state,
                    deck = deck,
                    allVocab = allVocab,
                    onSpeak = onSpeak,
                    onRecordQuiz = onRecordQuiz
                )
                AppTab.FLASHCARD -> FlashcardScreen(
                    state = state,
                    deck = deck,
                    onSpeak = onSpeak,
                    onMarkKnown = onMarkKnown,
                    onMarkUnknown = onMarkUnknown
                )
                AppTab.SETTINGS -> SettingsScreen(
                    state = state,
                    totalVocabCount = allVocab.size,
                    onOpenLangDialog = { showLangDialog = true },
                    onSwapLanguages = onSwapLanguages,
                    onToggleTopic = onToggleTopic,
                    onSetLevelGroup = onSetLevelGroup,
                    onSetDailyGoal = onSetDailyGoal,
                    onSetInterval = onSetInterval,
                    onSetTheme = onSetTheme,
                    onToggleUnlockNotify = onToggleUnlockNotify,
                    onTestNotification = onTestNotification,
                    onReshuffle = onReshuffle,
                    onResetProgress = onResetProgress
                )
            }
        }
    }

    if (showLangDialog) {
        LanguagePickerDialog(
            learnLang = state.learnLang,
            nativeLang = state.nativeLang,
            onSetLearn = onSetLearnLang,
            onSetNative = onSetNativeLang,
            onSwap = onSwapLanguages,
            onDismiss = { showLangDialog = false }
        )
    }

    if (showAddWordDialog) {
        AddCustomWordDialog(
            learnLang = state.learnLang,
            nativeLang = state.nativeLang,
            onSave = { w, m, p, ex, tr, em ->
                onAddCustomWord(w, m, p, ex, tr, em)
                showAddWordDialog = false
            },
            onDismiss = { showAddWordDialog = false }
        )
    }
}

// ==================== Tab 1: Belajar ====================
@Composable
private fun TodayScreen(
    state: VocabState,
    snapshot: WordSnapshot,
    deck: List<VocabEntry>,
    allVocab: List<VocabEntry>,
    onSpeak: (String, AppLanguage) -> Unit,
    onToggleKnown: (String) -> Unit,
    onMarkKnown: (String) -> Unit,
    onNextWord: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val displayList = remember(searchQuery, deck, allVocab) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) deck
        else allVocab.filter {
            it.word.lowercase().contains(q) ||
                it.meaning.lowercase().contains(q) ||
                it.phonetic.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "comic-reader") { ReaderEntry() }
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari dari ${allVocab.size} kosakata...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (searchQuery.isBlank()) {
            item {
                TerminalHeroCard(
                    snapshot = snapshot,
                    onSpeak = onSpeak,
                    onMarkKnown = { onMarkKnown(snapshot.entry.conceptId) },
                    onNextWord = onNextWord
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (searchQuery.isBlank()) {
                        "Deck Hari Ini (${snapshot.doneCount}/${snapshot.totalCount})"
                    } else {
                        "Hasil Pencarian (${displayList.size})"
                    },
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
                if (state.streak > 0) {
                    Text(
                        text = "\uD83D\uDD25 ${state.streak} hari",
                        color = Color(0xFFFB923C),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        items(displayList, key = { it.conceptId }) { item ->
            val isDone = item.conceptId in state.todayDone
            val box = VocabEngine.srsBox(item.conceptId, state)
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF11181C)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleKnown(item.conceptId) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                        contentDescription = null,
                        tint = if (isDone) AccentGreen else MutedText,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    WordVisualBadge(visual = item.visual, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.word,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (isDone) AccentGreen else Color.White,
                                modifier = Modifier.weight(1f, fill = false),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${item.level} \u00B7 Lv$box",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MutedText
                            )
                        }
                        if (item.phonetic.isNotBlank()) {
                            Text(
                                text = "/${item.phonetic}/",
                                fontSize = 12.sp,
                                color = MutedText
                            )
                        }
                        Text(
                            text = "${item.meaning} (${item.pos})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AccentGreen
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.example,
                            fontSize = 12.sp,
                            color = Color(0xFFE2E8F0)
                        )
                        if (item.exampleReading.isNotBlank()) {
                            Text(
                                text = "(${item.exampleReading})",
                                fontSize = 11.sp,
                                color = MutedText
                            )
                        }
                        if (item.exampleTranslation.isNotBlank()) {
                            Text(
                                text = "\u21B3 ${item.exampleTranslation}",
                                fontSize = 12.sp,
                                fontStyle = FontStyle.Italic,
                                color = MutedText
                            )
                        }
                    }
                    IconButton(onClick = { onSpeak(item.word, item.learnLang) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Dengarkan",
                            tint = MutedText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalHeroCard(
    snapshot: WordSnapshot,
    onSpeak: (String, AppLanguage) -> Unit,
    onMarkKnown: () -> Unit,
    onNextWord: () -> Unit
) {
    val e = snapshot.entry
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF090D10), Color(0xFF0C1D18), Color(0xFF0A0E12))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
            .padding(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFF5F56)))
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFFFFBD2E)))
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF27C93F)))
            Spacer(Modifier.width(8.dp))
            Text(
                text = snapshot.pairBadge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = AccentGreen
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "words ${snapshot.doneCount}/${snapshot.totalCount} \u00B7 Lv${snapshot.box}",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color(0xFF8BA89C)
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (snapshot.allDone) "~ % sanvo --done \u2713" else "~ % sanvo --${e.learnLang.code} --today",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = Color(0xFF889992)
                )

                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "> ${e.word}",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 2
                    )
                    IconButton(onClick = { onSpeak("${e.word}. ${e.example}", e.learnLang) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Audio",
                            tint = AccentGreen
                        )
                    }
                }

                Text(
                    text = if (e.phonetic.isBlank()) "# ${e.pos}  [${e.level}]" else "# ${e.phonetic}  [${e.level} \u00B7 ${e.pos}]",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = Color(0xFF9CA3AF)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "// ${e.meaning}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = AccentGreen
                )
            }
            Spacer(Modifier.width(10.dp))
            WordVisualBadge(visual = e.visual, size = 54.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "// ${e.example}",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = Color(0xFFE2E8F0)
        )
        if (e.exampleReading.isNotBlank()) {
            Text(
                text = "// (${e.exampleReading})",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color(0xFF8BA89C)
            )
        }
        if (e.exampleTranslation.isNotBlank()) {
            Text(
                text = "// \u21B3 ${e.exampleTranslation}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = MutedText
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onMarkKnown,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF16A34A),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Hafal", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onNextWord,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Next", color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

// ==================== Tab 2: Kuis ====================
private data class QuizItem(val entry: VocabEntry, val options: List<String>)

@Composable
private fun QuizScreen(
    state: VocabState,
    deck: List<VocabEntry>,
    allVocab: List<VocabEntry>,
    onSpeak: (String, AppLanguage) -> Unit,
    onRecordQuiz: (String, Boolean) -> Unit
) {
    var questions by remember { mutableStateOf<List<QuizItem>>(emptyList()) }
    var index by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<String?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    fun startRound() {
        val pool = deck.shuffled().take(5)
        questions = pool.map { entry ->
            val seen = mutableSetOf(entry.meaning.lowercase())
            val distractors = mutableListOf<String>()
            for (cand in allVocab.shuffled()) {
                if (cand.meaning.isNotBlank() && seen.add(cand.meaning.lowercase())) {
                    distractors.add(cand.meaning)
                    if (distractors.size == 3) break
                }
            }
            QuizItem(entry, (listOf(entry.meaning) + distractors).shuffled())
        }
        index = 0
        picked = null
        score = 0
        finished = false
    }

    LaunchedEffect(state.learnLang, state.nativeLang) {
        startRound()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (questions.isEmpty()) {
            Text("Memuat soal...", color = MutedText)
        } else if (finished) {
            Spacer(Modifier.height(40.dp))
            Text(
                text = "Selesai! Skor $score/${questions.size}",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "\uD83D\uDD25 Streak: ${state.streak} hari \u00B7 Hafal (${state.learnLang.shortCode}): ${VocabEngine.masteredCount(state)} kata",
                color = MutedText,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { startRound() },
                modifier = Modifier.align(Alignment.CenterHorizontally),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White)
            ) {
                Text("Main Lagi (5 Soal)", fontWeight = FontWeight.Bold)
            }
        } else {
            val q = questions[index]
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Soal ${index + 1}/${questions.size}", color = MutedText, fontWeight = FontWeight.SemiBold)
                Text("Skor: $score", color = AccentGreen, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / questions.size.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = AccentGreen
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF11181C)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Apa arti dalam ${q.entry.nativeLang.shortName}?", fontSize = 12.sp, color = MutedText)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(q.entry.word, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        IconButton(onClick = { onSpeak(q.entry.word, q.entry.learnLang) }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = AccentGreen)
                        }
                    }
                    Text(
                        text = if (q.entry.phonetic.isBlank()) "${q.entry.pos} [${q.entry.level}]"
                        else "/${q.entry.phonetic}/ \u00B7 ${q.entry.pos} [${q.entry.level}]",
                        fontSize = 13.sp,
                        color = MutedText
                    )
                }
            }

            for (opt in q.options) {
                val bg = when {
                    picked == null -> Color(0xFF182227)
                    opt == q.entry.meaning -> Color(0xFF14532D)
                    opt == picked -> Color(0xFF7F1D1D)
                    else -> Color(0xFF11181C)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable(enabled = picked == null) {
                            picked = opt
                            val ok = (opt == q.entry.meaning)
                            if (ok) score++
                            onRecordQuiz(q.entry.conceptId, ok)
                        }
                        .padding(15.dp)
                ) {
                    Text(opt, color = Color.White, fontWeight = FontWeight.Medium)
                }
            }

            if (picked != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF11181C)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WordVisualBadge(visual = q.entry.visual, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("\"${q.entry.example}\"", color = Color.White, fontSize = 13.sp)
                            if (q.entry.exampleReading.isNotBlank()) {
                                Text("(${q.entry.exampleReading})", color = MutedText, fontSize = 11.sp)
                            }
                            if (q.entry.exampleTranslation.isNotBlank()) {
                                Text("\u21B3 ${q.entry.exampleTranslation}", color = MutedText, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        if (index + 1 < questions.size) {
                            index++
                            picked = null
                        } else {
                            finished = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White)
                ) {
                    Text(if (index + 1 < questions.size) "Lanjut \u2192" else "Lihat Hasil", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================== Tab 3: Flashcard ====================
@Composable
private fun FlashcardScreen(
    state: VocabState,
    deck: List<VocabEntry>,
    onSpeak: (String, AppLanguage) -> Unit,
    onMarkKnown: (String) -> Unit,
    onMarkUnknown: (String) -> Unit
) {
    val cards = remember(deck, state.todayDone) {
        val rem = deck.filterNot { it.conceptId in state.todayDone }
        rem.ifEmpty { deck }
    }
    var idx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (cards.isEmpty()) {
            Text("Deck kosong.", color = MutedText)
            return
        }
        val card = cards[idx % cards.size]
        val box = VocabEngine.srsBox(card.conceptId, state)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Kartu ${(idx % cards.size) + 1}/${cards.size}", color = MutedText, fontWeight = FontWeight.SemiBold)
            Text("${card.learnLang.shortCode}\u2192${card.nativeLang.shortCode} \u00B7 SRS Lv$box", color = AccentGreen, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0A1612), Color(0xFF11291F))))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                .clickable { revealed = !revealed }
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("FLASHCARD \u00B7 ${card.level}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6EE7B7))
                IconButton(onClick = {
                    val toSpeak = if (revealed) "${card.word}. ${card.example}" else card.word
                    onSpeak(toSpeak, card.learnLang)
                }) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Audio", tint = AccentGreen)
                }
            }
            Spacer(Modifier.weight(1f))
            WordVisualBadge(visual = card.visual, size = 76.dp)
            Spacer(Modifier.height(14.dp))
            Text(card.word, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (card.phonetic.isBlank()) card.pos else "/${card.phonetic}/ \u00B7 ${card.pos}",
                color = MutedText,
                fontSize = 14.sp
            )
            if (revealed) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(Modifier.height(16.dp))
                Text(card.meaning, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AccentGreen, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("\"${card.example}\"", color = Color.White, textAlign = TextAlign.Center, fontSize = 14.sp)
                if (card.exampleReading.isNotBlank()) {
                    Text("(${card.exampleReading})", color = MutedText, textAlign = TextAlign.Center, fontSize = 12.sp)
                }
                if (card.exampleTranslation.isNotBlank()) {
                    Text("\u21B3 ${card.exampleTranslation}", color = MutedText, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, fontSize = 13.sp)
                }
            } else {
                Spacer(Modifier.height(24.dp))
                Text("Tap kartu untuk lihat arti (${card.nativeLang.shortName})", color = MutedText, fontSize = 13.sp)
            }
            Spacer(Modifier.weight(1f))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    onMarkUnknown(card.conceptId)
                    revealed = false
                    idx++
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFFFB923C), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Masih Lupa", color = Color(0xFFFB923C))
            }
            Button(
                onClick = {
                    onMarkKnown(card.conceptId)
                    revealed = false
                    idx++
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sudah Hafal", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==================== Tab 4: Pengaturan ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsScreen(
    state: VocabState,
    totalVocabCount: Int,
    onOpenLangDialog: () -> Unit,
    onSwapLanguages: () -> Unit,
    onToggleTopic: (VocabTopic) -> Unit,
    onSetLevelGroup: (LevelGroup) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onSetInterval: (Int) -> Unit,
    onSetTheme: (WidgetTheme) -> Unit,
    onToggleUnlockNotify: (Boolean) -> Unit,
    onTestNotification: () -> Unit,
    onReshuffle: () -> Unit,
    onResetProgress: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    val mastered = VocabEngine.masteredCount(state)
    val acc = if (state.quizTotal > 0) (state.quizCorrectTotal * 100 / state.quizTotal) else 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Language pair card
        SectionCard("Pasangan Bahasa (10 Bahasa)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "${state.learnLang.flag} ${state.learnLang.shortName} \u2192 ${state.nativeLang.flag} ${state.nativeLang.shortName}",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Text("Ketuk untuk ubah arah bahasa", fontSize = 12.sp, color = MutedText)
                }
                Row {
                    IconButton(onClick = onSwapLanguages) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Tukar", tint = AccentGreen)
                    }
                    TextButton(onClick = onOpenLangDialog) {
                        Text("Ubah", color = AccentGreen)
                    }
                }
            }
        }

        // Android special feature: unlock popup notification
        SectionCard("Notifikasi Saat Buka Kunci HP") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Muncul tiap buka layar", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tampilkan notifikasi kosakata + tombol Hafal/Next setiap HP dibuka.",
                        fontSize = 12.sp,
                        color = MutedText
                    )
                }
                Switch(
                    checked = state.unlockNotifyEnabled,
                    onCheckedChange = onToggleUnlockNotify
                )
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onTestNotification, modifier = Modifier.fillMaxWidth()) {
                Text("Tes Notifikasi Sekarang", color = AccentGreen)
            }
        }

        // Stats
        SectionCard("Statistik (${state.learnLang.shortName})") {
            StatRow("Streak", "\uD83D\uDD25 ${state.streak} hari")
            StatRow("Kata Hafal (SRS Lv1+)", "$mastered / $totalVocabCount")
            StatRow("Akurasi Kuis", "$acc%")
        }

        // Widget theme
        SectionCard("Tema Widget") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = state.theme == theme,
                        onClick = { onSetTheme(theme) },
                        label = { Text(theme.title) }
                    )
                }
            }
        }

        // Topics
        SectionCard("Topik Kosakata") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                VocabTopic.entries.forEach { topic ->
                    FilterChip(
                        selected = topic.code in state.topics,
                        onClick = { onToggleTopic(topic) },
                        label = { Text(topic.title) }
                    )
                }
            }
        }

        // Level
        SectionCard("Level Kosakata") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LevelGroup.entries.forEach { grp ->
                    FilterChip(
                        selected = state.levelGroup == grp,
                        onClick = { onSetLevelGroup(grp) },
                        label = { Text(grp.title) }
                    )
                }
            }
        }

        // Daily goal & interval
        SectionCard("Target & Rotasi") {
            Text("Kata / hari", fontSize = 12.sp, color = MutedText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20).forEach { n ->
                    FilterChip(
                        selected = state.dailyGoal == n,
                        onClick = { onSetDailyGoal(n) },
                        label = { Text("$n") }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Rotasi kata", fontSize = 12.sp, color = MutedText)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 5, 10, 15, 30, 60).forEach { m ->
                    FilterChip(
                        selected = state.intervalMin == m,
                        onClick = { onSetInterval(m) },
                        label = { Text(if (m == 1) "1 mnt" else "${m}m") }
                    )
                }
            }
        }

        // Actions
        SectionCard("Deck & Data") {
            OutlinedButton(onClick = onReshuffle, modifier = Modifier.fillMaxWidth()) {
                Text("Acak Ulang Deck Hari Ini", color = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Reset Progres SRS (${state.learnLang.shortName})", color = Color(0xFFF87171))
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progres SRS ${state.learnLang.shortName}?") },
            text = { Text("Progres bahasa lain dan kata custom tetap aman.") },
            confirmButton = {
                TextButton(onClick = {
                    onResetProgress()
                    confirmReset = false
                }) { Text("Ya, Reset", color = Color(0xFFF87171)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11181C)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentGreen)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MutedText, fontSize = 14.sp)
        Text(value, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

// ==================== Dialogs ====================
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguagePickerDialog(
    learnLang: AppLanguage,
    nativeLang: AppLanguage,
    onSetLearn: (AppLanguage) -> Unit,
    onSetNative: (AppLanguage) -> Unit,
    onSwap: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih Pasangan Bahasa") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onSwap, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = AccentGreen)
                    Spacer(Modifier.width(6.dp))
                    Text("Tukar (${nativeLang.shortCode} \u2192 ${learnLang.shortCode})", color = AccentGreen)
                }
                Text("Bahasa yang Dipelajari:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = lang == learnLang,
                            onClick = { onSetLearn(lang) },
                            label = { Text("${lang.flag} ${lang.shortName}") }
                        )
                    }
                }
                Text("Bahasa Terjemahan:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = lang == nativeLang,
                            onClick = { onSetNative(lang) },
                            label = { Text("${lang.flag} ${lang.shortName}") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Selesai", color = AccentGreen) }
        }
    )
}

@Composable
private fun AddCustomWordDialog(
    learnLang: AppLanguage,
    nativeLang: AppLanguage,
    onSave: (String, String, String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var word by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var phonetic by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var exampleTr by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Kata (${learnLang.shortCode}\u2192${nativeLang.shortCode})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = word, onValueChange = { word = it }, label = { Text("Kata (${learnLang.shortName})") }, singleLine = true)
                OutlinedTextField(value = meaning, onValueChange = { meaning = it }, label = { Text("Arti (${nativeLang.shortName})") }, singleLine = true)
                OutlinedTextField(value = phonetic, onValueChange = { phonetic = it }, label = { Text("Cara baca / romaji (opsional)") }, singleLine = true)
                OutlinedTextField(value = emoji, onValueChange = { emoji = it }, label = { Text("Emoji visual (opsional, cth: \u2728)") }, singleLine = true)
                OutlinedTextField(value = example, onValueChange = { example = it }, label = { Text("Contoh kalimat (opsional)") }, singleLine = true)
                OutlinedTextField(value = exampleTr, onValueChange = { exampleTr = it }, label = { Text("Terjemahan kalimat (opsional)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(word, meaning, phonetic, example, exampleTr, emoji) },
                enabled = word.isNotBlank() && meaning.isNotBlank()
            ) { Text("Simpan", color = AccentGreen) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
