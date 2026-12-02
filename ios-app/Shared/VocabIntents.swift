import AppIntents
import Foundation

/// Silent iOS 17+ widget action: marks the displayed concept as known (promotes SRS)
/// and immediately advances the widget without opening the app.
public struct MarkKnownIntent: AppIntent {
    public static var title: LocalizedStringResource = "Tandai Kata Hafal"
    public static var description = IntentDescription("Menandai kata saat ini sudah hafal dan naik level SRS tanpa membuka aplikasi.")
    public static var openAppWhenRun: Bool = false

    @Parameter(title: "Concept ID")
    public var conceptId: String

    public init() {
        self.conceptId = ""
    }

    public init(conceptId: String) {
        self.conceptId = conceptId
    }

    public func perform() async throws -> some IntentResult {
        VocabEngine.markWordKnownAndReload(conceptId)
        return .result()
    }
}

/// Silent iOS 17+ widget action: rotates to the next word without opening the app.
public struct NextWordIntent: AppIntent {
    public static var title: LocalizedStringResource = "Kata Berikutnya"
    public static var description = IntentDescription("Mengganti kata di widget ke kata berikutnya tanpa membuka aplikasi.")
    public static var openAppWhenRun: Bool = false

    public init() {}

    public func perform() async throws -> some IntentResult {
        VocabEngine.advanceNextWordAndReload()
        return .result()
    }
}
