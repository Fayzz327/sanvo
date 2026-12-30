package com.sanvo.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.sanvo.app.data.AppLanguage
import com.sanvo.app.data.CustomVocabItem
import com.sanvo.app.data.LevelGroup
import com.sanvo.app.data.SpeechHelper
import com.sanvo.app.data.VocabEngine
import com.sanvo.app.data.VocabEntry
import com.sanvo.app.data.VocabState
import com.sanvo.app.data.VocabTopic
import com.sanvo.app.data.WidgetTheme
import com.sanvo.app.data.WordSnapshot
import com.sanvo.app.ui.AppTab
import com.sanvo.app.reader.ComicService
import com.sanvo.app.ui.SanvoAppRoot
import com.sanvo.app.unlock.UnlockMonitorService
import com.sanvo.app.widget.SanvoWidgetProvider

class MainActivity : ComponentActivity() {

    private lateinit var speech: SpeechHelper

    private var vocabState by mutableStateOf(VocabState())
    private var snapshot by mutableStateOf<WordSnapshot?>(null)
    private var deck by mutableStateOf<List<VocabEntry>>(emptyList())
    private var selectedTab by mutableStateOf(AppTab.TODAY)

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            applyUnlockNotify(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        speech = SpeechHelper(this)
        refreshFromDisk()
        handleDeepLink(intent)

        if (vocabState.unlockNotifyEnabled) {
            UnlockMonitorService.start(this)
        }

        val sanvoColors = darkColorScheme(
            primary = Color(0xFF4ADE80),
            onPrimary = Color(0xFF052E16),
            secondary = Color(0xFF34D399),
            background = Color(0xFF090D10),
            surface = Color(0xFF11181C),
            surfaceVariant = Color(0xFF182227),
            onBackground = Color(0xFFF8FAFC),
            onSurface = Color(0xFFF8FAFC)
        )

        setContent {
            MaterialTheme(colorScheme = sanvoColors) {
                val snap = snapshot
                if (snap != null) {
                    SanvoAppRoot(
                        state = vocabState,
                        snapshot = snap,
                        deck = deck,
                        allVocab = VocabEngine.allEntries(this, vocabState),
                        selectedTab = selectedTab,
                        onSelectTab = { selectedTab = it },
                        onSpeak = { text, lang -> speech.speak(text, lang) },
                        onToggleKnown = ::toggleKnown,
                        onMarkKnown = ::markKnown,
                        onMarkUnknown = ::markUnknown,
                        onNextWord = ::nextWord,
                        onSetLearnLang = ::setLearnLang,
                        onSetNativeLang = ::setNativeLang,
                        onSwapLanguages = ::swapLanguages,
                        onToggleTopic = ::toggleTopic,
                        onSetLevelGroup = ::setLevelGroup,
                        onSetDailyGoal = ::setDailyGoal,
                        onSetInterval = ::setInterval,
                        onSetTheme = ::setTheme,
                        onToggleUnlockNotify = ::toggleUnlockNotify,
                        onTestNotification = { UnlockMonitorService.showVocabPopupNotification(this) },
                        onAddCustomWord = ::addCustomWord,
                        onRecordQuiz = ::recordQuiz,
                        onReshuffle = ::reshuffleToday,
                        onResetProgress = ::resetProgress
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        ComicService.homeVisible.value = true
    }

    override fun onStop() {
        ComicService.homeVisible.value = false
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshFromDisk()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    override fun onDestroy() {
        speech.shutdown()
        super.onDestroy()
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme != "sanvo") return
        selectedTab = when (uri.host) {
            "quiz" -> AppTab.QUIZ
            "flashcard" -> AppTab.FLASHCARD
            "settings", "menu" -> AppTab.SETTINGS
            else -> AppTab.TODAY
        }
    }

    private fun refreshFromDisk() {
        val loaded = VocabEngine.loadState(this)
        val (synced, currentDeck) = VocabEngine.ensureDailyDeck(this, loaded)
        val (finalState, snap) = VocabEngine.snapshot(this, synced)
        VocabEngine.saveState(this, finalState)
        vocabState = finalState
        deck = currentDeck
        snapshot = snap
    }

    private fun commit(newState: VocabState, rebuildDeck: Boolean = false) {
        val (synced, updatedDeck) = VocabEngine.ensureDailyDeck(this, newState, forceRebuild = rebuildDeck)
        val (finalState, snap) = VocabEngine.snapshot(this, synced)
        VocabEngine.saveState(this, finalState)
        SanvoWidgetProvider.refreshAll(this)
        vocabState = finalState
        deck = updatedDeck
        snapshot = snap
    }

    private fun toggleKnown(conceptId: String) {
        val updated = if (conceptId in vocabState.todayDone) {
            VocabEngine.demoteWord(conceptId, vocabState)
        } else {
            VocabEngine.promoteWord(conceptId, vocabState)
        }
        commit(updated)
    }

    private fun markKnown(conceptId: String) {
        commit(VocabEngine.promoteWord(conceptId, vocabState))
    }

    private fun markUnknown(conceptId: String) {
        commit(VocabEngine.demoteWord(conceptId, vocabState))
    }

    private fun nextWord() {
        commit(vocabState.copy(manualOffset = vocabState.manualOffset + 1))
    }

    private fun setLearnLang(lang: AppLanguage) {
        if (lang == vocabState.learnLang) return
        val nextNative = if (lang == vocabState.nativeLang) vocabState.learnLang else vocabState.nativeLang
        commit(vocabState.copy(learnLang = lang, nativeLang = nextNative), rebuildDeck = true)
    }

    private fun setNativeLang(lang: AppLanguage) {
        if (lang == vocabState.nativeLang) return
        val nextLearn = if (lang == vocabState.learnLang) vocabState.nativeLang else vocabState.learnLang
        commit(vocabState.copy(learnLang = nextLearn, nativeLang = lang), rebuildDeck = true)
    }

    private fun swapLanguages() {
        commit(
            vocabState.copy(learnLang = vocabState.nativeLang, nativeLang = vocabState.learnLang),
            rebuildDeck = true
        )
    }

    private fun toggleTopic(topic: VocabTopic) {
        val list = vocabState.topics
        val updated = if (topic.code in list) {
            if (list.size > 1) list - topic.code else list
        } else {
            list + topic.code
        }
        commit(vocabState.copy(topics = updated), rebuildDeck = true)
    }

    private fun setLevelGroup(group: LevelGroup) {
        commit(vocabState.copy(levelGroup = group), rebuildDeck = true)
    }

    private fun setDailyGoal(goal: Int) {
        commit(vocabState.copy(dailyGoal = goal), rebuildDeck = true)
    }

    private fun setInterval(minutes: Int) {
        commit(vocabState.copy(intervalMin = minutes))
    }

    private fun setTheme(theme: WidgetTheme) {
        commit(vocabState.copy(theme = theme))
    }

    private fun toggleUnlockNotify(enabled: Boolean) {
        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        applyUnlockNotify(enabled)
    }

    private fun applyUnlockNotify(enabled: Boolean) {
        commit(vocabState.copy(unlockNotifyEnabled = enabled))
        if (enabled) {
            UnlockMonitorService.start(this)
        } else {
            UnlockMonitorService.stop(this)
        }
    }

    private fun addCustomWord(
        word: String,
        meaning: String,
        phonetic: String,
        example: String,
        exampleTr: String,
        emoji: String
    ) {
        val w = word.trim()
        val m = meaning.trim()
        if (w.isEmpty() || m.isEmpty()) return
        val cid = "custom_${w.lowercase()}_${vocabState.learnLang.code}"
        val item = CustomVocabItem(
            conceptId = cid,
            learnLang = vocabState.learnLang,
            nativeLang = vocabState.nativeLang,
            word = w,
            phonetic = phonetic.trim(),
            meaning = m,
            example = example.trim().ifEmpty { w },
            exampleTranslation = exampleTr.trim().ifEmpty { m },
            emoji = emoji.trim()
        )
        val filteredCustom = vocabState.customVocab.filterNot { it.conceptId == cid }
        val updatedToday = if (cid in vocabState.todayWords) vocabState.todayWords else listOf(cid) + vocabState.todayWords
        commit(vocabState.copy(customVocab = listOf(item) + filteredCustom, todayWords = updatedToday))
    }

    private fun recordQuiz(conceptId: String, correct: Boolean) {
        val base = vocabState.copy(
            quizTotal = vocabState.quizTotal + 1,
            quizCorrectTotal = vocabState.quizCorrectTotal + if (correct) 1 else 0
        )
        val updated = if (correct) VocabEngine.promoteWord(conceptId, base) else VocabEngine.demoteWord(conceptId, base)
        commit(updated)
    }

    private fun reshuffleToday() {
        commit(vocabState, rebuildDeck = true)
    }

    private fun resetProgress() {
        val prefix = "${vocabState.learnLang.code}:"
        val remainingSrs = vocabState.srs.filterKeys { !it.startsWith(prefix) }
        commit(
            vocabState.copy(
                srs = remainingSrs,
                todayDone = emptyList(),
                streak = 0,
                lastActiveDate = "",
                quizCorrectTotal = 0,
                quizTotal = 0
            ),
            rebuildDeck = true
        )
    }
}
