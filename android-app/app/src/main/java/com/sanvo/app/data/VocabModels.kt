package com.sanvo.app.data

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class AppLanguage(
    val code: String,
    val displayName: String,
    val shortName: String,
    val flag: String,
    val localeTag: String
) {
    EN("en", "Inggris (English)", "Inggris", "\uD83C\uDDEC\uD83C\uDDE7", "en-US"),
    ID("id", "Indonesia", "Indonesia", "\uD83C\uDDEE\uD83C\uDDE9", "id-ID"),
    JA("ja", "Jepang (\u65E5\u672C\u8A9E)", "Jepang", "\uD83C\uDDEF\uD83C\uDDF5", "ja-JP"),
    ZH("zh", "Mandarin (\u4E2D\u6587)", "Mandarin", "\uD83C\uDDE8\uD83C\uDDF3", "zh-CN"),
    RU("ru", "Rusia (\u0420\u0443\u0441\u0441\u043A\u0438\u0439)", "Rusia", "\uD83C\uDDF7\uD83C\uDDFA", "ru-RU"),
    AR("ar", "Arab (\u0627\u0644\u0639\u0631\u0628\u064A\u0629)", "Arab", "\uD83C\uDDF8\uD83C\uDDE6", "ar-SA"),
    DE("de", "Jerman (Deutsch)", "Jerman", "\uD83C\uDDE9\uD83C\uDDEA", "de-DE"),
    FR("fr", "Prancis (Fran\u00E7ais)", "Prancis", "\uD83C\uDDEB\uD83C\uDDF7", "fr-FR"),
    IT("it", "Italia (Italiano)", "Italia", "\uD83C\uDDEE\uD83C\uDDF9", "it-IT"),
    JV("jv", "Jawa (Ngoko)", "Jawa", "\uD83C\uDDEE\uD83C\uDDE9", "id-ID");

    val shortCode: String get() = code.uppercase(Locale.US)
    val locale: Locale get() = Locale.forLanguageTag(localeTag)
}

enum class VocabTopic(val code: String, val title: String, val subtitle: String) {
    DAILY("daily", "Daily Life", "Di rumah, belanja, keseharian"),
    TECH("tech", "Technology", "Aplikasi, perangkat, internet"),
    ACADEMIC("academic", "Academic", "Ujian, penelitian, bacaan"),
    BUSINESS("business", "Business", "Rapat, email, kerja"),
    TRAVEL("travel", "Travel", "Bandara, hotel, wisata"),
    EMOTIONS("emotions", "Emotions", "Perasaan & relasi");
}

@Serializable
enum class LevelGroup(val title: String, val levels: List<String>) {
    STARTER("Just starting (A1-C1)", listOf("A1", "A2", "B1", "B2", "C1")),
    INTERMEDIATE("Intermediate (B1-C1)", listOf("B1", "B2", "C1")),
    ADVANCED("I know it well (B2-C1)", listOf("B2", "C1"));

    companion object {
        fun rank(level: String): Int = when (level) {
            "A1" -> 1
            "A2" -> 2
            "B1" -> 3
            "B2" -> 4
            "C1" -> 5
            else -> 1
        }
    }
}

@Serializable
enum class WidgetTheme(val title: String, val subtitle: String) {
    TERMINAL("Terminal", "Terminal vibes"),
    STICKY("Sticky Note", "Catatan kuning di kulkas"),
    GRADIENT("Gradient", "Kartu ungu-pink modern"),
    FLASHCARD("Flashcard", "Gelap minimalis hijau")
}

@Serializable
@Serializable
data class WordVisual(
    val e: String = "\u2728",
    val sf: String = "sparkles",
    val c: String = "4ADE80",
    val bg: String = "0C291E"
)

@Serializable
data class LangTerm(
    val w: String,
    val r: String = "",
    val x: String = "",
    val xr: String = ""
)

@Serializable
data class VocabConcept(
    val id: String,
    val topic: String,
    val level: String,
    val pos: String,
    val t: Map<String, LangTerm>,
    val v: WordVisual = WordVisual()
) {
    val posLabel: String
        get() = when (pos) {
            "noun" -> "kata benda"
            "verb" -> "kata kerja"
            "adj" -> "kata sifat"
            "adv" -> "kata keterangan"
            else -> pos
        }

    fun resolve(learn: AppLanguage, native: AppLanguage): VocabEntry {
        val src = t[learn.code] ?: t["en"] ?: LangTerm(w = id)
        val dst = t[native.code] ?: t["id"] ?: t["en"] ?: LangTerm(w = id)
        return VocabEntry(
            conceptId = id,
            word = src.w,
            phonetic = src.r,
            pos = posLabel,
            meaning = dst.w,
            example = src.x,
            exampleReading = src.xr,
            exampleTranslation = dst.x,
            topic = topic,
            level = level,
            learnLang = learn,
            nativeLang = native,
            visual = v
        )
    }
}

data class VocabEntry(
    val conceptId: String,
    val word: String,
    val phonetic: String,
    val pos: String,
    val meaning: String,
    val example: String,
    val exampleReading: String,
    val exampleTranslation: String,
    val topic: String,
    val level: String,
    val learnLang: AppLanguage,
    val nativeLang: AppLanguage,
    val visual: WordVisual = WordVisual()
)

@Serializable
data class CustomVocabItem(
    val conceptId: String,
    val learnLang: AppLanguage,
    val nativeLang: AppLanguage,
    val word: String,
    val phonetic: String = "",
    val meaning: String,
    val example: String = "",
    val exampleTranslation: String = "",
    val level: String = "B1",
    val emoji: String = ""
) {
    fun toConcept(): VocabConcept = VocabConcept(
        id = conceptId,
        topic = "custom",
        level = level,
        pos = "custom",
        t = mapOf(
            learnLang.code to LangTerm(w = word, r = phonetic, x = example),
            nativeLang.code to LangTerm(w = meaning, r = "", x = exampleTranslation)
        ),
        v = WordVisual(
            e = emoji.trim().ifBlank { "\u2728" },
            sf = "star.fill",
            c = "4ADE80",
            bg = "0C291E"
        )
    )
}

@Serializable
data class SRSRecord(
    val box: Int,
    val nextDue: String,
    val lastSeen: String
)

@Serializable
data class VocabState(
    val learnLang: AppLanguage = AppLanguage.EN,
    val nativeLang: AppLanguage = AppLanguage.ID,
    val topics: List<String> = listOf("daily", "tech", "academic"),
    val levelGroup: LevelGroup = LevelGroup.STARTER,
    val dailyGoal: Int = 15,
    val intervalMin: Int = 1,
    val theme: WidgetTheme = WidgetTheme.TERMINAL,
    val unlockNotifyEnabled: Boolean = false,
    val srs: Map<String, SRSRecord> = emptyMap(),
    val customVocab: List<CustomVocabItem> = emptyList(),
    val todayDate: String = "",
    val todayWords: List<String> = emptyList(),
    val todayDone: List<String> = emptyList(),
    val manualOffset: Int = 0,
    val streak: Int = 0,
    val lastActiveDate: String = "",
    val quizCorrectTotal: Int = 0,
    val quizTotal: Int = 0
)

data class WordSnapshot(
    val entry: VocabEntry,
    val box: Int,
    val doneCount: Int,
    val totalCount: Int,
    val allDone: Boolean,
    val nextWords: List<VocabEntry>,
    val streak: Int,
    val theme: WidgetTheme,
    val learnLang: AppLanguage,
    val nativeLang: AppLanguage
) {
    val pairBadge: String get() = "${learnLang.shortCode}\u2192${nativeLang.shortCode}"
}
