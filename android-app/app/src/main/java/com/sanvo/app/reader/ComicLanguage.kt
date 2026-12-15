package com.sanvo.app.reader

import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions
import com.google.mlkit.vision.text.japanese.JapaneseTextRecognizerOptions
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

internal enum class ComicLanguage(val code: String, val label: String) {
    KOREAN("ko", "Korea"),
    JAPANESE("ja", "Jepang"),
    CHINESE("zh", "Mandarin"),
    ENGLISH("en", "Inggris");

    fun translator(): Translator = Translation.getClient(
        TranslatorOptions.Builder().setSourceLanguage(code)
            .setTargetLanguage(TranslateLanguage.INDONESIAN).build()
    )

    fun recognizer(): TextRecognizer = when (this) {
        KOREAN -> TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        JAPANESE -> TextRecognition.getClient(JapaneseTextRecognizerOptions.Builder().build())
        CHINESE -> TextRecognition.getClient(ChineseTextRecognizerOptions.Builder().build())
        ENGLISH -> TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
}
