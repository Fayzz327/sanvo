import AVFoundation
import Foundation

@MainActor
public final class SpeechHelper {
    public static let shared = SpeechHelper()
    private let synthesizer = AVSpeechSynthesizer()

    private init() {}

    public func speak(_ text: String, language: AppLanguage, rate: Float = 0.46) {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        if synthesizer.isSpeaking {
            synthesizer.stopSpeaking(at: .immediate)
        }
        let utterance = AVSpeechUtterance(string: trimmed)
        utterance.voice = AVSpeechSynthesisVoice(language: language.speechLocale)
            ?? AVSpeechSynthesisVoice(language: "en-US")
        utterance.rate = rate
        utterance.pitchMultiplier = 1.0
        synthesizer.speak(utterance)
    }
}
