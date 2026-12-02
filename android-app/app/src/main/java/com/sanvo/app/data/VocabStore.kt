package com.sanvo.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object VocabEngine {
    private const val STATE_FILE = "sanvo_state_v2.json"
    val srsIntervalDays = listOf(0, 1, 3, 7, 14, 30)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    @Volatile
    private var cachedConcepts: List<VocabConcept>? = null

    fun bundledConcepts(context: Context): List<VocabConcept> {
        cachedConcepts?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open("vocab.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            json.decodeFromString<List<VocabConcept>>(raw)
        }.getOrElse {
            listOf(
                VocabConcept(
                    id = "breakfast",
                    topic = "daily",
                    level = "A1",
                    pos = "noun",
                    t = mapOf(
                        "en" to LangTerm("breakfast", "brekfest", "I eat eggs for breakfast."),
                        "id" to LangTerm("sarapan", "", "Aku makan telur untuk sarapan.")
                    )
                )
            )
        }
        cachedConcepts = loaded
        return loaded
    }

    fun allEntries(context: Context, state: VocabState): List<VocabEntry> {
        val seen = HashSet<String>()
        val result = ArrayList<VocabEntry>()
        val customMatching = state.customVocab
            .filter {
                (it.learnLang == state.learnLang && it.nativeLang == state.nativeLang) ||
                    (it.learnLang == state.nativeLang && it.nativeLang == state.learnLang)
            }
            .map { it.toConcept() }

        for (concept in customMatching + bundledConcepts(context)) {
            if (seen.add(concept.id.lowercase())) {
                result.add(concept.resolve(state.learnLang, state.nativeLang))
            }
        }
        return result
    }

    private fun stateFile(context: Context): File = File(context.filesDir, STATE_FILE)

    fun loadState(context: Context): VocabState {
        val file = stateFile(context)
        val loaded = runCatching {
            if (file.exists()) {
                json.decodeFromString<VocabState>(file.readText(Charsets.UTF_8))
            } else null
        }.getOrNull()

        if (loaded == null) {
            val (initial, _) = ensureDailyDeck(context, VocabState(), forceRebuild = true)
            saveState(context, initial)
            return initial
        }

        return if (loaded.learnLang == loaded.nativeLang) {
            loaded.copy(nativeLang = if (loaded.learnLang == AppLanguage.ID) AppLanguage.EN else AppLanguage.ID)
        } else loaded
    }

    fun saveState(context: Context, state: VocabState) {
        runCatching {
            stateFile(context).writeText(json.encodeToString(state), Charsets.UTF_8)
        }
    }

    fun todayKey(): String = LocalDate.now().toString()

    private fun addDays(dateStr: String, days: Int): String = runCatching {
        LocalDate.parse(dateStr).plusDays(days.toLong()).toString()
    }.getOrDefault(todayKey())

    private fun daysBetween(a: String, b: String): Long = runCatching {
        if (a.isBlank() || b.isBlank()) 999L
        else ChronoUnit.DAYS.between(LocalDate.parse(a), LocalDate.parse(b))
    }.getOrDefault(999L)

    private fun hashSeed(text: String): Long {
        var h = 2166136261L
        for (byte in text.toByteArray(Charsets.UTF_8)) {
            h = h xor (byte.toLong() and 0xFFL)
            h = (h * 16777619L) and 0xFFFFFFFFL
        }
        return h
    }

    fun srsKey(conceptId: String, learnLang: AppLanguage): String = "${learnLang.code}:$conceptId"

    fun srsBox(conceptId: String, state: VocabState): Int =
        state.srs[srsKey(conceptId, state.learnLang)]?.box ?: 0

    fun masteredCount(state: VocabState): Int {
        val prefix = "${state.learnLang.code}:"
        return state.srs.count { (k, v) -> k.startsWith(prefix) && v.box >= 1 }
    }

    private fun withActivity(state: VocabState): VocabState {
        val today = todayKey()
        if (state.lastActiveDate == today) return state
        val diff = daysBetween(state.lastActiveDate, today)
        val nextStreak = if (diff == 1L) state.streak + 1 else 1
        return state.copy(streak = nextStreak, lastActiveDate = today)
    }

    fun promoteWord(conceptId: String, state: VocabState): VocabState {
        val today = todayKey()
        val key = srsKey(conceptId, state.learnLang)
        val current = state.srs[key]?.box ?: 0
        val nextBox = minOf(srsIntervalDays.lastIndex, current + 1)
        val nextDue = addDays(today, srsIntervalDays[nextBox])
        val updatedSrs = state.srs + (key to SRSRecord(nextBox, nextDue, today))
        val updatedDone = if (conceptId in state.todayDone) state.todayDone else state.todayDone + conceptId
        return withActivity(state.copy(srs = updatedSrs, todayDone = updatedDone))
    }

    fun demoteWord(conceptId: String, state: VocabState): VocabState {
        val today = todayKey()
        val key = srsKey(conceptId, state.learnLang)
        val updatedSrs = state.srs + (key to SRSRecord(0, today, today))
        val updatedDone = state.todayDone.filterNot { it == conceptId }
        return withActivity(state.copy(srs = updatedSrs, todayDone = updatedDone))
    }

    fun ensureDailyDeck(
        context: Context,
        state: VocabState,
        forceRebuild: Boolean = false
    ): Pair<VocabState, List<VocabEntry>> {
        val today = todayKey()
        val all = allEntries(context, state)
        val byId = all.associateBy { it.conceptId }

        if (!forceRebuild && state.todayDate == today && state.todayWords.isNotEmpty()) {
            val existing = state.todayWords.mapNotNull { byId[it] }
            if (existing.isNotEmpty()) return state to existing
        }

        val allowedLevels = state.levelGroup.levels.toSet()
        val selectedTopics = state.topics.toSet()
        val filtered = all.filter {
            it.topic == "custom" || (it.topic in selectedTopics && it.level in allowedLevels)
        }
        val activePool = filtered.ifEmpty { all }
        val seedPrefix = "$today:${state.learnLang.code}"

        val dueReview = activePool.filter {
            val rec = state.srs[srsKey(it.conceptId, state.learnLang)]
            rec != null && rec.box > 0 && rec.nextDue <= today
        }.sortedBy { hashSeed(seedPrefix + it.conceptId) }

        val newWords = activePool.filter { srsBox(it.conceptId, state) == 0 }
            .sortedWith(
                compareBy<VocabEntry> { LevelGroup.rank(it.level) }
                    .thenBy { hashSeed(seedPrefix + it.conceptId) }
            )

        var selected = (dueReview + newWords).take(state.dailyGoal)
        if (selected.size < state.dailyGoal) {
            val chosen = selected.map { it.conceptId }.toSet()
            val extras = activePool.filterNot { it.conceptId in chosen }
                .sortedBy { hashSeed(seedPrefix + it.conceptId) }
            selected = (selected + extras).take(minOf(state.dailyGoal, activePool.size))
        }

        val newState = state.copy(
            todayDate = today,
            todayWords = selected.map { it.conceptId },
            todayDone = emptyList(),
            manualOffset = 0
        )
        return newState to selected
    }

    fun snapshot(
        context: Context,
        state: VocabState,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<VocabState, WordSnapshot> {
        val (syncedState, deck) = ensureDailyDeck(context, state)
        val doneSet = syncedState.todayDone.toSet()
        val remaining = deck.filterNot { it.conceptId in doneSet }
        val doneCount = deck.size - remaining.size
        val activeList = remaining.ifEmpty { deck }

        val intervalMs = maxOf(1, syncedState.intervalMin) * 60_000L
        val slot = (nowMillis / intervalMs).toInt()
        val size = maxOf(1, activeList.size)
        val idx = ((slot + syncedState.manualOffset) % size + size) % size
        val entry = activeList[idx]

        val upcoming = buildList {
            if (activeList.size > 1) {
                val limit = minOf(4, activeList.size - 1)
                for (offset in 1..limit) {
                    add(activeList[(idx + offset) % activeList.size])
                }
            }
        }

        return syncedState to WordSnapshot(
            entry = entry,
            box = srsBox(entry.conceptId, syncedState),
            doneCount = doneCount,
            totalCount = deck.size,
            allDone = remaining.isEmpty(),
            nextWords = upcoming,
            streak = syncedState.streak,
            theme = syncedState.theme,
            learnLang = syncedState.learnLang,
            nativeLang = syncedState.nativeLang
        )
    }
}
