package com.sanvo.app.reader

import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

internal enum class ComicLanguage(val code: String, val label: String) {
    KOREAN("ko", "Korea"),
    JAPANESE("ja", "Jepang"),
    CHINESE("zh", "Mandarin"),
    ENGLISH("en", "Inggris"),
    INDONESIAN("id", "Indonesia");

    val route: String get() = when (this) {
        ENGLISH -> "Inggris → Indonesia"
        INDONESIAN -> "Indonesia → Inggris"
        else -> "$label → Inggris → Indonesia"
    }

    fun example() = Dialogue(when (this) {
        KOREAN -> "기다려 줘!"
        JAPANESE -> "待って！"
        CHINESE -> "等等我！"
        INDONESIAN -> "Tunggu aku!"
        ENGLISH -> null
    }, "Wait for me!", "Tunggu aku!")

    fun recognizer(): TextRecognizer = when (this) {
        KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
        CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        ENGLISH, INDONESIAN -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
}

/** Keep ML Kit's English intermediate sentence so readers can study it. */
internal class ComicTranslator(language: ComicLanguage) : AutoCloseable {
    private fun client(from: String, to: String) = Translation.getClient(
        TranslatorOptions.Builder().setSourceLanguage(from).setTargetLanguage(to).build()
    )
    private val english = if (language == ComicLanguage.ENGLISH) null
        else client(language.code, TranslateLanguage.ENGLISH)
    private val indonesian = if (language == ComicLanguage.INDONESIAN) null
        else client(TranslateLanguage.ENGLISH, TranslateLanguage.INDONESIAN)

    suspend fun prepare() {
        val conditions = DownloadConditions.Builder().build()
        english?.downloadModelIfNeeded(conditions)?.await()
        indonesian?.downloadModelIfNeeded(conditions)?.await()
    }

    suspend fun read(source: String): Dialogue {
        val model = english
        return studyDialogue(
            source,
            toEnglish = if (model == null) null else { text -> model.translate(text).await() },
            toIndonesian = { text -> indonesian?.translate(text)?.await() ?: source }
        )
    }

    override fun close() {
        english?.close()
        indonesian?.close()
    }
}
